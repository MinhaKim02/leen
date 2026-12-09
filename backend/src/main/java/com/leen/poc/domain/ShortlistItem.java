package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;

// 캠페인에 담은 후보 한 명. 같은 사람을 두 번 담을 수 없다 (campaign_id, creator_id 유일)
@Entity
@Table(name = "shortlist_item")
public class ShortlistItem {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id")
    private Creator creator;

    @Enumerated(EnumType.STRING)
    private ShortlistStatus status = ShortlistStatus.SAVED;
    private int priority;
    // 첫 메일에 적을 영상 1개 제안 가격. 정하기 전에는 null
    private Long offerAmount;
    private String offerCurrency;

    // 낙관적 잠금: 두 사람이 같은 후보를 동시에 고치면 나중에 저장한 쪽이 409를 받는다 (덮어쓰기 방지)
    @Version
    private long version;

    private Instant addedAt = Instant.now();
    private Instant updatedAt = Instant.now();

    protected ShortlistItem() {}

    public ShortlistItem(Campaign campaign, Creator creator) {
        this.campaign = campaign;
        this.creator = creator;
    }

    public void change(ShortlistStatus status, Integer priority) {
        if (status != null) this.status = status;
        if (priority != null) this.priority = priority;
        this.updatedAt = Instant.now();
    }

    public void offer(long amount, String currency) {
        this.offerAmount = amount;
        this.offerCurrency = currency;
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Campaign getCampaign() { return campaign; }
    public Creator getCreator() { return creator; }
    public ShortlistStatus getStatus() { return status; }
    public int getPriority() { return priority; }
    public long getVersion() { return version; }
    public Long getOfferAmount() { return offerAmount; }
    public String getOfferCurrency() { return offerCurrency; }
    public Instant getAddedAt() { return addedAt; }
}
