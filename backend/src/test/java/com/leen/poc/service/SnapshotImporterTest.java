package com.leen.poc.service;

import com.leen.poc.domain.CreatorAccount;
import com.leen.poc.domain.Platform;
import com.leen.poc.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.*;

// Flyway가 만든 실제 스키마(H2, PostgreSQL 모드) 위에서 수집 결과 넣기를 검사한다
@DataJpaTest
@Import({SnapshotImporter.class, VideoClassifier.class})
class SnapshotImporterTest {

    @Autowired SnapshotImporter importer;
    @Autowired CreatorRepository creators;
    @Autowired CreatorAccountRepository accounts;
    @Autowired ContentRepository contents;
    @Autowired CollectionRunRepository runs;
    @Autowired BrandRepository brands;
    @Autowired EntityManager em;

    @Test
    void 채널_계정_영상_통계를_한_번에_넣는다() {
        var r = importer.importSnapshot(TestSnapshots.of("2026-12-01T00:00:00Z", 270_000), "SNAPSHOT");
        em.flush(); em.clear();

        assertFalse(r.skipped());
        assertEquals(2, creators.count());
        assertEquals(14, contents.count());
        CreatorAccount yt = accounts.findByPlatformAndExternalId(Platform.YOUTUBE, "UC_US").orElseThrow();
        assertEquals(8, yt.countOf("skincare"));
        assertEquals(1, yt.getKbeautyAds());
        assertEquals("https://yt3.ggpht.com/amy", yt.getThumbnailUrl());
        // 사진이 없는 채널은 빈 문자열 대신 null로 둔다
        assertNull(accounts.findByPlatformAndExternalId(Platform.YOUTUBE, "UC_JP").orElseThrow().getThumbnailUrl());
        // 설명란 링크로 찾은 인스타그램, 틱톡 계정이 같은 크리에이터에 붙는다
        assertTrue(accounts.findByPlatformAndExternalId(Platform.INSTAGRAM, "skin_amy").isPresent());
        assertTrue(accounts.findByPlatformAndExternalId(Platform.TIKTOK, "skin_amy").isPresent());
        assertEquals(1, brands.count());
    }

    @Test
    void 같은_수집_결과를_두_번_넣어도_한_번만_들어간다() {
        importer.importSnapshot(TestSnapshots.of("2026-12-01T00:00:00Z", 270_000), "SNAPSHOT");
        var second = importer.importSnapshot(TestSnapshots.of("2026-12-01T00:00:00Z", 270_000), "SNAPSHOT");

        assertTrue(second.skipped());
        assertEquals(1, runs.count());
        assertEquals(14, contents.count());
    }

    @Test
    void 새로_수집하면_같은_계정을_고치고_영상은_바꿔_넣는다() {
        importer.importSnapshot(TestSnapshots.of("2026-12-01T00:00:00Z", 270_000), "SNAPSHOT");
        em.flush(); em.clear();
        Long id = accounts.findByPlatformAndExternalId(Platform.YOUTUBE, "UC_US").orElseThrow().getId();

        importer.importSnapshot(TestSnapshots.of("2026-12-08T00:00:00Z", 300_000), "SNAPSHOT");
        em.flush(); em.clear();

        CreatorAccount yt = accounts.findByPlatformAndExternalId(Platform.YOUTUBE, "UC_US").orElseThrow();
        assertEquals(id, yt.getId(), "계정 id가 바뀌면 후보 목록 같은 업무 데이터가 끊긴다");
        assertEquals(300_000, yt.getFollowers());
        assertEquals(2, creators.count());
        assertEquals(14, contents.count(), "영상이 두 배로 쌓이지 않는다");
        assertEquals(2, runs.count());
    }
}
