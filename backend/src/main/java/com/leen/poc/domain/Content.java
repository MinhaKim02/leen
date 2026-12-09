package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

// 영상이나 게시물 하나. 분류 결과(분야, 광고 여부, 브랜드)를 함께 저장한다
@Entity
@Table(name = "content")
public class Content {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private CreatorAccount account;

    private String externalId;
    private String title;
    private String url;
    private Instant publishedAt;
    private long views;
    private String category;
    private boolean isSponsored;
    private String sponsorSignal;   // PAID_FLAG | TEXT

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id")
    private CollectionRun run;

    @ManyToMany
    @JoinTable(name = "content_brand", joinColumns = @JoinColumn(name = "content_id"),
            inverseJoinColumns = @JoinColumn(name = "brand_id"))
    @OrderBy("name")
    private Set<Brand> brands = new LinkedHashSet<>();

    protected Content() {}

    public Content(CreatorAccount account, String videoId, String title, Instant publishedAt, long views,
                   String category, boolean sponsored, String sponsorSignal, CollectionRun run) {
        this.account = account;
        this.externalId = videoId;
        this.title = title.length() > 390 ? title.substring(0, 390) : title;
        this.url = "https://www.youtube.com/watch?v=" + videoId;
        this.publishedAt = publishedAt;
        this.views = views;
        this.category = category;
        this.isSponsored = sponsored;
        this.sponsorSignal = sponsorSignal;
        this.run = run;
    }

    public void addBrand(Brand b) { brands.add(b); }

    public String getExternalId() { return externalId; }
    public Long getId() { return id; }
    public CreatorAccount getAccount() { return account; }
    public String getTitle() { return title; }
    public String getUrl() { return url; }
    public Instant getPublishedAt() { return publishedAt; }
    public long getViews() { return views; }
    public String getCategory() { return category; }
    public boolean isSponsored() { return isSponsored; }
    public Set<Brand> getBrands() { return brands; }
}
