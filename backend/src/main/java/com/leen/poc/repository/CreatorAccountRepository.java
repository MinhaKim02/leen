package com.leen.poc.repository;

import com.leen.poc.domain.CreatorAccount;
import com.leen.poc.domain.Platform;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CreatorAccountRepository extends JpaRepository<CreatorAccount, Long> {

    Optional<CreatorAccount> findByPlatformAndExternalId(Platform platform, String externalId);

    long countByPlatform(Platform platform);

    /**
     * 추천 후보 전체를 한 번에 읽는다. 가장 최근 수집에 들어 있는 채널만 읽는다.
     * 이번 수집에서 기준을 벗어나 빠진 채널은 숫자가 오래돼서 추천하지 않는다 (후보 목록에 담긴 것은 그대로 보인다).
     * 계정마다 크리에이터와 분야 통계를 따로 부르면
     * 계정 30개에 쿼리가 60번 더 나가는(N+1) 문제가 생겨서, fetch join으로 한 번에 가져온다.
     * (엔티티 그래프의 "creator.accounts"처럼 두 단계 아래 컬렉션은 적용되지 않아서 JPQL로 직접 쓴다)
     * 컬렉션 두 개(accounts는 Set, stats는 Map)를 함께 fetch하므로 둘 다 List(bag)가 아니어야 한다.
     */
    @Query("""
            select distinct a from CreatorAccount a
              join fetch a.creator c
              left join fetch c.accounts
              left join fetch a.stats
             where a.platform = com.leen.poc.domain.Platform.YOUTUBE
               and a.lastRun.collectedAt = (select max(r.collectedAt) from CollectionRun r)""")
    List<CreatorAccount> findAllYoutubeWithStats();

    /** 가장 최근 수집에 들어 있는 유튜브 채널 수. 지난 수집에만 있던 채널은 세지 않는다 */
    @Query("""
            select count(a) from CreatorAccount a
             where a.platform = com.leen.poc.domain.Platform.YOUTUBE
               and a.lastRun.collectedAt = (select max(r.collectedAt) from CollectionRun r)""")
    long countCurrentYoutube();

    /** 후보 목록 점수 계산용: 지정한 크리에이터들의 유튜브 계정과 분야 통계를 한 번에 */
    @Query("""
            select distinct a from CreatorAccount a
              join fetch a.creator c
              left join fetch c.accounts
              left join fetch a.stats
             where a.platform = com.leen.poc.domain.Platform.YOUTUBE and c.id in :creatorIds""")
    List<CreatorAccount> findYoutubeWithStatsByCreatorIds(@org.springframework.data.repository.query.Param("creatorIds") java.util.Collection<Long> creatorIds);
}
