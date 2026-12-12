package com.TryCatch.NusaCart.security;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.deliverOutsideTransactions;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import jakarta.servlet.http.Cookie;

/** Sesi berbasis cookie: jenis token, pencabutan lewat tokenVersion, rotasi refresh token, dan atribut cookie. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.cookie.secure=true")
class SessionSecurityTest {

    private static final String PASSWORD = "PasswordLama1";
    private static final String NEW_PASSWORD = "PasswordBaru1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private SecretKey secretKey;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @BeforeEach
    void whatsAppDelivers() {
        deliverOutsideTransactions(whatsAppClient);
    }

    @Test
    void refreshTokenRejectedAsAccessToken() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        MockHttpServletResponse session = login(user.getEmail(), PASSWORD);

        profile(cookie(session, "access_token")).andExpect(status().isOk());
        profile(cookie(session, "refresh_token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void passwordResetRevokesOldAccessToken() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String oldAccess = cookie(login(user.getEmail(), PASSWORD), "access_token");
        profile(oldAccess).andExpect(status().isOk());

        resetPassword(user, NEW_PASSWORD);

        profile(oldAccess).andExpect(status().isUnauthorized());
        // Login baru tidak boleh menghidupkan kembali token lama.
        String newAccess = cookie(login(user.getEmail(), NEW_PASSWORD), "access_token");
        profile(newAccess).andExpect(status().isOk());
        profile(oldAccess).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutClearsCookiesEvenWhenAccessExpired() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String refresh = cookie(login(user.getEmail(), PASSWORD), "refresh_token");

        MockHttpServletResponse logout = mockMvc.perform(post("/api/auth/logout")
                        .cookie(new Cookie("access_token", expiredAccessToken(user)),
                                new Cookie("refresh_token", refresh)))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        List<String> setCookies = logout.getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookies).anySatisfy(c -> assertThat(c).startsWith("access_token=;").contains("Max-Age=0"));
        assertThat(setCookies).anySatisfy(c -> assertThat(c)
                .startsWith("refresh_token=;").contains("Max-Age=0").contains("Path=/api/auth"));
        // Refresh token yang dikirim saat logout sudah dicabut.
        refresh(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutWithoutAnyCookieStillSucceeds() throws Exception {
        MockHttpServletResponse logout = mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        assertThat(logout.getHeaders(HttpHeaders.SET_COOKIE))
                .anySatisfy(c -> assertThat(c).startsWith("access_token=;").contains("Max-Age=0"));
    }

    @Test
    void cookiesAreHttpOnlyAndSameSiteLax() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        MockHttpServletResponse session = login(user.getEmail(), PASSWORD);

        String access = setCookie(session, "access_token");
        assertThat(access).contains("HttpOnly", "SameSite=Lax", "Secure", "Path=/;", "Max-Age=900");
        String refresh = setCookie(session, "refresh_token");
        assertThat(refresh).contains("HttpOnly", "SameSite=Lax", "Secure", "Path=/api/auth", "Max-Age=604800");
        // Token hanya di cookie, tidak di body.
        assertThat(session.getContentAsString()).doesNotContain(cookie(session, "access_token"));
    }

    @Test
    void refreshTokenReuseRevokesAll() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String firstRefresh = cookie(login(user.getEmail(), PASSWORD), "refresh_token");

        MockHttpServletResponse rotated = refresh(firstRefresh).andExpect(status().isOk()).andReturn().getResponse();
        String secondRefresh = cookie(rotated, "refresh_token");
        String secondAccess = cookie(rotated, "access_token");
        assertThat(secondRefresh).isNotEqualTo(firstRefresh);
        profile(secondAccess).andExpect(status().isOk());
        rotatedSecondsAgo(user, 31);

        // Refresh token yang sudah dirotasi dipakai lagi setelah masa tenggang: dianggap dicuri,
        // semua sesi dicabut.
        refresh(firstRefresh).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        refresh(secondRefresh).andExpect(status().isUnauthorized());
        profile(secondAccess).andExpect(status().isUnauthorized());
    }

    @Test
    void concurrentRefreshWithinGraceDoesNotRevoke() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String firstRefresh = cookie(login(user.getEmail(), PASSWORD), "refresh_token");

        MockHttpServletResponse winner = refresh(firstRefresh).andExpect(status().isOk()).andReturn().getResponse();
        rotatedSecondsAgo(user, 29);

        // Tab kedua mengirim cookie lama dalam 30 detik setelah rotasi: ditolak tanpa token baru,
        // tetapi sesi pemenang tetap hidup.
        MockHttpServletResponse loser = refresh(firstRefresh)
                .andExpect(status().isUnauthorized()).andReturn().getResponse();
        assertThat(loser.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        profile(cookie(winner, "access_token")).andExpect(status().isOk());
        refresh(cookie(winner, "refresh_token")).andExpect(status().isOk());
    }

    @Test
    void tokenTwoRotationsOldRevokesAllEvenWithinGrace() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String firstRefresh = cookie(login(user.getEmail(), PASSWORD), "refresh_token");
        String secondRefresh = cookie(refresh(firstRefresh).andExpect(status().isOk()).andReturn().getResponse(),
                "refresh_token");
        MockHttpServletResponse third = refresh(secondRefresh).andExpect(status().isOk()).andReturn().getResponse();

        // Masa tenggang hanya untuk pendahulu langsung token yang tersimpan; token yang lebih tua = dicuri.
        refresh(firstRefresh).andExpect(status().isUnauthorized());
        refresh(cookie(third, "refresh_token")).andExpect(status().isUnauthorized());
        profile(cookie(third, "access_token")).andExpect(status().isUnauthorized());
    }

    @Test
    void parallelRefreshesKeepOneSession() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String refreshToken = cookie(login(user.getEmail(), PASSWORD), "refresh_token");

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService tabs = Executors.newFixedThreadPool(2);
        try {
            List<Future<MockHttpServletResponse>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(tabs.submit(() -> {
                    start.await();
                    return refresh(refreshToken).andReturn().getResponse();
                }));
            }
            start.countDown();
            List<MockHttpServletResponse> responses = new ArrayList<>();
            for (Future<MockHttpServletResponse> result : results) {
                responses.add(result.get(10, TimeUnit.SECONDS));
            }

            assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsExactlyInAnyOrder(200, 401);
            MockHttpServletResponse winner = responses.stream().filter(r -> r.getStatus() == 200).findFirst().orElseThrow();
            profile(cookie(winner, "access_token")).andExpect(status().isOk());
            refresh(cookie(winner, "refresh_token")).andExpect(status().isOk());
        } finally {
            tabs.shutdownNow();
        }
    }

    @Test
    void newLoginRevokesPreviousSession() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        MockHttpServletResponse first = login(user.getEmail(), PASSWORD);
        MockHttpServletResponse second = login(user.getEmail(), PASSWORD);

        profile(cookie(first, "access_token")).andExpect(status().isUnauthorized());
        // Refresh token sesi lama ditolak tanpa mencabut sesi baru.
        refresh(cookie(first, "refresh_token")).andExpect(status().isUnauthorized());
        profile(cookie(second, "access_token")).andExpect(status().isOk());
        refresh(cookie(second, "refresh_token")).andExpect(status().isOk());
    }

    /** Menggeser waktu rotasi terakhir refresh token user ini ke {@code seconds} detik yang lalu. */
    private void rotatedSecondsAgo(UserEntity user, long seconds) {
        LocalDateTime rotatedAt = LocalDateTime.now().minusSeconds(seconds);
        jdbcTemplate.update("update refresh_tokens set expired_at = ? where user_id = ?",
                Timestamp.valueOf(rotatedAt.plus(jwtUtil.getRefreshTokenTtl())), user.getUserId());
    }

    private MockHttpServletResponse login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", email, "password", password)))
                .andExpect(status().isOk())
                .andReturn().getResponse();
    }

    private ResultActions profile(String accessToken) throws Exception {
        return mockMvc.perform(get("/api/user/profile").cookie(new Cookie("access_token", accessToken)));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", refreshToken)));
    }

    private void resetPassword(UserEntity user, String newPassword) throws Exception {
        postJson("/api/auth/forget_password", json("email", user.getEmail())).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());
        String body = postJson("/api/auth/verify_reset_otp", json("email", user.getEmail(), "otp", code))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        postJson("/api/auth/reset_password", json("resetToken", read(body, "resetToken"), "newPassword", newPassword))
                .andExpect(status().isOk());
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Access token bertanda tangan sah tetapi sudah kedaluwarsa. */
    private String expiredAccessToken(UserEntity user) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setSubject(String.valueOf(user.getUserId()))
                .claim("userId", user.getUserId())
                .claim("tokenType", "access")
                .claim("tv", 1)
                .setIssuedAt(new Date(now - 3_600_000))
                .setExpiration(new Date(now - 60_000))
                .signWith(secretKey, SignatureAlgorithm.HS512)
                .compact();
    }

    private static String cookie(MockHttpServletResponse response, String name) {
        Cookie cookie = response.getCookie(name);
        assertThat(cookie).as("cookie %s", name).isNotNull();
        return cookie.getValue();
    }

    private static String setCookie(MockHttpServletResponse response, String name) {
        return response.getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(header -> header.startsWith(name + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Set-Cookie " + name + " tidak ada"));
    }
}
