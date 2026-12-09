package com.leen.poc.dto;

// category: skincare | sunscreen | cleansing | makeup
// country: US | JP | SEA
// budget: 게시물 1건 예산 (천 원 단위, 예: 1500 = 150만 원)
// goal: aware(인지도) | sales(판매 전환)
// count: 받을 채널 수. 없으면 3, 1보다 작으면 1, 100보다 크면 100
public record RecommendRequest(String category, String country, int budget, String goal, Integer count) {

    public static final int DEFAULT_COUNT = 3;
    public static final int MAX_COUNT = 100;

    public RecommendRequest(String category, String country, int budget, String goal) {
        this(category, country, budget, goal, null);
    }

    public int limit() {
        return count == null ? DEFAULT_COUNT : Math.max(1, Math.min(count, MAX_COUNT));
    }
}
