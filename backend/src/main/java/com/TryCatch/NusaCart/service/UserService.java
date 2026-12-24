package com.TryCatch.NusaCart.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import com.TryCatch.NusaCart.dto.ForgetPasswordDTO;
import com.TryCatch.NusaCart.dto.ProfileOTPRequestDTO;
import com.TryCatch.NusaCart.dto.ProfileOTPVerifyDTO;
import com.TryCatch.NusaCart.dto.ResetPasswordDTO;
import com.TryCatch.NusaCart.dto.UserUpdateDTO;
import com.TryCatch.NusaCart.dto.VerifyResetOtpDTO;
import com.TryCatch.NusaCart.entity.OtpEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.exception.TooManyRequestsException;
import com.TryCatch.NusaCart.repository.RefreshTokenRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.security.AdminRoleSynchronizer;
import com.TryCatch.NusaCart.service.otp.OtpService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;


@Service
@Slf4j
public class UserService {
    public static final String ALREADY_REGISTERED = "Email atau nomor telepon sudah terdaftar.";
    private static final String INVALID_CODE = "Kode verifikasi salah atau sudah kedaluwarsa.";
    private static final String INVALID_RESET_TOKEN =
            "Sesi reset password tidak valid atau sudah kedaluwarsa. Silakan ulangi dari awal.";
    private static final String FORGET_PASSWORD_MESSAGE =
            "Jika email terdaftar, kode verifikasi telah dikirim ke WhatsApp yang terhubung dengan akun tersebut.";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    ImageUploadService imageUploadService;

    @Autowired
    ImageReferenceService imageReferenceService;

    @Autowired
    OtpService otpService;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    AdminRoleSynchronizer adminRoleSynchronizer;

    // Alur OTP sengaja tanpa @Transactional: OtpService.issue/verify menolak dipanggil di dalam
    // transaksi. Langkah penyimpanan sesudahnya memakai transaksi pendek lewat template ini.
    @Autowired
    TransactionTemplate transactionTemplate;

    /**
     * Data pendaftar yang belum diverifikasi, disimpan sebagai payload token registrasi.
     * {@code userId} terisi untuk akun lama yang sudah ada di DB tetapi belum terverifikasi.
     */
    record PendingRegistration(Integer userId, String name, String email, String passwordHash, String phoneNumber) {
        PendingRegistration withPhoneNumber(String newPhoneNumber) {
            return new PendingRegistration(userId, name, email, passwordHash, newPhoneNumber);
        }

