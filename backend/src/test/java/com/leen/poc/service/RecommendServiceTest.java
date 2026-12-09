package com.leen.poc.service;

import com.leen.poc.dto.RecommendRequest;
import com.leen.poc.dto.Recommendation;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Import({SnapshotImporter.class, VideoClassifier.class, RecommendService.class})
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class RecommendServiceTest {

    @Autowired SnapshotImporter importer;
    @Autowired RecommendService service;
    @Autowired EntityManager em;

    @BeforeEach
    void setUp() {
        importer.importSnapshot(TestSnapshots.of("2026-12-01T00:00:00Z", 270_000), "SNAPSHOT");
        em.flush();
        em.clear();
    }

    @Test
    void 미국_스킨케어를_찾으면_미국_스킨케어_채널이_1등이고_근거_영상이_붙는다() {
        List<Recommendation> recs = service.recommend(new RecommendRequest("skincare", "US", 1500, "aware"));

        Recommendation first = recs.get(0);
        assertEquals("Skin Amy", first.name());
        assertEquals(35, first.parts().get(0).score());
        assertEquals(30, first.parts().get(1).score());
        assertEquals(3, first.evidence().size());
        assertTrue(first.evidence().get(0).sponsored(), "같은 분야 광고 영상이 근거 맨 앞에 온다");
        assertEquals(List.of("Anua"), first.evidence().get(0).brands());
        assertEquals(List.of("YouTube", "Instagram", "TikTok"), first.links().stream().map(Recommendation.Link::platform).toList());
    }

    @Test
    void 뷰티_영상이_거의_없는_채널은_추천하지_않는다() {
        var snap = TestSnapshots.of("2026-12-02T00:00:00Z", 270_000);
        var channels = new java.util.ArrayList<>(snap.channels());
        channels.add(TestSnapshots.travel());
        importer.importSnapshot(new com.leen.poc.youtube.Snapshot(snap.collectedAt(), channels), "SNAPSHOT");
        em.flush(); em.clear();

        List<Recommendation> recs = service.recommend(new RecommendRequest("skincare", "US", 1500, "aware"));

        assertTrue(recs.stream().noneMatch(r -> r.name().equals("Travel Joe")));
    }

    @Test
    void 새_수집에서_빠진_채널은_추천하지_않는다() {
        // 다음 주 수집에는 일본 채널만 남았다. 미국 채널은 숫자가 오래돼서 추천에서 빠져야 한다
        var snap = TestSnapshots.of("2026-12-08T00:00:00Z", 270_000);
        importer.importSnapshot(new com.leen.poc.youtube.Snapshot(snap.collectedAt(), List.of(snap.channels().get(1))), "SNAPSHOT");
        em.flush(); em.clear();

        List<Recommendation> recs = service.recommend(new RecommendRequest("skincare", "US", 1500, "aware"));

        assertTrue(recs.stream().noneMatch(r -> r.name().equals("Skin Amy")));
        assertEquals(List.of("Mei Make"), recs.stream().map(Recommendation::name).toList());
    }

    @Test
    void 국가_정보가_없는_채널이_추천돼도_오류가_나지_않는다() {
        // 일본 채널만 국가 정보를 지운 수집 결과. 색조를 찾으면 이 채널이 1등이 된다
        var snap = TestSnapshots.of("2026-12-03T00:00:00Z", 270_000);
        var jp = snap.channels().get(1);
        var noCountry = new com.leen.poc.youtube.Snapshot.Channel(jp.channelId(), jp.title(), jp.handle(), "", jp.region(),
                jp.subscribers(), jp.videoCount(), jp.thumbnail(), jp.videos());
        importer.importSnapshot(new com.leen.poc.youtube.Snapshot(snap.collectedAt(), List.of(snap.channels().get(0), noCountry)), "SNAPSHOT");
        em.flush(); em.clear();

        List<Recommendation> recs = service.recommend(new RecommendRequest("makeup", "JP", 1500, "aware"));

        assertEquals("Mei Make", recs.get(0).name());
        assertNull(recs.get(0).country());
    }

    @Test
    void 추천은_쿼리_두_번으로_끝난다_N_플러스_1_없음() {
        Statistics stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        service.recommend(new RecommendRequest("skincare", "US", 1500, "aware"));

        assertEquals(2, stats.getPrepareStatementCount(), "계정+통계 한 번, 근거 영상+브랜드 한 번");
    }

    @Test
    void 받을_채널_수를_고르면_그만큼만_점수_순서로_준다() {
        List<Recommendation> one = service.recommend(new RecommendRequest("skincare", "US", 1500, "aware", 1));

        assertEquals(List.of("Skin Amy"), one.stream().map(Recommendation::name).toList());
    }

    @Test
    void 모아_둔_채널보다_많이_고르면_있는_만큼_모두_주고_쿼리는_그대로_두_번이다() {
        Statistics stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        List<Recommendation> recs = service.recommend(new RecommendRequest("skincare", "US", 1500, "aware", 100));

        assertEquals(2, recs.size(), "테스트 데이터에는 뷰티 채널이 두 개뿐이다");
        assertTrue(recs.get(0).total() >= recs.get(1).total());
        assertEquals(2, stats.getPrepareStatementCount());
    }

    @Test
    void 받을_채널_수는_없으면_3이고_1에서_100_사이로_맞춘다() {
        assertEquals(3, new RecommendRequest("skincare", "US", 1500, "aware").limit());
        assertEquals(1, new RecommendRequest("skincare", "US", 1500, "aware", 0).limit());
        assertEquals(30, new RecommendRequest("skincare", "US", 1500, "aware", 30).limit());
        assertEquals(100, new RecommendRequest("skincare", "US", 1500, "aware", 5000).limit());
    }
}
