package com.TryCatch.NusaCart.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.ProfileOTPRequestDTO;
import com.TryCatch.NusaCart.dto.ProfileOTPVerifyDTO;
import com.TryCatch.NusaCart.dto.UserBasicDTO;
import com.TryCatch.NusaCart.dto.UserUpdateDTO;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.security.AuthCookies;
import com.TryCatch.NusaCart.service.AuthService;
import com.TryCatch.NusaCart.service.UserService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/user")
@Slf4j
public class UserController {
    private final UserService userService;
    private final AuthService authService;
    private final AuthCookies authCookies;

    public UserController(UserService userService, AuthService authService, AuthCookies authCookies) {
        this.userService = userService;
        this.authService = authService;
        this.authCookies = authCookies;
    }

    @GetMapping("/profile")
    public ResponseEntity<UserBasicDTO> getUserProfile() {
        log.info("Fetching user profile");
        UserEntity user = userService.getCurrentUser();
        UserBasicDTO userDetail = new UserBasicDTO(user);
        return ResponseEntity.ok(userDetail);
    }

    /** Hanya mengubah nama. */
    @PutMapping("/update_profile")
    public ResponseEntity<UserBasicDTO> updateUserProfile(@Valid @RequestBody UserUpdateDTO request) {
        return ResponseEntity.ok(new UserBasicDTO(userService.updateUserProfile(request)));
    }

    @PostMapping("/request-profile-otp")
    public ResponseEntity<Map<String, String>> requestProfileOTP(@Valid @RequestBody ProfileOTPRequestDTO request) {
        log.info("Requesting profile OTP for change type: {}", request.getChangeType());
        return ResponseEntity.ok(userService.requestProfileOTP(request));
    }

    /**
     * Menerapkan perubahan setelah kode cocok. Semua sesi lain dicabut; perangkat ini langsung
     * mendapat cookie sesi baru sehingga tidak ikut ter-logout.
     */
    @PostMapping("/verify-profile-otp")
    public ResponseEntity<UserBasicDTO> verifyProfileOTP(@Valid @RequestBody ProfileOTPVerifyDTO request,
                                                         HttpServletResponse response) {
        log.info("Verifying profile OTP for change type: {}", request.getChangeType());
        UserEntity updatedUser = userService.verifyProfileOTP(request);
        AuthService.SessionTokens session = authService.startSession(updatedUser);
        authCookies.write(response, session.accessToken(), session.refreshToken());
        return ResponseEntity.ok(new UserBasicDTO(updatedUser));
    }
}
