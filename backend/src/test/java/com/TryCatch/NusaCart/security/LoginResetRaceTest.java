package com.TryCatch.NusaCart.security;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.TryCatch.NusaCart.dto.AuthResponseDTO;
import com.TryCatch.NusaCart.dto.ResetPasswordDTO;
import com.TryCatch.NusaCart.dto.UserLoginDTO;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.AuthService;
import com.TryCatch.NusaCart.service.UserService;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.service.otp.OtpService;

import jakarta.servlet.http.Cookie;

/**
 * Login yang sedang memeriksa password lama (BCrypt) saat reset password di-commit tidak boleh menulis
 * balik hash lama atau menghasilkan sesi yang lolos dari pencabutan.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LoginResetRaceTest {

    private static final String OLD_PASSWORD = "PasswordLama1";
    private static final String NEW_PASSWORD = "PasswordBaru1";
    private static final String LOGIN_THREAD = "login-race";

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    @Autowired
    private OtpService otpService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MockMvc mockMvc;

    @SpyBean
    private PasswordEncoder passwordEncoder;

    @MockBean
    private WhatsAppClient whatsAppClient;

    private final ExecutorService loginExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, LOGIN_THREAD));
    private final ExecutorService resetExecutor = Executors.newSingleThreadExecutor();

    @AfterEach
    void shutdown() {
        loginExecutor.shutdownNow();
        resetExecutor.shutdownNow();
    }

    @Test
    void loginRacingPasswordResetCannotRestoreOldPasswordOrKeepSession() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        String resetToken = otpService.issueToken(OtpPurpose.RESET_TOKEN, user.getEmail(),
                String.valueOf(user.getUserId()));

        // Login berhenti tepat saat memeriksa password lama, sampai dilepas oleh tes.
        CountDownLatch loginCheckingPassword = new CountDownLatch(1);
        CountDownLatch releaseLogin = new CountDownLatch(1);
        doAnswer(invocation -> {
            if (LOGIN_THREAD.equals(Thread.currentThread().getName())) {
                loginCheckingPassword.countDown();
                assertThat(releaseLogin.await(10, TimeUnit.SECONDS)).isTrue();
            }
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(any(), any());

        Future<AuthResponseDTO> login = loginExecutor.submit(
                () -> authService.login(new UserLoginDTO(user.getEmail(), OLD_PASSWORD)));
        assertThat(loginCheckingPassword.await(10, TimeUnit.SECONDS)).isTrue();

        Future<?> reset = resetExecutor.submit(
                () -> userService.resetPassword(new ResetPasswordDTO(resetToken, NEW_PASSWORD)));
        try {
            // Tanpa kunci baris, reset selesai di sini, di tengah login.
            reset.get(500, TimeUnit.MILLISECONDS);
        } catch (TimeoutException expected) {
            // Dengan kunci baris, reset menunggu login selesai.
        }
        releaseLogin.countDown();
        AuthResponseDTO session = login.get(10, TimeUnit.SECONDS);
        reset.get(10, TimeUnit.SECONDS);

        UserEntity stored = userRepository.findByUserId(user.getUserId()).orElseThrow();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, stored.getPassword()))
                .as("hash password baru tidak tertimpa hash lama").isTrue();
        mockMvc.perform(get("/api/user/profile").cookie(new Cookie("access_token", session.getAccess_token())))
                .andExpect(status().isUnauthorized());
    }
}
