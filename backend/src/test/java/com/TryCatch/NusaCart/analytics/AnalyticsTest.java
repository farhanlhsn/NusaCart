package com.TryCatch.NusaCart.analytics;

import static com.TryCatch.NusaCart.support.Fixtures.as;
import static com.TryCatch.NusaCart.support.Fixtures.read;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import com.TryCatch.NusaCart.dto.SalesAnalyticsDTO;
import com.TryCatch.NusaCart.dto.SalesSummaryResponseDTO;
import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.service.SalesAnalyticsService;
import com.TryCatch.NusaCart.service.UserService;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.support.Fixtures;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Analitik seller: hanya item toko sendiri, status penjualan PAID..COMPLETED, rentang tanggal, dan periode. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AnalyticsTest {

    private static final String ANALYTICS = "/api/seller/analytics";

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private TokoRepository tokoRepository;
    @Autowired private UserService userService;
    @Autowired private TransactionTemplate transactionTemplate;
    @MockBean private WhatsAppClient whatsAppClient;

    private Fixtures fx;

    @BeforeEach
    void setUp() {
        fx = new Fixtures(context);
    }

    @Test
    void revenueCountsOnlyOwnStoreItemsOnce() throws Exception {
        TokoEntity storeA = fx.store();
        TokoEntity storeB = fx.store();
        CategoryEntity mainCategory = fx.category(storeA, "Utama");
        CategoryEntity sideCategory = fx.category(storeA, "Samping");
        ProductEntity a1 = fx.product(storeA, 10_000, mainCategory);
        ProductEntity a2 = fx.product(storeA, 5_000, sideCategory);
        ProductEntity a3 = fx.product(storeA, 3_000);
        ProductEntity b1 = fx.product(storeB, 7_000);
        UserEntity buyer1 = fx.buyer();
        UserEntity buyer2 = fx.buyer();

        // Pesanan lama multi-toko (CONFIRMED = PAID): 2 item toko A + 1 item toko B, harga = subtotal baris.
        fx.order(buyer1, "CONFIRMED").legacy().at(LocalDateTime.of(2025, 3, 10, 9, 0))
                .item(a1, 2).item(a2, 1).item(b1, 1).insert();
        fx.order(buyer2, "COMPLETED").at(LocalDateTime.of(2025, 3, 11, 15, 0)).item(a3, 3).insert();
        // Bukan penjualan atau di luar rentang.
        fx.order(buyer2, "PENDING_PAYMENT").paymentStatus("UNPAID").at(LocalDateTime.of(2025, 3, 10, 11, 0))
                .item(a1, 1).insert();
        fx.order(fx.buyer(), "CANCELLED").paymentStatus("REFUND_REQUIRED").at(LocalDateTime.of(2025, 3, 11, 8, 0))
                .item(a1, 5).insert();
        fx.order(buyer1, "COMPLETED").at(LocalDateTime.of(2025, 3, 12, 0, 0)).item(a1, 1).insert();

        JsonNode summary = read(perform(get(ANALYTICS + "/summary"), storeA, "2025-03-10", "2025-03-11")
                .andExpect(status().isOk()));
        assertThat(summary.path("totalRevenue").asDouble()).isEqualTo(34_000);
        assertThat(summary.path("totalOrders").asLong()).isEqualTo(2);
        assertThat(summary.path("totalProductsSold").asLong()).isEqualTo(6);
        assertThat(summary.path("averageOrderValue").asDouble()).isEqualTo(17_000);
        assertThat(summary.path("totalCustomers").asLong()).isEqualTo(2);

        JsonNode full = read(perform(get(ANALYTICS), storeA, "2025-03-10", "2025-03-11").andExpect(status().isOk()));
        assertThat(full.path("summary").path("totalRevenue").asDouble()).isEqualTo(34_000);
        assertThat(full.path("summary").path("totalOrders").asLong()).isEqualTo(2);
        assertThat(full.path("summary").path("totalProductsSold").asLong()).isEqualTo(6);

        JsonNode top = full.path("topProducts");
        assertThat(values(top, "productId")).as("urut jumlah terjual, tanpa produk toko B")
                .containsExactly(a3.getProductId().toString(), a1.getProductId().toString(),
                        a2.getProductId().toString());
        assertThat(top.get(1).path("quantitySold").asLong()).isEqualTo(2);
        assertThat(top.get(1).path("revenue").asDouble()).isEqualTo(20_000);
        assertThat(top.get(1).path("imageUrl").asText()).isEqualTo("/uploads/products/uji.png");
        assertThat(top.get(1).path("price").asDouble()).isEqualTo(10_000);

        JsonNode categories = full.path("categorySales");
        assertThat(values(categories, "categoryName")).containsExactly(mainCategory.getNamaCategory(),
                "Tanpa Kategori", sideCategory.getNamaCategory());
        assertThat(values(categories, "revenue")).containsExactly("20000.0", "9000.0", "5000.0");

        JsonNode daily = full.path("dailySales");
        assertThat(values(daily, "date")).containsExactly("2025-03-10", "2025-03-11");
        assertThat(values(daily, "revenue")).containsExactly("25000.0", "9000.0");
        assertThat(values(daily, "orderCount")).containsExactly("1", "1");
        assertThat(values(daily, "productsSold")).containsExactly("3", "3");

        JsonNode monthly = full.path("monthlySales");
        assertThat(values(monthly, "month")).containsExactly("2025-03");
        assertThat(monthly.get(0).path("revenue").asDouble()).isEqualTo(34_000);
        assertThat(monthly.get(0).path("orderCount").asLong()).isEqualTo(2);

        JsonNode revenue = full.path("revenueAnalytics");
        assertThat(revenue.path("totalRevenue").asDouble()).isEqualTo(34_000);
        assertThat(revenue.path("averageDailyRevenue").asDouble()).isEqualTo(17_000);
        assertThat(revenue.path("bestPerformingDay").asText()).isEqualTo("2025-03-10");
        assertThat(revenue.path("highestDayRevenue").asDouble()).isEqualTo(25_000);
        assertThat(revenue.path("worstPerformingDay").asText()).isEqualTo("2025-03-11");
        assertThat(revenue.path("lowestDayRevenue").asDouble()).isEqualTo(9_000);

        // Filter status hanya membatasi grafik; ringkasan tetap mencakup semua penjualan.
        JsonNode completedOnly = read(mockMvc.perform(get(ANALYTICS).param("status", "COMPLETED")
                .param("startDate", "2025-03-10").param("endDate", "2025-03-11").with(as(storeA.getSeller())))
                .andExpect(status().isOk()));
        assertThat(values(completedOnly.path("topProducts"), "productId")).containsExactly(a3.getProductId().toString());
        assertThat(values(completedOnly.path("dailySales"), "date")).containsExactly("2025-03-11");
        assertThat(completedOnly.path("summary").path("totalRevenue").asDouble()).isEqualTo(34_000);
        mockMvc.perform(get(ANALYTICS).param("status", "CANCELLED").with(as(storeA.getSeller())))
                .andExpect(status().isBadRequest());

        JsonNode storeBSummary = read(perform(get(ANALYTICS + "/summary"), storeB, "2025-03-10", "2025-03-11")
                .andExpect(status().isOk()));
        assertThat(storeBSummary.path("totalRevenue").asDouble()).isEqualTo(7_000);
        assertThat(storeBSummary.path("totalOrders").asLong()).isEqualTo(1);
    }

    @Test
    void statusSummaryRespectsDateRange() throws Exception {
        TokoEntity store = fx.store();
        ProductEntity p = fx.product(store, 10_000);
        ProductEntity p2 = fx.product(store, 4_000);
        ProductEntity other = fx.product(fx.store(), 1_000);
        UserEntity buyer = fx.buyer();
        LocalDateTime july = LocalDateTime.of(2025, 7, 15, 10, 0);
        LocalDateTime june = LocalDateTime.of(2025, 6, 20, 10, 0);

        fx.order(buyer, "PENDING_PAYMENT").paymentStatus("UNPAID").at(july).item(p, 1).insert();
        fx.order(buyer, "CONFIRMED").legacy().at(july).item(p, 1).insert();
        fx.order(buyer, "PROCESSING").at(july).item(p, 1).item(p2, 1).insert();
        fx.order(buyer, "SHIPPED").at(july).item(p, 1).insert();
        fx.order(buyer, "COMPLETED").at(july).item(p, 1).insert();
        fx.order(buyer, "DELIVERED").legacy().at(july).item(p, 1).insert();
        fx.order(buyer, "CANCELLED").paymentStatus("CANCELLED").at(july).item(p, 1).insert();
        fx.order(buyer, "PROCESSING").at(july).item(other, 1).insert();
        fx.order(buyer, "PROCESSING").at(june).item(p, 1).insert();
        fx.order(buyer, "DELIVERED").at(june).item(p, 1).insert();
        fx.order(buyer, "DELIVERED").at(june).item(p, 1).insert();
        fx.order(buyer, "CANCELLED").paymentStatus("CANCELLED").at(june).item(p, 1).insert();

        perform(get(ANALYTICS + "/summary"), store, "2025-07-01", "2025-07-31")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingOrders").value(4))
                .andExpect(jsonPath("$.completedOrders").value(2))
                .andExpect(jsonPath("$.cancelledOrders").value(1))
                .andExpect(jsonPath("$.totalOrders").value(5))
                .andExpect(jsonPath("$.totalProductsSold").value(6))
                .andExpect(jsonPath("$.totalRevenue").value(54_000.0));

        JsonNode full = read(perform(get(ANALYTICS), store, "2025-07-01", "2025-07-31").andExpect(status().isOk()));
        assertThat(full.path("orderStatusDistribution")).isEqualTo(tree(Map.of("PENDING_PAYMENT", 1, "PAID", 1,
                "PROCESSING", 1, "SHIPPED", 1, "COMPLETED", 1, "DELIVERED", 1, "CANCELLED", 1)));
        assertThat(full.path("paymentStatusDistribution"))
                .isEqualTo(tree(Map.of("UNPAID", 1, "PAID", 5, "CANCELLED", 1)));
    }

    @Test
    void growthComparesEqualLengthPreviousPeriod() throws Exception {
        TokoEntity store = fx.store();
        ProductEntity p = fx.product(store, 10_000);
        UserEntity buyer = fx.buyer();
        // Rentang 10–11 Mei (2 hari); periode sebelumnya 8–9 Mei, tanpa tumpang tindih di batas 10 Mei 00:00.
        fx.order(buyer, "COMPLETED").at(LocalDateTime.of(2025, 5, 10, 0, 0)).item(p, 3).insert();
        fx.order(buyer, "PAID").at(LocalDateTime.of(2025, 5, 11, 23, 59)).item(p, 1).insert();
        fx.order(buyer, "COMPLETED").at(LocalDateTime.of(2025, 5, 9, 12, 0)).item(p, 2).insert();
        fx.order(buyer, "COMPLETED").at(LocalDateTime.of(2025, 5, 7, 23, 59)).item(p, 5).insert();

        perform(get(ANALYTICS + "/summary"), store, "2025-05-10", "2025-05-11")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(40_000.0))
                .andExpect(jsonPath("$.growthRate").value(100.0));
        perform(get(ANALYTICS), store, "2025-05-10", "2025-05-11")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary.growthRate").value(100.0));
        // Rentang satu hari (7 Mei) dibandingkan dengan 6 Mei yang tanpa penjualan: pertumbuhan tidak bisa dihitung.
        perform(get(ANALYTICS + "/summary"), store, "2025-05-07", "2025-05-07")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(50_000.0))
                .andExpect(jsonPath("$.growthRate").value(nullValue()));
        // Rentang satu hari: 10 Mei (30.000) dibandingkan dengan 9 Mei (20.000) = +50%.
        perform(get(ANALYTICS + "/summary"), store, "2025-05-10", "2025-05-10")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(30_000.0))
                .andExpect(jsonPath("$.growthRate").value(50.0));
    }

    /**
     * Server di zona UTC: {@code createdAt} tersimpan sebagai jam UTC (zona penyimpanan disuntikkan, sehingga tes ini
     * tidak bergantung pada zona JVM yang menjalankannya). "Hari ini", periode pembanding, dan tanggal penjualan harian
     * tetap mengikuti WIB.
     */
    @Test
    void todayFollowsJakartaWhenServerRunsInAnotherZone() {
        TokoEntity store = fx.store();
        ProductEntity p = fx.product(store, 10_000);
        UserEntity buyer = fx.buyer();
        ZoneId utc = ZoneOffset.UTC;
        // Saat ini 20 Agustus 2025 10:00 WIB (03:00 UTC).
        Clock clock = Clock.fixed(LocalDateTime.of(2025, 8, 20, 3, 0).toInstant(ZoneOffset.UTC), utc);
        SalesAnalyticsService service = new SalesAnalyticsService(orderRepository, productRepository,
                tokoRepository, userService, clock, utc);

        // 01:00 WIB hari ini = 18:00 UTC tanggal 19 (tanggal UTC masih kemarin).
        fx.order(buyer, "COMPLETED").storedAt(LocalDateTime.of(2025, 8, 19, 18, 0)).item(p, 2).insert();
        // 09:00 WIB hari ini = 02:00 UTC.
        fx.order(buyer, "PAID").storedAt(LocalDateTime.of(2025, 8, 20, 2, 0)).item(p, 1).insert();
        // 23:00 WIB kemarin = 16:00 UTC: bukan hari ini, tetapi masuk periode pembanding
        // (panjang sama: 19 Agustus 14:00–24:00 WIB).
        fx.order(buyer, "COMPLETED").storedAt(LocalDateTime.of(2025, 8, 19, 16, 0)).item(p, 1).insert();

        SalesSummaryResponseDTO today = asSeller(store, () -> service.getSummary("today", null, null));
        assertThat(today.getTotalRevenue()).isEqualTo(30_000);
        assertThat(today.getTotalOrders()).isEqualTo(2);
        assertThat(today.getGrowthRate()).isEqualTo(200.0);

        SalesAnalyticsDTO custom = asSeller(store,
                () -> service.getFullAnalytics(null, "2025-08-20", "2025-08-20", null));
        assertThat(custom.getSummary().getTotalRevenue()).isEqualTo(30_000);
        assertThat(custom.getDailySales()).extracting(SalesAnalyticsDTO.DailySalesDTO::getDate)
                .containsExactly("2025-08-20");
        assertThat(custom.getDailySales().get(0).getOrderCount()).isEqualTo(2);
        assertThat(custom.getDailySales().get(0).getRevenue()).isEqualTo(30_000);

        SalesAnalyticsDTO twoDays = asSeller(store,
                () -> service.getFullAnalytics(null, "2025-08-19", "2025-08-20", null));
        assertThat(twoDays.getDailySales()).extracting(SalesAnalyticsDTO.DailySalesDTO::getDate)
                .containsExactly("2025-08-19", "2025-08-20");
        assertThat(twoDays.getDailySales()).extracting(SalesAnalyticsDTO.DailySalesDTO::getRevenue)
                .containsExactly(10_000.0, 30_000.0);
        assertThat(twoDays.getMonthlySales()).extracting(SalesAnalyticsDTO.MonthlySalesDTO::getOrderCount)
                .containsExactly(3L);
    }

    /**
     * Cutover zona waktu (DB_TIME_ZONE): bila DB menyimpan waktu dalam UTC (DB_URL dengan serverTimezone=UTC) sementara
     * JVM berjalan di WIB, pengelompokan per jam di DB memakai jam UTC dan harus dipindah dari zona DB, bukan zona JVM.
     */
    @Test
    void dailyBucketsFollowConfiguredDbZone() {
        TokoEntity store = fx.store();
        ProductEntity p = fx.product(store, 10_000);
        UserEntity buyer = fx.buyer();
        ZoneId wib = ZoneId.of("Asia/Jakarta");
        Clock clock = Clock.fixed(LocalDateTime.of(2025, 3, 10, 3, 0).toInstant(ZoneOffset.UTC), wib);
        // 20:00 UTC tanggal 1 = 03:00 WIB tanggal 2.
        fx.order(buyer, "COMPLETED").storedAt(LocalDateTime.of(2025, 3, 1, 20, 0)).item(p, 1).insert();

        SalesAnalyticsService utcDb = new SalesAnalyticsService(orderRepository, productRepository,
                tokoRepository, userService, clock, wib, ZoneOffset.UTC);
        SalesAnalyticsService wibDb = new SalesAnalyticsService(orderRepository, productRepository,
                tokoRepository, userService, clock, wib);

        assertThat(asSeller(store, () -> utcDb.getFullAnalytics(null, "2025-03-01", "2025-03-03", null))
                .getDailySales()).extracting(SalesAnalyticsDTO.DailySalesDTO::getDate).containsExactly("2025-03-02");
        assertThat(asSeller(store, () -> wibDb.getFullAnalytics(null, "2025-03-01", "2025-03-03", null))
                .getDailySales()).extracting(SalesAnalyticsDTO.DailySalesDTO::getDate).containsExactly("2025-03-01");

        assertThat(SalesAnalyticsService.dbZone("", wib)).isEqualTo(wib);
        assertThat(SalesAnalyticsService.dbZone(null, wib)).isEqualTo(wib);
        assertThat(SalesAnalyticsService.dbZone(" UTC ", wib)).isEqualTo(ZoneId.of("UTC"));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> SalesAnalyticsService.dbZone("Mars/Base", wib))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("DB_TIME_ZONE");
    }

    @Test
    void unknownPeriodIs400() throws Exception {
        UserEntity seller = fx.store().getSeller();

        for (String url : List.of(ANALYTICS + "?period=decade", ANALYTICS + "/summary?period=decade",
                ANALYTICS + "/quick/decade")) {
            mockMvc.perform(get(url).with(as(seller)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                    .andExpect(jsonPath("$.message").value(containsString("7_days")));
        }
        for (String url : List.of(ANALYTICS, ANALYTICS + "/summary")) {
            mockMvc.perform(get(url).param("period", "7_days").with(as(seller)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.supportedPeriods")
                            .value(contains("today", "7_days", "30_days", "90_days", "1_year")));
        }
        mockMvc.perform(get(ANALYTICS + "/summary").param("startDate", "2025-13-01").param("endDate", "2025-12-31")
                .with(as(seller))).andExpect(status().isBadRequest());
        mockMvc.perform(get(ANALYTICS + "/summary").param("startDate", "2025-02-01").param("endDate", "2025-01-01")
                .with(as(seller))).andExpect(status().isBadRequest());
        mockMvc.perform(get(ANALYTICS + "/summary").param("startDate", "2025-02-01").with(as(seller)))
                .andExpect(status().isBadRequest());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, TokoEntity store, String startDate,
            String endDate) throws Exception {
        return mockMvc.perform(request.param("startDate", startDate).param("endDate", endDate)
                .with(as(store.getSeller())));
    }

    /** Menjalankan service langsung sebagai seller toko, dalam transaksi baca seperti lewat proxy Spring. */
    private <T> T asSeller(TokoEntity store, Supplier<T> action) {
        UserEntity seller = store.getSeller();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(seller, null,
                seller.getRoles().stream().map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList()));
        try {
            return transactionTemplate.execute(status -> action.get());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static List<String> values(JsonNode array, String field) {
        List<String> values = new ArrayList<>();
        array.forEach(node -> values.add(node.path(field).asText()));
        return values;
    }

    private static JsonNode tree(Object value) {
        return new ObjectMapper().valueToTree(value);
    }
}
