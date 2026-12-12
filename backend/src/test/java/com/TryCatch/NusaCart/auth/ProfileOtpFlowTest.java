package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.toE164;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueLocalPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

/** OTP perubahan profil kini disimpan lewat OtpService (tidak lagi di memori). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileOtpFlowTest {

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
    void phoneChangeVerifiedWithCodeSentToNewNumberOnce() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "PasswordLama1");
        String newPhone = uniqueLocalPhone();

        asUser(user, "/api/user/request-profile-otp", json("changeType", "phone", "newPhoneNumber", newPhone))
                .andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, toE164(newPhone));
        String verifyBody = json(
                "verificationCode", Integer.valueOf(code),
                "changeType", "phone",
                "updateData", Map.of("name", user.getName(), "email", user.getEmail()));

        asUser(user, "/api/user/verify-profile-otp", verifyBody)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneNumber").value(toE164(newPhone)));
        asUser(user, "/api/user/verify-profile-otp", verifyBody).andExpect(status().isBadRequest());

        assertThat(userRepository.findByUserId(user.getUserId()).orElseThrow().getPhoneNumber())
                .isEqualTo(toE164(newPhone));
    }

    @Test
    void wrongProfileCodeIsRejected() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "PasswordLama1");
        asUser(user, "/api/user/request-profile-otp", json("changeType", "password")).andExpect(status().isOk());
        String code = lastCodeSentTo(whatsAppClient, user.getPhoneNumber());
        int wrong = code.equals("000000") ? 111111 : 0;

        asUser(user, "/api/user/verify-profile-otp", json(
                "verificationCode", wrong,
                "changeType", "password",
                "updateData", Map.of("name", user.getName(), "email", user.getEmail(),
                        "currentPassword", "PasswordLama1", "newPassword", "PasswordBaru1",
                        "confirmPassword", "PasswordBaru1")))
                .andExpect(status().isBadRequest());
        assertThat(passwordEncoder.matches("PasswordLama1",
                userRepository.findByUserId(user.getUserId()).orElseThrow().getPassword())).isTrue();
    }

    private ResultActions asUser(UserEntity user, String path, String body) throws Exception {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        return mockMvc.perform(post(path).with(authentication(auth))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
