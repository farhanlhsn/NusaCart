package com.TryCatch.NusaCart.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.AuthResponseDTO;
import com.TryCatch.NusaCart.dto.ForgetPasswordDTO;
import com.TryCatch.NusaCart.dto.ResetPasswordDTO;
import com.TryCatch.NusaCart.dto.UserLoginDTO;
import com.TryCatch.NusaCart.dto.UserRegisterDTO;
import com.TryCatch.NusaCart.dto.VerifyResetOtpDTO;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.security.AuthCookies;
import com.TryCatch.NusaCart.service.AuthService;
import com.TryCatch.NusaCart.service.UserService;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/auth")
@Slf4j
public class AuthController {
    
    private final AuthService authService;
    private final UserService userService;
    private final AuthCookies authCookies;
    
    public AuthController(AuthService authService, UserService userService, AuthCookies authCookies) {
        this.authService = authService;
        this.userService = userService;
        this.authCookies = authCookies;
    }

    @PostMapping(
        path = "/login",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AuthResponseDTO> login(
            @Valid @RequestBody UserLoginDTO loginDto, 
            HttpServletResponse response) {
        AuthResponseDTO authResponse = authService.login(loginDto);
        
        // Only set secure cookies if tokens are present (verified users)
        if (authResponse.getAccess_token() != null && authResponse.getRefresh_token() != null) {
            authCookies.write(response, authResponse.getAccess_token(), authResponse.getRefresh_token());
            
            // Buat response baru tanpa token di body untuk verified users
            AuthResponseDTO cookieResponse = new AuthResponseDTO(
                authResponse.getUser(), 
                authResponse.getMessage(), 
                authResponse.getExpires_in()
            );
            
            return new ResponseEntity<>(cookieResponse, HttpStatus.OK);
        } else {
            // For unverified users, return the response as-is (no tokens, no cookies)
            return new ResponseEntity<>(authResponse, HttpStatus.OK);
        }
    }
    
    @PostMapping(
        path = "/register",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody UserRegisterDTO registerDto) {
        log.debug("Permintaan registrasi untuk {}", UserService.maskEmail(registerDto.getEmail()));
        Map<String, String> response = authService.register(registerDto);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    @PostMapping(
        path = "/verify-registration",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> verifyRegistration(@RequestBody Map<String, String> request) {
        log.debug("Verifikasi registrasi untuk {}", UserService.maskEmail(request.get("email")));
        return ResponseEntity.ok(authService.verifyRegistration(
                required(request, "email"), required(request, "verificationCode")));
    }
    
    // Endpoint registrasi di bawah ini butuh registrationToken; token kosong/salah ditolak 403 oleh service.
    @PostMapping(
        path = "/resend-registration-otp",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> resendRegistrationOTP(@RequestBody Map<String, String> request) {
        log.debug("Kirim ulang OTP registrasi untuk {}", UserService.maskEmail(request.get("email")));
        return ResponseEntity.ok(authService.resendRegistrationOTP(
                required(request, "email"), request.get("registrationToken")));
    }
    
    @PostMapping(
        path = "/update-phone-registration",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> updatePhoneRegistration(@RequestBody Map<String, String> request) {
        log.debug("Ganti nomor pendaftaran untuk {}", UserService.maskEmail(request.get("email")));
        return ResponseEntity.ok(authService.updatePhoneRegistration(
                required(request, "email"), request.get("registrationToken"), required(request, "newPhoneNumber")));
    }
    
    @PostMapping(
        path = "/update-email-registration",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> updateEmailRegistration(@RequestBody Map<String, String> request) {
        log.debug("Ganti email pendaftaran {} menjadi {}", UserService.maskEmail(request.get("oldEmail")),
                UserService.maskEmail(request.get("newEmail")));
        return ResponseEntity.ok(authService.updateEmailRegistration(
                required(request, "oldEmail"), required(request, "newEmail"), request.get("registrationToken")));
    }
    
    @PostMapping(
        path = "/get-registration-info",
        consumes = MediaType.APPLICATION_JSON_VALUE,
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> getRegistrationInfo(@RequestBody Map<String, String> request) {
        log.debug("Info pendaftaran untuk {}", UserService.maskEmail(request.get("email")));
        return ResponseEntity.ok(authService.getRegistrationInfo(
                required(request, "email"), request.get("registrationToken")));
    }

    private static String required(Map<String, String> request, String field) {
        String value = request.get(field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " wajib diisi");
        }
        return value;
    }
    
    /**
     * Selalu 200 dan selalu menghapus kedua cookie. Sesi dicabut jika refresh token masih berlaku atau
     * access token masih sah, jadi logout tetap bekerja setelah access token kedaluwarsa.
     */
    @PostMapping(
        path = "/logout",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            @AuthenticationPrincipal UserEntity currentUser) {
        try {
            authService.logout(AuthCookies.read(request, AuthCookies.REFRESH_TOKEN), currentUser);
        } finally {
            authCookies.clear(response);
        }
        return ResponseEntity.ok(Map.of("status", "success", "message", "Logout berhasil"));
    }
    
    /** Merotasi refresh token dari cookie dan menulis cookie sesi baru. Token tidak sah: 401. */
    @PostMapping(
        path = "/refresh",
        produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<Map<String, String>> refreshToken(
            HttpServletRequest request, 
            HttpServletResponse response) {
        AuthService.SessionTokens session = authService
                .refreshSession(AuthCookies.read(request, AuthCookies.REFRESH_TOKEN))
                .orElseThrow(() -> new InsufficientAuthenticationException("Sesi tidak valid atau sudah berakhir"));
        authCookies.write(response, session.accessToken(), session.refreshToken());
        return ResponseEntity.ok(Map.of("status", "success", "message", "Token berhasil diperbarui"));
    }

    // Lupa password 3 langkah: kirim OTP -> tukar OTP dengan resetToken -> setel password baru.
    @PostMapping("/forget_password")
    public ResponseEntity<Map<String, String>> forgetPassword(@Valid @RequestBody ForgetPasswordDTO request) {
        log.info("Step 1: Initiating forget password process");
        return ResponseEntity.ok(userService.forgetPassword(request));
    }

    @PostMapping("/verify_reset_otp")
    public ResponseEntity<Map<String, String>> verifyResetOtp(@Valid @RequestBody VerifyResetOtpDTO request) {
        log.info("Step 2: Verifying password reset code");
        return ResponseEntity.ok(userService.verifyResetOtp(request));
    }

    @PostMapping("/reset_password")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody ResetPasswordDTO request) {
        log.info("Step 3: Resetting password with reset token");
        return ResponseEntity.ok(userService.resetPassword(request));
    }
}
