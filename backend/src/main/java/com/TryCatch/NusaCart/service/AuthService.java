package com.TryCatch.NusaCart.service;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.TryCatch.NusaCart.dto.AuthResponseDTO;
import com.TryCatch.NusaCart.dto.SellerRegisterDTO;

import com.TryCatch.NusaCart.dto.UserLoginDTO;
import com.TryCatch.NusaCart.dto.UserRegisterDTO;
import com.TryCatch.NusaCart.dto.UserBasicDTO;
import com.TryCatch.NusaCart.entity.RefreshTokenEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.RefreshTokenRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.security.JwtUtil;

import com.TryCatch.NusaCart.security.AdminRoleSynchronizer;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;

@Service
@Slf4j
public class AuthService {
    /** Masa tenggang setelah rotasi: refresh token lama yang datang bersamaan tidak dianggap dicuri. */
    static final Duration ROTATION_GRACE = Duration.ofSeconds(30);

    @Autowired
    UserRepository userRepository;
    
    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private TokoRepository tokoRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;
    
    @Autowired
    private UserService userService;

    @Autowired
    private AdminRoleSynchronizer adminRoleSynchronizer;

    public AuthService(UserRepository userRepository, 
                      PasswordEncoder passwordEncoder, 
                      JwtUtil jwtUtil,
                      TokoRepository tokoRepository, 
                      RefreshTokenRepository refreshTokenRepository,
                      UserService userService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.tokoRepository = tokoRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userService = userService;
    }


    @Transactional
    public AuthResponseDTO login(UserLoginDTO request) {
        
        log.info("Login attempt for email: {}", request.getEmail());
        
        // Baris user dikunci sampai login selesai: reset password atau perubahan profil yang berjalan
        // bersamaan menunggu, dan login yang mulai sesudahnya membaca hash password yang baru.
        Optional<UserEntity> userOpt = userRepository.findByEmailForUpdate(request.getEmail());
        
        // Pesan sama untuk email tak dikenal maupun password salah
        if (!userOpt.isPresent() || !passwordEncoder.matches(request.getPassword(), userOpt.get().getPassword())) {
            throw new BadCredentialsException("Email atau password salah");
        }
        
        UserEntity user = userOpt.get();

        // Check if user is verified
        if (!user.isVerified()) {
            // For unverified users, return user data without setting login status or generating tokens
            log.info("User {} attempted login but is not verified", user.getEmail());
            
            // Create response with user data but no tokens - this allows frontend to redirect to verification
            AuthResponseDTO response = new AuthResponseDTO(
                null, // no access token
                null, // no refresh token  
                null, // no expiration
                new UserBasicDTO(user), 
                "Login berhasil, namun akun belum diverifikasi"
            );
            // Token registrasi untuk halaman verifikasi, hanya setelah password terbukti benar
            response.setRegistrationToken(userService.startExistingUserVerification(user));
            
            return response;
        }

        adminRoleSynchronizer.sync(user);
        user.setLogin(true);
        user.setLastLogin(LocalDateTime.now());

        // Satu sesi aktif per akun: sesi lama (access dan refresh token) dicabut di startSession.
        SessionTokens session = startSession(user);
        log.info("User {} berhasil login", user.getUserId());
        return new AuthResponseDTO(session.accessToken(), session.refreshToken(), session.accessExpiresAt(),
                new UserBasicDTO(user), "Login berhasil");
    }

    /** Token sesi baru; hanya dipakai untuk ditulis ke cookie, tidak pernah dikembalikan di body. */
    public record SessionTokens(String accessToken, String refreshToken, LocalDateTime accessExpiresAt) {
    }

    /**
     * Mencabut semua sesi user lalu menerbitkan access token dan refresh token baru. Yang disimpan
     * hanya hash refresh token.
     */
    @Transactional
    public SessionTokens startSession(UserEntity user) {
        UserEntity current = userRepository.findById(user.getUserId())
                .orElseThrow(() -> new NotFoundException("Akun tidak ditemukan"));
        userService.revokeSessions(current);

        String accessToken = jwtUtil.generateAccessToken(current);
        String refreshToken = jwtUtil.generateRefreshToken(current);
        LocalDateTime now = LocalDateTime.now();
        refreshTokenRepository.save(RefreshTokenEntity.builder()
                .tokenHash(JwtUtil.hash(refreshToken))
                .user(current)
                .createdAt(now)
                .expiredAt(now.plus(jwtUtil.getRefreshTokenTtl()))
                .build());
        return new SessionTokens(accessToken, refreshToken, now.plus(jwtUtil.getAccessTokenTtl()));
    }

