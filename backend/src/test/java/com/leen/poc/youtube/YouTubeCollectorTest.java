package com.leen.poc.youtube;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class YouTubeCollectorTest {

    /** 네트워크 없이 API 응답을 흉내 낸다. 채널 이름 앞글자로 성격을 정한다: big = 구독자가 너무 많음, travel = 뷰티 영상 없음 */
    static class FakeClient extends YouTubeClient {
        final ObjectMapper json = new ObjectMapper();
        final List<String> searched = new ArrayList<>();
        final Map<String, List<String>> results = new HashMap<>();

        FakeClient() { super("test"); }

        @Override
        public JsonNode get(String endpoint, Map<String, String> p) {
            ObjectNode res = json.createObjectNode();
            ArrayNode items = res.putArray("items");
            switch (endpoint) {
                case "search" -> {
                    searched.add(p.get("q"));
                    results.getOrDefault(p.get("q"), List.of()).forEach(id -> items.addObject().putObject("snippet").put("channelId", id));
                }
                case "channels" -> {
                    for (String id : p.get("id").split(",")) {
                        ObjectNode c = items.addObject();
                        c.put("id", id);
                        c.putObject("snippet").put("title", id).putObject("thumbnails").putObject("medium").put("url", "https://yt3/" + id + "=s240");
                        c.putObject("statistics").put("subscriberCount", id.startsWith("big") ? 9_000_000 : 100_000).put("videoCount", 30);
                        c.putObject("contentDetails").putObject("relatedPlaylists").put("uploads", "UU" + id);
                    }
                }
                case "playlistItems" -> {
                    for (int i = 0; i < 6; i++) items.addObject().putObject("contentDetails").put("videoId", p.get("playlistId") + "_" + i);
                }
                case "videos" -> {
                    for (String id : p.get("id").split(",")) {
                        ObjectNode v = items.addObject();
                        v.put("id", id);
                        v.putObject("snippet").put("title", id.startsWith("UUtravel") ? "Seoul travel vlog" : "my skincare routine")
                                .put("publishedAt", "2026-12-01T00:00:00Z");
                        v.putObject("statistics").put("viewCount", 1000);
                    }
                }
                default -> throw new IllegalArgumentException(endpoint);
            }
            return res;
        }
    }

    @Test
    void 가진_채널은_새로_받고_기준에서_벗어난_채널은_뺀다() throws Exception {
        FakeClient yt = new FakeClient();
        Snapshot prev = new Snapshot("2026-12-01T00:00:00Z", List.of(
                new Snapshot.Channel("keep", "keep", "", "", "JP", 1, 1, "", List.of()),
                new Snapshot.Channel("bigOne", "bigOne", "", "", "US", 1, 1, "", List.of())));

        Snapshot snap = new YouTubeCollector(yt).collect(prev);

        Snapshot.Channel keep = snap.channels().stream().filter(c -> c.channelId().equals("keep")).findFirst().orElseThrow();
        assertEquals("JP", keep.region(), "지역은 처음 찾았을 때 값을 그대로 쓴다");
        assertEquals(100_000, keep.subscribers());
        assertEquals("https://yt3/keep=s240", keep.thumbnail());
        assertTrue(snap.channels().stream().noneMatch(c -> c.channelId().equals("bigOne")));
    }

    @Test
    void 새_채널은_제품을_번갈아_가며_뽑고_뷰티가_아닌_채널은_거른다() throws Exception {
        FakeClient yt = new FakeClient();
        yt.results.put("korean skincare routine", List.of("s1", "s2", "s3", "travel1"));
        yt.results.put("korean sunscreen review", List.of("u1"));
        yt.results.put("korean cleanser review", List.of("c1", "s1"));
        yt.results.put("korean makeup tutorial", List.of("m1"));

        Snapshot snap = new YouTubeCollector(yt).collect();

        List<String> us = snap.channels().stream().filter(c -> c.region().equals("US")).map(Snapshot.Channel::channelId).toList();
        assertEquals(List.of("s1", "u1", "c1", "m1", "s2", "s3"), us, "스킨케어가 앞을 다 차지하지 않는다");
        assertEquals(24, yt.searched.size(), "제품 4개 x 지역 3개 x 검색어 2개");
    }
}
