package com.TryCatch.NusaCart.order;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.DiscountEntity;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.repository.DiscountRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.service.order.OrderExpiryJob;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Menu pesanan seller (daftar per toko, konfirmasi bayar sampai kirim, batal), akses tracking, dan job
 * pembatalan otomatis. Tanpa @Transactional: setiap request dan job berjalan di transaksinya sendiri.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SellerOrderFlowTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String SELLER_ORDERS = "/api/seller/orders";

    @Autowired private MockMvc mockMvc;
    @Autowired private OrderExpiryJob expiryJob;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private DiscountRepository discountRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private TokoRepository tokoRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private PaymentMethodRepository paymentMethodRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;
    @MockBean private WhatsAppClient whatsAppClient;

    // ---------------------------------------------------------------- daftar pesanan seller

    @Test
    void sellerSeesOnlyOwnStoreOrders() throws Exception {
        TokoEntity storeA = store();
        TokoEntity storeA2 = store(storeA.getSeller());
        TokoEntity storeB = store();
        UserEntity sellerA = storeA.getSeller();
        UserEntity sellerB = storeB.getSeller();
        ProductEntity a = product(storeA, 10_000, 10);
        ProductEntity a2 = product(storeA2, 20_000, 10);
        ProductEntity b = product(storeB, 5_000, 10);
        UserEntity buyer = buyer();

        JsonNode mixed = place(buyer, null, a, 1, b, 1);
        Long orderA = orderIdOfStore(mixed, storeA);
        Long orderB = orderIdOfStore(mixed, storeB);
        Long orderA2 = place(buyer, null, a2, 1).path("orderIds").get(0).asLong();
        // Pesanan lama tanpa toko: pemiliknya toko produk pada item pertama.
        Long legacyA = legacyOrder(buyer, "PAID", "CONFIRMED", LocalDateTime.of(2024, 5, 1, 8, 0), a, b);
        Long legacyB = legacyOrder(buyer, "PAID", "PROCESSING", LocalDateTime.of(2024, 5, 2, 8, 0), b, a);

        JsonNode page = read(list(sellerA, Map.of()).andExpect(status().isOk()));
        assertThat(ids(page)).as("terbaru dulu").containsExactly(orderA2, orderA, legacyA);
        assertThat(page.path("page").asInt()).isZero();
        assertThat(page.path("size").asInt()).isEqualTo(10);
        assertThat(page.path("totalElements").asLong()).isEqualTo(3);
        assertThat(page.path("totalPages").asInt()).isEqualTo(1);
        JsonNode legacy = page.path("content").get(2);
        assertThat(legacy.path("storeId").asInt()).isEqualTo(storeA.getIdToko());
        assertThat(legacy.path("orderStatus").asText()).as("CONFIRMED dibaca sebagai PAID").isEqualTo("PAID");
        assertThat(legacy.path("buyerName").asText()).isEqualTo(buyer.getName());
        assertThat(legacy.path("items")).hasSize(2);

        JsonNode second = read(list(sellerA, Map.of("page", "1", "size", "2")).andExpect(status().isOk()));
        assertThat(ids(second)).containsExactly(legacyA);
        assertThat(second.path("page").asInt()).isEqualTo(1);
        assertThat(second.path("size").asInt()).isEqualTo(2);
        assertThat(second.path("totalElements").asLong()).isEqualTo(3);
        assertThat(second.path("totalPages").asInt()).isEqualTo(2);

        assertThat(ids(read(list(sellerA, Map.of("status", "PAID")).andExpect(status().isOk()))))
                .as("filter PAID ikut mencakup nilai lama CONFIRMED").containsExactly(legacyA);
        assertThat(ids(read(list(sellerA, Map.of("status", "PENDING_PAYMENT")).andExpect(status().isOk()))))
                .containsExactly(orderA2, orderA);
        assertThat(ids(read(list(sellerA, Map.of("status", "")).andExpect(status().isOk()))))
                .as("status kosong berarti semua status").hasSize(3);

        assertThat(ids(read(list(sellerB, Map.of()).andExpect(status().isOk())))).containsExactly(orderB, legacyB);
        assertThat(ids(read(list(sellerB, Map.of("status", "PROCESSING")).andExpect(status().isOk()))))
                .containsExactly(legacyB);

        list(sellerA, Map.of("status", "TERBANG")).andExpect(status().isBadRequest());
        list(sellerA, Map.of("page", "-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        list(sellerA, Map.of("size", "0")).andExpect(status().isBadRequest());
        list(sellerA, Map.of("size", "101")).andExpect(status().isBadRequest());
        // Offset di luar jangkauan int: 400, bukan 500.
        list(sellerA, Map.of("page", String.valueOf(Integer.MAX_VALUE), "size", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    // ---------------------------------------------------------------- otorisasi (Review Focus 5)

    @Test
    void sellerCannotActOnOtherStoreOrder() throws Exception {
        TokoEntity storeA = store();
        UserEntity other = store().getSeller();
        ProductEntity a = product(storeA, 10_000, 5);
        UserEntity buyer = buyer();
        Long orderId = place(buyer, null, a, 1).path("orderIds").get(0).asLong();
        int trackingRows = trackingCount(orderId);

        for (MockHttpServletRequestBuilder action : allActions(orderId)) {
            mockMvc.perform(action.with(as(other)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
        addTracking(other, orderId, "PENDING_PAYMENT", "Catatan palsu").andExpect(status().isForbidden());
        assertThat(ids(read(list(other, Map.of()).andExpect(status().isOk())))).doesNotContain(orderId);

        OrderEntity order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(order.getCourier()).isNull();
        assertThat(order.getCancelReason()).isNull();
        assertThat(stockOf(a)).isEqualTo(4);
        assertThat(trackingCount(orderId)).isEqualTo(trackingRows);

        // Pesanan lama tanpa toko: kepemilikan dari toko item pertama.
        Long legacy = legacyOrder(buyer, "PAID", "CONFIRMED", LocalDateTime.of(2024, 6, 1, 8, 0), a);
        mockMvc.perform(put(SELLER_ORDERS + "/" + legacy + "/process").with(as(other)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put(SELLER_ORDERS + "/" + legacy + "/process").with(as(storeA.getSeller())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("PROCESSING"));

        mockMvc.perform(put(SELLER_ORDERS + "/999999999/process").with(as(storeA.getSeller())))
                .andExpect(status().isNotFound());
    }

    @Test
    void buyerCannotCallSellerEndpoints() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        Long orderId = place(buyer, null, product, 1).path("orderIds").get(0).asLong();

        mockMvc.perform(get(SELLER_ORDERS).with(as(buyer)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        for (MockHttpServletRequestBuilder action : allActions(orderId)) {
            mockMvc.perform(action.with(as(buyer))).andExpect(status().isForbidden());
        }
        mockMvc.perform(get(SELLER_ORDERS)).andExpect(status().isUnauthorized());
        // Pembeli juga tidak bisa menulis tracking pesanannya sendiri.
        addTracking(buyer, orderId, "PENDING_PAYMENT", "Sudah dibayar kok").andExpect(status().isForbidden());

        OrderEntity order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(stockOf(product)).isEqualTo(4);
    }

    // ---------------------------------------------------------------- alur seller

    @Test
    void fullHappyPath() throws Exception {
        TokoEntity toko = store();
        UserEntity seller = toko.getSeller();
        ProductEntity product = product(toko, 15_000, 5);
        UserEntity buyer = buyer();
        JsonNode placed = place(buyer, null, product, 2);
        Long id = placed.path("orderIds").get(0).asLong();
        assertThat(trackingStatuses(id)).containsExactly("PENDING_PAYMENT");

        addsOneTrackingRow(id, () -> mockMvc.perform(put("/api/orders/checkout/" + placed.path("checkoutId").asText()
                + "/mark-paid").with(as(buyer))).andExpect(status().isOk()));

        addsOneTrackingRow(id, () -> mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/confirm-payment").with(as(seller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("PAID"))
                .andExpect(jsonPath("$.paymentStatus").value("PAID")));
        assertThat(orderRepository.findById(id).orElseThrow().getPaidAt()).isNotNull();

        // Transisi yang tidak sah: 422 tanpa baris tracking.
        addsTrackingRows(id, 0, () -> mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/deliver").with(as(seller)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE")));
        addsTrackingRows(id, 0, () -> mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/confirm-payment").with(as(seller)))
                .andExpect(status().isUnprocessableEntity()));

        addsOneTrackingRow(id, () -> mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/process").with(as(seller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("PROCESSING")));

        addsOneTrackingRow(id, () -> ship(seller, id, Map.of("courier", " JNE ", "trackingNumber", " JNE-0001 "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("SHIPPED"))
                .andExpect(jsonPath("$.courier").value("JNE"))
                .andExpect(jsonPath("$.trackingNumber").value("JNE-0001")));
        assertThat(orderRepository.findById(id).orElseThrow().getShippedAt()).isNotNull();

        addsOneTrackingRow(id, () -> mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/deliver").with(as(seller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("DELIVERED")));

        addsOneTrackingRow(id, () -> mockMvc.perform(put("/api/orders/" + id + "/complete").with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("COMPLETED")));

        assertThat(trackingStatuses(id)).containsExactly("PENDING_PAYMENT", "PENDING_PAYMENT", "PAID", "PROCESSING",
                "SHIPPED", "DELIVERED", "COMPLETED");
        JsonNode timeline = read(mockMvc.perform(get("/api/tracking/" + id).with(as(buyer))).andExpect(status().isOk()));
        assertThat(timeline).hasSize(7);
        assertThat(timeline.get(4).path("status").asText()).isEqualTo("SHIPPED");
        assertThat(timeline.get(4).path("description").asText()).contains("JNE").contains("JNE-0001");
        assertThat(timeline.get(6).path("status").asText()).isEqualTo("COMPLETED");
        mockMvc.perform(get("/api/tracking/" + id).with(as(seller)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7));

        assertThat(stockOf(product)).isEqualTo(3);
        JsonNode sellerView = read(list(seller, Map.of()).andExpect(status().isOk()));
        assertThat(sellerView.path("content").get(0).path("orderStatus").asText()).isEqualTo("COMPLETED");
        assertThat(sellerView.path("content").get(0).path("paymentStatus").asText()).isEqualTo("PAID");
    }

    @Test
    void shipRequiresCourierAndTrackingNumber() throws Exception {
        TokoEntity toko = store();
        UserEntity seller = toko.getSeller();
        Long id = place(buyer(), null, product(toko, 10_000, 5), 1).path("orderIds").get(0).asLong();
        mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/confirm-payment").with(as(seller))).andExpect(status().isOk());

        // Dari PAID belum bisa dikirim (harus diproses dulu).
        ship(seller, id, Map.of("courier", "JNE", "trackingNumber", "JNE-1")).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/process").with(as(seller))).andExpect(status().isOk());
        int rows = trackingCount(id);

        mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/ship").with(as(seller))).andExpect(status().isBadRequest());
        ship(seller, id, Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.courier").isString())
                .andExpect(jsonPath("$.fieldErrors.trackingNumber").isString());
        ship(seller, id, Map.of("courier", "JNE", "trackingNumber", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.trackingNumber").isString());
        ship(seller, id, Map.of("courier", "", "trackingNumber", "JNE-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.courier").isString());
        ship(seller, id, Map.of("courier", "J".repeat(101), "trackingNumber", "JNE-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.courier").isString());
        ship(seller, id, Map.of("courier", "JNE", "trackingNumber", "1".repeat(101)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.trackingNumber").isString());

        OrderEntity order = orderRepository.findById(id).orElseThrow();
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(order.getCourier()).isNull();
        assertThat(order.getTrackingNumber()).isNull();
        assertThat(trackingCount(id)).isEqualTo(rows);

        ship(seller, id, Map.of("courier", "J".repeat(100), "trackingNumber", "1".repeat(100)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("SHIPPED"));
    }

    @Test
    void sellerCancelPaidOrderSetsRefundRequired() throws Exception {
        TokoEntity toko = store();
        UserEntity seller = toko.getSeller();
        ProductEntity product = product(toko, 10_000, 5);
        UserEntity buyer = buyer();
        Long paid = place(buyer, null, product, 2).path("orderIds").get(0).asLong();
        Long unpaid = place(buyer, null, product, 1).path("orderIds").get(0).asLong();
        mockMvc.perform(put(SELLER_ORDERS + "/" + paid + "/confirm-payment").with(as(seller))).andExpect(status().isOk());
        assertThat(stockOf(product)).isEqualTo(2);

        mockMvc.perform(put(SELLER_ORDERS + "/" + paid + "/cancel").with(as(seller))).andExpect(status().isBadRequest());
        cancelAsSeller(seller, paid, Map.of("reason", "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").isString());
        cancelAsSeller(seller, paid, Map.of("reason", "x".repeat(501)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").isString());
        assertThat(orderRepository.findById(paid).orElseThrow().getOrderStatus()).isEqualTo(OrderStatus.PAID);

        addsOneTrackingRow(paid, () -> cancelAsSeller(seller, paid, Map.of("reason", " Stok habis di gudang "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUND_REQUIRED"))
                .andExpect(jsonPath("$.cancelReason").value("Stok habis di gudang")));
        assertThat(stockOf(product)).isEqualTo(4);
        JsonNode timeline = read(mockMvc.perform(get("/api/tracking/" + paid).with(as(buyer))).andExpect(status().isOk()));
        JsonNode last = timeline.get(timeline.size() - 1);
        assertThat(last.path("status").asText()).isEqualTo("CANCELLED");
        assertThat(last.path("description").asText()).isEqualTo("Dibatalkan oleh penjual: Stok habis di gudang");

        cancelAsSeller(seller, paid, Map.of("reason", "lagi")).andExpect(status().isUnprocessableEntity());
        assertThat(stockOf(product)).as("stok tidak dikembalikan dua kali").isEqualTo(4);

        // Pesanan yang belum dibayar sama sekali cukup CANCELLED, tidak perlu refund.
        cancelAsSeller(seller, unpaid, Map.of("reason", "Toko tutup"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("CANCELLED"));
        assertThat(stockOf(product)).isEqualTo(5);
    }

    // ---------------------------------------------------------------- tracking

    @Test
    void trackingReadableByBuyerOwnerOnly() throws Exception {
        TokoEntity toko = store();
        UserEntity buyer = buyer();
        Long id = place(buyer, null, product(toko, 10_000, 5), 1).path("orderIds").get(0).asLong();

        mockMvc.perform(get("/api/tracking/" + id).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING_PAYMENT"));
        mockMvc.perform(get("/api/tracking/" + id).with(as(toko.getSeller()))).andExpect(status().isOk());

        mockMvc.perform(get("/api/tracking/" + id).with(as(buyer())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(get("/api/tracking/" + id).with(as(store().getSeller()))).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tracking/999999999").with(as(buyer))).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/tracking/" + id)).andExpect(status().isUnauthorized());
    }

    @Test
    void trackingAddedOnlyBySellerWithCurrentStatus() throws Exception {
        TokoEntity toko = store();
        UserEntity seller = toko.getSeller();
        UserEntity buyer = buyer();
        Long id = place(buyer, null, product(toko, 10_000, 5), 1).path("orderIds").get(0).asLong();
        mockMvc.perform(put(SELLER_ORDERS + "/" + id + "/confirm-payment").with(as(seller))).andExpect(status().isOk());
        int rows = trackingCount(id);

        addTracking(seller, id, "PROCESSING", "Belum diproses")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        addTracking(seller, id, "PAID", "d".repeat(256))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description").isString());
        addTracking(seller, id, "PAID", " ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.description").isString());
        addTracking(seller, id, null, "Tanpa status")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.status").isString());
        addTracking(seller, id, "TERBANG", "Status tidak dikenal").andExpect(status().isBadRequest());
        addTracking(buyer, id, "PAID", "Pembeli menulis").andExpect(status().isForbidden());
        addTracking(store().getSeller(), id, "PAID", "Seller lain").andExpect(status().isForbidden());
        addTracking(seller, 999_999_999L, "PAID", "Tidak ada").andExpect(status().isNotFound());
        assertThat(trackingCount(id)).isEqualTo(rows);

        addTracking(seller, id, "PAID", "Pesanan sedang dikemas").andExpect(status().isOk());
        addTracking(seller, id, "PAID", "e".repeat(255)).andExpect(status().isOk());
        assertThat(trackingCount(id)).isEqualTo(rows + 2);
        JsonNode timeline = read(mockMvc.perform(get("/api/tracking/" + id).with(as(buyer))).andExpect(status().isOk()));
        assertThat(timeline.get(timeline.size() - 2).path("status").asText()).isEqualTo("PAID");
        assertThat(timeline.get(timeline.size() - 2).path("description").asText()).isEqualTo("Pesanan sedang dikemas");
        assertThat(timeline.get(timeline.size() - 1).path("description").asText()).hasSize(255);
        assertThat(orderRepository.findById(id).orElseThrow().getOrderStatus())
                .as("tracking manual tidak mengubah status").isEqualTo(OrderStatus.PAID);
    }

    // ---------------------------------------------------------------- pembatalan otomatis

    @Test
    void expiryJobCancelsOnlyUnpaidOverdue() throws Exception {
        expiryJob.expireOverdue(LocalDateTime.now()); // sisa tes lain (jika ada) tidak ikut terhitung
        ProductEntity a = product(store(), 10_000, 5);
        ProductEntity b = product(store(), 20_000, 5);
        ProductEntity c = product(store(), 30_000, 5);
        DiscountEntity promo = promo(10, 3);
        UserEntity buyer = buyer();

        JsonNode overdue = place(buyer, promo.getPromoCode(), a, 1, b, 2);
        JsonNode waiting = place(buyer, null, c, 1);
        mockMvc.perform(put("/api/orders/checkout/" + waiting.path("checkoutId").asText() + "/mark-paid").with(as(buyer)))
                .andExpect(status().isOk());
        JsonNode notDue = place(buyer, null, c, 1);
        LocalDateTime past = LocalDateTime.now().minusMinutes(1);
        setDeadline(overdue.path("checkoutId").asText(), past);
        setDeadline(waiting.path("checkoutId").asText(), past);
        assertThat(stockOf(a)).isEqualTo(4);
        assertThat(stockOf(b)).isEqualTo(3);
        assertThat(usageOf(promo)).isEqualTo(2);

        expiryJob.runScheduled();
        assertThat(statusOf(overdue.path("orderIds").get(0).asLong()))
                .as("job terjadwal dimatikan di profil test").isEqualTo(OrderStatus.PENDING_PAYMENT);

        assertThat(expiryJob.expireOverdue(LocalDateTime.now())).isEqualTo(2);

        for (JsonNode orderId : overdue.path("orderIds")) {
            OrderEntity order = orderRepository.findById(orderId.asLong()).orElseThrow();
            assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.CANCELLED);
            List<String> statuses = trackingStatuses(order.getId());
            assertThat(statuses.get(statuses.size() - 1)).isEqualTo("CANCELLED");
        }
        assertThat(lastTrackingDescription(overdue.path("orderIds").get(0).asLong()))
                .isEqualTo("Dibatalkan otomatis karena melewati batas waktu pembayaran");
        assertThat(stockOf(a)).isEqualTo(5);
        assertThat(stockOf(b)).isEqualTo(5);
        assertThat(usageOf(promo)).as("kuota promo kembali sekali per checkout").isEqualTo(3);

        OrderEntity stillWaiting = orderRepository.findById(waiting.path("orderIds").get(0).asLong()).orElseThrow();
        assertThat(stillWaiting.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(stillWaiting.getPaymentStatus()).isEqualTo(PaymentStatus.WAITING_CONFIRMATION);
        OrderEntity stillOpen = orderRepository.findById(notDue.path("orderIds").get(0).asLong()).orElseThrow();
        assertThat(stillOpen.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(stillOpen.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(stockOf(c)).isEqualTo(3);

        assertThat(expiryJob.expireOverdue(LocalDateTime.now())).as("tidak dibatalkan dua kali").isZero();
        assertThat(stockOf(a)).isEqualTo(5);
    }

    // ---------------------------------------------------------------- fixture

    @FunctionalInterface
    private interface Step {
        void run() throws Exception;
    }

    private void addsOneTrackingRow(Long orderId, Step step) throws Exception {
        addsTrackingRows(orderId, 1, step);
    }

    private void addsTrackingRows(Long orderId, int expected, Step step) throws Exception {
        int before = trackingCount(orderId);
        step.run();
        assertThat(trackingCount(orderId) - before).isEqualTo(expected);
    }

    private List<MockHttpServletRequestBuilder> allActions(Long orderId) throws Exception {
        String base = SELLER_ORDERS + "/" + orderId;
        return List.of(
                put(base + "/confirm-payment"),
                put(base + "/process"),
                put(base + "/ship").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("courier", "JNE", "trackingNumber", "JNE-1"))),
                put(base + "/deliver"),
                put(base + "/cancel").contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("reason", "Dibatalkan"))));
    }

    private ResultActions list(UserEntity seller, Map<String, String> params) throws Exception {
        MockHttpServletRequestBuilder request = get(SELLER_ORDERS).with(as(seller));
        params.forEach(request::param);
        return mockMvc.perform(request);
    }

    private ResultActions ship(UserEntity seller, Long orderId, Map<String, String> body) throws Exception {
        return mockMvc.perform(put(SELLER_ORDERS + "/" + orderId + "/ship").with(as(seller))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private ResultActions cancelAsSeller(UserEntity seller, Long orderId, Map<String, String> body) throws Exception {
        return mockMvc.perform(put(SELLER_ORDERS + "/" + orderId + "/cancel").with(as(seller))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    private ResultActions addTracking(UserEntity user, Long orderId, String status, String description)
            throws Exception {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("description", description);
        return mockMvc.perform(post("/api/tracking/" + orderId).with(as(user))
                .contentType(MediaType.APPLICATION_JSON).content(json(body)));
    }

    /** {@code lines} berisi pasangan (ProductEntity, Integer jumlah). */
    private JsonNode place(UserEntity buyer, String promoCode, Object... lines) throws Exception {
        List<Map<String, Object>> items = new ArrayList<>();
        for (int i = 0; i < lines.length; i += 2) {
            items.add(Map.of("productId", ((ProductEntity) lines[i]).getProductId(), "quantity", lines[i + 1]));
        }
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("addressId", address(buyer).getAddressId());
        request.put("paymentMethodId", paymentMethod().getId());
        if (promoCode != null) {
            request.put("promoCode", promoCode);
        }
        request.put("items", items);
        return read(mockMvc.perform(post("/api/orders").with(as(buyer))
                .contentType(MediaType.APPLICATION_JSON).content(json(request))).andExpect(status().isCreated()));
    }

    private static Long orderIdOfStore(JsonNode checkout, TokoEntity toko) {
        for (JsonNode order : checkout.path("orders")) {
            if (order.path("storeId").asInt() == toko.getIdToko()) {
                return order.path("id").asLong();
            }
        }
        throw new AssertionError("Tidak ada pesanan untuk toko " + toko.getIdToko());
    }

    private static List<Long> ids(JsonNode page) {
        List<Long> ids = new ArrayList<>();
        page.path("content").forEach(order -> ids.add(order.path("id").asLong()));
        return ids;
    }

    /** Baris seperti yang ditulis versi lama: tanpa toko, checkout, harga satuan, tenggat, maupun snapshot. */
    private Long legacyOrder(UserEntity buyer, String paymentStatus, String orderStatus, LocalDateTime createdAt,
            ProductEntity... products) {
        double total = 0;
        for (ProductEntity product : products) {
            total += product.getPrice();
        }
        Long orderId = insert("INSERT INTO orders (user_user_id, total, created_at, address_id, payment_method_id,"
                + " payment_status, order_status) VALUES (?, ?, ?, ?, ?, ?, ?)",
                buyer.getUserId(), total, Timestamp.valueOf(createdAt), address(buyer).getAddressId(),
                paymentMethod().getId(), paymentStatus, orderStatus);
        for (ProductEntity product : products) {
            insert("INSERT INTO order_items (order_id, product_product_id, quantity, price) VALUES (?, ?, ?, ?)",
                    orderId, product.getProductId(), 1, product.getPrice());
        }
        return orderId;
    }

    private Long insert(String sql, Object... args) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[] {"id"});
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    private void setDeadline(String checkoutId, LocalDateTime deadline) {
        jdbcTemplate.update("UPDATE orders SET payment_deadline = ? WHERE checkout_id = ?",
                Timestamp.valueOf(deadline), checkoutId);
    }

    private int trackingCount(Long orderId) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tracking WHERE order_id = ?", Integer.class, orderId);
    }

    private List<String> trackingStatuses(Long orderId) {
        return jdbcTemplate.queryForList("SELECT status FROM tracking WHERE order_id = ? ORDER BY tracking_id",
                String.class, orderId);
    }

    private String lastTrackingDescription(Long orderId) {
        List<String> descriptions = jdbcTemplate.queryForList(
                "SELECT description FROM tracking WHERE order_id = ? ORDER BY tracking_id DESC", String.class, orderId);
        return descriptions.get(0);
    }

    private OrderStatus statusOf(Long orderId) {
        return orderRepository.findById(orderId).orElseThrow().getOrderStatus();
    }

    private int stockOf(ProductEntity product) {
        return productRepository.findById(product.getProductId()).orElseThrow().getStock();
    }

    private int usageOf(DiscountEntity promo) {
        return discountRepository.findByPromoCode(promo.getPromoCode()).orElseThrow().getUsageLimit();
    }

    private UserEntity buyer() {
        return createVerifiedUser(userRepository, passwordEncoder, "Password1");
    }

    private TokoEntity store() {
        UserEntity seller = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        seller.setRoles(new HashSet<>(Set.of(UserRole.USER, UserRole.SELLER)));
        return store(userRepository.save(seller));
    }

    private TokoEntity store(UserEntity seller) {
        TokoEntity toko = new TokoEntity();
        toko.setNamaToko("Toko " + UUID.randomUUID());
        toko.setAlamatToko("Jl. Uji 1");
        toko.setSeller(seller);
        toko.setNoTelpToko("081234567890");
        toko.setEmailToko(UUID.randomUUID() + "@toko.test");
        return tokoRepository.save(toko);
    }

    private ProductEntity product(TokoEntity toko, double price, int stock) {
        return productRepository.save(ProductEntity.builder()
                .productName("Produk " + UUID.randomUUID()).description("d").price(price).stock(stock)
                .toko(toko).imageUrls(new ArrayList<>(List.of("/uploads/products/uji.png")))
                .generalCategory(GeneralCategory.values()[0]).isActive(true).build());
    }

    private AddressEntity address(UserEntity user) {
        return addressRepository.save(AddressEntity.builder()
                .user(user).namaPenerima("Penerima " + user.getUserId()).jalan("Jl. Melati No. " + user.getUserId())
                .kelurahan("Kel").kecamatan("Kec").kotaKabupaten("Kota").provinsi("Prov").kodePos("12345")
                .phoneNumber("081200000000").isUtama(true).build());
    }

    private PaymentMethodEntity paymentMethod() {
        return paymentMethodRepository.save(PaymentMethodEntity.builder()
                .name("Transfer Bank").type("BANK_TRANSFER").isActive(true).build());
    }

    private DiscountEntity promo(double percentage, int usageLimit) {
        return discountRepository.save(DiscountEntity.builder()
                .promoCode("EXP" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .description("Promo uji").discountPercentage(percentage)
                .validUntil(new Date(System.currentTimeMillis() + 86_400_000L)).usageLimit(usageLimit).build());
    }

    private static RequestPostProcessor as(UserEntity user) {
        return authentication(new UsernamePasswordAuthenticationToken(user, null, user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList()));
    }

    private static String json(Object value) throws Exception {
        return JSON.writeValueAsString(value);
    }

    private static JsonNode read(ResultActions result) throws Exception {
        return JSON.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
