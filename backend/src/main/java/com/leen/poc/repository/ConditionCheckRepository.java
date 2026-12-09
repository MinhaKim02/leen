package com.leen.poc.repository;

import com.leen.poc.domain.ConditionCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ConditionCheckRepository extends JpaRepository<ConditionCheck, Long> {
    /** 후보 하나의 분석 결과 전체를 줄까지 한 번에 */
    @Query("select distinct c from ConditionCheck c join fetch c.message m left join fetch c.rows where m.item.id = :itemId")
    List<ConditionCheck> findWithRows(@Param("itemId") Long itemId);
}
