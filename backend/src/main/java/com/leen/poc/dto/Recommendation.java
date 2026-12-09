package com.leen.poc.dto;

import java.util.List;

// 추천 결과 한 명분: 크리에이터 정보 + 총점 + 항목별 점수 + 추천 이유 + 근거 영상
public record Recommendation(
        Long id,
        String name,
        String handle,
        String platform,
        String url,
        String thumbnail,        // 채널 프로필 사진 (없으면 null)
        String country,
        long followers,
        long avgViews,
        int price,
        int total,
        List<ScorePart> parts,
        List<String> reasons,
        List<Evidence> evidence,
        List<Link> links
) {
    // 크리에이터의 원래 계정으로 바로 가는 링크 (유튜브, 인스타그램, 틱톡)
    public record Link(String platform, String url) {}

    public record ScorePart(String label, int score, int max) {}

    // 추천 이유를 뒷받침하는 실제 영상
    public record Evidence(String title, String url, String date, String category, boolean sponsored, List<String> brands) {}
}
