package com.TryCatch.NusaCart.catalog;

import static com.TryCatch.NusaCart.catalog.CatalogFixtures.as;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.column;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.json;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.png;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.read;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.token;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.fasterxml.jackson.databind.JsonNode;

/** Katalog produk: listing publik, soft delete, validasi multipart, agregat rating/terjual, produk seller. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private ProductRepository productRepository;
    @Autowired private AppProperties appProperties;
    @MockBean private WhatsAppClient whatsAppClient;

    private CatalogFixtures fx;

    @BeforeEach
    void setUp() {
        fx = new CatalogFixtures(context);
    }

    @Test
    void inactiveProductHiddenFromPublicListAndSearch() throws Exception {
        TokoEntity toko = fx.store();
        CategoryEntity category = fx.category(toko);
        String token = token();
        ProductEntity active = fx.product(toko, "Aktif " + token, 10_000, 5, true, category);
        ProductEntity inactive = fx.product(toko, "Nonaktif " + token, 10_000, 5, false, category);
        String activeId = String.valueOf(active.getProductId());

        List<String> urls = List.of(
                "/api/products?productName=" + token,
                "/api/products?productName=" + token + "&activeOnly=false",
                "/api/products/search?name=" + token,
                "/api/products/toko/" + toko.getIdToko(),
                "/api/products/category/" + category.getIdCategory(),
                "/api/products/seller/" + toko.getSeller().getUserId());
        for (String url : urls) {
            JsonNode page = getPage(url, null);
            assertThat(column(page, "productId")).as(url).containsExactly(activeId);
            assertThat(page.path("totalElements").asLong()).as(url).isEqualTo(1);
        }
        // Detail tetap bisa dibuka (riwayat pesanan, wishlist), dengan status nonaktif.
        mockMvc.perform(get("/api/products/" + inactive.getProductId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false));

        mockMvc.perform(get("/api/products/search").param("name", " ")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void deleteProductIsSoftAndKeepsOrderHistory() throws Exception {
        TokoEntity toko = fx.store();
        ProductEntity product = fx.product(toko, "Dipesan " + token());
        UserEntity buyer = fx.buyer();
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("addressId", fx.address(buyer).getAddressId());
        request.put("paymentMethodId", fx.paymentMethod().getId());
        request.put("items", List.of(Map.of("productId", product.getProductId(), "quantity", 1)));
        JsonNode checkout = read(mockMvc.perform(post("/api/orders").with(as(buyer))
                .contentType(MediaType.APPLICATION_JSON).content(json(request)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long orderId = checkout.path("orderIds").get(0).asLong();

        mockMvc.perform(delete("/api/products/" + product.getProductId()).with(as(fx.store().getSeller())))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/products/" + product.getProductId()).with(as(toko.getSeller())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"));

        ProductEntity stored = productRepository.findByProductId(product.getProductId()).orElseThrow();
        assertThat(stored.getIsActive()).isFalse();
        mockMvc.perform(get("/api/orders/" + orderId).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].productId").value(product.getProductId()))
                .andExpect(jsonPath("$.items[0].productName").value(product.getProductName()));
        assertThat(column(getPage("/api/products/toko/" + toko.getIdToko(), null), "productId")).isEmpty();
    }

    @Test
    void createProductRejectsNegativePrice() throws Exception {
        TokoEntity toko = fx.store();
        UserEntity seller = toko.getSeller();
        String token = token();
        String name = "Harga Minus " + token;
        long filesBefore = productFileCount();

        Map<String, Object> data = productData(toko, name);
        data.put("price", -5000);
        sendProduct(HttpMethod.POST, "/api/products", data, seller)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.price").isNotEmpty());

        data.put("price", 0);
        data.put("stock", -1);
        data.put("productName", "  ");
        sendProduct(HttpMethod.POST, "/api/products", data, seller)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.stock").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.productName").isNotEmpty());

        assertThat(productFileCount()).as("file gambar tidak disimpan untuk data tidak valid").isEqualTo(filesBefore);
        assertThat(column(getPage("/api/products/my?search=" + token, seller), "productId")).isEmpty();

        // Update multipart juga divalidasi.
        ProductEntity product = fx.product(toko, "Valid " + token());
        sendProduct(HttpMethod.PUT, "/api/products/" + product.getProductId(), Map.of("price", -1, "stock", -2), seller)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.stock").isNotEmpty());
        ProductEntity unchanged = productRepository.findByProductId(product.getProductId()).orElseThrow();
        assertThat(unchanged.getPrice()).isEqualTo(10_000.0);
        assertThat(unchanged.getStock()).isEqualTo(10);

        // Data valid dengan stok 0 diterima.
        data.put("price", 15000);
        data.put("stock", 0);
        data.put("productName", name);
        sendProduct(HttpMethod.POST, "/api/products", data, seller)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.productName").value(name))
                .andExpect(jsonPath("$.stock").value(0));
    }

    @Test
    void productCategoryMustBelongToSellerStore() throws Exception {
        TokoEntity mine = fx.store();
        CategoryEntity ownCategory = fx.category(mine);
        CategoryEntity foreign = fx.category(fx.store());
        UserEntity seller = mine.getSeller();

        Map<String, Object> data = productData(mine, "Kategori Asing " + token());
        data.put("idCategory", foreign.getIdCategory());
        sendProduct(HttpMethod.POST, "/api/products", data, seller)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        ProductEntity product = fx.product(mine, "Produk Saya " + token());
        sendProduct(HttpMethod.PUT, "/api/products/" + product.getProductId(),
                Map.of("idCategory", foreign.getIdCategory()), seller)
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/products/" + product.getProductId() + "/json").with(as(seller))
                .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("idCategory", foreign.getIdCategory()))))
                .andExpect(status().isForbidden());
        assertThat(productRepository.findByProductId(product.getProductId()).orElseThrow().getCategory()).isNull();

        data.put("idCategory", ownCategory.getIdCategory());
        sendProduct(HttpMethod.POST, "/api/products", data, seller)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCategory").value(ownCategory.getIdCategory()));
    }

    @Test
    void listingIncludesRatingAndSoldWithoutNPlusOne() throws Exception {
        String token = token();
        UserEntity buyer = fx.buyer();
        UserEntity reviewer = fx.buyer();
        ProductEntity rated = fx.product(fx.store(), "A " + token, 10_000, 50, true, null);
        ProductEntity legacySold = fx.product(fx.store(), "B " + token, 10_000, 50, true, null);
        ProductEntity untouched = fx.product(fx.store(), "C " + token, 10_000, 50, true, null);

        fx.review(buyer, rated, 5);
        fx.review(reviewer, rated, 4);
        fx.review(buyer, legacySold, 3);
        fx.order(buyer, "PAID", "PAID", rated, 2);
        fx.order(buyer, "COMPLETED", "PAID", rated, 1);
        fx.order(buyer, "CANCELLED", "REFUND_REQUIRED", rated, 5);
        fx.order(buyer, "PENDING_PAYMENT", "UNPAID", rated, 7);
        fx.order(buyer, "CONFIRMED", "PAID", legacySold, 2);
        fx.order(buyer, "SHIPPED", "PAID", legacySold, 1);
        fx.order(buyer, "PENDING", "PENDING", legacySold, 9);
        wishlist(buyer, rated);

        String url = "/api/products?productName=" + token + "&sortBy=name&sortDirection=asc";
        JsonNode page = getPage(url, null);
        assertThat(column(page, "productName")).containsExactly("A " + token, "B " + token, "C " + token);
        JsonNode a = page.path("content").get(0);
        JsonNode b = page.path("content").get(1);
        JsonNode c = page.path("content").get(2);
        assertThat(a.path("ratingAvg").asDouble()).isEqualTo(4.5);
        assertThat(a.path("ratingCount").asLong()).isEqualTo(2);
        assertThat(a.path("terjual").asLong()).as("PAID + COMPLETED; batal dan belum bayar tidak dihitung").isEqualTo(3);
        assertThat(b.path("ratingAvg").asDouble()).isEqualTo(3.0);
        assertThat(b.path("ratingCount").asLong()).isEqualTo(1);
        assertThat(b.path("terjual").asLong()).as("CONFIRMED lama = PAID, + SHIPPED").isEqualTo(3);
        assertThat(c.has("ratingAvg")).isTrue();
        assertThat(c.path("ratingAvg").isNull()).isTrue();
        assertThat(c.path("ratingCount").asLong()).isZero();
        assertThat(c.path("terjual").asLong()).isZero();
        assertThat(column(page, "isWishlisted")).as("tamu").containsOnly("false");

        JsonNode mine = getPage(url, buyer);
        assertThat(column(mine, "isWishlisted")).containsExactly("true", "false", "false");

        // Jumlah query tidak bertambah dengan jumlah produk (toko, penjual, gambar, rating, terjual, wishlist).
        long threeProducts = statementsFor(url, buyer);
        for (int i = 0; i < 3; i++) {
            ProductEntity extra = fx.product(fx.store(), "D" + i + " " + token, 10_000, 50, true, null);
            fx.review(reviewer, extra, 2);
            fx.order(buyer, "DELIVERED", "PAID", extra, 1);
            wishlist(buyer, extra);
        }
        assertThat(getPage(url, buyer).path("content")).hasSize(6);
        assertThat(statementsFor(url, buyer)).as("query untuk 6 produk = query untuk 3 produk")
                .isEqualTo(threeProducts);
    }

    @Test
    void sortByNameWorks() throws Exception {
        TokoEntity toko = fx.store();
        String token = token();
        fx.product(toko, "Beta " + token);
        fx.product(toko, "Alfa " + token);
        fx.product(toko, "Charlie " + token);
        String base = "/api/products?tokoId=" + toko.getIdToko();

        assertThat(column(getPage(base + "&sortBy=name&sortDirection=asc", null), "productName"))
                .containsExactly("Alfa " + token, "Beta " + token, "Charlie " + token);
        assertThat(column(getPage(base + "&sortBy=productName&sortDirection=desc", null), "productName"))
                .containsExactly("Charlie " + token, "Beta " + token, "Alfa " + token);
        assertThat(column(getPage("/api/products/search?name=" + token + "&sortBy=productName", null), "productName"))
                .containsExactly("Alfa " + token, "Beta " + token, "Charlie " + token);

        mockMvc.perform(get(base + "&sortBy=terbang")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void myProductsReturnsOnlyOwn() throws Exception {
        TokoEntity toko = fx.store();
        UserEntity seller = toko.getSeller();
        String token = token();
        ProductEntity active = fx.product(toko, "Kopi " + token, 10_000, 5, true, null);
        ProductEntity inactive = fx.product(toko, "Teh " + token, 10_000, 5, false, null);
        fx.product(fx.store(), "Kopi " + token);

        JsonNode page = getPage("/api/products/my", seller);
        assertThat(column(page, "productId")).as("termasuk produk nonaktif, terbaru dulu")
                .containsExactly(String.valueOf(inactive.getProductId()), String.valueOf(active.getProductId()));
        assertThat(page.path("totalElements").asLong()).isEqualTo(2);
        assertThat(page.path("page").asInt()).isZero();
        assertThat(page.path("size").asInt()).isEqualTo(10);
        assertThat(page.path("totalPages").asInt()).isEqualTo(1);

        assertThat(column(getPage("/api/products/my?search=kopi", seller), "productId"))
                .containsExactly(String.valueOf(active.getProductId()));
        JsonNode second = getPage("/api/products/my?page=1&size=1", seller);
        assertThat(column(second, "productId")).containsExactly(String.valueOf(active.getProductId()));
        assertThat(second.path("totalPages").asInt()).isEqualTo(2);

        mockMvc.perform(get("/api/products/my").with(as(fx.buyer()))).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/products/my")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/products/my?size=101").with(as(seller))).andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- helpers

    private JsonNode getPage(String url, UserEntity user) throws Exception {
        var request = get(url);
        if (user != null) {
            request.with(as(user));
        }
        return read(mockMvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private void wishlist(UserEntity user, ProductEntity product) throws Exception {
        mockMvc.perform(post("/api/wishlist/" + product.getProductId()).with(as(user)))
                .andExpect(status().isCreated());
    }

    private long statementsFor(String url, UserEntity user) throws Exception {
        Statistics stats = fx.measure(() -> getPage(url, user));
        return stats.getPrepareStatementCount();
    }

    private Map<String, Object> productData(TokoEntity toko, String name) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productName", name);
        data.put("description", "Deskripsi");
        data.put("price", 25_000);
        data.put("stock", 3);
        data.put("idToko", toko.getIdToko());
        data.put("generalCategory", "ELEKTRONIK");
        return data;
    }

    private ResultActions sendProduct(HttpMethod method, String url, Map<String, Object> data, UserEntity seller)
            throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart(method, url);
        if (method == HttpMethod.POST) {
            request.file(new MockMultipartFile("images", "foto.png", "image/png", png()));
        }
        RequestPostProcessor auth = as(seller);
        return mockMvc.perform(request.param("productData", json(data)).with(auth));
    }

    private long productFileCount() throws IOException {
        Path dir = Path.of(appProperties.getUpload().getDir(), "products");
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.count();
        }
    }
}
