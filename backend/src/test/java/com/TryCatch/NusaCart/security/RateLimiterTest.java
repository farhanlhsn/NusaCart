package com.TryCatch.NusaCart.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    private static final Duration MINUTE = Duration.ofMinutes(1);
    private static final Duration SECOND = Duration.ofSeconds(1);

    private final AtomicLong nanos = new AtomicLong();

    @Test
    void bucketRefillsGradually() {
        RateLimiter limiter = new RateLimiter(nanos::get, 100);
        for (int i = 0; i < 5; i++) {
            assertThat(limiter.tryAcquire("login", "a", 5, MINUTE)).isZero();
        }
        // 5 per menit = satu token tiap 12 detik.
        assertThat(limiter.tryAcquire("login", "a", 5, MINUTE)).isEqualTo(12);
        assertThat(limiter.tryAcquire("login", "b", 5, MINUTE)).as("klien lain punya ember sendiri").isZero();
        assertThat(limiter.tryAcquire("register", "a", 5, MINUTE)).as("path lain punya ember sendiri").isZero();

        advance(Duration.ofSeconds(11));
        assertThat(limiter.tryAcquire("login", "a", 5, MINUTE)).isEqualTo(1);
        advance(Duration.ofSeconds(1));
        assertThat(limiter.tryAcquire("login", "a", 5, MINUTE)).isZero();
        assertThat(limiter.tryAcquire("login", "a", 5, MINUTE)).isEqualTo(12);
    }

    @Test
    void fullBucketsAreEvicted() {
        RateLimiter limiter = new RateLimiter(nanos::get, 100);
        for (int i = 0; i < 5; i++) {
            limiter.tryAcquire("login", "a", 5, MINUTE);
        }
        limiter.tryAcquire("login", "b", 1, MINUTE);
        assertThat(limiter.trackedKeys()).isEqualTo(2);

        advance(Duration.ofSeconds(30));
        limiter.evictIdle();
        assertThat(limiter.trackedKeys()).as("ember yang belum penuh tetap disimpan").isEqualTo(2);

        advance(Duration.ofSeconds(30));
        limiter.evictIdle();
        assertThat(limiter.trackedKeys()).isZero();
    }

    @Test
    void whenFullUntrackedClientsShareOneBucketPerScope() {
        RateLimiter limiter = new RateLimiter(nanos::get, 2);
        limiter.tryAcquire("login", "a", 1, MINUTE);
        limiter.tryAcquire("login", "b", 1, MINUTE);

        // Peta penuh dan tidak ada ember yang bisa dibuang: klien baru memakai ember luapan bersama.
        assertThat(limiter.tryAcquire("login", "c", 1, MINUTE)).isZero();
        assertThat(limiter.tryAcquire("login", "d", 1, MINUTE)).as("klien lain di ember luapan yang sama").isPositive();
        assertThat(limiter.tryAcquire("register", "e", 1, MINUTE)).as("luapan per path").isZero();
        assertThat(limiter.trackedKeys()).isEqualTo(2);

        // Setelah ember lama penuh kembali, klien baru dilacak lagi sendiri-sendiri.
        advance(MINUTE);
        assertThat(limiter.tryAcquire("login", "f", 1, MINUTE)).isZero();
        assertThat(limiter.tryAcquire("login", "f", 1, MINUTE)).isPositive();
        assertThat(limiter.trackedKeys()).isEqualTo(1);
    }

    @Test
    void inlineSweepRunsAtMostOncePerSecond() {
        RateLimiter limiter = new RateLimiter(nanos::get, 2);
        limiter.tryAcquire("login", "a", 1, SECOND);
        limiter.tryAcquire("login", "b", 1, SECOND);

        advance(Duration.ofMillis(900));
        limiter.tryAcquire("login", "c", 1, SECOND); // sapuan pertama: belum ada ember yang penuh
        assertThat(limiter.inlineSweeps()).isEqualTo(1);

        // Ember a dan b sudah penuh lagi, tetapi sapuan terakhir baru 0,6 detik lalu.
        advance(Duration.ofMillis(600));
        limiter.tryAcquire("login", "d", 1, SECOND);
        limiter.tryAcquire("login", "e", 1, SECOND);
        assertThat(limiter.inlineSweeps()).isEqualTo(1);
        assertThat(limiter.trackedKeys()).isEqualTo(2);

        advance(Duration.ofMillis(500));
        assertThat(limiter.tryAcquire("login", "g", 1, SECOND)).isZero();
        assertThat(limiter.inlineSweeps()).isEqualTo(2);
        assertThat(limiter.trackedKeys()).as("a dan b dibuang, g dilacak").isEqualTo(1);
    }

    private void advance(Duration duration) {
        nanos.addAndGet(duration.toNanos());
    }
}
