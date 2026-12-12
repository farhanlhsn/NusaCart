package com.TryCatch.NusaCart.security;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.deliverOutsideTransactions;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.json;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.toE164;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueLocalPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.service.otp.OtpService;

/** Batas per IP untuk endpoint autentikasi (profil test mematikannya; di sini dinyalakan). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.rate-limit.enabled=true")
class RateLimitTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WhatsAppClient whatsAppClient;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private OtpService otpService;

    @Test
    void loginEleventhRequestIs429() throws Exception {
        String ip = "203.0.113.7";
        for (int i = 0; i < 10; i++) {
            login(ip, null).andExpect(status().isUnauthorized());
        }

        login(ip, null)
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"))
                .andExpect(jsonPath("$.message").isString());
        // X-Forwarded-For dari klien tidak dipercaya, jadi tidak bisa dipakai untuk lolos dari batas.
        login(ip, "198.51.100.23").andExpect(status().isTooManyRequests());
        // IP lain punya kuota sendiri.
        login("203.0.113.8", null).andExpect(status().isUnauthorized());
    }

    @Test
    void otpRequestsLimitedToFivePerMinutePerIp() throws Exception {
        String ip = "203.0.113.20";
        for (int i = 0; i < 5; i++) {
            forgetPassword(ip).andExpect(status().isOk());
        }
        forgetPassword(ip).andExpect(status().isTooManyRequests());
    }

    @Test
    void ipv6ClientsShareQuotaPerSlash64() throws Exception {
        for (int i = 0; i < 10; i++) {
            login("2001:db8:1:2::" + Integer.toHexString(i + 1), null).andExpect(status().isUnauthorized());
        }
        login("2001:db8:1:2:ffff:ffff:ffff:ffff", null).andExpect(status().isTooManyRequests());
        login("2001:db8:1:3::1", null).andExpect(status().isUnauthorized());
    }

    @Test
    void encodedPathDoesNotBypassLimit() throws Exception {
        String ip = "203.0.113.40";
        for (int i = 0; i < 10; i++) {
            login(ip, null).andExpect(status().isUnauthorized());
        }
        mockMvc.perform(fromIp(post(URI.create("/api/auth/%6Cogin")), ip, null)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("email", uniqueEmail("tidak-ada"), "password", "SalahSekali1")))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void unlistedEndpointsAreNotLimited() throws Exception {
        String ip = "203.0.113.30";
        for (int i = 0; i < 12; i++) {
            int status = mockMvc.perform(fromIp(post("/api/auth/refresh"), ip, null))
                    .andReturn().getResponse().getStatus();
            assertThat(status).isNotEqualTo(429);
        }
    }

    @Test
    void registrationUpdatesAndProfileVerificationAreLimitedPerIp() throws Exception {
        Map<String, Integer> limits = Map.of(
                "/api/auth/update-phone-registration", 5,
                "/api/auth/update-email-registration", 5,
                "/api/user/verify-profile-otp", 10);
        int ipSuffix = 50;
        for (Map.Entry<String, Integer> limit : limits.entrySet()) {
            String ip = "203.0.113." + ipSuffix++;
            for (int i = 0; i < limit.getValue(); i++) {
                int status = postJson(limit.getKey(), ip, json("email", uniqueEmail("x"))).andReturn()
                        .getResponse().getStatus();
                assertThat(status).as("%s permintaan ke-%d", limit.getKey(), i + 1).isNotEqualTo(429);
            }
            postJson(limit.getKey(), ip, json("email", uniqueEmail("x")))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));
        }
    }

    /** Mendaftar banyak email dengan nomor korban dari banyak IP tetap hanya mengirim satu kode per menit. */
    @Test
    void otpToTheSamePhoneIsThrottledAcrossEmailsAndIps() throws Exception {
        deliverOutsideTransactions(whatsAppClient);
        String phone = uniqueLocalPhone();

        register("203.0.113.60", uniqueEmail("korban"), phone).andExpect(status().isCreated());
        register("203.0.113.61", uniqueEmail("korban"), phone)
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("TOO_MANY_REQUESTS"));

        verify(whatsAppClient, times(1)).send(eq(toE164(phone)), anyString());
    }

    @Test
    void forgetPasswordStaysGenericAndSendsNothingWhenThePhoneIsThrottled() throws Exception {
        deliverOutsideTransactions(whatsAppClient);
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        otpService.issue(OtpPurpose.REGISTRATION, uniqueEmail("lain"), null, user.getPhoneNumber());

        postJson("/api/auth/forget_password", "203.0.113.62", json("email", user.getEmail()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isString());

        verify(whatsAppClient, times(1)).send(eq(user.getPhoneNumber()), anyString());
    }

    private ResultActions register(String ip, String email, String phone) throws Exception {
        return postJson("/api/auth/register", ip,
                json("name", "Calon", "email", email, "password", "RahasiaKuat1", "phoneNumber", phone));
    }

    private ResultActions postJson(String path, String ip, String body) throws Exception {
        return mockMvc.perform(fromIp(post(path), ip, null).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String ip, String forwardedFor) throws Exception {
        return mockMvc.perform(fromIp(post("/api/auth/login"), ip, forwardedFor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("email", uniqueEmail("tidak-ada"), "password", "SalahSekali1")));
    }

    private ResultActions forgetPassword(String ip) throws Exception {
        return mockMvc.perform(fromIp(post("/api/auth/forget_password"), ip, null)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("email", uniqueEmail("tidak-ada"))));
    }

    private static MockHttpServletRequestBuilder fromIp(MockHttpServletRequestBuilder builder, String ip,
                                                        String forwardedFor) {
        MockHttpServletRequestBuilder withIp = builder.with(request -> {
            request.setRemoteAddr(ip);
            return request;
        });
        return forwardedFor == null ? withIp : withIp.header("X-Forwarded-For", forwardedFor);
    }
}
