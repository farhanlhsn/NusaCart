package com.TryCatch.NusaCart.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);

    private final AtomicLong nanos = new AtomicLong();

    @Test
    void bucketRefillsGradually() {
        RateLimiter limiter = new RateLimiter(nanos::get, 100);
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.tryAcquire("a", 5, MINUTE)).isZero();
        }
        // 5 per menit = satu token tiap 12 detik.
        assertThat(limiter.tryAcquire("a", 5, MINUTE)).isEqualTo(12);
        assertThat(limiter.tryAcquire("b", 5, MINUTE)).as("kunci lain punya ember sendiri").isZero();

        advance(Duration.ofSeconds(11));
        assertThat(limiter.tryAcquire("a", 5, MINUTE)).isEqualTo(1);
        advance(Duration.ofSeconds(1));
        assertThat(limiter.tryAcquire("a", 5, MINUTE)).isZero();
        assertThat(limiter.tryAcquire("a", 5, MINUTE)).isEqualTo(12);
    }

    @Test
    void fullBucketsAreEvicted() {
        RateLimiter limiter = new RateLimiter(nanos::get, 100);
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("a", 5, MINUTE);
        }
        limiter.tryAcquire("b", 1, MINUTE);
        assertThat(limiter.trackedKeys()).isEqualTo(2);

        advance(Duration.ofSeconds(30));
        limiter.evictIdle();
        assertThat(limiter.trackedKeys()).as("ember yang belum penuh tetap disimpan").isEqualTo(2);

        advance(Duration.ofSeconds(30));
        limiter.evictIdle();
        assertThat(limiter.trackedKeys()).isZero();
    }

    @Test
    void memoryIsBoundedByMaxKeys() {
        RateLimiter limiter = new RateLimiter(nanos::get, 2);
        limiter.tryAcquire("a", 1, MINUTE);
        limiter.tryAcquire("b", 1, MINUTE);

        // Peta penuh dan tidak ada ember yang bisa dibuang: kunci baru tidak dilacak.
        assertThat(limiter.tryAcquire("c", 1, MINUTE)).isZero();
        assertThat(limiter.trackedKeys()).isEqualTo(2);

        advance(MINUTE);
        assertThat(limiter.tryAcquire("c", 1, MINUTE)).isZero();
        assertThat(limiter.tryAcquire("c", 1, MINUTE)).isPositive();
        assertThat(limiter.trackedKeys()).isEqualTo(1);
    }

    private void advance(Duration duration) {
        nanos.addAndGet(duration.toNanos());
    }
}
