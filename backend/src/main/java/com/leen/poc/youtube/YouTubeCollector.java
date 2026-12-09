package com.leen.poc.youtube;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.time.Instant;
import java.util.*;
import com.leen.poc.service.VideoClassifier;

/**
 * K-뷰티 크리에이터 찾기 → 채널 정보 → 최근 영상 수집. 매주 GitHub Actions가 돌린다.
 *
 * 1. 이미 가진 채널은 검색하지 않고 채널 정보와 최근 영상만 새로 받는다. 기준에서 벗어난 채널은 뺀다.
 * 2. 지역마다 TARGET_PER_REGION개가 될 때까지 새 채널을 찾는다.
 *    제품(스킨케어, 선크림, 클렌징, 색조)마다 검색어 두 개를 돌리고, 제품을 번갈아 가며 하나씩 뽑아 한 제품으로 몰리지 않게 한다.
 * 3. 채널마다 구독자 수와 최근 영상의 뷰티 비율로 거른다.
 *
 * 할당량: 검색 1번 = 100, 나머지 호출 1번 = 1. 검색 24번에 채널 확인까지 한 번에 약 3,000 (하루 한도 10,000)
 */
public class YouTubeCollector {

    /** product는 추천 화면의 제품 값과 같다: skincare | sunscreen | cleansing | makeup */
    public record Query(String region, String product, String q, String regionCode, String lang) {}

    static final List<Query> QUERIES = List.of(
            new Query("US", "skincare", "korean skincare routine", "US", "en"),
            new Query("US", "skincare", "k-beauty skincare review", "US", "en"),
            new Query("US", "sunscreen", "korean sunscreen review", "US", "en"),
            new Query("US", "sunscreen", "best sunscreen for face", "US", "en"),
            new Query("US", "cleansing", "korean cleanser review", "US", "en"),
            new Query("US", "cleansing", "double cleansing routine", "US", "en"),
            new Query("US", "makeup", "korean makeup tutorial", "US", "en"),
            new Query("US", "makeup", "grwm makeup", "US", "en"),

            new Query("JP", "skincare", "韓国 スキンケア", "JP", "ja"),
            new Query("JP", "skincare", "韓国コスメ レビュー", "JP", "ja"),
            new Query("JP", "sunscreen", "日焼け止め 韓国", "JP", "ja"),
            new Query("JP", "sunscreen", "日焼け止め レビュー", "JP", "ja"),
            new Query("JP", "cleansing", "クレンジング 韓国", "JP", "ja"),
            new Query("JP", "cleansing", "洗顔 おすすめ", "JP", "ja"),
            new Query("JP", "makeup", "韓国メイク", "JP", "ja"),
            new Query("JP", "makeup", "メイク動画 韓国コスメ", "JP", "ja"),

            new Query("SEA", "skincare", "review skincare korea", "ID", "id"),
            new Query("SEA", "skincare", "รีวิว สกินแคร์เกาหลี", "TH", "th"),
            new Query("SEA", "sunscreen", "review kem chống nắng hàn quốc", "VN", "vi"),
            new Query("SEA", "sunscreen", "รีวิว กันแดด", "TH", "th"),
            new Query("SEA", "cleansing", "review sữa rửa mặt hàn quốc", "VN", "vi"),
            new Query("SEA", "cleansing", "review sabun cuci muka korea", "ID", "id"),
            new Query("SEA", "makeup", "trang điểm hàn quốc", "VN", "vi"),
            new Query("SEA", "makeup", "แต่งหน้า เครื่องสำอางเกาหลี", "TH", "th"));

    /** 최근 영상 중 뷰티 영상이 이 비율보다 적으면 수집하지 않는다 (추천 쪽 기준과 같음) */
    static final double MIN_BEAUTY_SHARE = 0.4;
    static final long MIN_SUBS = 10_000, MAX_SUBS = 5_000_000;
    static final int TARGET_PER_REGION = 30, VIDEOS_PER_CHANNEL = 30;

    private final VideoClassifier classifier = new VideoClassifier();
    private final YouTubeClient yt;

