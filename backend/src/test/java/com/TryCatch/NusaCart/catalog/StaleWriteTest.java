package com.TryCatch.NusaCart.catalog;

import static com.TryCatch.NusaCart.catalog.CatalogFixtures.as;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.json;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.token;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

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
import org.springframework.transaction.support.TransactionTemplate;

import com.TryCatch.NusaCart.entity.DiscountEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.repository.DiscountRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

/**
 * Edit produk/promo tidak boleh menimpa stok atau kuota yang diubah checkout sejak formulir dibuka: hanya kolom
 * yang berubah yang ditulis, dan perubahan stok/kuota dari formulir dibandingkan dengan nilai saat formulir dibuka.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StaleWriteTest {

    private static final String STOCK_CHANGED = "Stok berubah sejak formulir dibuka. Muat ulang lalu coba lagi.";
    private static final String QUOTA_CHANGED =
            "Kuota promo berubah sejak formulir dibuka. Muat ulang lalu coba lagi.";

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private ProductRepository productRepository;
    @Autowired private DiscountRepository discountRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private TransactionTemplate transactionTemplate;
    @MockBean private WhatsAppClient whatsAppClient;

    private CatalogFixtures fx;

    @BeforeEach
    void setUp() {
        fx = new CatalogFixtures(context);
    }

    @Test
    void productEditWithUnchangedStockKeepsCheckoutDecrement() throws Exception {
        TokoEntity toko = fx.store();
        ProductEntity product = fx.product(toko, "Produk " + token(), 10_000, 10, true, null);
        setStock(product, 7); // checkout terjadi saat formulir terbuka

        String newName = "Nama Baru " + token();
        update(product, toko, Map.of("productName", newName, "stock", 10, "originalStock", 10))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(7));

        ProductEntity stored = productRepository.findByProductId(product.getProductId()).orElseThrow();
        assertThat(stored.getStock()).isEqualTo(7);
        assertThat(stored.getProductName()).isEqualTo(newName);
    }

    @Test
    void productStockChangeAfterConcurrentCheckoutIs409AndChangesNothing() throws Exception {
        TokoEntity toko = fx.store();
        ProductEntity product = fx.product(toko, "Produk " + token(), 10_000, 10, true, null);
        setStock(product, 7);

        update(product, toko, Map.of("productName", "Nama Lain " + token(), "stock", 15, "originalStock", 10))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(STOCK_CHANGED));

        ProductEntity stored = productRepository.findByProductId(product.getProductId()).orElseThrow();
        assertThat(stored.getStock()).isEqualTo(7);
        assertThat(stored.getProductName()).isEqualTo(product.getProductName());
    }

    @Test
    void productStockChangeFromCurrentValueIsApplied() throws Exception {
        TokoEntity toko = fx.store();
        ProductEntity product = fx.product(toko, "Produk " + token(), 10_000, 10, true, null);

        update(product, toko, Map.of("stock", 15, "originalStock", 10))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock").value(15));
        assertThat(productRepository.findByProductId(product.getProductId()).orElseThrow().getStock()).isEqualTo(15);
    }

    @Test
    void softDeleteDoesNotWriteStaleStock() throws Exception {
        TokoEntity toko = fx.store();
        ProductEntity product = fx.product(toko, "Produk " + token(), 10_000, 10, true, null);

        // Baris dibaca, lalu checkout lain mengurangi stok sebelum perubahan entity di-flush.
        transactionTemplate.executeWithoutResult(status -> {
            ProductEntity loaded = productRepository.findByProductId(product.getProductId()).orElseThrow();
            CompletableFuture.runAsync(() -> setStock(product, 6)).join();
            loaded.setIsActive(false);
        });

        ProductEntity stored = productRepository.findByProductId(product.getProductId()).orElseThrow();
        assertThat(stored.getIsActive()).isFalse();
        assertThat(stored.getStock()).isEqualTo(6);

        // Soft delete lewat API juga hanya menulis is_active.
        ProductEntity other = fx.product(toko, "Produk " + token(), 10_000, 10, true, null);
        mockMvc.perform(delete("/api/products/" + other.getProductId()).with(as(toko.getSeller())))
                .andExpect(status().isOk());
        assertThat(productRepository.findByProductId(other.getProductId()).orElseThrow().getStock()).isEqualTo(10);
    }

    @Test
    void promoEditWithUnchangedQuotaKeepsCheckoutUsage() throws Exception {
        DiscountEntity promo = promo(5);
        setUsage(promo, 4);

        updatePromo(promo, 5, 5, 30)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usageLimit").value(4))
                .andExpect(jsonPath("$.discountPercentage").value(30.0));
        assertThat(usageOf(promo)).isEqualTo(4);
    }

    @Test
    void promoQuotaChangeAfterConcurrentUseIs409() throws Exception {
        DiscountEntity promo = promo(5);
        setUsage(promo, 4);

        updatePromo(promo, 10, 5, 30)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(QUOTA_CHANGED));
        assertThat(usageOf(promo)).isEqualTo(4);

        updatePromo(promo, 10, 4, 30).andExpect(status().isOk()).andExpect(jsonPath("$.usageLimit").value(10));
        assertThat(usageOf(promo)).isEqualTo(10);
    }

    @Test
    void promoEntityFlushDoesNotWriteStaleQuota() {
        DiscountEntity promo = promo(5);
        transactionTemplate.executeWithoutResult(status -> {
            DiscountEntity loaded = discountRepository.findByPromoCode(promo.getPromoCode()).orElseThrow();
            CompletableFuture.runAsync(() -> setUsage(promo, 3)).join();
            loaded.setDescription("deskripsi baru");
        });
        assertThat(usageOf(promo)).isEqualTo(3);
    }

    private ResultActions update(ProductEntity product, TokoEntity toko, Map<String, Object> body) throws Exception {
        return mockMvc.perform(put("/api/products/" + product.getProductId() + "/json").with(as(toko.getSeller()))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private ResultActions updatePromo(DiscountEntity promo, int usageLimit, Integer originalUsageLimit, double pct)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("promoCode", promo.getPromoCode());
        body.put("description", "uji");
        body.put("discountPercentage", pct);
        body.put("usageLimit", usageLimit);
        body.put("originalUsageLimit", originalUsageLimit);
        body.put("validUntil", promo.getValidUntil().getTime());
        return mockMvc.perform(put("/api/discounts/" + promo.getPromoCode())
                .with(user("admin@example.com").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private DiscountEntity promo(int usage) {
        return discountRepository.save(DiscountEntity.builder()
                .promoCode("SW" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .description("uji").discountPercentage(10).usageLimit(usage)
                .validUntil(new Date(System.currentTimeMillis() + 86_400_000L)).build());
    }

    private void setStock(ProductEntity product, int stock) {
        jdbcTemplate.update("UPDATE products SET stock = ? WHERE product_id = ?", stock, product.getProductId());
    }

    private void setUsage(DiscountEntity promo, int usage) {
        jdbcTemplate.update("UPDATE discount_promotion SET usage_limit = ? WHERE promo_code = ?",
                usage, promo.getPromoCode());
    }

    private int usageOf(DiscountEntity promo) {
        return discountRepository.findByPromoCode(promo.getPromoCode()).orElseThrow().getUsageLimit();
    }
}
