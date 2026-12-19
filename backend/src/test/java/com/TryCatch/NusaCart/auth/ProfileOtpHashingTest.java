package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.deliverOutsideTransactions;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import jakarta.servlet.http.Cookie;

/** BCrypt untuk password baru hanya dijalankan setelah kode OTP terbukti benar (tebakan kode tidak membebani CPU). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileOtpHashingTest {

    private static final String PASSWORD = "PasswordLama1";
    private static final String NEW_PASSWORD = "PasswordBaru1";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @SpyBean private PasswordEncoder passwordEncoder;
    @MockBean private WhatsAppClient whatsAppClient;

    @Test
    void newPasswordIsHashedOnlyAfterTheCodeMatches() throws Exception {
        deliverOutsideTransactions(whatsAppClient);
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String access = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", user.getEmail(), "password", PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("access_token").getValue();
        postAs(access, "/api/user/request-profile-otp", json("changeType", "PASSWORD", "currentPassword", PASSWORD))
                .andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());
        String wrong = code.equals("000000") ? "111111" : "000000";
        clearInvocations(passwordEncoder);

        postAs(access, "/api/user/verify-profile-otp", body(wrong, NEW_PASSWORD, NEW_PASSWORD))
                .andExpect(status().isBadRequest());
        postAs(access, "/api/user/verify-profile-otp", body(code, NEW_PASSWORD, "PasswordLain1"))
                .andExpect(status().isBadRequest());
        verify(passwordEncoder, never()).encode(anyString());

        postAs(access, "/api/user/verify-profile-otp", body(code, NEW_PASSWORD, NEW_PASSWORD))
                .andExpect(status().isOk());
        verify(passwordEncoder, times(1)).encode(anyString());
        assertThat(passwordEncoder.matches(NEW_PASSWORD,
                userRepository.findByUserId(user.getUserId()).orElseThrow().getPassword())).isTrue();
    }

    private static String body(String code, String newPassword, String confirmPassword) throws Exception {
        return json("verificationCode", code, "changeType", "PASSWORD",
                "updateData", Map.of("newPassword", newPassword, "confirmPassword", confirmPassword));
    }

    private ResultActions postAs(String access, String path, String body) throws Exception {
        return mockMvc.perform(post(path).cookie(new Cookie("access_token", access))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
