package com.TryCatch.NusaCart.review;

import static com.TryCatch.NusaCart.support.Fixtures.as;
import static com.TryCatch.NusaCart.support.Fixtures.json;
import static com.TryCatch.NusaCart.support.Fixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.ReviewRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.support.Fixtures;
import com.fasterxml.jackson.databind.JsonNode;

/** Ulasan hanya dari pembeli dengan pesanan selesai, satu per produk, dan hanya bisa diubah pemiliknya. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private ReviewRepository reviewRepository;
    @MockBean private WhatsAppClient whatsAppClient;

    private Fixtures fx;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(context);
    }

    @Test
    void cannotReviewWithoutCompletedOrder() throws Exception {
        ProductEntity product = fx.product(fx.store(), 10_000);
        UserEntity buyer = fx.buyer();

        create(buyer, product, 5, "Belum beli")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));

        // Pesanan yang belum selesai (termasuk DELIVERED baru yang belum dikonfirmasi pembeli) belum cukup.
        for (String unfinished : new String[] {"PENDING_PAYMENT", "PAID", "SHIPPED", "DELIVERED", "CANCELLED"}) {
            fx.order(buyer, unfinished).item(product, 1).insert();
        }
        create(buyer, product, 5, "Belum selesai").andExpect(status().isUnprocessableEntity());
        assertThat(fx.jdbc().queryForObject("SELECT COUNT(*) FROM review WHERE product_id = ?", Integer.class,
                product.getProductId())).isZero();

        fx.order(buyer, "COMPLETED").item(product, 1).insert();
        create(buyer, product, 4, "Barang bagus")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(4))
                .andExpect(jsonPath("$.comment").value("Barang bagus"))
                .andExpect(jsonPath("$.userName").value(buyer.getName()))
                .andExpect(jsonPath("$.isMine").value(true));

        // Pesanan lama (sebelum ada status COMPLETED) yang sudah DELIVERED juga dihitung selesai.
        ProductEntity legacyProduct = fx.product(fx.store(), 20_000);
        UserEntity legacyBuyer = fx.buyer();
        fx.order(legacyBuyer, "DELIVERED").legacy().item(legacyProduct, 1).insert();
        create(legacyBuyer, legacyProduct, 5, "Pesanan lama").andExpect(status().isCreated());
    }

    @Test
    void secondReviewSameProductIs409() throws Exception {
        ProductEntity product = fx.product(fx.store(), 10_000);
        UserEntity buyer = fx.buyer();
        fx.order(buyer, "COMPLETED").item(product, 1).insert();
        fx.order(buyer, "COMPLETED").item(product, 2).insert();

        create(buyer, product, 5, "Pertama").andExpect(status().isCreated());
        create(buyer, product, 1, "Kedua")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));

        JsonNode reviews = read(mockMvc.perform(get("/api/reviews/product/" + product.getProductId()))
                .andExpect(status().isOk()));
        assertThat(reviews).hasSize(1);
        assertThat(reviews.get(0).path("comment").asText()).isEqualTo("Pertama");
    }

    @Test
    void cannotEditOthersReview() throws Exception {
        ProductEntity product = fx.product(fx.store(), 10_000);
        UserEntity owner = fx.buyer();
        UserEntity other = fx.buyer();
        fx.order(owner, "COMPLETED").item(product, 1).insert();
        long reviewId = read(create(owner, product, 5, "Asli").andExpect(status().isCreated()))
                .path("reviewId").asLong();

        update(other, reviewId, 1, "Diubah orang lain")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mockMvc.perform(delete("/api/reviews/" + reviewId).with(as(other)))
                .andExpect(status().isForbidden());

        JsonNode asAnonymous = read(mockMvc.perform(get("/api/reviews/product/" + product.getProductId()))
                .andExpect(status().isOk()));
        assertThat(asAnonymous.get(0).path("comment").asText()).isEqualTo("Asli");
        assertThat(asAnonymous.get(0).path("isMine").asBoolean()).isFalse();
        assertThat(asAnonymous.get(0).has("mine")).isFalse();
        assertThat(asAnonymous.get(0).path("userName").asText()).isEqualTo(owner.getName());
        assertThat(asAnonymous.get(0).path("createdAt").asText()).isNotBlank();
        JsonNode asOther = read(mockMvc.perform(get("/api/reviews/product/" + product.getProductId())
                .with(as(other))).andExpect(status().isOk()));
        assertThat(asOther.get(0).path("isMine").asBoolean()).isFalse();

        update(owner, reviewId, 3, "Direvisi")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(3))
                .andExpect(jsonPath("$.comment").value("Direvisi"))
                .andExpect(jsonPath("$.isMine").value(true));
        update(owner, reviewId, 0, " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.rating").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.comment").isNotEmpty());

        mockMvc.perform(delete("/api/reviews/" + reviewId).with(as(owner))).andExpect(status().isNoContent());
        assertThat(reviewRepository.findById((int) reviewId)).isEmpty();
        mockMvc.perform(delete("/api/reviews/" + reviewId).with(as(owner))).andExpect(status().isNotFound());
    }

    @Test
    void anonymousCannotReview() throws Exception {
        ProductEntity product = fx.product(fx.store(), 10_000);
        String body = json(Map.of("rating", 5, "comment", "Anonim"));

        mockMvc.perform(post("/api/reviews/product/" + product.getProductId())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mockMvc.perform(put("/api/reviews/1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/reviews/1")).andExpect(status().isUnauthorized());
    }

    private ResultActions create(UserEntity user, ProductEntity product, int rating, String comment)
            throws Exception {
        return mockMvc.perform(post("/api/reviews/product/" + product.getProductId()).with(as(user))
                .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("rating", rating, "comment", comment))));
    }

    private ResultActions update(UserEntity user, long reviewId, int rating, String comment) throws Exception {
        return mockMvc.perform(put("/api/reviews/" + reviewId).with(as(user))
                .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("rating", rating, "comment", comment))));
    }
}
