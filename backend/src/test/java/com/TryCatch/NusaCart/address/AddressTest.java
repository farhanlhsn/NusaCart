package com.TryCatch.NusaCart.address;

import static com.TryCatch.NusaCart.support.Fixtures.as;
import static com.TryCatch.NusaCart.support.Fixtures.json;
import static com.TryCatch.NusaCart.support.Fixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.support.Fixtures;
import com.fasterxml.jackson.databind.JsonNode;

/** Alamat: properti JSON {@code isUtama}, alamat utama otomatis, dan hapus yang aman untuk pesanan lama. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AddressTest {

    private static final String BASE = "/api/address";

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private AddressRepository addressRepository;
    @MockBean private WhatsAppClient whatsAppClient;

    private Fixtures fx;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(context);
    }

    @Test
    void jsonUsesIsUtama() throws Exception {
        UserEntity user = fx.buyer();
        create(user, "Rumah", null).andExpect(status().isOk());

        create(user, "Kantor", true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isUtama").value(true))
                .andExpect(jsonPath("$.utama").doesNotExist());

        mockMvc.perform(get(BASE).with(as(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isUtama").exists())
                .andExpect(jsonPath("$[0].utama").doesNotExist());
        assertThat(mainJalan(user)).containsExactly("Kantor");
    }

    @Test
    void rejectsMalformedPhoneAndPostalCode() throws Exception {
        UserEntity user = fx.buyer();
        Map<String, Object> badPhone = body("Rumah", null);
        badPhone.put("phoneNumber", "abc");
        mockMvc.perform(post(BASE + "/new_address").with(as(user)).contentType(MediaType.APPLICATION_JSON).content(json(badPhone)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phoneNumber").value("Nomor telepon harus 8-15 digit angka"));

        Map<String, Object> badPostal = body("Rumah", null);
        badPostal.put("kodePos", "12");
        mockMvc.perform(post(BASE + "/new_address").with(as(user)).contentType(MediaType.APPLICATION_JSON).content(json(badPostal)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.kodePos").value("Kode pos harus 5 digit angka"));
        assertThat(mainJalan(user)).isEmpty();
    }

    @Test
    void firstAddressBecomesPrimary() throws Exception {
        UserEntity user = fx.buyer();

        create(user, "Pertama", false).andExpect(status().isOk()).andExpect(jsonPath("$.isUtama").value(true));
        create(user, "Kedua", null).andExpect(status().isOk()).andExpect(jsonPath("$.isUtama").value(false));
        assertThat(mainJalan(user)).containsExactly("Pertama");
    }

    @Test
    void updateWithoutFlagKeepsPrimary() throws Exception {
        UserEntity user = fx.buyer();
        long main = id(create(user, "Utama", true));
        long other = id(create(user, "Lain", null));

        update(user, main, "Utama Baru", null).andExpect(status().isOk()).andExpect(jsonPath("$.isUtama").value(true));
        update(user, other, "Lain Baru", null).andExpect(status().isOk()).andExpect(jsonPath("$.isUtama").value(false));
        assertThat(mainJalan(user)).containsExactly("Utama Baru");

        update(user, other, "Lain Baru", true).andExpect(status().isOk()).andExpect(jsonPath("$.isUtama").value(true));
        assertThat(mainJalan(user)).containsExactly("Lain Baru");
    }

    @Test
    void deletingPrimaryPromotesAnother() throws Exception {
        UserEntity user = fx.buyer();
        long first = id(create(user, "Satu", null));
        create(user, "Dua", null);
        create(user, "Tiga", null);

        mockMvc.perform(delete(BASE + "/remove_address/" + first).with(as(user))).andExpect(status().isNoContent());

        JsonNode list = read(mockMvc.perform(get(BASE).with(as(user))).andExpect(status().isOk()));
        assertThat(jalan(list)).containsExactlyInAnyOrder("Dua", "Tiga");
        assertThat(mainJalan(user)).hasSize(1);

        mockMvc.perform(delete(BASE + "/remove_address/" + first).with(as(user))).andExpect(status().isNotFound());
        mockMvc.perform(delete(BASE + "/remove_address/" + list.get(0).path("addressId").asLong())
                .with(as(fx.buyer()))).andExpect(status().isNotFound());
    }

    @Test
    void addressUsedByOrderCanBeDeleted() throws Exception {
        UserEntity buyer = fx.buyer();
        long used = id(create(buyer, "Jl. Dipakai Pesanan 7", true));
        create(buyer, "Cadangan", null);
        AddressEntity usedEntity = addressRepository.findById((int) used).orElseThrow();
        ProductEntity product = fx.product(fx.store(), 10_000);
        Long orderId = fx.order(buyer, "PENDING_PAYMENT").paymentStatus("UNPAID").address(usedEntity)
                .item(product, 1).insert();

        mockMvc.perform(delete(BASE + "/remove_address/" + used).with(as(buyer))).andExpect(status().isNoContent());

        assertThat(jalan(read(mockMvc.perform(get(BASE).with(as(buyer)))))).containsExactly("Cadangan");
        assertThat(mainJalan(buyer)).containsExactly("Cadangan");
        mockMvc.perform(get("/api/orders/" + orderId).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value(containsString("Jl. Dipakai Pesanan 7")));
        // Alamat yang sudah dihapus tidak bisa dipakai lagi untuk checkout.
        Map<String, Object> checkout = new LinkedHashMap<>();
        checkout.put("addressId", used);
        checkout.put("paymentMethodId", fx.paymentMethod().getId());
        checkout.put("items", List.of(Map.of("productId", product.getProductId(), "quantity", 1)));
        mockMvc.perform(post("/api/orders").with(as(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json(checkout)))
                .andExpect(status().isNotFound());
        update(buyer, used, "Dihapus", null).andExpect(status().isNotFound());
    }

    private ResultActions create(UserEntity user, String jalan, Boolean isUtama) throws Exception {
        return mockMvc.perform(post(BASE + "/new_address").with(as(user))
                .contentType(MediaType.APPLICATION_JSON).content(json(body(jalan, isUtama))));
    }

    private ResultActions update(UserEntity user, long addressId, String jalan, Boolean isUtama) throws Exception {
        return mockMvc.perform(put(BASE + "/update_address/" + addressId).with(as(user))
                .contentType(MediaType.APPLICATION_JSON).content(json(body(jalan, isUtama))));
    }

    private static Map<String, Object> body(String jalan, Boolean isUtama) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("namaPenerima", "Budi");
        body.put("jalan", jalan);
        body.put("kelurahan", "Kel");
        body.put("kecamatan", "Kec");
        body.put("kotaKabupaten", "Kota");
        body.put("provinsi", "Prov");
        body.put("kodePos", "40123");
        body.put("phoneNumber", "081234567890");
        if (isUtama != null) {
            body.put("isUtama", isUtama);
        }
        return body;
    }

    private static long id(ResultActions result) throws Exception {
        return read(result.andExpect(status().isOk())).path("addressId").asLong();
    }

    /** Jalan dari alamat yang ditandai utama, dibaca dari DB (bukan dari JSON). */
    private List<String> mainJalan(UserEntity user) {
        return fx.jdbc().queryForList("SELECT jalan FROM addresses WHERE user_id = ? AND is_utama = TRUE"
                + " AND (deleted IS NULL OR deleted = FALSE)", String.class, user.getUserId());
    }

    private static List<String> jalan(JsonNode list) {
        List<String> values = new ArrayList<>();
        list.forEach(address -> values.add(address.path("jalan").asText()));
        return values;
    }
}
