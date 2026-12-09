package com.leen.poc.youtube;

import java.util.List;

/**
 * 유튜브에서 모은 원본 데이터. resources/youtube-snapshot.json 으로 저장해 두고 서버가 켜질 때 읽는다.
 * 분류(분야, 광고 여부, 브랜드)는 여기 넣지 않고, 읽을 때마다 VideoClassifier가 새로 한다.
 */
public record Snapshot(String collectedAt, List<Channel> channels) {

    public record Channel(
            String channelId,
            String title,
            String handle,
            String country,          // 채널 등록 국가 (없으면 빈 문자열)
            String region,           // 어느 검색 지역에서 찾았는지: US | JP | SEA
            long subscribers,
            long videoCount,
            String thumbnail,
            List<Video> videos
    ) {}

    public record Video(
            String videoId,
            String title,
            String description,      // 앞부분만 저장
            List<String> tags,
            String publishedAt,
            long views,
            String language,         // defaultAudioLanguage
            boolean paidPlacement    // 유튜브의 "유료 광고 포함" 표시
    ) {}
}
