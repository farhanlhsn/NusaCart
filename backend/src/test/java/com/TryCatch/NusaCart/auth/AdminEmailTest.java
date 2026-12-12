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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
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

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.UserService;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import jakarta.servlet.http.Cookie;

/**
 * Email di ADMIN_EMAILS tidak pernah diverifikasi, jadi tidak boleh bisa diklaim lewat pendaftaran atau ganti
 * email. Peran ADMIN disamakan lagi saat refresh agar pencabutan dari konfigurasi berlaku untuk sesi aktif.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminEmailTest {

    private static final String PASSWORD = "RahasiaKuat1";

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private AppProperties appProperties;
    @MockBean private WhatsAppClient whatsAppClient;

    private List<String> originalAdminEmails;

    @BeforeEach
    void setUp() {
        deliverOutsideTransactions(whatsAppClient);
        originalAdminEmails = appProperties.getAdmin().getEmails();
    }

    @AfterEach
    void restoreConfig() {
        appProperties.getAdmin().setEmails(originalAdminEmails);
    }

    private void adminEmails(String... emails) {
        appProperties.getAdmin().setEmails(new ArrayList<>(List.of(emails)));
    }

    @Test
    void registeringAnAdminEmailIsGenericConflict() throws Exception {
        String adminEmail = uniqueEmail("admin");
        adminEmails(adminEmail);

        register(adminEmail.toUpperCase(Locale.ROOT), uniqueLocalPhone())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(UserService.ALREADY_REGISTERED));
        verify(whatsAppClient, never()).send(anyString(), anyString());
        assertThat(userRepository.findByEmail(adminEmail)).isEmpty();
    }

    @Test
    void pendingRegistrationCannotBeActivatedOnceItsEmailBecomesAdmin() throws Exception {
        String email = uniqueEmail("calon");
        String phone = uniqueLocalPhone();
        register(email, phone).andExpect(status().isCreated());
        String code = lastCodeSentTo(whatsAppClient, toE164(phone));

        adminEmails(email);
        postJson("/api/auth/verify-registration", json("email", email, "verificationCode", code))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(UserService.ALREADY_REGISTERED));
        assertThat(userRepository.findByEmail(email)).isEmpty();
    }

    @Test
    void registrationEmailCannotBeChangedToAnAdminEmail() throws Exception {
        String email = uniqueEmail("calon");
        String body = register(email, uniqueLocalPhone()).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String adminEmail = uniqueEmail("admin");
        adminEmails(adminEmail);

        postJson("/api/auth/update-email-registration", json("oldEmail", email, "newEmail", " " + adminEmail + " ",
                "registrationToken", read(body, "registrationToken")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email sudah terdaftar."));
    }

    @Test
    void profileEmailCannotBeChangedToAnAdminEmail() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String access = cookie(login(user.getEmail()), "access_token");
        String adminEmail = uniqueEmail("admin");
        adminEmails(adminEmail);

        mockMvc.perform(post("/api/user/request-profile-otp").cookie(new Cookie("access_token", access))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("changeType", "EMAIL", "newEmail", adminEmail, "currentPassword", PASSWORD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email sudah digunakan oleh pengguna lain"));
        verify(whatsAppClient, never()).send(anyString(), anyString());
    }

    @Test
    void existingAccountListedAsAdminKeepsLoggingInAndGetsAdmin() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        adminEmails(user.getEmail());

        login(user.getEmail());
        assertThat(roles(user)).contains(UserRole.ADMIN);
    }

    @Test
    void refreshDropsAdminRemovedFromConfig() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        adminEmails(user.getEmail());
        MockHttpServletResponse session = login(user.getEmail());
        assertThat(roles(user)).contains(UserRole.ADMIN);

        adminEmails();
        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", cookie(session, "refresh_token"))))
                .andExpect(status().isOk());

        assertThat(roles(user)).doesNotContain(UserRole.ADMIN).contains(UserRole.USER);
    }

    private java.util.Set<UserRole> roles(UserEntity user) {
        return userRepository.findByUserId(user.getUserId()).orElseThrow().getRoles();
    }

    private MockHttpServletResponse login(String email) throws Exception {
        return postJson("/api/auth/login", json("email", email, "password", PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse();
    }

    private ResultActions register(String email, String phone) throws Exception {
        return postJson("/api/auth/register",
                json("name", "Calon Admin", "email", email, "password", PASSWORD, "phoneNumber", phone));
    }

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String cookie(MockHttpServletResponse response, String name) {
        return response.getCookie(name).getValue();
    }
}
