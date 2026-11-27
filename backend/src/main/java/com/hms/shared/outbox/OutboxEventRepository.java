package com.hms.shared.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findByStatusInAndNextRetryAtLessThanEqualOrderByIdAsc(
            Collection<OutboxStatus> statuses,
            Instant now,
            Pageable pageable
    );
}