    /**
     * Mencabut sesi milik refresh token (jika masih berlaku) atau, jika tidak ada, sesi user yang
     * access token-nya masih sah. Tidak melempar error untuk token yang kosong atau tidak sah.
     */
    @Transactional
    public void logout(String refreshToken, UserEntity authenticatedUser) {
        Optional<UserEntity> owner = userWithCurrentSession(refreshToken)
                .filter(user -> refreshTokenRepository.existsByUserAndTokenHash(user, JwtUtil.hash(refreshToken)));
        if (owner.isEmpty() && authenticatedUser != null) {
            owner = userRepository.findById(authenticatedUser.getUserId());
        }
        owner.ifPresent(user -> {
            user.setLogin(false);
            userService.revokeSessions(user);
            log.info("User {} logout", user.getUserId());
        });
    }

    // Tanpa @Transactional: OTP dikirim lewat WhatsApp, yang tidak boleh terjadi di dalam transaksi DB.
    public Map<String, String> register(UserRegisterDTO request) {
        String phoneNumber = userService.normalizePhoneNumber(request.getPhoneNumber());
        // 409 generik: tidak menyebut apakah email atau nomor yang sudah dipakai
        userService.ensureEmailAndPhoneAvailable(request.getEmail(), phoneNumber, null);

        // Akun belum disimpan; dibuat setelah OTP diverifikasi
        return userService.startRegistration(
                request.getName(), request.getEmail(), passwordEncoder.encode(request.getPassword()), phoneNumber);
    }
    
    public Map<String, String> verifyRegistration(String email, String verificationCode) {
        return userService.verifyRegistrationOTP(email, verificationCode);
    }
    
    public Map<String, String> resendRegistrationOTP(String email, String registrationToken) {
        return userService.resendRegistrationOTP(email, registrationToken);
    }
    
    public Map<String, String> updatePhoneRegistration(String email, String registrationToken, String newPhoneNumber) {
        return userService.updatePhoneRegistration(email, registrationToken, newPhoneNumber);
    }
    
    public Map<String, String> updateEmailRegistration(String oldEmail, String newEmail, String registrationToken) {
        return userService.updateEmailRegistration(oldEmail, newEmail, registrationToken);
    }
    
    public Map<String, String> getRegistrationInfo(String email, String registrationToken) {
        return userService.getRegistrationInfo(email, registrationToken);
    }

    @Transactional
    public Map<String, String> registerSeller(SellerRegisterDTO request) {
        // Get current authenticated user
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            log.error("Registrasi seller gagal: user tidak terautentikasi");
            throw new AuthenticationCredentialsNotFoundException("User harus login terlebih dahulu");
        }
        
        UserEntity user = (UserEntity) authentication.getPrincipal();
        log.info("Registering seller for user: {}", user.getEmail());
        
        // Check if email toko already exists
        if (tokoRepository.existsByEmailToko(request.getEmailToko())) {
            throw new IllegalArgumentException("Email toko " + request.getEmailToko() + " sudah digunakan");
        }
        
        // Check if nama toko already exists
        if (tokoRepository.existsByNamaToko(request.getNamaToko())) {
            throw new IllegalArgumentException("Nama toko " + request.getNamaToko() + " sudah digunakan");
        }
        
        // Add SELLER role to user if they don't have it yet
        if (!user.getRoles().contains(UserRole.SELLER)) {
            user.addRole(UserRole.SELLER);
            userRepository.save(user);
            log.info("Added SELLER role to user: {}", user.getEmail());
        }
        
        // Create and save the store entity
        TokoEntity toko = new TokoEntity();
        toko.setNamaToko(request.getNamaToko());
        toko.setDeskripsiToko(request.getDescriptionToko());
        toko.setAlamatToko(request.getAlamatToko());
        toko.setSeller(user);
        toko.setNoTelpToko(request.getNoTelpToko());
        toko.setEmailToko(request.getEmailToko());
        toko.setProfilePictureToko(request.getProfilePictureTokoURL());
        
