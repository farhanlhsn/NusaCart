package com.TryCatch.NusaCart.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

import jakarta.servlet.http.Cookie;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.admin.emails=Boss@Example.com, other@example.com")
class SecurityMatrixTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AdminRoleSynchronizer adminRoleSynchronizer;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @ParameterizedTest(name = "{0} {1} as {2} -> {3}")
    @CsvSource({
            "POST,/api/discounts,ANON,401",
            "POST,/api/discounts,USER,403",
            "PUT,/api/discounts/ABC,SELLER,403",
            "DELETE,/api/discounts/ABC,USER,403",
            "PUT,/api/reviews/1,ANON,401",
            "POST,/api/products,ANON,401",
            "POST,/api/products,USER,403",
            "PUT,/api/toko/1,USER,403",
            "PUT,/api/toko/1,ANON,401",
            "GET,/api/admin/anything,SELLER,403",
            "GET,/api/admin/anything,ANON,401",
            "GET,/api/seller/orders,USER,403",
            "POST,/api/seller/register,SELLER,403",
            "GET,/api/orders,ANON,401",
            "POST,/api/auth/logout,ANON,200",
    })
    void authorizationMatrix(String method, String path, String role, int expected) throws Exception {
        MockHttpServletRequestBuilder req = request(HttpMethod.valueOf(method), path)
                .contentType(MediaType.APPLICATION_JSON).content("{}");
        if (!"ANON".equals(role)) {
            req = req.with(user("tester").roles(role));
        }
        MvcResult result = mockMvc.perform(req).andReturn();
        assertThat(result.getResponse().getStatus()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "anonymous GET {0} is public")
    @CsvSource({
            "/api/products/1", "/api/products/search?query=a", "/api/products", "/api/toko",
            "/api/categories", "/api/general-categories", "/api/reviews/product/1",
            "/api/payment-methods", "/api/discounts", "/api/discounts/ABC"
    })
    void anonymousGetIsPublic(String path) throws Exception {
        int status = mockMvc.perform(get(path)).andReturn().getResponse().getStatus();
        assertThat(status).isNotIn(401, 403);
    }

    @ParameterizedTest(name = "anonymous HEAD {0} is public")
    @CsvSource({"/api/products", "/api/products/1", "/api/toko", "/api/categories", "/api/discounts"})
    void anonymousHeadIsPublic(String path) throws Exception {
        int status = mockMvc.perform(head(path)).andReturn().getResponse().getStatus();
        assertThat(status).isNotIn(401, 403);
    }

    @Test
    void sellerOnlyGetStaysProtectedForHead() throws Exception {
        mockMvc.perform(head("/api/products/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(head("/api/products/my").with(user("u").roles("USER"))).andExpect(status().isForbidden());
    }

    @Test
    void publicGetIgnoresInvalidToken() throws Exception {
        mockMvc.perform(get("/api/products").cookie(new Cookie("access_token", "rusak")))
                .andExpect(status().isOk());
    }

    @Test
    void invalidTokenOnProtectedEndpointIs401() throws Exception {
        mockMvc.perform(get("/api/orders").cookie(new Cookie("access_token", "rusak")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void errorBodyHasContractShape() throws Exception {
        mockMvc.perform(request(HttpMethod.POST, "/api/discounts").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void adminRoleGrantedFromConfigAndRevoked() {
        UserEntity u = new UserEntity();
        u.setEmail("boss@example.com");
        u.setRoles(new HashSet<>(Set.of(UserRole.USER)));
        adminRoleSynchronizer.sync(u);
        assertThat(u.getRoles()).contains(UserRole.ADMIN);

        u.setEmail("nobody@example.com");
        adminRoleSynchronizer.sync(u);
        assertThat(u.getRoles()).doesNotContain(UserRole.ADMIN);
    }

    @Test
    void adminCanReachAdminAreaButNotSellerWrites() throws Exception {
        int adminStatus = mockMvc.perform(get("/api/admin/anything").with(user("a").roles("ADMIN")))
                .andReturn().getResponse().getStatus();
        assertThat(adminStatus).isNotIn(401, 403);

        mockMvc.perform(request(HttpMethod.POST, "/api/products").with(user("a").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }
}
