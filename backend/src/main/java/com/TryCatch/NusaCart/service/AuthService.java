package com.TryCatch.NusaCart.service;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.TryCatch.NusaCart.dto.AuthResponseDTO;
import com.TryCatch.NusaCart.dto.SellerRegisterDTO;

import com.TryCatch.NusaCart.dto.UserLoginDTO;
import com.TryCatch.NusaCart.dto.UserRegisterDTO;
import com.TryCatch.NusaCart.dto.UserBasicDTO;
import com.TryCatch.NusaCart.entity.RefreshTokenEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.RefreshTokenRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.security.JwtUtil;

import com.TryCatch.NusaCart.security.AdminRoleSynchronizer;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

@Service
@Slf4j
public class AuthService {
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
        
        Optional<UserEntity> userOpt = userRepository.findByEmail(request.getEmail());
        
        // Check if user exists and password matches
        if (!userOpt.isPresent() || !passwordEncoder.matches(request.getPassword(), userOpt.get().getPassword())) {
            throw new IllegalArgumentException("Email/Password salah");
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
            
            return response;
        }

        adminRoleSynchronizer.sync(user);

        // Always delete any existing refresh token for this user (regardless of login status)
        refreshTokenRepository.deleteByUser(user);
        refreshTokenRepository.flush(); 
        log.info("Existing refresh tokens deleted for user: {}", user.getEmail());

        // Update user login status
        user.setLogin(true);
        user.setLastLogin(LocalDateTime.now());
        UserEntity currentUser = userRepository.save(user);

        // Generate new access token
        String access_token = jwtUtil.generateToken(currentUser);
        
        // Generate new refresh token
        String refresh_token = jwtUtil.generateRefreshToken(currentUser);
        
        // Get token expiration time
        Date expDate = new Date(System.currentTimeMillis() + jwtUtil.getExpirationTime());
        LocalDateTime expires_in = LocalDateTime.ofInstant(expDate.toInstant(), ZoneId.systemDefault());

        // Create response with both tokens using the new constructor
        AuthResponseDTO response = new AuthResponseDTO(access_token, refresh_token, expires_in, new UserBasicDTO(currentUser), "Login berhasil");
        
        log.info("User {} berhasil login dengan token baru", user.getEmail());
        
