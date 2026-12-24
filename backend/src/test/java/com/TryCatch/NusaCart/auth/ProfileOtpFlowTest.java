package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.deliverOutsideTransactions;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.toE164;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueLocalPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import jakarta.servlet.http.Cookie;

/**
 * Perubahan nomor HP, email, dan password: password saat ini diperiksa sebelum kode dikirim, kode 6 digit
 * (string) diverifikasi lewat OtpService, dan ganti email/password mencabut sesi lain.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileOtpFlowTest {

    private static final String PASSWORD = "PasswordLama1";
    private static final String NEW_PASSWORD = "PasswordBaru1";
    private static final String REQUEST = "/api/user/request-profile-otp";
    private static final String VERIFY = "/api/user/verify-profile-otp";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @BeforeEach
    void whatsAppDelivers() {
        deliverOutsideTransactions(whatsAppClient);
    }

    @Test
    void phoneChangeRequiresCurrentPasswordAndCodeSentToNewNumber() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String access = login(user.getEmail(), PASSWORD);
        String newPhone = uniqueLocalPhone();

        postAs(access, REQUEST, json("changeType", "PHONE", "newPhoneNumber", newPhone, "currentPassword", "SalahSekali1"))
                .andExpect(status().isBadRequest());
        verify(whatsAppClient, never()).send(eq(toE164(newPhone)), anyString());

        postAs(access, REQUEST, json("changeType", "PHONE", "newPhoneNumber", newPhone, "currentPassword", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.maskedPhone").isString());
        String code = lastCodeSentTo(whatsAppClient, toE164(newPhone));
        String verifyBody = json("verificationCode", code, "changeType", "PHONE");

        String newAccess = postAs(access, VERIFY, verifyBody)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value(toE164(newPhone)))
                .andReturn().getResponse().getCookie("access_token").getValue();
        // Kode hanya bisa dipakai sekali; sesi lama sudah dicabut, sesi baru tetap jalan.
        postAs(newAccess, VERIFY, verifyBody).andExpect(status().isBadRequest());
        profile(access).andExpect(status().isUnauthorized());

        assertThat(storedUser(user).getPhoneNumber()).isEqualTo(toE164(newPhone));
    }

    @Test
    void phoneOrEmailOfAnotherUserIsConflictBeforeSending() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        UserEntity other = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String access = login(user.getEmail(), PASSWORD);

        postAs(access, REQUEST, json("changeType", "PHONE", "newPhoneNumber", other.getPhoneNumber(),
                "currentPassword", PASSWORD))
                .andExpect(status().isConflict());
        postAs(access, REQUEST, json("changeType", "EMAIL", "newEmail", other.getEmail(), "currentPassword", PASSWORD))
                .andExpect(status().isConflict());
        verify(whatsAppClient, never()).send(anyString(), anyString());
    }

    @Test
    void emailChangeUsesCodeSentToCurrentPhoneAndRevokesOldSession() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String oldAccess = login(user.getEmail(), PASSWORD);
        String newEmail = uniqueEmail("baru");

        postAs(oldAccess, REQUEST, json("changeType", "EMAIL", "newEmail", newEmail, "currentPassword", PASSWORD))
                .andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());

        MockHttpServletResponse verified = postAs(oldAccess, VERIFY, json("verificationCode", code, "changeType", "EMAIL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(newEmail))
                .andReturn().getResponse();

        assertThat(storedUser(user).getEmail()).isEqualTo(newEmail);
        profile(oldAccess).andExpect(status().isUnauthorized());
        // Perangkat yang melakukan perubahan mendapat sesi baru.
        profile(verified.getCookie("access_token").getValue()).andExpect(status().isOk());
        loginRequest(user.getEmail(), PASSWORD).andExpect(status().isUnauthorized());
        loginRequest(newEmail, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void passwordChangeValidatesDataBeforeConsumingCode() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String oldAccess = login(user.getEmail(), PASSWORD);

        postAs(oldAccess, REQUEST, json("changeType", "PASSWORD", "currentPassword", "SalahSekali1"))
                .andExpect(status().isBadRequest());
        verify(whatsAppClient, never()).send(anyString(), anyString());

        postAs(oldAccess, REQUEST, json("changeType", "PASSWORD", "currentPassword", PASSWORD)).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());

        postAs(oldAccess, VERIFY, passwordVerifyBody(code, "pendek", "pendek"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors['updateData.newPassword']").isString());
        postAs(oldAccess, VERIFY, passwordVerifyBody(code, NEW_PASSWORD, "PasswordLain1"))
                .andExpect(status().isBadRequest());
        // Data yang salah tidak menghabiskan kode: kode yang sama masih bisa dipakai.
        MockHttpServletResponse verified = postAs(oldAccess, VERIFY, passwordVerifyBody(code, NEW_PASSWORD, NEW_PASSWORD))
                .andExpect(status().isOk())
                .andReturn().getResponse();

        assertThat(passwordEncoder.matches(NEW_PASSWORD, storedUser(user).getPassword())).isTrue();
        profile(oldAccess).andExpect(status().isUnauthorized());
        profile(verified.getCookie("access_token").getValue()).andExpect(status().isOk());
        loginRequest(user.getEmail(), PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongProfileCodeIsRejected() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String access = login(user.getEmail(), PASSWORD);
        postAs(access, REQUEST, json("changeType", "PASSWORD", "currentPassword", PASSWORD)).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());
        String wrong = code.equals("000000") ? "111111" : "000000";

        postAs(access, VERIFY, passwordVerifyBody(wrong, NEW_PASSWORD, NEW_PASSWORD)).andExpect(status().isBadRequest());
        assertThat(passwordEncoder.matches(PASSWORD, storedUser(user).getPassword())).isTrue();
    }

    @Test
    void codeMustBeSixDigitStringAndChangeTypeKnown() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String access = login(user.getEmail(), PASSWORD);

        postAs(access, VERIFY, json("verificationCode", "12345", "changeType", "PHONE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.verificationCode").isString());
        postAs(access, REQUEST, json("changeType", "both", "currentPassword", PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.changeType").isString());
        verify(whatsAppClient, never()).send(anyString(), anyString());
    }

    private static String passwordVerifyBody(String code, String newPassword, String confirmPassword) throws Exception {
        return json("verificationCode", code, "changeType", "PASSWORD",
                "updateData", Map.of("newPassword", newPassword, "confirmPassword", confirmPassword));
    }

    private UserEntity storedUser(UserEntity user) {
        return userRepository.findByUserId(user.getUserId()).orElseThrow();
    }

    private String login(String email, String password) throws Exception {
        return loginRequest(email, password).andExpect(status().isOk())
                .andReturn().getResponse().getCookie("access_token").getValue();
    }

    private ResultActions loginRequest(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(json("email", email, "password", password)));
    }

    private ResultActions profile(String access) throws Exception {
        return mockMvc.perform(get("/api/user/profile").cookie(new Cookie("access_token", access)));
    }

    private ResultActions postAs(String access, String path, String body) throws Exception {
        return mockMvc.perform(post(path)
                .cookie(new Cookie("access_token", access))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
