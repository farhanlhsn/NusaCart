package com.TryCatch.NusaCart.service.otp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.exception.TooManyRequestsException;

/** Batas OTP per nomor tujuan: 1 per 60 detik dan 5 per jam, in-memory dan terbatas. */
class OtpPhoneThrottleTest {

    private static final String PHONE = "6281234567890";

    private final AtomicLong now = new AtomicLong(1_000_000_000L);
    private AppProperties properties;
    private OtpPhoneThrottle throttle;

    @BeforeEach
    void setUp() {
        properties = new AppProperties();
        throttle = new OtpPhoneThrottle(properties, now::get, 3);
    }

    private void advanceSeconds(long seconds) {
        now.addAndGet(TimeUnit.SECONDS.toNanos(seconds));
    }

    @Test
    void oneCodePerMinutePerNumber() {
        assertThat(throttle.acquire(PHONE)).isNotNull();
        advanceSeconds(59);
        assertThatThrownBy(() -> throttle.acquire(PHONE))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessage("Tunggu 1 detik sebelum meminta kode baru.");
        // Nomor lain tidak terpengaruh.
        assertThat(throttle.acquire("6289876543210")).isNotNull();
        advanceSeconds(1);
        assertThat(throttle.acquire(PHONE)).isNotNull();
    }

    @Test
    void fivePerHourPerNumber() {
        for (int i = 0; i < 5; i++) {
            throttle.acquire(PHONE);
            advanceSeconds(61);
        }
        assertThatThrownBy(() -> throttle.acquire(PHONE))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessageContaining("5 kode per jam");
        advanceSeconds(3600 - 5 * 61 + 1);
        assertThat(throttle.acquire(PHONE)).as("kode pertama sudah lewat satu jam").isNotNull();
    }

    @Test
    void releasedReservationDoesNotCount() {
        OtpPhoneThrottle.Reservation reservation = throttle.acquire(PHONE);
        throttle.release(reservation);
        assertThat(throttle.acquire(PHONE)).as("pengiriman gagal bisa langsung diulang").isNotNull();
    }

    @Test
    void trackedNumbersAreBoundedAndIdleOnesPurged() {
        throttle.acquire("6281100000001");
        throttle.acquire("6281100000002");
        throttle.acquire("6281100000003");
        throttle.acquire("6281100000004");
        assertThat(throttle.trackedNumbers()).isEqualTo(3);

        advanceSeconds(3600);
        throttle.purge();
        assertThat(throttle.trackedNumbers()).isZero();
    }

    @Test
    void disabledWithTheOtherRateLimits() {
        properties.getRateLimit().setEnabled(false);
        assertThat(throttle.acquire(PHONE)).isNull();
        assertThat(throttle.acquire(PHONE)).isNull();
    }
}
