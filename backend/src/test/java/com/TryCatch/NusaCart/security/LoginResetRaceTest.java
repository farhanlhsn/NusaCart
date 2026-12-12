package com.TryCatch.NusaCart.security;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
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
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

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
 * Login yang berjalan bersamaan dengan reset password: hash password yang lebih baru tidak pernah
 * tertimpa, dan tidak ada sesi berlaku yang terbit untuk password lama. BCrypt berjalan tanpa kunci baris,
 * jadi tebakan password yang salah tidak pernah mengantre di kunci.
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
    private TransactionTemplate transactionTemplate;

    @Autowired
    private MockMvc mockMvc;

    @SpyBean
    private PasswordEncoder passwordEncoder;

    @SpyBean
    private AdminRoleSynchronizer adminRoleSynchronizer;

    @MockBean
    private WhatsAppClient whatsAppClient;

    private final ExecutorService loginExecutor = Executors.newSingleThreadExecutor(r -> new Thread(r, LOGIN_THREAD));
    private final ExecutorService otherExecutor = Executors.newSingleThreadExecutor();

    @AfterEach
    void shutdown() {
        loginExecutor.shutdownNow();
        otherExecutor.shutdownNow();
    }

    @Test
    void resetCommittedDuringPasswordCheckRejectsLogin() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        CountDownLatch paused = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        // Login berhenti tepat saat BCrypt memeriksa password lama.
        doAnswer(invocation -> {
            pauseIfLoginThread(paused, release);
            return invocation.callRealMethod();
        }).when(passwordEncoder).matches(any(), any());

        Future<AuthResponseDTO> login = loginExecutor.submit(() -> login(user, OLD_PASSWORD));
        assertThat(paused.await(10, TimeUnit.SECONDS)).isTrue();
        Future<?> reset = otherExecutor.submit(() -> resetPassword(user, NEW_PASSWORD));
        // BCrypt tidak memegang kunci baris, jadi reset tidak perlu menunggu login.
        reset.get(5, TimeUnit.SECONDS);
        release.countDown();

        assertNewPasswordKeptAndNoValidSession(user, login);
    }

    @Test
    void resetStartedWhileSessionIsIssuedWaitsAndRevokesIt() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        CountDownLatch paused = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        // Login berhenti setelah password cocok dan baris user dikunci, sebelum sesi diterbitkan.
        doAnswer(invocation -> {
            pauseIfLoginThread(paused, release);
            return invocation.callRealMethod();
        }).when(adminRoleSynchronizer).sync(any());

        Future<AuthResponseDTO> login = loginExecutor.submit(() -> login(user, OLD_PASSWORD));
        assertThat(paused.await(10, TimeUnit.SECONDS)).isTrue();
        Future<?> reset = otherExecutor.submit(() -> resetPassword(user, NEW_PASSWORD));
        assertThatThrownBy(() -> reset.get(500, TimeUnit.MILLISECONDS))
                .as("reset menunggu kunci baris yang dipegang login").isInstanceOf(TimeoutException.class);
        release.countDown();
        reset.get(10, TimeUnit.SECONDS);

        assertNewPasswordKeptAndNoValidSession(user, login);
    }

    @Test
    void wrongPasswordLoginDoesNotWaitForRowLock() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        CountDownLatch locked = new CountDownLatch(1);
        CountDownLatch releaseLock = new CountDownLatch(1);
        Future<?> lockHolder = otherExecutor.submit(() -> transactionTemplate.executeWithoutResult(status -> {
            userRepository.findByUserIdForUpdate(user.getUserId()).orElseThrow();
            locked.countDown();
            await(releaseLock);
        }));
        assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

        try {
            // Password salah: ditolak cepat walaupun baris user sedang dikunci transaksi lain.
            Future<AuthResponseDTO> wrong = loginExecutor.submit(() -> login(user, "SalahSekali1"));
            assertThatThrownBy(() -> wrong.get(3, TimeUnit.SECONDS))
                    .isInstanceOf(ExecutionException.class)
                    .hasCauseInstanceOf(BadCredentialsException.class);

            // Password benar: menunggu kunci, lalu berhasil setelah kunci dilepas.
            Future<AuthResponseDTO> right = loginExecutor.submit(() -> login(user, OLD_PASSWORD));
            assertThatThrownBy(() -> right.get(500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            releaseLock.countDown();
            assertThat(right.get(10, TimeUnit.SECONDS).getAccess_token()).isNotBlank();
        } finally {
            releaseLock.countDown();
            lockHolder.get(10, TimeUnit.SECONDS);
        }
    }

    private AuthResponseDTO login(UserEntity user, String password) {
        return authService.login(new UserLoginDTO(user.getEmail(), password));
    }

    private void resetPassword(UserEntity user, String newPassword) {
        String resetToken = otpService.issueToken(OtpPurpose.RESET_TOKEN, user.getEmail(),
                String.valueOf(user.getUserId()));
        userService.resetPassword(new ResetPasswordDTO(resetToken, newPassword));
    }

    /** Hash baru tetap tersimpan; login ditolak, atau sesinya sudah dicabut oleh reset. */
    private void assertNewPasswordKeptAndNoValidSession(UserEntity user, Future<AuthResponseDTO> login)
            throws Exception {
        AuthResponseDTO session = null;
        try {
            session = login.get(10, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            assertThat(e.getCause()).isInstanceOf(BadCredentialsException.class);
        }

        UserEntity stored = userRepository.findByUserId(user.getUserId()).orElseThrow();
        assertThat(passwordEncoder.matches(NEW_PASSWORD, stored.getPassword()))
                .as("hash password baru tidak tertimpa hash lama").isTrue();
        if (session != null) {
            mockMvc.perform(get("/api/user/profile").cookie(new Cookie("access_token", session.getAccess_token())))
                    .andExpect(status().isUnauthorized());
        }
    }

    private static void pauseIfLoginThread(CountDownLatch paused, CountDownLatch release) {
        if (LOGIN_THREAD.equals(Thread.currentThread().getName())) {
            paused.countDown();
            await(release);
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            assertThat(latch.await(10, TimeUnit.SECONDS)).isTrue();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
