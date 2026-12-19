package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueLocalPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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

/** PUT /api/user/update_profile hanya mengubah nama; data sensitif wajib lewat OTP. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileUpdateTest {

    private static final String PASSWORD = "PasswordLama1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @Test
    void updateProfileIgnoresEmailAndPhone() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);

        updateProfile(user, json(
                "name", "Nama Baru",
                "email", uniqueEmail("pembajak"),
                "phoneNumber", uniqueLocalPhone(),
                "currentPassword", PASSWORD,
                "newPassword", "PasswordBaru1",
                "confirmPassword", "PasswordBaru1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Nama Baru"))
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.phoneNumber").value(user.getPhoneNumber()));

        UserEntity stored = userRepository.findByUserId(user.getUserId()).orElseThrow();
        assertThat(stored.getName()).isEqualTo("Nama Baru");
        assertThat(stored.getEmail()).isEqualTo(user.getEmail());
        assertThat(stored.getPhoneNumber()).isEqualTo(user.getPhoneNumber());
        assertThat(passwordEncoder.matches(PASSWORD, stored.getPassword())).isTrue();
    }

    @Test
    void updateProfileRequiresName() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);

        updateProfile(user, json("name", " "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.name").isString());
    }

    private ResultActions updateProfile(UserEntity user, String body) throws Exception {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        return mockMvc.perform(put("/api/user/update_profile").with(authentication(auth))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
