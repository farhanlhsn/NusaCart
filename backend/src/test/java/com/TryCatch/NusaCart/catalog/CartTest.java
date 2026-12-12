package com.TryCatch.NusaCart.catalog;

import static com.TryCatch.NusaCart.catalog.CatalogFixtures.as;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.json;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.fasterxml.jackson.databind.JsonNode;

/** Keranjang: validasi jumlah dan stok, penggabungan item, kepemilikan item, dan data toko per item. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockBean private WhatsAppClient whatsAppClient;

    private CatalogFixtures fx;

    @BeforeEach
    void setUp() {
        fx = new CatalogFixtures(context);
    }

    @Test
    void addRejectsZeroAndOverStock() throws Exception {
        UserEntity buyer = fx.buyer();
        ProductEntity product = fx.product(fx.store(), "Stok Tiga " + CatalogFixtures.token(), 10_000, 3, true, null);

        add(buyer, product.getProductId(), 0).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.quantity").isNotEmpty());
        add(buyer, product.getProductId(), -2).andExpect(status().isBadRequest());
        add(buyer, product.getProductId(), null).andExpect(status().isBadRequest());
        add(buyer, null, 1).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.productId").isNotEmpty());
        add(buyer, product.getProductId(), 4).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        assertThat(cart(buyer)).isEmpty();

        add(buyer, product.getProductId(), 3).andExpect(status().isOk());
        add(buyer, product.getProductId(), 1).andExpect(status().isUnprocessableEntity());
        long itemId = cart(buyer).get(0).path("cartItemId").asLong();

        updateQuantity(buyer, itemId, 4).andExpect(status().isUnprocessableEntity());
        updateQuantity(buyer, itemId, 0).andExpect(status().isBadRequest());
        updateQuantity(buyer, itemId, 2).andExpect(status().isOk());
        assertThat(cart(buyer).get(0).path("quantity").asInt()).isEqualTo(2);

        add(buyer, 999_999_999, 1).andExpect(status().isNotFound());
    }

    @Test
    void addRejectsInactiveProduct() throws Exception {
        UserEntity buyer = fx.buyer();
        ProductEntity inactive = fx.product(fx.store(), "Nonaktif " + CatalogFixtures.token(), 10_000, 5, false, null);

        add(buyer, inactive.getProductId(), 1).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        assertThat(cart(buyer)).isEmpty();
    }

    @Test
    void addSameProductTwiceMergesQuantity() throws Exception {
        UserEntity buyer = fx.buyer();
        TokoEntity toko = fx.store();
        ProductEntity product = fx.product(toko, "Gabung " + CatalogFixtures.token(), 12_500, 10, true, null);

        add(buyer, product.getProductId(), 1).andExpect(status().isOk());
        add(buyer, product.getProductId(), 2).andExpect(status().isOk());

        List<JsonNode> items = cart(buyer);
        assertThat(items).hasSize(1);
        JsonNode item = items.get(0);
        assertThat(item.path("quantity").asInt()).isEqualTo(3);
        assertThat(item.path("cartItemId").asLong()).isPositive();
        assertThat(item.path("id").asLong()).as("nama lama tetap ada").isEqualTo(item.path("cartItemId").asLong());
        assertThat(item.path("productId").asInt()).isEqualTo(product.getProductId());
        assertThat(item.path("productName").asText()).isEqualTo(product.getProductName());
        assertThat(item.path("price").asDouble()).isEqualTo(12_500.0);
        assertThat(item.path("stock").asInt()).isEqualTo(10);
        assertThat(item.path("isActive").asBoolean()).isTrue();
        assertThat(item.path("imageUrl").asText()).isEqualTo("/uploads/products/uji.png");
        assertThat(item.path("storeId").asInt()).isEqualTo(toko.getIdToko());
        assertThat(item.path("storeName").asText()).isEqualTo(toko.getNamaToko());
        assertThat(item.path("storeLocation").asText()).isEqualTo("Kota Bandung");
    }

    @Test
    void concurrentAddsKeepOneCartAndOneItem() throws Exception {
        for (int round = 0; round < 3; round++) {
            UserEntity buyer = fx.buyer();
            ProductEntity product = fx.product(fx.store(), "Serentak " + CatalogFixtures.token(), 10_000, 10, true,
                    null);
            CyclicBarrier start = new CyclicBarrier(3);
            ExecutorService pool = Executors.newFixedThreadPool(3);
            try {
                List<Future<Integer>> results = new ArrayList<>();
                for (int i = 0; i < 3; i++) {
                    results.add(pool.submit(() -> {
                        start.await(10, TimeUnit.SECONDS);
                        return add(buyer, product.getProductId(), 1).andReturn().getResponse().getStatus();
                    }));
                }
                for (Future<Integer> result : results) {
                    assertThat(result.get(30, TimeUnit.SECONDS)).isEqualTo(200);
                }
            } finally {
                pool.shutdownNow();
            }
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM carts WHERE user_id = ?", Integer.class,
                    buyer.getUserId())).as("putaran %d", round).isEqualTo(1);
            List<JsonNode> items = cart(buyer);
            assertThat(items).hasSize(1);
            assertThat(items.get(0).path("quantity").asInt()).isEqualTo(3);
        }
    }

    @Test
    void cannotDeleteOtherUsersCartItem() throws Exception {
        UserEntity owner = fx.buyer();
        UserEntity other = fx.buyer();
        ProductEntity product = fx.product(fx.store(), "Milik Orang " + CatalogFixtures.token());
        add(owner, product.getProductId(), 2).andExpect(status().isOk());
        long itemId = cart(owner).get(0).path("cartItemId").asLong();

        mockMvc.perform(delete("/api/cart/" + itemId).with(as(other)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        updateQuantity(other, itemId, 1).andExpect(status().isNotFound());
        assertThat(cart(owner)).hasSize(1);
        assertThat(cart(owner).get(0).path("quantity").asInt()).isEqualTo(2);

        mockMvc.perform(delete("/api/cart/999999999").with(as(owner))).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/cart/" + itemId).with(as(owner))).andExpect(status().isOk());
        assertThat(cart(owner)).isEmpty();
    }

    @Test
    void cartWithImagelessProductLoads() throws Exception {
        UserEntity buyer = fx.buyer();
        TokoEntity toko = fx.store();
        ProductEntity imageless = fx.imagelessProduct(toko);
        ProductEntity normal = fx.product(toko, "Bergambar " + CatalogFixtures.token());
        add(buyer, imageless.getProductId(), 1).andExpect(status().isOk());
        add(buyer, normal.getProductId(), 1).andExpect(status().isOk());

        List<JsonNode> items = cart(buyer);
        assertThat(items).hasSize(2);
        assertThat(items.get(0).path("productId").asInt()).isEqualTo(imageless.getProductId());
        assertThat(items.get(0).path("imageUrl").isNull()).isTrue();
        assertThat(items.get(1).path("imageUrl").asText()).isEqualTo("/uploads/products/uji.png");
    }

    // ---------------------------------------------------------------- helpers

    private ResultActions add(UserEntity user, Integer productId, Integer quantity) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        return mockMvc.perform(post("/api/cart").with(as(user))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private ResultActions updateQuantity(UserEntity user, long itemId, int quantity) throws Exception {
        return mockMvc.perform(put("/api/cart/" + itemId + "?quantity=" + quantity).with(as(user)));
    }

    private List<JsonNode> cart(UserEntity user) throws Exception {
        JsonNode body = read(mockMvc.perform(get("/api/cart").with(as(user))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        List<JsonNode> items = new ArrayList<>();
        body.forEach(items::add);
        return items;
    }
}
