package com.TryCatch.NusaCart.security;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Token bucket in-memory per (scope, klien): {@code capacity} permintaan per {@code period}, terisi
 * kembali sedikit demi sedikit. Dihitung dengan GCRA (satu angka per ember: waktu kedatangan teoretis).
 *
 * <p>Memori dibatasi: ember yang sudah penuh kembali dibuang tiap menit (sama saja dengan ember baru),
 * dan jumlah ember per klien dibatasi {@code maxKeys}. Jika batas itu tercapai, sapuan dijalankan paling
 * banyak sekali per detik; klien yang tetap tidak muat berbagi satu ember luapan per scope, sehingga banjir
 * dari banyak IP pun tetap dibatasi.
 */
@Component
@Slf4j
public class RateLimiter {

    static final int DEFAULT_MAX_KEYS = 100_000;
    private static final long INLINE_SWEEP_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(1);

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    /** Satu ember per scope untuk klien yang tidak muat di {@link #buckets}; jumlahnya sebanyak scope. */
    private final ConcurrentHashMap<String, Bucket> overflowBuckets = new ConcurrentHashMap<>();
    private final LongSupplier nanoClock;
    private final int maxKeys;
    private final AtomicLong lastInlineSweep;
    private final AtomicLong inlineSweeps = new AtomicLong();
    private final AtomicBoolean overflowLogged = new AtomicBoolean();

    public RateLimiter() {
        this(System::nanoTime, DEFAULT_MAX_KEYS);
    }

    RateLimiter(LongSupplier nanoClock, int maxKeys) {
        this.nanoClock = nanoClock;
        this.maxKeys = maxKeys;
        this.lastInlineSweep = new AtomicLong(nanoClock.getAsLong() - INLINE_SWEEP_INTERVAL_NANOS);
    }

    /**
     * Mengambil satu token untuk klien ini dalam scope ini (mis. path endpoint).
     *
     * @return 0 jika diizinkan; jika ditolak, jumlah detik (minimal 1) sampai permintaan berikutnya boleh.
     */
    public long tryAcquire(String scope, String client, int capacity, Duration period) {
        long now = nanoClock.getAsLong();
        String key = scope + "|" + client;
        if (!buckets.containsKey(key) && buckets.size() >= maxKeys) {
            sweepInlineAtMostOncePerSecond(now);
            if (buckets.size() >= maxKeys) {
                if (overflowLogged.compareAndSet(false, true)) {
                    log.warn("Rate limiter penuh ({} klien); klien baru berbagi satu kuota per endpoint", maxKeys);
                }
                return acquire(overflowBuckets, scope, capacity, period, now);
            }
        }
        return acquire(buckets, key, capacity, period, now);
    }

    /** Sapuan terjadwal; juga mengizinkan peringatan "penuh" dicatat lagi pada menit berikutnya. */
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    public void scheduledSweep() {
        evictIdle();
        overflowLogged.set(false);
    }

    /** Membuang ember yang sudah terisi penuh; tidak mengubah hasil {@link #tryAcquire}. */
    void evictIdle() {
        long now = nanoClock.getAsLong();
        evictIdle(buckets, now);
        evictIdle(overflowBuckets, now);
    }

    int trackedKeys() {
        return buckets.size();
    }

    long inlineSweeps() {
        return inlineSweeps.get();
    }

    private void sweepInlineAtMostOncePerSecond(long now) {
        long last = lastInlineSweep.get();
        if (now - last >= INLINE_SWEEP_INTERVAL_NANOS && lastInlineSweep.compareAndSet(last, now)) {
            inlineSweeps.incrementAndGet();
            evictIdle(buckets, now);
        }
    }

    private static long acquire(Map<String, Bucket> map, String key, int capacity, Duration period, long now) {
        long interval = period.toNanos() / capacity;
        long tolerance = period.toNanos() - interval;
        long[] waitNanos = new long[1];
        map.compute(key, (k, bucket) -> {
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

    private static void evictIdle(Map<String, Bucket> map, long now) {
        for (String key : map.keySet()) {
            map.computeIfPresent(key, (k, bucket) -> bucket.theoreticalArrival - now <= 0 ? null : bucket);
        }
    }

    /** Hanya diubah di dalam {@code compute}, yang mengunci per kunci. */
    private static final class Bucket {
        private long theoreticalArrival;

        private Bucket(long now) {
            this.theoreticalArrival = now;
        }
    }
}
