package com.leen.poc.domain;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

// 계정의 분야별 요약. 영상 900개를 추천할 때마다 다시 세지 않으려고 수집이 끝날 때 미리 계산해 둔다
@Entity
@Table(name = "account_category_stat")
public class AccountCategoryStat {

    @EmbeddedId
    private Key id;

    @MapsId("accountId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    private CreatorAccount account;

    private int contentCount;
    private BigDecimal share;
    private int sponsoredCount;
    private int kbeautyAds;

    protected AccountCategoryStat() {}

    AccountCategoryStat(CreatorAccount account, String category, int count, double share, int sponsored, int kbeautyAds) {
        this.id = new Key(null, category);
        this.account = account;
        this.contentCount = count;
        this.share = BigDecimal.valueOf(share).setScale(4, RoundingMode.HALF_UP);
        this.sponsoredCount = sponsored;
        this.kbeautyAds = kbeautyAds;
    }

    void update(int count, double share, int sponsored, int kbeautyAds) {
        this.contentCount = count;
        this.share = BigDecimal.valueOf(share).setScale(4, RoundingMode.HALF_UP);
        this.sponsoredCount = sponsored;
        this.kbeautyAds = kbeautyAds;
    }

    public String getCategory() { return id.category; }
    public int getContentCount() { return contentCount; }
    public double getShare() { return share.doubleValue(); }

    @Embeddable
    public static class Key implements Serializable {
        private Long accountId;
        private String category;

        protected Key() {}
        Key(Long accountId, String category) { this.accountId = accountId; this.category = category; }

        @Override public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(accountId, k.accountId) && Objects.equals(category, k.category);
        }
        @Override public int hashCode() { return Objects.hash(accountId, category); }
    }
}
