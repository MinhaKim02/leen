package com.leen.poc.repository;

import com.leen.poc.domain.CollectionRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface CollectionRunRepository extends JpaRepository<CollectionRun, Long> {
    boolean existsBySourceAndCollectedAt(String source, Instant collectedAt);
    Optional<CollectionRun> findTopByOrderByCollectedAtDesc();
}
