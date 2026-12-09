package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

// 플랫폼별 계정 한 줄. 유튜브는 API로 모은 숫자가 있고, 인스타그램과 틱톡은 설명란 링크로 찾은 주소만 있다
@Entity
@Table(name = "creator_account")
public class CreatorAccount {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id")
    private Creator creator;

    @Enumerated(EnumType.STRING)
    private Platform platform;
    private String externalId;
    private String handle;
    private String url;
    private Long followers;
    private Long medianViews;
    private Integer contentCount;
    private Integer estPriceKrw;
    private String thumbnailUrl;
    private int sponsoredCount;
    private int kbeautyAds;
    private int brandMentions;
    private String topBrands;
    private String source;          // API | DESCRIPTION_LINK

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "last_run_id")
    private CollectionRun lastRun;
    private Instant updatedAt = Instant.now();

    // 분야별 영상 수와 비율. 추천할 때 계정과 한 번에 읽는다
    @OneToMany(mappedBy = "account", cascade = CascadeType.ALL, orphanRemoval = true)
    @MapKey(name = "id.category")
    private Map<String, AccountCategoryStat> stats = new HashMap<>();

    protected CreatorAccount() {}

    public static CreatorAccount youtube(String channelId, String handle, long followers, long medianViews,
                                         int contentCount, int estPriceKrw, CollectionRun run) {
        CreatorAccount a = new CreatorAccount();
        a.platform = Platform.YOUTUBE;
        a.externalId = channelId;
        a.handle = handle;
        a.url = "https://www.youtube.com/channel/" + channelId;
        a.followers = followers;
        a.medianViews = medianViews;
        a.contentCount = contentCount;
        a.estPriceKrw = estPriceKrw;
        a.source = "API";
        a.lastRun = run;
        return a;
    }

    public static CreatorAccount linked(Platform platform, String handle, CollectionRun run) {
        CreatorAccount a = new CreatorAccount();
        a.platform = platform;
        a.externalId = handle;
        a.handle = handle;
        a.url = platform == Platform.INSTAGRAM ? "https://www.instagram.com/" + handle + "/" : "https://www.tiktok.com/@" + handle;
        a.source = "DESCRIPTION_LINK";
        a.lastRun = run;
        return a;
    }

    /** 같은 채널을 다시 수집했을 때 숫자를 새 값으로 바꾼다 (행은 그대로, id 유지) */
    public void refresh(String handle, long followers, long medianViews, int contentCount, int estPriceKrw, CollectionRun run) {
        this.handle = handle;
        this.followers = followers;
        this.medianViews = medianViews;
        this.contentCount = contentCount;
        this.estPriceKrw = estPriceKrw;
        this.lastRun = run;
        this.updatedAt = Instant.now();
    }

    public void setAdHistory(int sponsored, int kbeautyAds, int brandMentions, String topBrands) {
        this.sponsoredCount = sponsored;
        this.kbeautyAds = kbeautyAds;
        this.brandMentions = brandMentions;
        this.topBrands = topBrands;
    }

    /**
     * 분야 통계를 새 값으로 맞춘다. 전부 지우고 다시 넣으면 Hibernate가 INSERT를 DELETE보다 먼저 보내서
     * 같은 (account_id, category) 키가 겹치므로, 있는 행은 고치고 없어진 분야만 지운다.
     */
    public void replaceStats(Map<String, StatValues> next) {
        stats.keySet().retainAll(next.keySet());
        next.forEach((cat, v) -> {
            AccountCategoryStat s = stats.get(cat);
            if (s == null) stats.put(cat, new AccountCategoryStat(this, cat, v.count(), v.share(), v.sponsored(), v.kbeautyAds()));
            else s.update(v.count(), v.share(), v.sponsored(), v.kbeautyAds());
        });
    }

    public record StatValues(int count, double share, int sponsored, int kbeautyAds) {}

    public int countOf(String category) {
        AccountCategoryStat s = stats.get(category);
        return s == null ? 0 : s.getContentCount();
    }

    /** 최근 영상 중 뷰티 영상 비율 (기타, 패션을 뺀 나머지). 여행, 장난감 리뷰 채널을 추천에서 거르는 데 쓴다 */
    public double beautyShare() {
        if (getContentCount() == 0) return 0;
        int nonBeauty = countOf("other") + countOf("fashion");
        return 1.0 - (double) nonBeauty / getContentCount();
    }

    /** 가장 많이 올린 분야 */
    public String mainTopic() {
        return stats.values().stream().max(java.util.Comparator.comparingInt(AccountCategoryStat::getContentCount))
                .map(AccountCategoryStat::getCategory).orElse("other");
    }

    void setCreator(Creator c) { this.creator = c; }

    public Long getId() { return id; }
    public Creator getCreator() { return creator; }
    public Platform getPlatform() { return platform; }
    public String getExternalId() { return externalId; }
    public String getHandle() { return handle; }
    public String getUrl() { return url; }
    public long getFollowers() { return followers == null ? 0 : followers; }
    public long getMedianViews() { return medianViews == null ? 0 : medianViews; }
    public int getContentCount() { return contentCount == null ? 0 : contentCount; }
    public String getThumbnailUrl() { return thumbnailUrl; }

    /** 프로필 사진은 수집할 때마다 바뀔 수 있어서 따로 덮어쓴다 */
    public void setThumbnailUrl(String url) { this.thumbnailUrl = url == null || url.isBlank() ? null : url; }

    public int getEstPriceKrw() { return estPriceKrw == null ? 0 : estPriceKrw; }
    public int getSponsoredCount() { return sponsoredCount; }
    public int getKbeautyAds() { return kbeautyAds; }
    public int getBrandMentions() { return brandMentions; }
    public String getTopBrands() { return topBrands; }
    public Map<String, AccountCategoryStat> getStats() { return stats; }
}
