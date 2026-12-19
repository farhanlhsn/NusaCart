package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.deliverOutsideTransactions;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.read;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.toE164;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueLocalPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationFlowTest {

    private static final String PASSWORD = "RahasiaKuat1";
    private static final String MASKED_PHONE = "^\\d{4}\\*{4}\\d{3,4}$";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @BeforeEach
    void whatsAppDelivers() {
        deliverOutsideTransactions(whatsAppClient);
    }

    @Test
    void registerReturnsRegistrationToken() throws Exception {
        String email = uniqueEmail("daftar");
        String phone = uniqueLocalPhone();

        register(email, phone)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.status").value("verification_sent"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.registrationToken").isString())
                .andExpect(jsonPath("$.phoneNumber").doesNotExist());

        // Akun baru tersimpan setelah OTP diverifikasi; OTP dikirim ke nomor pendaftar.
        assertThat(userRepository.findByEmail(email)).isEmpty();
        assertThat(lastCodeSentTo(whatsAppClient, toE164(phone))).hasSize(6);
    }

    @Test
    void verifyRegistrationCreatesVerifiedUser() throws Exception {
        String email = uniqueEmail("daftar");
        String phone = uniqueLocalPhone();
        String token = registerAndGetToken(email, phone);
        String code = lastCodeSentTo(whatsAppClient, toE164(phone));

        postJson("/api/auth/verify-registration", json("email", email, "verificationCode", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString());

        UserEntity saved = userRepository.findByEmail(email).orElseThrow();
        assertThat(saved.isVerified()).isTrue();
        assertThat(saved.getPhoneNumber()).isEqualTo(toE164(phone));
        login(email, PASSWORD).andExpect(status().isOk());
        // Token registrasi tidak berlaku lagi setelah akun aktif.
        registrationInfo(email, token).andExpect(status().isForbidden());
    }

    @Test
    void registerRollsBackWhenWhatsAppFails() throws Exception {
        String email = uniqueEmail("daftar");
        String phone = uniqueLocalPhone();
        when(whatsAppClient.send(anyString(), anyString())).thenReturn(false);

        register(email, phone)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));

        // Tidak ada sisa token/kode: mendaftar ulang langsung bisa, tanpa terkena jeda 60 detik.
        deliverOutsideTransactions(whatsAppClient);
        register(email, phone).andExpect(status().isCreated());
    }

    @Test
    void registrationOtpLocksAfterFiveWrongAttempts() throws Exception {
        // Verifikasi registrasi berjalan di dalam transaksi pemanggil yang di-rollback saat kode salah;
        // hitungan percobaan harus tetap tersimpan.
        String email = uniqueEmail("daftar");
        String phone = uniqueLocalPhone();
        registerAndGetToken(email, phone);
        String code = lastCodeSentTo(whatsAppClient, toE164(phone));
        String wrong = code.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            postJson("/api/auth/verify-registration", json("email", email, "verificationCode", wrong))
                    .andExpect(status().isBadRequest());
        }
        postJson("/api/auth/verify-registration", json("email", email, "verificationCode", code))
                .andExpect(status().isTooManyRequests());
        assertThat(userRepository.findByEmail(email)).isEmpty();
    }

    @Test
    void registerWithRegisteredEmailOrPhoneIsGenericConflict() throws Exception {
        UserEntity existing = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);

        String byEmail = register(existing.getEmail(), uniqueLocalPhone())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andReturn().getResponse().getContentAsString();
        String byPhone = register(uniqueEmail("daftar"), existing.getPhoneNumber())
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();

        assertThat(read(byPhone, "message")).isEqualTo(read(byEmail, "message"));
        assertThat(read(byEmail, "message")).doesNotContain(existing.getEmail());
    }

    /** Batas kolom DB (email 64, nama 255) diperiksa sebelum OTP dikirim, agar penyimpanan setelah OTP tidak gagal 500. */
    @Test
    void overlongEmailOrNameIsRejectedBeforeSending() throws Exception {
        String longEmail = "a".repeat(55) + "@example.com";
        postJson("/api/auth/register",
                json("name", "Calon", "email", longEmail, "password", PASSWORD, "phoneNumber", uniqueLocalPhone()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").isString());
        postJson("/api/auth/register", json("name", "n".repeat(256), "email", uniqueEmail("daftar"),
                        "password", PASSWORD, "phoneNumber", uniqueLocalPhone()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").isString());
        verify(whatsAppClient, never()).send(anyString(), anyString());
    }

    @Test
    void updatePhoneWithoutTokenIs403() throws Exception {
        String email = uniqueEmail("daftar");
        String phone = uniqueLocalPhone();
        String otherToken = registerAndGetToken(uniqueEmail("lain"), uniqueLocalPhone());
        registerAndGetToken(email, phone);
        String attackerPhone = uniqueLocalPhone();

        postJson("/api/auth/update-phone-registration", json("email", email, "newPhoneNumber", attackerPhone))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        updatePhone(email, "token-palsu", attackerPhone).andExpect(status().isForbidden());
        // Token milik pendaftaran lain tidak berlaku untuk email ini.
        updatePhone(email, otherToken, attackerPhone).andExpect(status().isForbidden());

        verify(whatsAppClient, never()).send(eq(toE164(attackerPhone)), anyString());
    }

    @Test
    void updatePhoneWithTokenMovesOtpToNewNumber() throws Exception {
        String email = uniqueEmail("daftar");
        String token = registerAndGetToken(email, uniqueLocalPhone());
        String newPhone = uniqueLocalPhone();
        expireResendCooldown(email);

        updatePhone(email, token, newPhone)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.maskedPhone").value(matchesPattern(MASKED_PHONE)));
        String code = lastCodeSentTo(whatsAppClient, toE164(newPhone));

        postJson("/api/auth/verify-registration", json("email", email, "verificationCode", code))
                .andExpect(status().isOk());
        assertThat(userRepository.findByEmail(email).orElseThrow().getPhoneNumber()).isEqualTo(toE164(newPhone));
    }

    @Test
    void updateEmailSendsOtpToRegisteredPhone() throws Exception {
        String oldEmail = uniqueEmail("lama");
        String newEmail = uniqueEmail("baru");
        String phone = uniqueLocalPhone();
        String token = registerAndGetToken(oldEmail, phone);
        expireResendCooldown(oldEmail);

        postJson("/api/auth/update-email-registration",
                json("oldEmail", oldEmail, "newEmail", newEmail, "registrationToken", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.email").value(newEmail));
        String code = lastCodeSentTo(whatsAppClient, toE164(phone));

        registrationInfo(oldEmail, token).andExpect(status().isForbidden());
        registrationInfo(newEmail, token).andExpect(status().isOk());
        postJson("/api/auth/verify-registration", json("email", newEmail, "verificationCode", code))
                .andExpect(status().isOk());
        assertThat(userRepository.findByEmail(newEmail)).isPresent();
        assertThat(userRepository.findByEmail(oldEmail)).isEmpty();
    }

    @Test
    void updateEmailToSameAddressKeepsTheNewCode() throws Exception {
        String email = uniqueEmail("sama");
        String phone = uniqueLocalPhone();
        String token = registerAndGetToken(email, phone);
        expireResendCooldown(email);
        String sameEmailOtherCase = email.toUpperCase();

        postJson("/api/auth/update-email-registration",
                json("oldEmail", email, "newEmail", sameEmailOtherCase, "registrationToken", token))
                .andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, toE164(phone));

        postJson("/api/auth/verify-registration", json("email", sameEmailOtherCase, "verificationCode", code))
                .andExpect(status().isOk());
        assertThat(userRepository.findByEmail(sameEmailOtherCase)).isPresent();
    }

    @Test
    void getRegistrationInfoMasksPhone() throws Exception {
        String email = uniqueEmail("daftar");
        String phone = uniqueLocalPhone();
        String token = registerAndGetToken(email, phone);

        String body = registrationInfo(email, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.name").value("Calon Pembeli"))
                .andExpect(jsonPath("$.phoneNumber").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        String masked = read(body, "maskedPhone");
        assertThat(masked).matches(MASKED_PHONE);
        assertThat(masked).isEqualTo(phone.substring(0, 4) + "****" + phone.substring(phone.length() - 3));
    }

    @Test
    void resendRespectsCooldown() throws Exception {
        String email = uniqueEmail("daftar");
        String token = registerAndGetToken(email, uniqueLocalPhone());

        // Kode dari /register juga dihitung dalam jeda 60 detik.
        resend(email, token).andExpect(status().isTooManyRequests());

        expireResendCooldown(email);
        resend(email, token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.maskedPhone").value(matchesPattern(MASKED_PHONE)));
        resend(email, token)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
    }

    @Test
    void unverifiedLoginReturnsRegistrationToken() throws Exception {
        UserEntity legacy = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        legacy.setVerified(false);
        userRepository.save(legacy);

        String body = login(legacy.getEmail(), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationToken").isString())
                .andReturn().getResponse().getContentAsString();
        String token = read(body, "registrationToken");

        resend(legacy.getEmail(), token).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, legacy.getPhoneNumber());
        postJson("/api/auth/verify-registration", json("email", legacy.getEmail(), "verificationCode", code))
                .andExpect(status().isOk());

        assertThat(userRepository.findByEmail(legacy.getEmail()).orElseThrow().isVerified()).isTrue();
    }

    private String registerAndGetToken(String email, String phone) throws Exception {
        String body = register(email, phone).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return read(body, "registrationToken");
    }

    /** Mensimulasikan 61 detik berlalu sejak kode terakhir dikirim. */
    private void expireResendCooldown(String email) {
        jdbcTemplate.update("update otp_codes set created_at = ? where subject = ?",
                Timestamp.valueOf(LocalDateTime.now().minusSeconds(61)), email);
    }

    private ResultActions register(String email, String phone) throws Exception {
        return postJson("/api/auth/register",
                json("name", "Calon Pembeli", "email", email, "password", PASSWORD, "phoneNumber", phone));
    }

    private ResultActions registrationInfo(String email, String token) throws Exception {
        return postJson("/api/auth/get-registration-info", json("email", email, "registrationToken", token));
    }

    private ResultActions resend(String email, String token) throws Exception {
        return postJson("/api/auth/resend-registration-otp", json("email", email, "registrationToken", token));
    }

    private ResultActions updatePhone(String email, String token, String newPhone) throws Exception {
        return postJson("/api/auth/update-phone-registration",
                json("email", email, "registrationToken", token, "newPhoneNumber", newPhone));
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login", json("email", email, "password", password));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