    public YouTubeCollector(YouTubeClient yt) {
        this.yt = yt;
    }

    /** 처음부터 모은다 */
    public Snapshot collect() throws IOException, InterruptedException {
        return collect(new Snapshot(Instant.now().toString(), List.of()));
    }

    /** 지난 수집 결과를 새로 받고, 모자란 만큼 새 채널을 더한다 */
    public Snapshot collect(Snapshot previous) throws IOException, InterruptedException {
        List<Snapshot.Channel> channels = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Map<String, Integer> perRegion = new HashMap<>();

        // 1. 가진 채널 새로 받기 (지역은 처음 찾았을 때 값을 그대로 쓴다)
        Map<String, String> regionOf = new LinkedHashMap<>();
        previous.channels().forEach(c -> regionOf.put(c.channelId(), c.region()));
        seen.addAll(regionOf.keySet());
        List<String> ids = new ArrayList<>(regionOf.keySet());
        for (int i = 0; i < ids.size(); i += 50) {
            for (Snapshot.Channel c : check(ids.subList(i, Math.min(i + 50, ids.size())), regionOf::get, Integer.MAX_VALUE, perRegion)) {
                channels.add(c);
            }
        }
        int kept = channels.size();

        // 2. 지역마다 모자란 만큼 새 채널 찾기
        Map<String, List<Query>> byRegion = new LinkedHashMap<>();
        QUERIES.forEach(q -> byRegion.computeIfAbsent(q.region(), r -> new ArrayList<>()).add(q));
        for (var entry : byRegion.entrySet()) {
            String region = entry.getKey();
            if (perRegion.getOrDefault(region, 0) >= TARGET_PER_REGION) continue;
            List<String> candidates = candidates(entry.getValue(), seen);
            for (int i = 0; i < candidates.size() && perRegion.getOrDefault(region, 0) < TARGET_PER_REGION; i += 50) {
                channels.addAll(check(candidates.subList(i, Math.min(i + 50, candidates.size())), id -> region, TARGET_PER_REGION, perRegion));
            }
        }
        System.out.printf("수집 완료: 다시 받은 채널 %d개 (지난번 %d개), 새 채널 %d개, 모두 %d개, 지역별 %s, 사용한 할당량 %d%n",
                kept, ids.size(), channels.size() - kept, channels.size(), perRegion, yt.quotaUsed());
        return new Snapshot(Instant.now().toString(), channels);
    }

    /**
     * 검색 결과의 채널을 제품별로 모아, 자주 나온 순서대로 제품을 번갈아 가며 줄 세운다.
     * 예) 스킨케어 1위, 선크림 1위, 클렌징 1위, 색조 1위, 스킨케어 2위, ...
     */
    private List<String> candidates(List<Query> queries, Set<String> seen) throws IOException, InterruptedException {
        Map<String, Map<String, Integer>> byProduct = new LinkedHashMap<>();
        for (Query q : queries) {
            JsonNode res = yt.get("search", Map.of(
                    "part", "snippet", "type", "video", "maxResults", "50", "q", q.q(),
                    "regionCode", q.regionCode(), "relevanceLanguage", q.lang()));
            var counts = byProduct.computeIfAbsent(q.product(), p -> new LinkedHashMap<>()); // 같은 횟수면 먼저 나온 순서
            for (JsonNode item : res.path("items")) {
                counts.merge(item.path("snippet").path("channelId").asText(), 1, Integer::sum);
            }
        }
        List<Iterator<String>> lanes = byProduct.values().stream()
                .map(m -> m.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                        .map(Map.Entry::getKey).iterator())
                .toList();
        List<String> out = new ArrayList<>();
        boolean any = true;
        while (any) {
            any = false;
            for (Iterator<String> lane : lanes) {
                while (lane.hasNext()) {
                    String id = lane.next();
                    if (!id.isBlank() && seen.add(id)) { out.add(id); any = true; break; }
                }
            }
        }
        return out;
    }

