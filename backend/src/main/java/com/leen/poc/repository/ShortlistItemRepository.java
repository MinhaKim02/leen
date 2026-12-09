package com.leen.poc.repository;

import com.leen.poc.domain.ShortlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ShortlistItemRepository extends JpaRepository<ShortlistItem, Long> {

    Optional<ShortlistItem> findByCampaignIdAndCreatorId(Long campaignId, Long creatorId);

    /** 내 캠페인들의 후보 전체. 캠페인과 크리에이터를 같이 가져와 목록 화면에서 추가 쿼리가 나가지 않게 한다 */
    @Query("""
            select i from ShortlistItem i
              join fetch i.campaign c
              join fetch i.creator
             where c.id in :campaignIds
             order by i.priority desc, i.addedAt""")
    List<ShortlistItem> findWithCreator(@Param("campaignIds") Collection<Long> campaignIds);

    /** 후보 하나를 주인 확인과 함께 찾는다. 남의 후보면 비어 있다 */
    @Query("select i from ShortlistItem i join fetch i.campaign c where i.id = :id and c.ownerId = :owner")
    Optional<ShortlistItem> findOwned(@Param("id") Long id, @Param("owner") UUID owner);
}
