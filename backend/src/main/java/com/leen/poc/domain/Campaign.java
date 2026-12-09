package com.leen.poc.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

// 캠페인 = 한 번의 크리에이터 찾기 조건. 같은 조건으로 담은 후보들이 여기에 모인다
@Entity
@Table(name = "campaign")
public class Campaign {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private UUID ownerId;            // Supabase 사용자 ID (JWT의 sub)
    private String title;
    private String productCategory;
    private String targetCountry;
    private int budgetKrw;           // 천 원
    private String goal;
    // 제안 내용: 같은 캠페인의 다음 후보에게도 그대로 쓴다
    private String productName;
    private String productUrl;
    private String videoUrl;
    private Instant createdAt = Instant.now();

    protected Campaign() {}

    public Campaign(UUID ownerId, String title, String productCategory, String targetCountry, int budgetKrw, String goal) {
        this.ownerId = ownerId;
        this.title = title;
        this.productCategory = productCategory;
        this.targetCountry = targetCountry;
        this.budgetKrw = budgetKrw;
        this.goal = goal;
    }

    public void setProduct(String productName, String productUrl, String videoUrl) {
        this.productName = productName;
        this.productUrl = productUrl;
        this.videoUrl = videoUrl;
    }

    public Long getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getTitle() { return title; }
    public String getProductCategory() { return productCategory; }
    public String getTargetCountry() { return targetCountry; }
    public int getBudgetKrw() { return budgetKrw; }
    public String getGoal() { return goal; }
    public String getProductName() { return productName; }
    public String getProductUrl() { return productUrl; }
    public String getVideoUrl() { return videoUrl; }
    public Instant getCreatedAt() { return createdAt; }
}
