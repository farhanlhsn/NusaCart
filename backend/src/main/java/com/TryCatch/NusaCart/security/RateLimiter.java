package com.TryCatch.NusaCart.security;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.LongSupplier;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Token bucket in-memory per kunci: {@code capacity} permintaan per {@code period}, terisi kembali
 * sedikit demi sedikit. Dihitung dengan GCRA (satu angka per kunci: waktu kedatangan teoretis).
 *
 * <p>Memori dibatasi dua cara: ember yang sudah penuh kembali dibuang tiap menit (sama saja dengan ember
 * baru), dan jumlah kunci dibatasi {@code maxKeys}. Jika batas itu tercapai dan tidak ada ember yang bisa
 * dibuang, kunci baru diizinkan tanpa dilacak (fail-open): pada titik itu klien sudah tersebar di sangat
 * banyak IP sehingga batas per IP tidak berarti lagi, sementara batas per subjek di OtpService tetap berlaku.
 */
@Component
@Slf4j
public class RateLimiter {

    static final int DEFAULT_MAX_KEYS = 100_000;

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final LongSupplier nanoClock;
    private final int maxKeys;
    private final AtomicBoolean overflowLogged = new AtomicBoolean();

    public RateLimiter() {
        this(System::nanoTime, DEFAULT_MAX_KEYS);
    }

    RateLimiter(LongSupplier nanoClock, int maxKeys) {
        this.nanoClock = nanoClock;
        this.maxKeys = maxKeys;
    }

    /**
     * Mengambil satu token untuk kunci ini.
     *
     * @return 0 jika diizinkan; jika ditolak, jumlah detik (minimal 1) sampai permintaan berikutnya boleh.
     */
    public long tryAcquire(String key, int capacity, Duration period) {
        long now = nanoClock.getAsLong();
        if (!buckets.containsKey(key) && buckets.size() >= maxKeys) {
            evictIdle();
            if (buckets.size() >= maxKeys) {
                if (overflowLogged.compareAndSet(false, true)) {
                    log.warn("Rate limiter penuh ({} kunci); kunci baru sementara tidak dibatasi", maxKeys);
                }
                return 0;
            }
        }
        long interval = period.toNanos() / capacity;
        long tolerance = period.toNanos() - interval;
        long[] waitNanos = new long[1];
        buckets.compute(key, (k, bucket) -> {
            Bucket current = bucket == null ? new Bucket(now) : bucket;
            // Perbandingan lewat selisih agar aman untuk nilai nanoTime berapa pun.
            long tat = current.theoreticalArrival - now > 0 ? current.theoreticalArrival : now;
            if (tat - now > tolerance) {
                waitNanos[0] = tat - now - tolerance;
            } else {
                current.theoreticalArrival = tat + interval;
            }
            return current;
        });
        return waitNanos[0] == 0 ? 0 : Math.max(1, TimeUnit.NANOSECONDS.toSeconds(waitNanos[0] + 999_999_999L));
    }

    /** Membuang ember yang sudah terisi penuh; tidak mengubah hasil {@link #tryAcquire}. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void evictIdle() {
        long now = nanoClock.getAsLong();
        for (String key : buckets.keySet()) {
            buckets.computeIfPresent(key, (k, bucket) -> bucket.theoreticalArrival - now <= 0 ? null : bucket);
        }
        overflowLogged.set(false);
    }

    int trackedKeys() {
        return buckets.size();
    }

    /** Hanya diubah di dalam {@code compute}, yang mengunci per kunci. */
    private static final class Bucket {
        private long theoreticalArrival;

        private Bucket(long now) {
            this.theoreticalArrival = now;
        }
    }
}
