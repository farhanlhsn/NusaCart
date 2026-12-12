package com.TryCatch.NusaCart.service.otp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.entity.OtpEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.TooManyRequestsException;
import com.TryCatch.NusaCart.repository.OtpRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Menerbitkan dan memeriksa OTP 6 digit (dikirim lewat WhatsApp) serta token acak sekali pakai.
 * Hanya hash SHA-256 yang disimpan. Satu subjek hanya punya satu kode aktif per tujuan:
 * menerbitkan kode baru menghapus kode lama untuk tujuan dan subjek yang sama.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OtpService {

    static final int MAX_ATTEMPTS = 5;
    static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);

    private final OtpRepository otpRepository;
    private final WhatsAppClient whatsAppClient;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Membuat OTP 6 digit dan mengirimnya ke nomor WhatsApp (format 62xxx).
     * Melempar {@link BusinessRuleException} jika pengiriman gagal; kode tidak tersimpan.
     */
    @Transactional
    public void issue(OtpPurpose purpose, String subject, String payload, String phoneE164) {
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        String message = messageFor(purpose, code);
        store(purpose, subject, code, payload);
        if (!whatsAppClient.send(phoneE164, message)) {
            throw new BusinessRuleException("Kode verifikasi gagal dikirim lewat WhatsApp. Silakan coba lagi.");
        }
        log.info("OTP {} diterbitkan untuk {}", purpose, subject);
    }

    /**
     * Menyimpan kode yang tidak pernah dikirim dan tidak mungkin cocok, agar subjek yang tidak
     * terdaftar berperilaku sama (jeda kirim ulang, batas percobaan) dengan subjek yang terdaftar.
     */
    @Transactional
    public void issueDecoy(OtpPurpose purpose, String subject) {
        store(purpose, subject, randomToken(), null);
    }

    /**
     * Mencocokkan OTP. Mengembalikan payload (string kosong jika tidak ada) bila cocok, lalu kode
     * dianggap terpakai. Setelah {@value #MAX_ATTEMPTS} percobaan, kode terkunci dan setiap
     * percobaan berikutnya, termasuk kode yang benar, ditolak dengan {@link TooManyRequestsException}.
     * Berjalan di transaksi sendiri agar hitungan percobaan tetap tersimpan walau pemanggil gagal.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<String> verify(OtpPurpose purpose, String subject, String code) {
        LocalDateTime now = LocalDateTime.now();
        Optional<OtpEntity> active = otpRepository.findFirstByPurposeAndSubjectOrderByCreatedAtDescIdDesc(purpose, subject)
                .filter(otp -> otp.getConsumedAt() == null && otp.getExpiresAt().isAfter(now));
        if (active.isEmpty()) {
            return Optional.empty();
        }
        OtpEntity otp = active.get();
        if (otpRepository.incrementAttempts(otp.getId(), MAX_ATTEMPTS) == 0) {
            throw new TooManyRequestsException("Terlalu banyak percobaan kode yang salah. Silakan minta kode baru.");
        }
        if (code == null || !MessageDigest.isEqual(HexFormat.of().parseHex(otp.getCodeHash()), sha256(code))) {
            return Optional.empty();
        }
        if (otpRepository.markConsumed(otp.getId(), now) == 0) {
            return Optional.empty();
        }
        return Optional.of(otp.getPayload() == null ? "" : otp.getPayload());
    }

    /** Melempar 429 jika kode terakhir untuk tujuan dan subjek yang sama dikirim kurang dari 60 detik lalu. */
    public void assertResendAllowed(OtpPurpose purpose, String subject) {
        long wait = secondsUntilResendAllowed(purpose, subject);
        if (wait > 0) {
            throw new TooManyRequestsException("Tunggu " + wait + " detik sebelum meminta kode baru.");
        }
    }

    public boolean isResendAllowed(OtpPurpose purpose, String subject) {
        return secondsUntilResendAllowed(purpose, subject) == 0;
    }

    /** Membuat token acak 32 byte (Base64URL). Yang disimpan hanya hash-nya. */
    @Transactional
    public String issueToken(OtpPurpose purpose, String subject, String payload) {
        String token = randomToken();
        store(purpose, subject, token, payload);
        return token;
    }

    /** Token yang masih berlaku dan belum dipakai. */
    public Optional<OtpEntity> findToken(OtpPurpose purpose, String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        LocalDateTime now = LocalDateTime.now();
        return otpRepository.findFirstByPurposeAndCodeHashAndConsumedAtIsNull(purpose, hashHex(token))
                .filter(entity -> entity.getExpiresAt().isAfter(now));
    }

    /** Memakai token sekali saja; pemanggilan kedua dengan token yang sama mengembalikan kosong. */
    @Transactional
    public Optional<OtpEntity> consumeToken(OtpPurpose purpose, String token) {
        return findToken(purpose, token)
                .filter(entity -> otpRepository.markConsumed(entity.getId(), LocalDateTime.now()) == 1);
    }

    @Transactional
    public void updateToken(OtpEntity token, String subject, String payload) {
        token.setSubject(subject);
        token.setPayload(payload);
        otpRepository.save(token);
    }

    @Transactional
    public void invalidate(OtpPurpose purpose, String subject) {
        otpRepository.deleteByPurposeAndSubject(purpose, subject);
    }

    private OtpEntity store(OtpPurpose purpose, String subject, String secret, String payload) {
        LocalDateTime now = LocalDateTime.now();
        // Baris kedaluwarsa dibersihkan di sini agar tabel tidak tumbuh tanpa batas.
        otpRepository.deleteExpired(now);
        otpRepository.deleteByPurposeAndSubject(purpose, subject);

        OtpEntity entity = new OtpEntity();
        entity.setPurpose(purpose);
        entity.setSubject(subject);
        entity.setCodeHash(hashHex(secret));
        entity.setPayload(payload);
        entity.setAttempts(0);
        entity.setCreatedAt(now);
        entity.setExpiresAt(now.plus(purpose.ttl()));
        return otpRepository.save(entity);
    }

    private long secondsUntilResendAllowed(OtpPurpose purpose, String subject) {
        return otpRepository.findFirstByPurposeAndSubjectOrderByCreatedAtDescIdDesc(purpose, subject)
                .map(otp -> Duration.between(LocalDateTime.now(), otp.getCreatedAt().plus(RESEND_COOLDOWN)))
                .filter(remaining -> remaining.isPositive())
                .map(remaining -> Math.max(1, (remaining.toMillis() + 999) / 1000))
                .orElse(0L);
    }

    private static String messageFor(OtpPurpose purpose, String code) {
        String usage = switch (purpose) {
            case REGISTRATION -> "verifikasi pendaftaran akun";
            case PASSWORD_RESET -> "mengatur ulang password";
            case PROFILE_CHANGE -> "perubahan data profil";
            default -> throw new IllegalStateException(purpose + " bukan OTP yang dikirim lewat WhatsApp");
        };
        return "Kode NusaCart untuk " + usage + ": *" + code + "*. Berlaku " + purpose.ttl().toMinutes()
                + " menit. Jangan bagikan kode ini kepada siapa pun.";
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hashHex(String value) {
        return HexFormat.of().formatHex(sha256(value));
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }
}
