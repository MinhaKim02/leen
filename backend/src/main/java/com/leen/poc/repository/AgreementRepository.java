package com.leen.poc.repository;

import com.leen.poc.domain.Agreement;
import com.leen.poc.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AgreementRepository extends JpaRepository<Agreement, Long> {
    @Query("select a from Agreement a left join fetch a.tasks where a.item.id = :itemId")
    Optional<Agreement> findByItemId(@Param("itemId") Long itemId);

    /** 할 일 하나를 주인 확인과 함께 찾는다 */
    @Query("select t from Task t join t.agreement a join a.item i join i.campaign c where t.id = :id and c.ownerId = :owner")
    Optional<Task> findOwnedTask(@Param("id") Long id, @Param("owner") UUID owner);
}
