package com.leen.poc.repository;

import com.leen.poc.domain.Content;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ContentRepository extends JpaRepository<Content, Long> {

    /** 가장 최근 수집에 들어 있는 채널의 영상 수 */
    @Query("select count(c) from Content c where c.account.lastRun.collectedAt = (select max(r.collectedAt) from CollectionRun r)")
    long countCurrent();

    /** 근거 영상 고르기: 추천된 계정들의 영상을 최근 순으로, 브랜드까지 한 번에 (인덱스 ix_content_account_published 사용) */
    @Query("select distinct c from Content c left join fetch c.brands where c.account.id in :ids order by c.publishedAt desc")
    List<Content> findRecentWithBrands(@Param("ids") Collection<Long> accountIds);

    @Modifying
    @Query("delete from Content c where c.account.id = :accountId")
    void deleteByAccountId(@Param("accountId") Long accountId);
}
