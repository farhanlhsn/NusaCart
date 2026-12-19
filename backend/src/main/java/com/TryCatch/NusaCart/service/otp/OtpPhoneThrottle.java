package com.TryCatch.NusaCart.service.otp;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.exception.TooManyRequestsException;

/**
 * Batas pengiriman OTP per nomor tujuan, di atas batas per subjek di {@link OtpService} dan per IP di
 * {@code RateLimitFilter}: tanpa ini, satu nomor korban bisa dibanjiri kode lewat banyak email/subjek dari banyak IP.
 * Maksimal satu kode per {@value #MIN_INTERVAL_SECONDS} detik dan {@value #MAX_PER_HOUR} kode per jam per nomor.
 *
 * <p>In-memory dan terbatas: paling banyak {@value #MAX_NUMBERS} nomor dilacak; bila penuh, nomor yang paling lama
 * tidak dipakai dibuang (nomor yang sedang dibanjiri selalu yang terbaru, jadi tetap terlacak). Aktif bersama
 * pembatas laju lain ({@code app.rate-limit.enabled}); profil test mematikannya.
 */
@Component
public class OtpPhoneThrottle {

    static final int MIN_INTERVAL_SECONDS = 60;
    static final int MAX_PER_HOUR = 5;
    static final int MAX_NUMBERS = 50_000;

    private static final long MIN_INTERVAL_NANOS = TimeUnit.SECONDS.toNanos(MIN_INTERVAL_SECONDS);
    private static final long HOUR_NANOS = Duration.ofHours(1).toNanos();

    private final AppProperties appProperties;
    private final LongSupplier nanoClock;
    private final int maxNumbers;
    /** Waktu kirim per nomor dalam satu jam terakhir (terlama di depan); urutan akses untuk pembuangan LRU. */
    private final LinkedHashMap<String, Deque<Long>> sends;

    @Autowired
    public OtpPhoneThrottle(AppProperties appProperties) {
        this(appProperties, System::nanoTime, MAX_NUMBERS);
    }

    OtpPhoneThrottle(AppProperties appProperties, LongSupplier nanoClock, int maxNumbers) {
        this.appProperties = appProperties;
        this.nanoClock = nanoClock;
        this.maxNumbers = maxNumbers;
        this.sends = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Deque<Long>> eldest) {
                return size() > OtpPhoneThrottle.this.maxNumbers;
            }
        };
    }

    /** Hak kirim yang sudah dicatat; dikembalikan lewat {@link #release} bila pengiriman gagal. */
    public record Reservation(String phone, long at) {
    }

    /**
     * Mencatat satu pengiriman ke {@code phone}.
     *
     * @return reservasi, atau null bila pembatas dimatikan
     * @throws TooManyRequestsException bila nomor ini baru saja dikirimi kode atau sudah mencapai batas per jam
     */
    public synchronized Reservation acquire(String phone) {
        if (!appProperties.getRateLimit().isEnabled() || phone == null) {
            return null;
        }
        long now = nanoClock.getAsLong();
        Deque<Long> history = sends.computeIfAbsent(phone, key -> new ArrayDeque<>());
        dropOlderThanHour(history, now);
        if (!history.isEmpty()) {
            long sinceLast = now - history.peekLast();
            if (sinceLast < MIN_INTERVAL_NANOS) {
                long wait = Math.max(1, TimeUnit.NANOSECONDS.toSeconds(MIN_INTERVAL_NANOS - sinceLast + 999_999_999L));
                throw new TooManyRequestsException("Tunggu " + wait + " detik sebelum meminta kode baru.");
            }
        }
        if (history.size() >= MAX_PER_HOUR) {
            throw new TooManyRequestsException("Batas " + MAX_PER_HOUR
                    + " kode per jam untuk nomor ini tercapai. Silakan coba lagi nanti.");
        }
        history.addLast(now);
        return new Reservation(phone, now);
    }

    /** Membatalkan reservasi (kode tidak terkirim), agar pengguna bisa langsung mencoba lagi. */
    public synchronized void release(Reservation reservation) {
        if (reservation == null) {
            return;
        }
        Deque<Long> history = sends.get(reservation.phone());
        if (history != null) {
            history.removeLastOccurrence(reservation.at());
            if (history.isEmpty()) {
                sends.remove(reservation.phone());
            }
        }
    }

    /** Membuang nomor yang tidak menerima kode dalam satu jam terakhir. */
    @Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
    public synchronized void purge() {
        long now = nanoClock.getAsLong();
        Iterator<Deque<Long>> it = sends.values().iterator();
        while (it.hasNext()) {
            Deque<Long> history = it.next();
            dropOlderThanHour(history, now);
            if (history.isEmpty()) {
                it.remove();
            }
        }
    }

    synchronized int trackedNumbers() {
        return sends.size();
    }

    private static void dropOlderThanHour(Deque<Long> history, long now) {
        while (!history.isEmpty() && now - history.peekFirst() >= HOUR_NANOS) {
            history.pollFirst();
        }
    }
}