        return response;
    }

    @Transactional
    public Map<String, String> logout() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated() || authentication.getPrincipal().equals("anonymousUser")) {
            log.error("Logout gagal: user tidak terautentikasi");
            throw new AuthenticationCredentialsNotFoundException("User sedang tidak login");
        }
        
        UserEntity user = (UserEntity) authentication.getPrincipal();
        String email = user.getEmail();
        log.info("Logout attempt for email: {}", email);
        
        UserEntity currentUser = userRepository.findByEmail(email)
            .orElseThrow(() -> new EntityNotFoundException("User dengan email " + email + " tidak ditemukan"));
            
        currentUser.setLogin(false);
        userRepository.save(currentUser);
        log.info("User {} logged out successfully", email);

        // Delete any existing refresh token for this user
        refreshTokenRepository.deleteByUser(currentUser);
        refreshTokenRepository.flush(); // Tambahkan ini untuk memastikan DELETE dieksekusi
        
        SecurityContextHolder.clearContext();
        
        Map<String, String> responseMap = new HashMap<>();
        responseMap.put("status", "success");
        responseMap.put("message", "Logout berhasil");
        return responseMap;
    }

    /**
     * Normalisasi nomor telepon Indonesia ke format internasional
     * Menggunakan logic yang sama dengan UserService
     */
    private String normalizePhoneNumber(String phoneNumber) {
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
        
        log.debug("Phone number normalized from {} to {}", phoneNumber, cleaned);
        return cleaned;
    }

    @Transactional
    public Map<String, String> register(UserRegisterDTO request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email " + request.getEmail() + " sudah terdaftar");
        }

        // Normalize phone number before creating user
        String normalizedPhoneNumber;
        try {
            normalizedPhoneNumber = normalizePhoneNumber(request.getPhoneNumber());
        } catch (IllegalArgumentException e) {
            log.error("Phone number normalization failed during registration: {}", e.getMessage());
            throw new IllegalArgumentException("Format nomor telepon tidak valid: " + e.getMessage());
        }
        
        // Check if phone number already exists
        if (userRepository.existsByPhoneNumber(normalizedPhoneNumber)) {
            throw new IllegalArgumentException("Nomor telepon " + request.getPhoneNumber() + " sudah terdaftar");
        }

        UserEntity user = new UserEntity();
        user.setEmail(request.getEmail());
        user.setName(request.getName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.addRole(UserRole.USER);
        user.setRegisteredDate(LocalDateTime.now());
        user.setProfilePicture("");
        user.setPhoneNumber(normalizedPhoneNumber); // Use normalized phone number
        user.setVerified(false);
        
        // Tidak langsung save ke database, tapi kirim OTP dulu
        return userService.sendRegistrationOTP(user);
    }
    
    public Map<String, String> verifyRegistration(String email, Integer verificationCode) {
        return userService.verifyRegistrationOTP(email, verificationCode);
    }
    
    public Map<String, String> resendRegistrationOTP(String email) {
        return userService.resendRegistrationOTP(email);
    }
    
    public Map<String, String> updatePhoneRegistration(String email, String phoneNumber) {
        return userService.updatePhoneRegistration(email, phoneNumber);
    }
    
    public Map<String, String> updateEmailRegistration(String oldEmail, String newEmail, String phoneNumber) {
        return userService.updateEmailRegistration(oldEmail, newEmail, phoneNumber);
    }
    
    public Map<String, String> getRegistrationInfo(String email) {
        return userService.getRegistrationInfo(email);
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

    @Transactional
    public AuthResponseDTO refreshToken(String refreshToken) {
        log.info("Processing refresh token request");
        
        // Validate refresh token
        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new IllegalArgumentException("Refresh token tidak valid atau sudah kadaluarsa");
        }
        
        try {
            // Get user from refresh token
            Optional<RefreshTokenEntity> tokenEntityOpt = refreshTokenRepository.findByToken(refreshToken);
            if (!tokenEntityOpt.isPresent()) {
                throw new IllegalArgumentException("Refresh token tidak valid atau sudah tidak berlaku");
            }
            
            RefreshTokenEntity oldTokenEntity = tokenEntityOpt.get();
            UserEntity user = oldTokenEntity.getUser();
            if (user == null) {
                throw new EntityNotFoundException("User tidak ditemukan untuk refresh token ini");
            }

            // Invalidate (delete) the old refresh token
            refreshTokenRepository.delete(oldTokenEntity);
            refreshTokenRepository.flush(); // Tambahkan ini untuk memastikan DELETE dieksekusi
            log.info("Old refresh token invalidated and flushed for user: {}", user.getEmail());
            
            // Generate new access token
            String newAccessToken = jwtUtil.generateToken(user);

            // Generate NEW refresh token (ini juga akan menyimpan ke DB)
            String newRefreshTokenString = jwtUtil.generateRefreshToken(user); 
            log.info("New refresh token generated for user: {}", user.getEmail());
            
            // Calculate expiration for the new access token
            Date expDate = new Date(System.currentTimeMillis() + jwtUtil.getExpirationTime());
            LocalDateTime expiresIn = LocalDateTime.ofInstant(expDate.toInstant(), ZoneId.systemDefault());
            
            log.info("Access token refreshed for user: {}", user.getEmail());
            
            // Return response with new access token and NEW refresh token
            return new AuthResponseDTO(newAccessToken, newRefreshTokenString, expiresIn, new UserBasicDTO(user), "Token berhasil diperbaharui");
            
        } catch (IllegalArgumentException | EntityNotFoundException e) {
            // Re-throw specific exceptions to be handled by GlobalExceptionHandler
            throw e;
        } catch (Exception e) {
            log.error("Error refreshing token: {}", e.getMessage());
            throw new RuntimeException("Error saat memperbaharui token: " + e.getMessage());
        }
    }
}
