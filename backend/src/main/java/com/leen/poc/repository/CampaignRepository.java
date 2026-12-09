package com.leen.poc.repository;

import com.leen.poc.domain.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    // 인덱스 ix_campaign_owner (owner_id, created_at desc)
    List<Campaign> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    // 다른 사람 캠페인은 id를 알아도 못 보게 항상 owner_id와 함께 찾는다
    Optional<Campaign> findByIdAndOwnerId(Long id, UUID ownerId);

    Optional<Campaign> findFirstByOwnerIdAndProductCategoryAndTargetCountryAndBudgetKrwAndGoal(
            UUID ownerId, String category, String country, int budget, String goal);
}
