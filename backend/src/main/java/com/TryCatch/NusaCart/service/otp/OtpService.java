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
import java.util.concurrent.TimeUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.TryCatch.NusaCart.entity.OtpEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.TooManyRequestsException;
import com.TryCatch.NusaCart.repository.OtpRepository;
import com.TryCatch.NusaCart.service.UserService;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Menerbitkan dan memeriksa OTP 6 digit (dikirim lewat WhatsApp) serta token acak sekali pakai.
 * Hanya hash SHA-256 yang disimpan. Kode baru menonaktifkan kode lama untuk tujuan dan subjek yang
 * sama; baris lama tetap disimpan 24 jam sebagai riwayat untuk batas per subjek:
 * jeda 60 detik, maksimal 5 kode per jam, dan kunci 24 jam setelah 15 kode salah.
 *
 * Di atas batas per subjek, {@link OtpPhoneThrottle} membatasi kode per nomor tujuan (1 per menit, 5 per jam).
 *
 * {@link #issue} dan {@link #verify} wajib dipanggil di luar transaksi (NEVER). Keduanya membuka
 * transaksi pendek sendiri, sehingga hitungan percobaan tidak ikut di-rollback oleh pemanggil,
 * satu request tidak pernah memegang dua koneksi pool, dan panggilan HTTP ke gateway WhatsApp
 * tidak menahan transaksi atau kunci baris.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class OtpService {

    static final int MAX_ATTEMPTS = 5;
    static final Duration RESEND_COOLDOWN = Duration.ofSeconds(60);
    static final int MAX_CODES_PER_HOUR = 5;
    static final int MAX_FAILURES_PER_DAY = 15;
    private static final Duration HISTORY = Duration.ofHours(24);
    private static final String LOCKED_MESSAGE =
            "Terlalu banyak kode salah dalam 24 jam terakhir. Silakan coba lagi nanti.";

    private final OtpRepository otpRepository;
    private final WhatsAppClient whatsAppClient;
    private final TransactionTemplate transactionTemplate;
    private final OtpPhoneThrottle phoneThrottle;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Membuat OTP 6 digit dan mengirimnya ke nomor WhatsApp (format 62xxx). Kode di-commit dulu,
     * lalu dikirim di luar transaksi. Jika pengiriman gagal, kode dihapus lagi dan
     * {@link BusinessRuleException} dilempar. Melempar {@link TooManyRequestsException} jika batas
     * per subjek atau per nomor tujuan tercapai (tidak ada yang disimpan maupun dikirim).
     */
    @Transactional(propagation = Propagation.NEVER)
    public void issue(OtpPurpose purpose, String subject, String payload, String phoneE164) {
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        String message = messageFor(purpose, code);
        OtpPhoneThrottle.Reservation[] reservation = new OtpPhoneThrottle.Reservation[1];
        Long id;
        try {
            id = transactionTemplate.execute(status -> {
                assertResendAllowed(purpose, subject);
                reservation[0] = phoneThrottle.acquire(phoneE164);
                return store(purpose, subject, code, payload).getId();
            });
        } catch (RuntimeException e) {
            phoneThrottle.release(reservation[0]);
            throw e;
        }

        boolean sent = false;
        try {
            sent = whatsAppClient.send(phoneE164, message);
        } finally {
            if (!sent) {
                // Kode tidak terkirim: hapus kodenya dan kembalikan jatah nomor agar bisa langsung dicoba lagi.
                phoneThrottle.release(reservation[0]);
                transactionTemplate.executeWithoutResult(status -> otpRepository.deleteById(id));
            }
        }
        if (!sent) {
            throw new BusinessRuleException("Kode verifikasi gagal dikirim lewat WhatsApp. Silakan coba lagi.");
        }
        log.debug("OTP {} diterbitkan untuk {}", purpose, maskSubject(subject));
    }

    /** Subjek untuk log: email disamarkan (mis. a***@example.com); subjek lain (userId:JENIS) apa adanya. */
    static String maskSubject(String subject) {
        if (subject == null || subject.indexOf('@') >= 0) {
            return UserService.maskEmail(subject);
        }
        return subject.replaceAll("[^\\w:]", "?");
    }

    /**
     * Menyimpan kode yang tidak pernah dikirim dan tidak mungkin cocok, agar subjek yang tidak
     * terdaftar berperilaku sama (jeda, batas per jam, kunci 24 jam) dengan subjek yang terdaftar.
     */
    @Transactional
    public void issueDecoy(OtpPurpose purpose, String subject) {
        assertResendAllowed(purpose, subject);
        store(purpose, subject, randomToken(), null);
    }

    /**
     * Mencocokkan OTP. Mengembalikan payload (string kosong jika tidak ada) bila cocok, lalu kode
     * dianggap terpakai. Melempar {@link TooManyRequestsException} jika kode ini sudah
     * {@value #MAX_ATTEMPTS} kali dicoba (termasuk kode yang benar) atau subjek terkunci karena
     * {@value #MAX_FAILURES_PER_DAY} kode salah dalam 24 jam.
     */
    @Transactional(propagation = Propagation.NEVER)
    public Optional<String> verify(OtpPurpose purpose, String subject, String code) {
        return transactionTemplate.execute(status -> checkCode(purpose, subject, code));
    }

    private Optional<String> checkCode(OtpPurpose purpose, String subject, String code) {
        LocalDateTime now = LocalDateTime.now();
        if (isLocked(purpose, subject, now)) {
            throw new TooManyRequestsException(LOCKED_MESSAGE);
        }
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
            otpRepository.incrementFailures(otp.getId());
            return Optional.empty();
        }
        if (otpRepository.markConsumed(otp.getId(), now) == 0) {
            return Optional.empty();
        }
        return Optional.of(otp.getPayload() == null ? "" : otp.getPayload());
    }

    /**
     * Melempar 429 jika subjek terkunci (15 kode salah dalam 24 jam), sudah menerima 5 kode dalam
     * satu jam terakhir, atau kode terakhirnya dikirim kurang dari 60 detik lalu.
     */
    public void assertResendAllowed(OtpPurpose purpose, String subject) {
        LocalDateTime now = LocalDateTime.now();
        if (isLocked(purpose, subject, now)) {
            throw new TooManyRequestsException(LOCKED_MESSAGE);
        }
        if (otpRepository.countByPurposeAndSubjectAndCreatedAtAfter(purpose, subject, now.minusHours(1))
                >= MAX_CODES_PER_HOUR) {
            throw new TooManyRequestsException(
                    "Batas " + MAX_CODES_PER_HOUR + " kode per jam tercapai. Silakan coba lagi nanti.");
        }
        long wait = secondsUntilResendAllowed(purpose, subject, now);
        if (wait > 0) {
            throw new TooManyRequestsException("Tunggu " + wait + " detik sebelum meminta kode baru.");
        }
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
        otpRepository.markAllConsumed(purpose, subject, LocalDateTime.now());
    }

    /** Menghapus riwayat yang lebih tua dari 24 jam agar tabel tidak tumbuh tanpa batas. */
    @Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    public void purgeOldCodes() {
        Integer removed = transactionTemplate.execute(
                status -> otpRepository.deleteCreatedBefore(LocalDateTime.now().minus(HISTORY)));
        log.debug("{} baris otp_codes lama dihapus", removed);
    }

    private boolean isLocked(OtpPurpose purpose, String subject, LocalDateTime now) {
        return otpRepository.sumFailuresSince(purpose, subject, now.minus(HISTORY)) >= MAX_FAILURES_PER_DAY;
    }

    private OtpEntity store(OtpPurpose purpose, String subject, String secret, String payload) {
        LocalDateTime now = LocalDateTime.now();
        otpRepository.markAllConsumed(purpose, subject, now);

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

    private long secondsUntilResendAllowed(OtpPurpose purpose, String subject, LocalDateTime now) {
        return otpRepository.findFirstByPurposeAndSubjectOrderByCreatedAtDescIdDesc(purpose, subject)
                .map(otp -> Duration.between(now, otp.getCreatedAt().plus(RESEND_COOLDOWN)))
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
