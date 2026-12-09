package com.leen.poc.service;

import com.leen.poc.domain.Brand;
import com.leen.poc.domain.Content;
import com.leen.poc.domain.Creator;
import com.leen.poc.domain.CreatorAccount;
import com.leen.poc.domain.Platform;
import com.leen.poc.dto.RecommendRequest;
import com.leen.poc.dto.Recommendation;
import com.leen.poc.dto.Recommendation.Evidence;
import com.leen.poc.dto.Recommendation.ScorePart;
import com.leen.poc.repository.ContentRepository;
import com.leen.poc.repository.CreatorAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * 크리에이터 추천 = "가중치 점수 합산" 알고리즘. 근거는 실제 유튜브 최근 영상이다.
 *
 *   분야 일치    35점  최근 영상 중 요청한 제품 분야 영상 비율 (50% 이상이면 만점)
 *   국가 일치    30점  채널 등록 국가가 같으면 30, 국가 정보가 없고 영상 언어가 맞으면 20
 *   예산 적합    20점  추정 단가가 예산 안이면 20, 30% 초과까지는 8
 *   K-뷰티 이력  10점  K-뷰티 브랜드 광고 1번에 4점, 광고는 아니어도 브랜드 언급 1번에 2점
 *   목적 보너스   5점  인지도면 조회율(조회수/구독자), 판매면 광고 경험 수
 *
 * 머신러닝이 아니라 규칙이라서, 왜 이 사람이 추천됐는지 점수표와 근거 영상으로 그대로 설명할 수 있다.
 *
 * 쿼리는 두 번만 나간다.
 *   1) 유튜브 계정 전체 + 크리에이터 + 다른 플랫폼 계정 + 분야 통계 (엔티티 그래프로 한 번에)
 *   2) 고른 수(기본 3, 최대 100)만큼 상위 채널의 최근 영상 + 브랜드 (fetch join)
 * 계정마다 따로 부르면 30명 기준 쿼리가 90번 넘게 나가는 N+1 문제가 생긴다. RecommendServiceTest가 이 숫자를 검사한다.
 */
@Service
public class RecommendService {

    static final Map<String, String> CATEGORY = Map.of(
            "skincare", "스킨케어", "sunscreen", "선크림", "cleansing", "클렌징", "makeup", "색조",
            "beauty", "뷰티 일반", "fashion", "패션", "other", "기타");

    /** 최근 영상의 40% 이상이 뷰티 영상인 채널만 추천한다. 뷰티 키워드로 검색해도 여행, 장난감 리뷰 채널이 섞여 나오기 때문 */
    static final double MIN_BEAUTY_SHARE = 0.4;
    private static final Map<String, String> COUNTRY = Map.of("US", "미국", "JP", "일본", "SEA", "동남아");
    private static final Map<String, String> COUNTRY_CODE = Map.ofEntries(
            Map.entry("US", "미국"), Map.entry("JP", "일본"), Map.entry("KR", "한국"), Map.entry("ID", "인도네시아"),
            Map.entry("TH", "태국"), Map.entry("VN", "베트남"), Map.entry("PH", "필리핀"), Map.entry("MY", "말레이시아"),
            Map.entry("SG", "싱가포르"), Map.entry("GB", "영국"), Map.entry("CA", "캐나다"), Map.entry("AU", "호주"));
    // 스킨케어를 찾으면 선크림, 클렌징 영상도 관련 영상으로 친다 (반대로는 30%만 인정)
    private static final Set<String> SKIN_FAMILY = Set.of("skincare", "sunscreen", "cleansing");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy.M.d").withZone(ZoneId.of("Asia/Seoul"));

    private final CreatorAccountRepository accounts;
    private final ContentRepository contents;

    public RecommendService(CreatorAccountRepository accounts, ContentRepository contents) {
        this.accounts = accounts;
        this.contents = contents;
    }

    @Transactional(readOnly = true)
    public List<Recommendation> recommend(RecommendRequest req) {
        List<Scored> top = accounts.findAllYoutubeWithStats().stream()
                .filter(a -> a.beautyShare() >= MIN_BEAUTY_SHARE)
                .map(a -> score(a, req))
                .sorted(Comparator.comparingInt(Scored::total).reversed())
                .limit(req.limit())
                .toList();
        if (top.isEmpty()) return List.of();
        Map<Long, List<Content>> recent = contents.findRecentWithBrands(top.stream().map(t -> t.account().getId()).toList())
                .stream().collect(Collectors.groupingBy(c -> c.getAccount().getId(), LinkedHashMap::new, Collectors.toList()));
        return top.stream().map(t -> t.toRecommendation(evidence(recent.getOrDefault(t.account().getId(), List.of()), req.category()))).toList();
    }

    double related(CreatorAccount a, String category) {
        if (a.getContentCount() == 0) return 0;
        double n;
        if (category.equals("skincare")) {
            n = a.countOf("skincare") + a.countOf("sunscreen") + a.countOf("cleansing");
        } else if (SKIN_FAMILY.contains(category)) {
            n = a.countOf(category) + 0.3 * a.countOf("skincare");
        } else {
            n = a.countOf(category);
        }
        return n / a.getContentCount();
    }

    /** 점수와 이유까지 계산한 중간 결과. 근거 영상은 고른 수만큼의 상위 채널만 따로 읽어서 붙인다 */
    public record Scored(CreatorAccount account, int total, List<ScorePart> parts, List<String> reasons) {
        public Recommendation toRecommendation(List<Evidence> evidence) {
            Creator c = account.getCreator();
            return new Recommendation(c.getId(), c.getDisplayName(), account.getHandle(), "YouTube", account.getUrl(), account.getThumbnailUrl(),
                    countryName(c.getCountry()), account.getFollowers(), account.getMedianViews(),
                    account.getEstPriceKrw(), total, parts, reasons, evidence, links(c));
        }
    }

