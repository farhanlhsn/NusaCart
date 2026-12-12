package com.TryCatch.NusaCart.promo;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Date;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.DiscountEntity;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.repository.DiscountRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DiscountAdminTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final long DAY = 86_400_000L;

    @Autowired private MockMvc mockMvc;
    @Autowired private DiscountRepository discountRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private PaymentMethodRepository paymentMethodRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockBean private WhatsAppClient whatsAppClient;

    private static RequestPostProcessor admin() {
        return user("admin@example.com").roles("ADMIN");
    }

    private static String code() {
        return "T8" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private static String body(String code, double pct, int usage, long validUntilOffset) throws Exception {
        return JSON.writeValueAsString(Map.of("promoCode", code, "description", "uji",
                "discountPercentage", pct, "usageLimit", usage,
                "validUntil", new Date(System.currentTimeMillis() + validUntilOffset).getTime()));
    }

    private DiscountEntity save(String code, int usage, long validUntilOffset, Boolean active) {
        return discountRepository.save(DiscountEntity.builder().promoCode(code).description("uji")
                .discountPercentage(10).usageLimit(usage).active(active)
                .validUntil(new Date(System.currentTimeMillis() + validUntilOffset)).build());
    }

    @Test
    void duplicateCodeIs409() throws Exception {
        String code = code();
        mockMvc.perform(post("/api/discounts").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(body(code, 10, 5, DAY))).andExpect(status().isOk());
        mockMvc.perform(post("/api/discounts").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(body(code, 20, 5, DAY)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
        assertThat(discountRepository.findByPromoCode(code).orElseThrow().getDiscountPercentage()).isEqualTo(10);
    }

    @Test
    void deleteUsedPromoDeactivates() throws Exception {
        DiscountEntity used = save(code(), 5, DAY, true);
        UserEntity buyer = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        AddressEntity address = addressRepository.save(AddressEntity.builder().user(buyer).namaPenerima("P")
                .jalan("Jl. 1").kelurahan("K").kecamatan("K").kotaKabupaten("K").provinsi("P").kodePos("12345")
                .phoneNumber("081200000000").isUtama(true).build());
        PaymentMethodEntity pm = paymentMethodRepository.save(PaymentMethodEntity.builder()
                .name("Transfer").type("BANK_TRANSFER").isActive(true).build());
        OrderEntity order = new OrderEntity();
        order.setUser(buyer);
        order.setAddress(address);
        order.setPaymentMethod(pm);
        order.setDiscount(used);
        orderRepository.save(order);

        mockMvc.perform(delete("/api/discounts/" + used.getPromoCode()).with(admin())).andExpect(status().isOk());
        DiscountEntity after = discountRepository.findByPromoCode(used.getPromoCode()).orElseThrow();
        assertThat(after.getActive()).isFalse();

        DiscountEntity unused = save(code(), 5, DAY, true);
        mockMvc.perform(delete("/api/discounts/" + unused.getPromoCode()).with(admin())).andExpect(status().isOk());
        assertThat(discountRepository.findByPromoCode(unused.getPromoCode())).isEmpty();
    }

    @Test
    void publicListHidesExpiredAndInactive() throws Exception {
        String ok = code(), expired = code(), inactive = code(), soldOut = code(), legacy = code();
        save(ok, 5, 2 * DAY, true);
        save(expired, 5, -DAY, true);
        save(inactive, 5, DAY, false);
        save(soldOut, 0, DAY, true);
        save(legacy, 5, DAY, null);

        String json = mockMvc.perform(get("/api/discounts")).andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray()).andReturn().getResponse().getContentAsString();
        assertThat(json).contains(ok, legacy).doesNotContain(expired, inactive, soldOut);
    }

    @Test
    void useEndpointRemoved() throws Exception {
        DiscountEntity promo = save(code(), 5, DAY, true);
        mockMvc.perform(post("/api/discounts/use/" + promo.getPromoCode()).with(admin()))
                .andExpect(status().isNotFound());
        assertThat(discountRepository.findByPromoCode(promo.getPromoCode()).orElseThrow().getUsageLimit()).isEqualTo(5);
    }

    @Test
    void createResponseNotDoubleWrapped() throws Exception {
        mockMvc.perform(post("/api/discounts").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(body(code(), 15, 3, DAY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.promoCode").isString())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void validationRejectsBadInput() throws Exception {
        mockMvc.perform(post("/api/discounts").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(body(code(), 150, 3, DAY)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.discountPercentage").isString());
        mockMvc.perform(post("/api/discounts").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"promoCode\":\"" + code() + "\",\"discountPercentage\":10,\"usageLimit\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.validUntil").isString());
    }

    @Test
    void getByCodeReturnsDtoOr404() throws Exception {
        DiscountEntity promo = save(code(), 5, DAY, true);
        mockMvc.perform(get("/api/discounts/" + promo.getPromoCode()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.promoCode").value(promo.getPromoCode()))
                .andExpect(jsonPath("$.valid").value(true));
        mockMvc.perform(get("/api/discounts/NOPE" + code())).andExpect(status().isNotFound());
    }

    @Test
    void updateKeepsCodeAndCanDeactivate() throws Exception {
        DiscountEntity promo = save(code(), 5, DAY, true);
        String update = JSON.writeValueAsString(Map.of("promoCode", promo.getPromoCode(), "discountPercentage", 25,
                "usageLimit", 7, "active", false, "minPurchase", 50000,
                "validUntil", System.currentTimeMillis() + DAY));
        mockMvc.perform(put("/api/discounts/" + promo.getPromoCode()).with(admin())
                .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.minPurchase").value(50000.0));
    }

    @Test
    @Transactional
    void inactivePromoCannotBeClaimedAtCheckout() {
        DiscountEntity inactive = save(code(), 5, DAY, false);
        DiscountEntity legacy = save(code(), 5, DAY, null);
        assertThat(discountRepository.decrementUsage(inactive.getPromoCode())).isZero();
        assertThat(discountRepository.decrementUsage(legacy.getPromoCode())).isEqualTo(1);
    }
}
