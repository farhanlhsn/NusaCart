package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.read;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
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
class PasswordResetFlowTest {

    private static final String OLD_PASSWORD = "PasswordLama1";
    private static final String NEW_PASSWORD = "PasswordBaru1";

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
        when(whatsAppClient.send(anyString(), anyString())).thenReturn(true);
    }

    @Test
    void forgetPasswordAlwaysGeneric() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);

        String known = forgetPassword(user.getEmail()).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String unknown = forgetPassword(uniqueEmail("tidak-ada")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(read(known, "message")).isNotBlank();
        assertThat(unknown).isEqualTo(known);
        verify(whatsAppClient, times(1)).send(anyString(), anyString());
        verify(whatsAppClient).send(eq(user.getPhoneNumber()), anyString());
    }

    @Test
    void forgetPasswordStaysGenericWhenWhatsAppFails() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        String expected = forgetPassword(uniqueEmail("tidak-ada")).andReturn().getResponse().getContentAsString();
        when(whatsAppClient.send(anyString(), anyString())).thenReturn(false);

        forgetPassword(user.getEmail())
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentAsString()).isEqualTo(expected));
    }

    @Test
    void unknownEmailLocksLikeKnownEmail() throws Exception {
        String email = uniqueEmail("tidak-ada");
        forgetPassword(email).andExpect(status().isOk());

        for (int i = 0; i < 5; i++) {
            verifyOtp(email, "123456").andExpect(status().isBadRequest());
        }
        verifyOtp(email, "123456").andExpect(status().isTooManyRequests());
    }

    @Test
    void resetRequiresEmailBoundOtp() throws Exception {
        UserEntity a = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        UserEntity b = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        forgetPassword(a.getEmail()).andExpect(status().isOk());
        forgetPassword(b.getEmail()).andExpect(status().isOk());
        String codeA = lastCodeSentTo(whatsAppClient, a.getPhoneNumber());
        String codeB = lastCodeSentTo(whatsAppClient, b.getPhoneNumber());
        assumeFalse(codeA.equals(codeB));

        verifyOtp(b.getEmail(), codeA)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.resetToken").doesNotExist());
        verifyOtp(a.getEmail(), codeA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resetToken").isString());
    }

    @Test
    void sixthWrongAttemptIs429() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        forgetPassword(user.getEmail()).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());
        String wrong = code.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            verifyOtp(user.getEmail(), wrong).andExpect(status().isBadRequest());
        }
        verifyOtp(user.getEmail(), wrong)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
        // Setelah terkunci, kode yang benar pun ditolak dengan status yang sama.
        verifyOtp(user.getEmail(), code).andExpect(status().isTooManyRequests());
    }

    @Test
    void fullResetFlowChangesPassword() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        String resetToken = obtainResetToken(user);

        resetPassword(resetToken, NEW_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString());

        login(user.getEmail(), NEW_PASSWORD).andExpect(status().isOk());
        login(user.getEmail(), OLD_PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void resetPasswordUsesRegistrationPasswordRule() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        String resetToken = obtainResetToken(user);

        resetPassword(resetToken, "pendek")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.newPassword").isString());
        // Validasi gagal tidak menghabiskan token.
        resetPassword(resetToken, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void resetTokenSingleUse() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, OLD_PASSWORD);
        String resetToken = obtainResetToken(user);

        resetPassword(resetToken, NEW_PASSWORD).andExpect(status().isOk());
        resetPassword(resetToken, "PasswordLain1").andExpect(status().isBadRequest());

        login(user.getEmail(), NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void confirmForgetPasswordEndpointRemoved() throws Exception {
        mockMvc.perform(post("/api/auth/confirm_forget_password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("verificationCode", 1234)))
                .andExpect(status().isNotFound());
    }

    private String obtainResetToken(UserEntity user) throws Exception {
        forgetPassword(user.getEmail()).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());
        String body = verifyOtp(user.getEmail(), code).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String resetToken = read(body, "resetToken");
        assertThat(resetToken).isNotBlank();
        return resetToken;
    }

    private ResultActions forgetPassword(String email) throws Exception {
        return postJson("/api/auth/forget_password", json("email", email));
    }

    private ResultActions verifyOtp(String email, String otp) throws Exception {
        return postJson("/api/auth/verify_reset_otp", json("email", email, "otp", otp));
    }

    private ResultActions resetPassword(String resetToken, String newPassword) throws Exception {
        return postJson("/api/auth/reset_password", json("resetToken", resetToken, "newPassword", newPassword));
    }

    private ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login", json("email", email, "password", password));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