    /** 채널 50개까지 한 번에 정보를 받고, 기준에 맞는 채널만 최근 영상과 함께 돌려준다 */
    private List<Snapshot.Channel> check(List<String> ids, java.util.function.Function<String, String> region, int limit,
                                         Map<String, Integer> perRegion) throws IOException, InterruptedException {
        JsonNode res = yt.get("channels", Map.of(
                "part", "snippet,statistics,contentDetails", "id", String.join(",", ids), "maxResults", "50"));
        Map<String, JsonNode> info = new HashMap<>();
        for (JsonNode c : res.path("items")) info.put(c.path("id").asText(), c);
        List<Snapshot.Channel> out = new ArrayList<>();
        for (String id : ids) {
            JsonNode c = info.get(id);
            String r = region.apply(id);
            if (c == null || perRegion.getOrDefault(r, 0) >= limit) continue;
            long subs = c.path("statistics").path("subscriberCount").asLong();
            if (c.path("statistics").path("hiddenSubscriberCount").asBoolean() || subs < MIN_SUBS || subs > MAX_SUBS) continue;
            List<Snapshot.Video> videos = recentVideos(c.path("contentDetails").path("relatedPlaylists").path("uploads").asText());
            if (videos.size() < 5 || beautyShare(videos) < MIN_BEAUTY_SHARE) continue;
            JsonNode s = c.path("snippet");
            JsonNode thumbs = s.path("thumbnails");
            out.add(new Snapshot.Channel(id, s.path("title").asText(), s.path("customUrl").asText(),
                    s.path("country").asText(""), r, subs,
                    c.path("statistics").path("videoCount").asLong(),
                    thumbs.path("medium").path("url").asText(thumbs.path("default").path("url").asText()), videos));
            perRegion.merge(r, 1, Integer::sum);
        }
        return out;
    }

    /** 영상 제목, 태그로 본 뷰티 영상 비율. 뷰티 검색어에 걸린 여행, 장난감 채널을 여기서 거른다 */
    double beautyShare(List<Snapshot.Video> videos) {
        long beauty = videos.stream().map(v -> classifier.classify(v.title(), "", v.tags(), false).category())
                .filter(c -> !c.equals("other") && !c.equals("fashion")).count();
        return (double) beauty / videos.size();
    }

    // 3. 업로드 재생목록에서 최근 영상 id → 영상 상세
    private List<Snapshot.Video> recentVideos(String uploadsPlaylist) throws IOException, InterruptedException {
        if (uploadsPlaylist.isBlank()) return List.of();
        JsonNode list;
        try {
            list = yt.get("playlistItems", Map.of(
                    "part", "contentDetails", "playlistId", uploadsPlaylist, "maxResults", String.valueOf(VIDEOS_PER_CHANNEL)));
        } catch (IOException e) {
            return List.of(); // 영상이 없거나 비공개인 채널은 404가 난다. 그 채널만 건너뛴다
        }
        List<String> ids = new ArrayList<>();
        for (JsonNode it : list.path("items")) ids.add(it.path("contentDetails").path("videoId").asText());
        if (ids.isEmpty()) return List.of();
        JsonNode res = yt.get("videos", Map.of(
                "part", "snippet,statistics,paidProductPlacementDetails", "id", String.join(",", ids)));
        List<Snapshot.Video> out = new ArrayList<>();
        for (JsonNode v : res.path("items")) {
            JsonNode s = v.path("snippet");
            String desc = s.path("description").asText();
            List<String> tags = new ArrayList<>();
            s.path("tags").forEach(t -> tags.add(t.asText()));
            out.add(new Snapshot.Video(v.path("id").asText(), s.path("title").asText(),
                    desc.length() > 1200 ? desc.substring(0, 1200) : desc, tags,
                    s.path("publishedAt").asText(), v.path("statistics").path("viewCount").asLong(),
                    s.path("defaultAudioLanguage").asText(s.path("defaultLanguage").asText("")),
                    v.path("paidProductPlacementDetails").path("hasPaidProductPlacement").asBoolean()));
        }
        return out;
    }
}
