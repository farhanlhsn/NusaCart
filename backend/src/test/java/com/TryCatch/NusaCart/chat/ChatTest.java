package com.TryCatch.NusaCart.chat;

import static com.TryCatch.NusaCart.support.Fixtures.as;
import static com.TryCatch.NusaCart.support.Fixtures.json;
import static com.TryCatch.NusaCart.support.Fixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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

import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.support.Fixtures;
import com.fasterxml.jackson.databind.JsonNode;

/** Daftar percakapan, urutan riwayat, validasi penerima/isi pesan, dan respons laporan. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ChatTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @MockBean private WhatsAppClient whatsAppClient;

    private Fixtures fx;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(context);
    }

    @Test
    void conversationsListedForBuyerAndSeller() throws Exception {
        TokoEntity toko = fx.store();
        UserEntity seller = toko.getSeller();
        UserEntity buyer1 = fx.buyer();
        UserEntity buyer2 = fx.buyer();

        send(buyer1, seller, "Halo, stok ada?").andExpect(status().isOk());
        send(buyer2, seller, "Permisi kak").andExpect(status().isOk());
        send(seller, buyer1, "Ada kak, silakan dipesan").andExpect(status().isOk());

        JsonNode sellerList = conversations(seller);
        assertThat(partnerIds(sellerList)).as("terbaru dulu")
                .containsExactly(buyer1.getUserId(), buyer2.getUserId());
        JsonNode withBuyer1 = sellerList.get(0);
        assertThat(withBuyer1.path("partnerName").asText()).isEqualTo(buyer1.getName());
        assertThat(withBuyer1.path("lastMessage").asText()).isEqualTo("Ada kak, silakan dipesan");
        assertThat(withBuyer1.path("lastMessageAt").asText()).isNotBlank();
        assertThat(withBuyer1.path("tokoId").isNull()).as("pembeli tanpa toko").isTrue();
        assertThat(sellerList.get(1).path("lastMessage").asText()).isEqualTo("Permisi kak");

        JsonNode buyerList = conversations(buyer1);
        assertThat(buyerList).hasSize(1);
        JsonNode withSeller = buyerList.get(0);
        assertThat(withSeller.path("partnerId").asInt()).isEqualTo(seller.getUserId());
        assertThat(withSeller.path("partnerName").asText()).isEqualTo(seller.getName());
        assertThat(withSeller.has("partnerAvatar")).isTrue();
        assertThat(withSeller.path("tokoId").asInt()).isEqualTo(toko.getIdToko());
        assertThat(withSeller.path("tokoName").asText()).isEqualTo(toko.getNamaToko());
        assertThat(withSeller.path("lastMessage").asText()).isEqualTo("Ada kak, silakan dipesan");

        assertThat(conversations(fx.buyer())).isEmpty();
    }

    @Test
    void historySortedAscendingWithCreatedAt() throws Exception {
        UserEntity buyer = fx.buyer();
        UserEntity seller = fx.store().getSeller();
        // Baris versi lama: hanya jam "HH:mm" tanpa tanggal.
        fx.jdbc().update("INSERT INTO buyer_seller_chat (sender_id, receiver_id, message, timestamp)"
                + " VALUES (?, ?, ?, ?)", buyer.getUserId(), seller.getUserId(), "Pesan lama", "08:15");
        send(buyer, seller, "Satu").andExpect(status().isOk());
        send(seller, buyer, "Dua").andExpect(status().isOk());
        send(buyer, seller, "Tiga").andExpect(status().isOk());

        for (UserEntity viewer : List.of(buyer, seller)) {
            UserEntity partner = viewer == buyer ? seller : buyer;
            JsonNode history = read(mockMvc.perform(get("/api/chat/history")
                    .param("receiverId", String.valueOf(partner.getUserId())).with(as(viewer)))
                    .andExpect(status().isOk()));
            List<String> messages = new ArrayList<>();
            history.forEach(item -> messages.add(item.path("message").asText()));
            assertThat(messages).containsExactly("Pesan lama", "Satu", "Dua", "Tiga");

            JsonNode legacy = history.get(0);
            assertThat(legacy.path("createdAt").isNull()).isTrue();
            assertThat(legacy.path("timestamp").asText()).isEqualTo("08:15");
            LocalDateTime previous = null;
            for (int i = 1; i < history.size(); i++) {
                LocalDateTime createdAt = LocalDateTime.parse(history.get(i).path("createdAt").asText());
                assertThat(history.get(i).path("timestamp").asText()).matches("\\d{2}:\\d{2}");
                if (previous != null) {
                    assertThat(createdAt).isAfterOrEqualTo(previous);
                }
                previous = createdAt;
            }
        }
    }

    @Test
    void cannotSendToSelf() throws Exception {
        UserEntity buyer = fx.buyer();
        UserEntity seller = fx.store().getSeller();

        send(buyer, buyer, "Ke diri sendiri")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        Map<String, Object> unknownReceiver = Map.of("receiverId", 987_654_321, "message", "Halo");
        mockMvc.perform(post("/api/chat/send").with(as(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json(unknownReceiver)))
                .andExpect(status().isNotFound());
        send(buyer, seller, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.message").isNotEmpty());
        send(buyer, seller, "x".repeat(2001))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.message").isNotEmpty());

        String longest = "y".repeat(2000);
        send(buyer, seller, longest)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.senderId").value(buyer.getUserId()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
        JsonNode history = read(mockMvc.perform(get("/api/chat/history")
                .param("receiverId", String.valueOf(seller.getUserId())).with(as(buyer))).andExpect(status().isOk()));
        assertThat(history).hasSize(1);
        assertThat(history.get(0).path("message").asText()).isEqualTo(longest);
    }

    @Test
    void reportRespondsWithJsonMessage() throws Exception {
        UserEntity reporter = fx.buyer();
        UserEntity reported = fx.store().getSeller();

        report(reporter, reported.getUserId(), "Penipuan")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").isNotEmpty());
        report(reporter, reporter.getUserId(), "Penipuan").andExpect(status().isUnprocessableEntity());
        report(reporter, 987_654_321, "Penipuan").andExpect(status().isNotFound());
        report(reporter, reported.getUserId(), " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").isNotEmpty());
    }

    private ResultActions send(UserEntity from, UserEntity to, String message) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("receiverId", to.getUserId());
        body.put("message", message);
        return mockMvc.perform(post("/api/chat/send").with(as(from))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private ResultActions report(UserEntity reporter, int reportedUserId, String reason) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reportedUserId", reportedUserId);
        body.put("reason", reason);
        body.put("description", "Meminta transfer di luar aplikasi");
        return mockMvc.perform(post("/api/chat/report").with(as(reporter))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private JsonNode conversations(UserEntity user) throws Exception {
        return read(mockMvc.perform(get("/api/chat/conversations").with(as(user))).andExpect(status().isOk()));
    }

    private static List<Integer> partnerIds(JsonNode list) {
        List<Integer> ids = new ArrayList<>();
        list.forEach(item -> ids.add(item.path("partnerId").asInt()));
        return ids;
    }
}
