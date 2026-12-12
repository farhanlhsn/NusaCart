package com.TryCatch.NusaCart.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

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
    private static final Set<String> PROFILE_CHANGE_TYPES = Set.of("phone", "password", "both");

    @Autowired
    UserRepository userRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    ImageUploadService imageUploadService;

    @Autowired
    OtpService otpService;

    @Autowired
    RefreshTokenRepository refreshTokenRepository;

    @Autowired
    ObjectMapper objectMapper;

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
            log.info("Getting fresh data for user: {} with roles: {}", user.getEmail(), user.getRoles());

            return userRepository.findByUserId(user.getUserId())
                .orElseThrow(() -> {
                    log.error("User not found in database: {}", user.getUserId());
                    return new RuntimeException("User not found");
                });
        }
        log.error("User not authenticated or principal is not UserEntity");
        throw new RuntimeException("User not authenticated");
    }

    @Transactional
    public UserEntity updateUserProfile(UserUpdateDTO request) {
        UserEntity user = getCurrentUser();
        log.info("Updating profile for user: {}", user.getEmail());

        // Validasi email jika berubah
        if (!user.getEmail().equals(request.getEmail())) {
            Optional<UserEntity> existingUser = userRepository.findByEmail(request.getEmail());
            if (existingUser.isPresent() && !existingUser.get().getUserId().equals(user.getUserId())) {
                throw new IllegalArgumentException("Email sudah digunakan oleh pengguna lain");
            }
        }

        // Update basic info
        user.setName(request.getName());
        user.setEmail(request.getEmail());

        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isEmpty()) {
            // Normalize phone number
            String normalizedPhoneNumber;
            try {
                normalizedPhoneNumber = normalizePhoneNumber(request.getPhoneNumber());
            } catch (IllegalArgumentException e) {
                log.error("Phone number normalization failed during profile update: {}", e.getMessage());
                throw new IllegalArgumentException("Format nomor telepon tidak valid: " + e.getMessage());
            }

            // Check if phone number is different from current and already exists
            if (!normalizedPhoneNumber.equals(user.getPhoneNumber())) {
                if (userRepository.existsByPhoneNumber(normalizedPhoneNumber)) {
                    throw new IllegalArgumentException("Nomor telepon sudah digunakan oleh pengguna lain");
                }
            }

            user.setPhoneNumber(normalizedPhoneNumber);
        }

        // Handle password change if provided
        if (request.getNewPassword() != null && !request.getNewPassword().isEmpty()) {
            if (request.getCurrentPassword() == null || request.getCurrentPassword().isEmpty()) {
                throw new IllegalArgumentException("Password saat ini diperlukan untuk mengubah password");
            }

            if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new IllegalArgumentException("Password saat ini tidak valid");
            }

            if (!request.getNewPassword().equals(request.getConfirmPassword())) {
                throw new IllegalArgumentException("Password baru dan konfirmasi password tidak cocok");
            }

            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
            log.info("Password updated for user: {}", user.getEmail());
        }

        UserEntity updatedUser = userRepository.save(user);
        log.info("Profile updated successfully for user: {}", updatedUser.getEmail());

        return updatedUser;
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

    /** Melempar 409 dengan pesan generik jika email atau nomor dipakai akun lain. */
    public void ensureEmailAndPhoneAvailable(String email, String phoneNumber, Integer ownUserId) {
        boolean emailTaken = userRepository.findByEmail(email)
                .filter(user -> !Objects.equals(user.getUserId(), ownUserId)).isPresent();
        boolean phoneTaken = userRepository.findByPhoneNumber(phoneNumber)
                .filter(user -> !Objects.equals(user.getUserId(), ownUserId)).isPresent();
        if (emailTaken || phoneTaken) {
            throw new ConflictException(ALREADY_REGISTERED);
        }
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
        // Cabut sesi yang sedang berjalan, sama seperti logout.
        user.setLogin(false);
        userRepository.save(user);
        refreshTokenRepository.deleteByUser(user);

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
        if (userRepository.findByEmail(email)
                .filter(user -> !Objects.equals(user.getUserId(), pending.userId())).isPresent()) {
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
            otpService.invalidate(OtpPurpose.REGISTRATION, oldSubject);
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

        // Update URL gambar profil di database
        user.setProfilePicture(imageUrl);
        userRepository.save(user);

        log.info("Profile image updated for user: {} from {} to {}", user.getEmail(), oldImageUrl, imageUrl);

        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Gambar profil berhasil diupdate");
        response.put("imageUrl", imageUrl);
        response.put("oldImageUrl", oldImageUrl);

        return response;
    }

    // ---------------------------------------------------------------- OTP perubahan profil

    public void requestProfileOTP(ProfileOTPRequestDTO request) {
        UserEntity user = getCurrentUser();
        String changeType = request.getChangeType();
        if (!PROFILE_CHANGE_TYPES.contains(changeType)) {
            throw new IllegalArgumentException("Jenis perubahan tidak valid. Gunakan 'phone', 'password', atau 'both'");
        }

        // Untuk perubahan nomor, kode dikirim ke nomor baru sebagai bukti kepemilikan.
        String targetPhoneNumber = user.getPhoneNumber();
        String newPhoneNumber = null;
        if (changesPhone(changeType)) {
            if (request.getNewPhoneNumber() == null || request.getNewPhoneNumber().trim().isEmpty()) {
                throw new IllegalArgumentException("Nomor telepon baru wajib diisi");
            }
            newPhoneNumber = normalizePhoneNumber(request.getNewPhoneNumber());
            if (!newPhoneNumber.equals(user.getPhoneNumber()) && userRepository.existsByPhoneNumber(newPhoneNumber)) {
                throw new ConflictException("Nomor telepon sudah digunakan oleh pengguna lain");
            }
            targetPhoneNumber = newPhoneNumber;
        }

        sendOtp(OtpPurpose.PROFILE_CHANGE, profileSubject(user, changeType), newPhoneNumber, targetPhoneNumber);
        log.info("OTP perubahan profil ({}) dikirim untuk user {} ke {}",
                changeType, user.getUserId(), maskPhone(targetPhoneNumber));
    }

    public UserEntity verifyProfileOTP(ProfileOTPVerifyDTO request) {
        UserEntity user = getCurrentUser();
        String changeType = request.getChangeType();
        Integer verificationCode = request.getVerificationCode();
        String code = verificationCode == null ? null : String.format("%06d", verificationCode);

        // Payload berisi nomor baru (kosong untuk perubahan password).
        String newPhoneNumber = otpService.verify(OtpPurpose.PROFILE_CHANGE, profileSubject(user, changeType), code)
                .orElseThrow(() -> new IllegalArgumentException(INVALID_CODE));

        return transactionTemplate.execute(
                status -> applyProfileChange(user, changeType, newPhoneNumber, request.getUpdateData()));
    }

    private UserEntity applyProfileChange(UserEntity user, String changeType, String newPhoneNumber,
                                          UserUpdateDTO updateData) {
        // Validate email if changed
        if (!user.getEmail().equals(updateData.getEmail())) {
            Optional<UserEntity> existingUser = userRepository.findByEmail(updateData.getEmail());
            if (existingUser.isPresent() && !existingUser.get().getUserId().equals(user.getUserId())) {
                throw new IllegalArgumentException("Email sudah digunakan oleh pengguna lain");
            }
        }

        // Update basic info
        user.setName(updateData.getName());
        user.setEmail(updateData.getEmail());

        if (changesPhone(changeType) && !newPhoneNumber.isEmpty()) {
            user.setPhoneNumber(newPhoneNumber);
            log.info("Nomor telepon user {} diperbarui ke {}", user.getUserId(), maskPhone(newPhoneNumber));
        }

        if (changesPassword(changeType) && updateData.getNewPassword() != null && !updateData.getNewPassword().isEmpty()) {
            if (updateData.getCurrentPassword() == null || updateData.getCurrentPassword().isEmpty()) {
                throw new IllegalArgumentException("Password saat ini diperlukan untuk mengubah password");
            }
            if (!passwordEncoder.matches(updateData.getCurrentPassword(), user.getPassword())) {
                throw new IllegalArgumentException("Password saat ini tidak valid");
            }
            if (!updateData.getNewPassword().equals(updateData.getConfirmPassword())) {
                throw new IllegalArgumentException("Password baru dan konfirmasi password tidak cocok");
            }
            user.setPassword(passwordEncoder.encode(updateData.getNewPassword()));
            log.info("Password updated for user: {}", user.getEmail());
        }

        UserEntity updatedUser = userRepository.save(user);
        log.info("Profile updated successfully for user: {} with change type: {}", updatedUser.getEmail(), changeType);
        return updatedUser;
    }

    private static String profileSubject(UserEntity user, String changeType) {
        return user.getUserId() + ":" + changeType;
    }

    private static boolean changesPhone(String changeType) {
        return "phone".equals(changeType) || "both".equals(changeType);
    }

    private static boolean changesPassword(String changeType) {
        return "password".equals(changeType) || "both".equals(changeType);
    }

    // ---------------------------------------------------------------- Bantuan OTP

    private void sendOtp(OtpPurpose purpose, String subject, String payload, String phoneNumber) {
        otpService.issue(purpose, subject, payload, normalizePhoneNumber(phoneNumber));
    }

    private static String emailKey(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
