package com.leen.poc.service;

import com.leen.poc.youtube.Snapshot;

import java.util.ArrayList;
import java.util.List;

// 테스트용 작은 수집 결과: 미국 스킨케어 채널 하나, 일본 색조 채널 하나
final class TestSnapshots {

    static Snapshot of(String collectedAt, long usSubscribers) {
        List<Snapshot.Video> us = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            boolean ad = i == 0;
            us.add(new Snapshot.Video("us" + i, ad ? "Korean skincare routine with Anua toner" : "My night skincare routine " + i,
                    (ad ? "Thanks to Anua for sponsoring #ad\n" : "") + "follow me instagram.com/skin_amy\nhttps://tiktok.com/@skin_amy",
                    List.of(), "2026-11-" + String.format("%02d", 20 - i) + "T10:00:00Z", 100_000 + i, "en", false));
        }
        List<Snapshot.Video> jp = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            jp.add(new Snapshot.Video("jp" + i, "毎日メイク foundation lipstick " + i, "", List.of(),
                    "2026-11-" + String.format("%02d", 20 - i) + "T10:00:00Z", 50_000, "ja", false));
        }
        return new Snapshot(collectedAt, List.of(
                new Snapshot.Channel("UC_US", "Skin Amy", "@skinamy", "US", "US", usSubscribers, 8, "https://yt3.ggpht.com/amy", us),
                new Snapshot.Channel("UC_JP", "Mei Make", "@meimake", "JP", "JP", 300_000, 6, "", jp)));
    }

    /** 뷰티 검색에 섞여 나오는 여행 채널 (구독자가 많고 미국 채널이지만 뷰티 영상이 없다) */
    static Snapshot.Channel travel() {
        List<Snapshot.Video> v = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            v.add(new Snapshot.Video("tr" + i, "Seoul travel guide day " + i, "", List.of(),
                    "2026-11-" + String.format("%02d", 20 - i) + "T10:00:00Z", 900_000, "en", false));
        }
        return new Snapshot.Channel("UC_TR", "Travel Joe", "@traveljoe", "US", "US", 5_000_000, 6, "", v);
    }

    private TestSnapshots() {}
}