        TokoEntity savedToko = tokoRepository.save(toko);
        log.info("Store registered with ID: {}", savedToko.getIdToko());
        
        Map<String, String> response = new HashMap<>();
        response.put("message", "Pendaftaran toko " + savedToko.getNamaToko() + " berhasil");
        response.put("status", "success");
        return response;
    }

    /**
     * Merotasi refresh token: token lama diganti token baru dan access token baru diterbitkan. Kosong
     * jika token tidak sah, kedaluwarsa, atau sesinya sudah dicabut. Refresh token lama yang dipakai
     * ulang lebih dari {@link #ROTATION_GRACE} setelah rotasi terakhir dianggap bocor: semua sesi user
     * dicabut. Dalam masa tenggang itu (refresh bersamaan dari dua tab) hanya ditolak.
     */
    @Transactional
    public Optional<SessionTokens> refreshSession(String refreshToken) {
        Optional<UserEntity> owner = userWithCurrentSession(refreshToken);
        if (owner.isEmpty()) {
            return Optional.empty();
        }
        UserEntity user = owner.get();
        String newRefreshToken = jwtUtil.generateRefreshToken(user);
        LocalDateTime now = LocalDateTime.now();
        int rotated = refreshTokenRepository.rotate(user, JwtUtil.hash(refreshToken), JwtUtil.hash(newRefreshToken),
                now.plus(jwtUtil.getRefreshTokenTtl()));
        if (rotated == 1) {
            return Optional.of(new SessionTokens(jwtUtil.generateAccessToken(user), newRefreshToken,
                    now.plus(jwtUtil.getAccessTokenTtl())));
        }
        // Versi sesinya masih berlaku, tetapi bukan token yang tersimpan: token ini sudah pernah dirotasi.
        Optional<RefreshTokenEntity> stored = refreshTokenRepository.findFirstByUserOrderByExpiredAtDesc(user);
        if (stored.isEmpty()) {
            return Optional.empty();
        }
        // Rotasi selalu menyetel expiredAt = waktu rotasi + TTL, jadi waktu rotasi terakhir bisa dihitung balik.
        LocalDateTime lastRotation = stored.get().getExpiredAt().minus(jwtUtil.getRefreshTokenTtl());
        if (lastRotation.isAfter(now.minus(ROTATION_GRACE))) {
            // Dua tab me-refresh bersamaan dengan cookie yang sama: yang kalah ditolak tanpa token baru,
            // sesi pemenang tidak ikut dicabut.
            log.info("Refresh token lama user {} dipakai lagi dalam masa tenggang rotasi; ditolak tanpa mencabut sesi",
                    user.getUserId());
            return Optional.empty();
        }
        log.warn("Refresh token lama dipakai ulang untuk user {}; semua sesi dicabut", user.getUserId());
        userService.revokeSessions(user);
        return Optional.empty();
    }

    /** Menghapus refresh token kedaluwarsa agar tabel tidak menyimpan sesi mati. */
    @Scheduled(initialDelay = 1, fixedDelay = 1, timeUnit = TimeUnit.HOURS)
    @Transactional
    public void purgeExpiredRefreshTokens() {
        int removed = refreshTokenRepository.deleteExpired(LocalDateTime.now());
        log.debug("{} refresh token kedaluwarsa dihapus", removed);
    }

    /** User pemilik refresh token yang sah (tanda tangan, masa berlaku, jenis) dan versi sesinya masih berlaku. */
    private Optional<UserEntity> userWithCurrentSession(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return Optional.empty();
        }
        int userId;
        int tokenVersion;
        try {
            Claims claims = jwtUtil.parseRefreshToken(refreshToken);
            userId = JwtUtil.userIdOf(claims);
            tokenVersion = JwtUtil.tokenVersionOf(claims);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Refresh token ditolak: {}", e.getClass().getSimpleName());
            return Optional.empty();
        }
        // Dikunci: refresh/logout bersamaan untuk user yang sama berjalan satu per satu, dengan urutan
        // kunci yang sama seperti login (users lalu refresh_tokens).
        return userRepository.findByUserIdForUpdate(userId).filter(user -> user.tokenVersionOrZero() == tokenVersion);
    }
}