    public Scored score(CreatorAccount a, RecommendRequest req) {
        Creator c = a.getCreator();
        double share = related(a, req.category());
        int topic = (int) Math.round(Math.min(share / 0.5, 1) * 35);
        boolean inCountry = c.inCountry(req.country());
        boolean noCountry = c.getCountry() == null || c.getCountry().isBlank();
        int country = inCountry ? 30 : noCountry && c.speaksFor(req.country()) ? 20 : 0;
        int budget = a.getEstPriceKrw() <= req.budget() ? 20 : a.getEstPriceKrw() <= req.budget() * 1.3 ? 8 : 0;
        int history = Math.min(a.getKbeautyAds() * 4 + (a.getBrandMentions() - a.getKbeautyAds()) * 2, 10);
        int bonus = "sales".equals(req.goal())
                ? Math.min(a.getSponsoredCount(), 5)
                : (int) Math.round(Math.min((double) a.getMedianViews() / Math.max(a.getFollowers(), 1), 0.3) / 0.3 * 5);

        List<ScorePart> parts = List.of(
                new ScorePart("분야 일치", topic, 35),
                new ScorePart("국가 일치", country, 30),
                new ScorePart("예산 적합", budget, 20),
                new ScorePart("K-뷰티 이력", Math.max(history, 0), 10),
                new ScorePart("sales".equals(req.goal()) ? "광고 경험" : "조회 도달", bonus, 5));
        int total = parts.stream().mapToInt(ScorePart::score).sum();

        String cat = CATEGORY.getOrDefault(req.category(), req.category());
        int relatedCount = (int) Math.round(share * a.getContentCount());
        List<String> reasons = new ArrayList<>();
        reasons.add(relatedCount > 0
                ? "최근 영상 " + a.getContentCount() + "개 중 " + relatedCount + "개가 " + cat + " 관련"
                : cat + " 영상은 없고, 주로 " + CATEGORY.get(a.mainTopic()) + " 영상을 올림");
        reasons.add(noCountry
                ? "채널 국가 정보 없음" + (c.speaksFor(req.country()) ? ", 영상 언어로 보면 " + COUNTRY.get(req.country()) + " 대상" : "")
                : "채널 국가 " + COUNTRY_CODE.getOrDefault(c.getCountry(), c.getCountry()));
        reasons.add("영상 1개 추정 단가 약 " + won(a.getEstPriceKrw()) + (a.getEstPriceKrw() <= req.budget() ? "" : ", 예산보다 비쌈"));
        reasons.add(a.getKbeautyAds() > 0
                ? "K-뷰티 브랜드 광고 " + a.getKbeautyAds() + "번" + brandsNote(a)
                : a.getBrandMentions() > 0 ? "광고는 아니지만 K-뷰티 브랜드를 " + a.getBrandMentions() + "번 다룸" + brandsNote(a)
                : "최근 영상에 K-뷰티 브랜드 언급 없음");

        return new Scored(a, total, parts, reasons);
    }

    /** 근거 영상 3개: 같은 분야 광고 → 같은 분야 → K-뷰티 브랜드 언급 → 최근 순. all은 최근 순으로 정렬되어 있다 */
    List<Evidence> evidence(List<Content> all, String category) {
        List<Content> picked = new ArrayList<>();
        Predicate<Content> inCat = v -> category.equals("skincare")
                ? SKIN_FAMILY.contains(v.getCategory()) : category.equals(v.getCategory());
        List<Predicate<Content>> order = List.of(
                v -> v.isSponsored() && inCat.test(v),
                inCat,
                v -> !v.getBrands().isEmpty(),
                v -> true);
        for (var rule : order) {
            for (Content v : all) {
                if (picked.size() >= 3) break;
                if (!picked.contains(v) && rule.test(v)) picked.add(v);
            }
        }
        return picked.stream().map(v -> new Evidence(v.getTitle(), v.getUrl(), DATE.format(v.getPublishedAt()),
                CATEGORY.getOrDefault(v.getCategory(), "기타"), v.isSponsored(),
                v.getBrands().stream().map(Brand::getName).toList())).toList();
    }

    /** 크리에이터의 모든 계정으로 가는 링크. 유튜브가 먼저 */
    static List<Recommendation.Link> links(Creator c) {
        return c.getAccounts().stream()
                .sorted(Comparator.comparing(CreatorAccount::getPlatform))
                .map(a -> new Recommendation.Link(switch (a.getPlatform()) {
                    case YOUTUBE -> "YouTube";
                    case INSTAGRAM -> "Instagram";
                    case TIKTOK -> "TikTok";
                }, a.getUrl())).toList();
    }

    /** 국가 코드를 한국어 이름으로. 채널에 국가 정보가 없으면 null (Map.of는 null 키 조회에서 예외가 나서 먼저 거른다) */
    static String countryName(String code) {
        return code == null ? null : COUNTRY_CODE.getOrDefault(code, code);
    }

    private static String brandsNote(CreatorAccount c) {
        return c.getTopBrands() == null || c.getTopBrands().isBlank() ? "" : " (" + c.getTopBrands().replace(",", ", ") + ")";
    }

    private static String won(int thousand) {
        return thousand >= 10 ? (thousand / 10) + "만 원" : thousand + "천 원";
    }
}
