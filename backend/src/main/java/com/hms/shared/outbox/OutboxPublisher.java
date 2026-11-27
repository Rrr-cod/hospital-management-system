package com.hms.shared.outbox;

import com.hms.shared.context.TenantContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OutboxPublisher {

    private final OutboxEventRepository repository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(String aggregateType, String aggregateId, String eventType, Map<String, Object> payload) {
        Long orgId = TenantContext.getOrgId().orElse(0L);
        OutboxEvent event = OutboxEvent.builder()
                .orgId(orgId)
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .eventType(eventType)
                .payload(payload)
                .status(OutboxStatus.PENDING)
                .nextRetryAt(Instant.now())
                .createdAt(Instant.now())
                .build();
        repository.save(event);
    }
}
