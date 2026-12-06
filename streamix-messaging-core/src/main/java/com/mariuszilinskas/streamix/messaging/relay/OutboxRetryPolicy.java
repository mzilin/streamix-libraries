package com.mariuszilinskas.streamix.messaging.relay;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.function.DoubleSupplier;

/*
 * Delay: min(exponentialBackoff * jitter, maxBackoffMs)
 */
public final class OutboxRetryPolicy {

    private static final double MIN_JITTER_FACTOR = 0.75;
    private static final double MAX_JITTER_FACTOR = 1.25;

    private final long baseBackoffMs;
    private final long maxBackoffMs;
    private final Clock clock;
    private final DoubleSupplier jitterSupplier;

    public OutboxRetryPolicy(long baseBackoffMs, long maxBackoffMs) {
        this(
                baseBackoffMs,
                maxBackoffMs,
                Clock.systemUTC(),
                () -> MIN_JITTER_FACTOR + Math.random() * (MAX_JITTER_FACTOR - MIN_JITTER_FACTOR)
        );
    }

    OutboxRetryPolicy(long baseBackoffMs, long maxBackoffMs, Clock clock, DoubleSupplier jitterSupplier) {
        if (baseBackoffMs <= 0) {
            throw new IllegalArgumentException("baseBackoffMs must be greater than zero");
        }
        if (maxBackoffMs < baseBackoffMs) {
            throw new IllegalArgumentException("maxBackoffMs must be >= baseBackoffMs");
        }
        this.baseBackoffMs = baseBackoffMs;
        this.maxBackoffMs = maxBackoffMs;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.jitterSupplier = Objects.requireNonNull(jitterSupplier, "jitterSupplier must not be null");
    }

    public Instant now() {
        return Instant.now(clock);
    }

    public Instant nextAttemptAt(int attemptCount) {
        return now().plusMillis(calculateBackoffMs(attemptCount));
    }

    long calculateBackoffMs(int attemptCount) {
        if (attemptCount < 1) {
            throw new IllegalArgumentException("attemptCount must be at least 1");
        }

        long exponentialDelay = calculateExponentialDelay(attemptCount);
        double jitterFactor = jitterSupplier.getAsDouble();

        if (!Double.isFinite(jitterFactor) || jitterFactor < MIN_JITTER_FACTOR || jitterFactor > MAX_JITTER_FACTOR) {
            throw new IllegalStateException(
                    "Jitter factor must be finite and in [" + MIN_JITTER_FACTOR + ", " + MAX_JITTER_FACTOR + "]"
            );
        }

        return Math.clamp((long) (exponentialDelay * jitterFactor), 1L, maxBackoffMs);
    }

    private long calculateExponentialDelay(int attemptCount) {
        long delay = baseBackoffMs;
        for (int i = 1; i < attemptCount; i++) {
            if (delay > maxBackoffMs / 2) {
                return maxBackoffMs;
            }
            delay *= 2;
        }
        return Math.min(delay, maxBackoffMs);
    }

}
