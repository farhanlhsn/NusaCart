package com.TryCatch.NusaCart.auth;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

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
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

/** POST /api/seller/register menambah peran SELLER pada data user terbaru, bukan pada principal yang usang. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SellerRegistrationTest {

    private static final String PASSWORD = "PasswordLama1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokoRepository tokoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @Test
    void registerSellerGrantsRoleAndCreatesStore() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        String storeName = "Toko " + UUID.randomUUID().toString().substring(0, 8);

        registerSeller(user, storeName).andExpect(status().isCreated());

        assertThat(storedUser(user).getRoles()).contains(UserRole.USER, UserRole.SELLER);
        assertThat(tokoRepository.existsByNamaToko(storeName)).isTrue();
    }

    @Test
    void registerSellerDoesNotWriteBackStalePrincipal() throws Exception {
        // Principal dibaca filter di awal request; password diganti (mis. reset) sebelum service menyimpan.
        UserEntity stalePrincipal = createVerifiedUser(userRepository, passwordEncoder, PASSWORD);
        UserEntity current = storedUser(stalePrincipal);
        current.setPassword(passwordEncoder.encode("PasswordBaru1"));
        userRepository.save(current);

        registerSeller(stalePrincipal, "Toko " + UUID.randomUUID().toString().substring(0, 8))
                .andExpect(status().isCreated());

        UserEntity stored = storedUser(stalePrincipal);
        assertThat(passwordEncoder.matches("PasswordBaru1", stored.getPassword())).isTrue();
        assertThat(stored.getRoles()).contains(UserRole.SELLER);
    }

    private ResultActions registerSeller(UserEntity principal, String storeName) throws Exception {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        return mockMvc.perform(post("/api/seller/register").with(authentication(auth))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(
                        "namaToko", storeName,
                        "alamatToko", "Jl. Merdeka 1, Bandung",
                        "noTelpToko", "081234567890",
                        "emailToko", uniqueEmail("toko"),
                        "descriptionToko", "Toko uji")));
    }

    private UserEntity storedUser(UserEntity user) {
        return userRepository.findByUserId(user.getUserId()).orElseThrow();
    }
}
