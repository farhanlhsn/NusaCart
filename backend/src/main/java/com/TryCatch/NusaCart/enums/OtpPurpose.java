package com.TryCatch.NusaCart.enums;

import java.time.Duration;

/**
 * Jenis kode yang disimpan di tabel {@code otp_codes}.
 * REGISTRATION, PASSWORD_RESET, dan PROFILE_CHANGE adalah OTP 6 digit yang dikirim lewat WhatsApp.
 * RESET_TOKEN dan REGISTRATION_TOKEN adalah token acak 32 byte yang dikembalikan ke klien.
 */
public enum OtpPurpose {
    REGISTRATION(Duration.ofMinutes(5)),
    PASSWORD_RESET(Duration.ofMinutes(5)),
    PROFILE_CHANGE(Duration.ofMinutes(5)),
    RESET_TOKEN(Duration.ofMinutes(10)),
    REGISTRATION_TOKEN(Duration.ofMinutes(60));

    private final Duration ttl;

    OtpPurpose(Duration ttl) {
        this.ttl = ttl;
    }

    public Duration ttl() {
        return ttl;
    }
}
