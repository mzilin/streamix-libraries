package com.mariuszilinskas.streamix.messaging.relay;

import com.mariuszilinskas.streamix.messaging.metrics.OutboxMetrics;
import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import com.mariuszilinskas.streamix.messaging.properties.OutboxRelayProperties;
import com.mariuszilinskas.streamix.messaging.publisher.OutboxPublisher;
import com.mariuszilinskas.streamix.messaging.repository.OutboxEventRepositoryBase;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * At-least-once delivery: crashes after broker acknowledgement may cause duplicates.
 * Consumers must be idempotent.
 * Each event uses a unique claim token to prevent stale relays from updating its state.
 * Attempts are incremented atomically when claimed to prevent indefinite retries after crashes.
 */
@Slf4j
public class OutboxRelayTemplate<T extends AbstractOutboxEvent> {

    private static final int MAX_ERROR_LENGTH = 1000;

    private final OutboxEventRepositoryBase<T> repository;
    private final List<OutboxPublisher> publishers;
    private final OutboxRelayProperties properties;
    private final OutboxRetryPolicy retryPolicy;
    private final TransactionTemplate transactionTemplate;
    private final OutboxMetrics metrics;
    private final String instanceId;

    public OutboxRelayTemplate(
            OutboxEventRepositoryBase<T> repository,
            List<OutboxPublisher> publishers,
            OutboxRelayProperties properties,
            OutboxRetryPolicy retryPolicy,
            TransactionTemplate transactionTemplate,
            OutboxMetrics metrics
    ) {
        this.repository = repository;
        this.publishers = publishers;
        this.properties = properties;
        this.retryPolicy = retryPolicy;
        this.transactionTemplate = transactionTemplate;
        this.metrics = metrics;
        this.instanceId = generateInstanceId();
    }

    public void relay() {
        Timer.Sample sample = metrics != null ? metrics.startRelayTimer() : null;
        try {
            Instant now = retryPolicy.now();
            Instant leaseExpiry = now.minusMillis(properties.leaseDurationMs());

            List<ClaimedEvent<T>> batch = claimBatch(now, leaseExpiry);
            for (ClaimedEvent<T> item : batch) {
                processEvent(item.event(), item.claimToken());
            }
        } finally {
            if (sample != null) metrics.stopRelayTimer(sample);
        }
    }

    private List<ClaimedEvent<T>> claimBatch(Instant now, Instant leaseExpiry) {
        List<ClaimedEvent<T>> result = transactionTemplate.execute(status -> {
            List<T> eligible = repository.findEligibleForClaim(
                    now, leaseExpiry, PageRequest.of(0, properties.batchSize())
            );
            if (eligible.isEmpty()) {
                return List.of();
            }
            List<ClaimedEvent<T>> claimed = new ArrayList<>();
            for (T event : eligible) {
                UUID token = UUID.randomUUID();
                if (repository.claimEvent(event.getId(), instanceId, now, leaseExpiry, token) == 1) {
                    claimed.add(new ClaimedEvent<>(event, token));
                }
            }
            return claimed;
        });
        return result != null ? result : List.of();
    }

    private void processEvent(T event, UUID claimToken) {
        OutboxPublisher publisher;
        try {
            publisher = findPublisher(event.getDestination());
        } catch (IllegalStateException ex) {
            log.warn("No publisher for outbox event [id: '{}', destination: '{}']",
                    event.getId(), event.getDestination());
            handleFailure(event, ex.getMessage(), claimToken);
            return;
        }

        try {
            publisher.publish(event);
        } catch (Exception ex) {
            log.error("Failed to publish outbox event [id: '{}', type: '{}']",
                    event.getId(), event.getEventType(), ex);
            handleFailure(event, truncateError(ex.getMessage()), claimToken);
            return;
        }

        handleSuccess(event, claimToken);
    }

    private void handleSuccess(T event, UUID claimToken) {
        Instant publishedAt = retryPolicy.now();
        Integer updated = transactionTemplate.execute(status ->
                repository.markPublished(event.getId(), publishedAt, claimToken)
        );
        if (updated != null && updated == 1 && metrics != null) {
            metrics.recordPublished(event.getDestination());
        }
    }

    private void handleFailure(T event, String error, UUID claimToken) {
        int attempts = event.getAttempts() + 1;
        if (attempts >= properties.maxAttempts()) {
            log.error("Outbox event [id: '{}'] exceeded max attempts — marking failed", event.getId());
            Instant failedAt = retryPolicy.now();
            Integer updated = transactionTemplate.execute(status ->
                    repository.markFailed(event.getId(), failedAt, error, attempts, claimToken)
            );
            if (updated != null && updated == 1 && metrics != null) {
                metrics.recordFailed(event.getDestination());
            }
        } else {
            Instant nextAttemptAt = retryPolicy.nextAttemptAt(attempts);
            Integer updated = transactionTemplate.execute(status ->
                    repository.scheduleRetry(event.getId(), attempts, nextAttemptAt, error, claimToken)
            );
            if (updated != null && updated == 1 && metrics != null) {
                metrics.recordRetried(event.getDestination());
            }
        }
    }

    private OutboxPublisher findPublisher(OutboxDestination destination) {
        return publishers.stream()
                .filter(p -> p.supports(destination))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No publisher registered for destination: " + destination));
    }

    private static String truncateError(String message) {
        if (message == null) return "unknown error";
        return message.length() > MAX_ERROR_LENGTH ? message.substring(0, MAX_ERROR_LENGTH) : message;
    }

    private static String generateInstanceId() {
        String hostname;
        try {
            hostname = InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            hostname = "unknown";
        }
        return hostname + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private record ClaimedEvent<E extends AbstractOutboxEvent>(E event, UUID claimToken) {}

}