        PendingRegistration withEmail(String newEmail) {
            return new PendingRegistration(userId, name, newEmail, passwordHash, phoneNumber);
        }
    }

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserEntity getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.getPrincipal() instanceof UserEntity) {
            UserEntity user = (UserEntity) authentication.getPrincipal();
            log.debug("Memuat data terbaru user {}", user.getUserId());

            return userRepository.findByUserId(user.getUserId())
                .orElseThrow(() -> {
                    log.error("User not found in database: {}", user.getUserId());
                    return new RuntimeException("User not found");
                });
        }
        log.error("User not authenticated or principal is not UserEntity");
        throw new RuntimeException("User not authenticated");
    }

    /** Hanya nama yang bisa diubah langsung; email, nomor HP, dan password wajib lewat OTP. */
    @Transactional
    public UserEntity updateUserProfile(UserUpdateDTO request) {
        UserEntity user = getCurrentUser();
        user.setName(request.getName().trim());
        UserEntity updatedUser = userRepository.save(user);
        log.info("Nama profil user {} diperbarui", updatedUser.getUserId());
        return updatedUser;
    }

    /**
     * Mencabut semua sesi user: access token yang sudah terbit ditolak karena tokenVersion naik, dan
     * refresh token dihapus. tokenVersion dinaikkan atomik di DB (yang juga mengunci baris user sampai
     * transaksi selesai), lalu nilai barunya disalin ke entity untuk token yang akan diterbitkan.
     */
    @Transactional
    public void revokeSessions(UserEntity user) {
        userRepository.incrementTokenVersion(user.getUserId());
        user.setTokenVersion(userRepository.findTokenVersion(user.getUserId()));
        refreshTokenRepository.deleteByUser(user);
    }

    /**
     * Normalisasi nomor telepon Indonesia ke format internasional
     * Contoh:
     * - 08123456789 -> 6281234567890
     * - 8123456789 -> 6281234567890
     * - +6281234567890 -> 6281234567890
     * - 6281234567890 -> 6281234567890 (sudah benar)
     */
    public String normalizePhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            throw new IllegalArgumentException("Nomor telepon tidak boleh kosong");
        }

        // Remove all non-digit characters except +
        String cleaned = phoneNumber.replaceAll("[^+\\d]", "");

        // Remove leading + if exists
        if (cleaned.startsWith("+")) {
            cleaned = cleaned.substring(1);
        }

        // Handle different Indonesian phone number formats
        if (cleaned.startsWith("08")) {
            // 08xxxxxxxxx -> 628xxxxxxxxx
            cleaned = "62" + cleaned.substring(1);
        } else if (cleaned.startsWith("8") && cleaned.length() >= 9) {
            // 8xxxxxxxxx -> 628xxxxxxxxx (missing leading 0)
            cleaned = "62" + cleaned;
        } else if (cleaned.startsWith("62")) {
            // Already in international format, keep as is
            // 62xxxxxxxxxx -> 62xxxxxxxxxx
        } else {
            throw new IllegalArgumentException("Format nomor telepon tidak valid. Gunakan format: 08xxxxxxxxx atau 62xxxxxxxxx");
        }

        // Validate length (Indonesian mobile numbers should be 12-13 digits with country code)
        if (cleaned.length() < 11 || cleaned.length() > 14) {
            throw new IllegalArgumentException("Panjang nomor telepon tidak valid. Nomor telepon Indonesia harus 10-13 digit (tanpa kode negara)");
        }

        // Validate Indonesian mobile prefixes
        if (!cleaned.matches("^62(8[1-9]|9[0-9])\\d{7,10}$")) {
            throw new IllegalArgumentException("Nomor telepon bukan nomor mobile Indonesia yang valid");
        }

        return cleaned;
    }

    /** Menyamarkan nomor HP untuk respons dan log, mis. 6281234567890 menjadi 0812****890. */
    public static String maskPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.startsWith("62")) {
            digits = "0" + digits.substring(2);
        }
        if (digits.length() < 8) {
            return "****";
        }
        return digits.substring(0, 4) + "****" + digits.substring(digits.length() - 3);
    }

    /**
     * Menyamarkan email untuk log, mis. budi@example.com menjadi b***@example.com. Karakter selain huruf, angka,
     * dan {@code @._+-} diganti {@code ?} agar nilai dari request tidak bisa menyisipkan baris log palsu.
     */
    public static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "(kosong)";
        }
        String trimmed = email.trim();
        int at = trimmed.indexOf('@');
        String masked = at <= 0 ? "***" : trimmed.charAt(0) + "***" + trimmed.substring(at);
        return masked.replaceAll("[^\\w@.*+-]", "?");
    }

    /**
     * Melempar 409 dengan pesan generik jika email atau nomor dipakai akun lain, atau email tercantum di
     * ADMIN_EMAILS (dicadangkan, lihat {@link #emailTakenOrReserved}).
     */
    public void ensureEmailAndPhoneAvailable(String email, String phoneNumber, Integer ownUserId) {
        boolean emailTaken = emailTakenOrReserved(email, ownUserId);
        boolean phoneTaken = userRepository.findByPhoneNumber(phoneNumber)
                .filter(user -> !Objects.equals(user.getUserId(), ownUserId)).isPresent();
        if (emailTaken || phoneTaken) {
            throw new ConflictException(ALREADY_REGISTERED);
        }
    }

    /**
     * Email dipakai akun lain, atau tercantum di ADMIN_EMAILS dan belum menjadi milik akun ini. Email tidak
     * diverifikasi, jadi alamat admin tidak boleh bisa diklaim lewat pendaftaran atau ganti email; akun admin
     * harus terdaftar sebelum emailnya dimasukkan ke ADMIN_EMAILS.
     */
    private boolean emailTakenOrReserved(String email, Integer ownUserId) {
        String normalized = email == null ? "" : email.trim();
        Optional<UserEntity> owner = userRepository.findByEmail(normalized);
        if (owner.isPresent()) {
            return !Objects.equals(owner.get().getUserId(), ownUserId);
        }
        return adminRoleSynchronizer.isAdminEmail(normalized);
    }

    // ---------------------------------------------------------------- Lupa password

    // Respons selalu sama, apa pun yang terjadi: email tak dikenal, WhatsApp gagal, atau batas tercapai.
    public Map<String, String> forgetPassword(ForgetPasswordDTO request) {
        String subject = emailKey(request.getEmail());
        try {
            Optional<UserEntity> user = userRepository.findByEmail(request.getEmail().trim());
            if (user.isPresent()) {
                sendPasswordResetCode(user.get(), subject);
            } else {
                // Email tak dikenal mendapat kode tiruan agar jeda dan batas per subjek identik.
                otpService.issueDecoy(OtpPurpose.PASSWORD_RESET, subject);
            }
        } catch (TooManyRequestsException e) {
            // Jeda atau batas per subjek tercapai: tidak ada yang dikirim.
        }
        return Map.of("message", FORGET_PASSWORD_MESSAGE);
    }

    private void sendPasswordResetCode(UserEntity user, String subject) {
        try {
            sendOtp(OtpPurpose.PASSWORD_RESET, subject, String.valueOf(user.getUserId()), user.getPhoneNumber());
        } catch (BusinessRuleException | IllegalArgumentException e) {
            log.warn("Kode reset password untuk user {} tidak terkirim: {}", user.getUserId(), e.getMessage());
            otpService.issueDecoy(OtpPurpose.PASSWORD_RESET, subject);
        }
    }

    public Map<String, String> verifyResetOtp(VerifyResetOtpDTO request) {
        String subject = emailKey(request.getEmail());
        String userId = otpService.verify(OtpPurpose.PASSWORD_RESET, subject, request.getOtp())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE));
        return Map.of("resetToken", otpService.issueToken(OtpPurpose.RESET_TOKEN, subject, userId));
    }

    @Transactional
    public Map<String, String> resetPassword(ResetPasswordDTO request) {
        OtpEntity token = otpService.consumeToken(OtpPurpose.RESET_TOKEN, request.getResetToken())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_RESET_TOKEN));
        UserEntity user = userRepository.findByUserId(Integer.valueOf(token.getPayload()))
                .orElseThrow(() -> new IllegalArgumentException(INVALID_RESET_TOKEN));

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setLogin(false);
        // Semua sesi dicabut, termasuk access token yang mungkin sudah dicuri.
        revokeSessions(user);

        log.info("Password direset untuk user {}", user.getUserId());
        return Map.of("message", "Password berhasil diubah. Silakan login dengan password baru.");
    }

    // ---------------------------------------------------------------- Registrasi

    /**
     * Mengirim OTP lalu menyimpan pendaftaran sebagai token registrasi. Akun dibuat setelah OTP
     * diverifikasi. Jika WhatsApp gagal, tidak ada token yang dibuat.
     */
    public Map<String, String> startRegistration(String name, String email, String passwordHash, String phoneNumber) {
        PendingRegistration pending = new PendingRegistration(null, name, email, passwordHash, phoneNumber);
        String subject = emailKey(email);
        String payload = toJson(pending);
        sendOtp(OtpPurpose.REGISTRATION, subject, payload, phoneNumber);
        String registrationToken = otpService.issueToken(OtpPurpose.REGISTRATION_TOKEN, subject, payload);

        Map<String, String> response = new LinkedHashMap<>();
        response.put("message", "Kode verifikasi telah dikirim ke nomor WhatsApp Anda.");
        response.put("status", "verification_sent");
        response.put("email", email);
        response.put("registrationToken", registrationToken);
        return response;
    }

    /** Untuk akun lama yang belum terverifikasi; hanya dipanggil setelah password terbukti benar saat login. */
    @Transactional
    public String startExistingUserVerification(UserEntity user) {
        PendingRegistration pending = new PendingRegistration(
                user.getUserId(), user.getName(), user.getEmail(), null, user.getPhoneNumber());
        return otpService.issueToken(OtpPurpose.REGISTRATION_TOKEN, emailKey(user.getEmail()), toJson(pending));
    }

    public Map<String, String> verifyRegistrationOTP(String email, String verificationCode) {
        String subject = emailKey(email);
        PendingRegistration pending = otpService.verify(OtpPurpose.REGISTRATION, subject, verificationCode)
                .map(this::pendingFromJson)
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE));

        UserEntity saved = transactionTemplate.execute(status -> activateRegistration(pending, subject));
        log.info("Registrasi terverifikasi untuk user {}", saved.getUserId());
        return Map.of("message", "Verifikasi berhasil! Akun Anda telah aktif.");
    }

    private UserEntity activateRegistration(PendingRegistration pending, String subject) {
        UserEntity user = pending.userId() == null ? newUser(pending) : unverifiedUser(pending.userId());
        ensureEmailAndPhoneAvailable(pending.email(), pending.phoneNumber(), user.getUserId());
        user.setEmail(pending.email());
        user.setPhoneNumber(pending.phoneNumber());
        user.setVerified(true);
        UserEntity saved = userRepository.save(user);
        otpService.invalidate(OtpPurpose.REGISTRATION_TOKEN, subject);
        return saved;
    }

    public Map<String, String> resendRegistrationOTP(String email, String registrationToken) {
        OtpEntity token = requireRegistrationToken(email, registrationToken);
        PendingRegistration pending = pendingFromJson(token.getPayload());
        sendOtp(OtpPurpose.REGISTRATION, token.getSubject(), token.getPayload(), pending.phoneNumber());
        return Map.of(
                "message", "Kode verifikasi baru telah dikirim ke nomor WhatsApp Anda.",
                "maskedPhone", maskPhone(pending.phoneNumber()));
    }

    public Map<String, String> getRegistrationInfo(String email, String registrationToken) {
        PendingRegistration pending = pendingFromJson(requireRegistrationToken(email, registrationToken).getPayload());
        Map<String, String> response = new LinkedHashMap<>();
        response.put("email", pending.email());
        response.put("name", pending.name());
        response.put("maskedPhone", maskPhone(pending.phoneNumber()));
        return response;
    }

    public Map<String, String> updatePhoneRegistration(String email, String registrationToken, String newPhoneNumber) {
        OtpEntity token = requireRegistrationToken(email, registrationToken);
        PendingRegistration pending = pendingFromJson(token.getPayload());
        String phoneNumber = normalizePhoneNumber(newPhoneNumber);
        if (userRepository.findByPhoneNumber(phoneNumber)
                .filter(user -> !Objects.equals(user.getUserId(), pending.userId())).isPresent()) {
            throw new ConflictException("Nomor telepon sudah terdaftar.");
        }

        // Kirim dulu; token diperbarui hanya setelah kode benar-benar terkirim ke nomor baru.
        String payload = toJson(pending.withPhoneNumber(phoneNumber));
        sendOtp(OtpPurpose.REGISTRATION, token.getSubject(), payload, phoneNumber);
        otpService.updateToken(token, token.getSubject(), payload);
        return Map.of(
                "message", "Nomor telepon diperbarui. Kode verifikasi baru telah dikirim ke nomor tersebut.",
                "maskedPhone", maskPhone(phoneNumber));
    }

    public Map<String, String> updateEmailRegistration(String oldEmail, String newEmail, String registrationToken) {
        OtpEntity token = requireRegistrationToken(oldEmail, registrationToken);
        PendingRegistration pending = pendingFromJson(token.getPayload());
        String email = newEmail.trim();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException("Format email tidak valid");
        }
        if (emailTakenOrReserved(email, pending.userId())) {
            throw new ConflictException("Email sudah terdaftar.");
        }
        // Jeda dan batas subjek lama tetap berlaku; subjek baru diperiksa lagi saat kode diterbitkan.
        String oldSubject = token.getSubject();
        otpService.assertResendAllowed(OtpPurpose.REGISTRATION, oldSubject);

        String newSubject = emailKey(email);
        String payload = toJson(pending.withEmail(email));
        // Kode selalu ke nomor yang tersimpan di pendaftaran, bukan nomor dari request.
        sendOtp(OtpPurpose.REGISTRATION, newSubject, payload, pending.phoneNumber());
        transactionTemplate.executeWithoutResult(status -> {
            otpService.updateToken(token, newSubject, payload);
            // Subjek sama (hanya beda huruf besar/kecil): kode yang baru dikirim tidak boleh ikut dibatalkan.
            if (!oldSubject.equals(newSubject)) {
                otpService.invalidate(OtpPurpose.REGISTRATION, oldSubject);
            }
        });
        return Map.of(
                "message", "Email diperbarui. Kode verifikasi telah dikirim ke nomor WhatsApp Anda.",
                "email", email);
    }

    private OtpEntity requireRegistrationToken(String email, String registrationToken) {
        return otpService.findToken(OtpPurpose.REGISTRATION_TOKEN, registrationToken)
                .filter(token -> token.getSubject().equals(emailKey(email)))
                .orElseThrow(() -> new ForbiddenException(
                        "Sesi pendaftaran tidak valid atau sudah kedaluwarsa. Silakan daftar atau login ulang."));
    }

    private UserEntity newUser(PendingRegistration pending) {
        UserEntity user = new UserEntity();
        user.setName(pending.name());
        user.setPassword(pending.passwordHash());
        user.addRole(UserRole.USER);
        user.setRegisteredDate(LocalDateTime.now());
        user.setProfilePicture("");
        return user;
    }

    private UserEntity unverifiedUser(Integer userId) {
        UserEntity user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Akun tidak ditemukan"));
        if (user.isVerified()) {
            throw new ConflictException("Akun sudah terverifikasi. Silakan login.");
        }
        return user;
    }

    private String toJson(PendingRegistration pending) {
        try {
            return objectMapper.writeValueAsString(pending);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Data pendaftaran tidak dapat disimpan", e);
        }
    }

    private PendingRegistration pendingFromJson(String payload) {
        try {
            return objectMapper.readValue(payload, PendingRegistration.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Data pendaftaran rusak", e);
        }
    }

    @Transactional
    public Map<String, String> updateProfileImage(String imageUrl) {
        UserEntity user = getCurrentUser();
        String oldImageUrl = user.getProfilePicture();

        imageReferenceService.requireClientUrl(
                imageUrl, ImageUploadService.ImageType.PROFILE, oldImageUrl, "URL gambar profil tidak valid");

        // Update URL gambar profil di database
        user.setProfilePicture(imageUrl);
        userRepository.save(user);

        // File lama milik user ini dihapus hanya setelah perubahan tersimpan
        if (oldImageUrl != null && !oldImageUrl.equals(imageUrl)) {
            imageUploadService.deleteAfterCommit(List.of(oldImageUrl));
        }

        log.debug("Foto profil user {} diperbarui", user.getUserId());

        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Gambar profil berhasil diupdate");
        response.put("imageUrl", imageUrl);

        return response;
    }

    // ---------------------------------------------------------------- OTP perubahan profil

    /** Data sensitif yang hanya bisa diubah lewat OTP. */
    private enum ProfileChange {
        PHONE, EMAIL, PASSWORD
    }

    /**
     * Memeriksa password saat ini dan data baru, lalu mengirim OTP. Untuk PHONE kode dikirim ke nomor
     * baru (bukti kepemilikan); untuk EMAIL dan PASSWORD ke nomor yang terdaftar. Nomor atau email baru
     * disimpan sebagai payload kode, jadi yang diterapkan saat verifikasi adalah nilai yang diminta di sini.
     */
    public Map<String, String> requestProfileOTP(ProfileOTPRequestDTO request) {
        UserEntity user = getCurrentUser();
        ProfileChange change = profileChange(request.getChangeType());
        if (!StringUtils.hasText(request.getCurrentPassword())
                || !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new IllegalArgumentException("Password saat ini tidak valid");
        }

        String targetPhoneNumber = user.getPhoneNumber();
        String payload = null;
        switch (change) {
            case PHONE -> {
                if (!StringUtils.hasText(request.getNewPhoneNumber())) {
                    throw new IllegalArgumentException("Nomor telepon baru wajib diisi");
                }
                String phoneNumber = normalizePhoneNumber(request.getNewPhoneNumber());
                if (phoneNumber.equals(user.getPhoneNumber())) {
                    throw new IllegalArgumentException("Nomor telepon baru sama dengan nomor saat ini");
                }
                ensurePhoneAvailable(phoneNumber, user.getUserId());
                targetPhoneNumber = phoneNumber;
                payload = phoneNumber;
            }
            case EMAIL -> {
                String email = request.getNewEmail() == null ? "" : request.getNewEmail().trim();
                if (!EMAIL_PATTERN.matcher(email).matches()) {
                    throw new IllegalArgumentException("Format email tidak valid");
                }
                if (email.equalsIgnoreCase(user.getEmail())) {
                    throw new IllegalArgumentException("Email baru sama dengan email saat ini");
                }
                ensureEmailAvailable(email, user.getUserId());
                payload = email;
            }
            case PASSWORD -> {
                // Password baru dikirim saat verifikasi; kode ke nomor yang terdaftar.
            }
        }

        sendOtp(OtpPurpose.PROFILE_CHANGE, profileSubject(user, change), payload, targetPhoneNumber);
        log.info("OTP perubahan profil ({}) dikirim untuk user {} ke {}",
                change, user.getUserId(), maskPhone(targetPhoneNumber));
        return Map.of(
                "message", "Kode verifikasi telah dikirim ke WhatsApp Anda.",
                "maskedPhone", maskPhone(targetPhoneNumber));
    }

    /**
     * Menerapkan perubahan setelah kode cocok, lalu mencabut semua sesi user. Data dari request diperiksa
     * sebelum kode dipakai, sehingga input yang salah tidak menghabiskan kode.
     */
    public UserEntity verifyProfileOTP(ProfileOTPVerifyDTO request) {
        UserEntity user = getCurrentUser();
        ProfileChange change = profileChange(request.getChangeType());
        String newPassword = change == ProfileChange.PASSWORD ? validatedNewPassword(request.getUpdateData()) : null;

        // Payload: nomor atau email baru dari permintaan kode (kosong untuk PASSWORD).
        String payload = otpService.verify(OtpPurpose.PROFILE_CHANGE, profileSubject(user, change),
                        request.getVerificationCode())
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE));

        // BCrypt (mahal) hanya setelah kode terbukti benar, dan di luar transaksi.
        String newPasswordHash = newPassword == null ? null : passwordEncoder.encode(newPassword);
        return transactionTemplate.execute(
                status -> applyProfileChange(user.getUserId(), change, payload, newPasswordHash));
    }

    /** Memeriksa format password baru tanpa hashing; mengembalikan password mentah. */
    private static String validatedNewPassword(ProfileOTPVerifyDTO.UpdateData updateData) {
        if (updateData == null || !StringUtils.hasText(updateData.getNewPassword())) {
            throw new IllegalArgumentException("Password baru wajib diisi");
        }
        if (!updateData.getNewPassword().equals(updateData.getConfirmPassword())) {
            throw new IllegalArgumentException("Password baru dan konfirmasi password tidak cocok");
        }
        return updateData.getNewPassword();
    }

    private UserEntity applyProfileChange(Integer userId, ProfileChange change, String payload,
                                          String newPasswordHash) {
        UserEntity user = userRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Akun tidak ditemukan"));
        if (change != ProfileChange.PASSWORD && !StringUtils.hasText(payload)) {
            throw new IllegalArgumentException(INVALID_CODE);
        }
        switch (change) {
            case PHONE -> {
                // Diperiksa lagi: nomor bisa saja dipakai akun lain sejak kode diminta.
                ensurePhoneAvailable(payload, userId);
                user.setPhoneNumber(payload);
            }
            case EMAIL -> {
                ensureEmailAvailable(payload, userId);
                user.setEmail(payload);
            }
            case PASSWORD -> user.setPassword(newPasswordHash);
        }
        // Sesi lain (mis. sesi yang dicuri) dicabut; perangkat ini mendapat sesi baru dari controller.
        revokeSessions(user);
        log.info("Profil user {} diperbarui lewat OTP ({})", userId, change);
        return user;
    }

    private void ensurePhoneAvailable(String phoneNumber, Integer ownUserId) {
        if (userRepository.findByPhoneNumber(phoneNumber)
                .filter(other -> !Objects.equals(other.getUserId(), ownUserId)).isPresent()) {
            throw new ConflictException("Nomor telepon sudah digunakan oleh pengguna lain");
        }
    }

    private void ensureEmailAvailable(String email, Integer ownUserId) {
        if (emailTakenOrReserved(email, ownUserId)) {
            throw new ConflictException("Email sudah digunakan oleh pengguna lain");
        }
    }

    private static ProfileChange profileChange(String changeType) {
        for (ProfileChange change : ProfileChange.values()) {
            if (change.name().equalsIgnoreCase(changeType == null ? null : changeType.trim())) {
                return change;
            }
        }
        throw new IllegalArgumentException("Jenis perubahan tidak valid. Gunakan PHONE, EMAIL, atau PASSWORD");
    }

    private static String profileSubject(UserEntity user, ProfileChange change) {
        return user.getUserId() + ":" + change.name();
    }

    // ---------------------------------------------------------------- Bantuan OTP

    private void sendOtp(OtpPurpose purpose, String subject, String payload, String phoneNumber) {
        otpService.issue(purpose, subject, payload, normalizePhoneNumber(phoneNumber));
    }

    private static String emailKey(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
