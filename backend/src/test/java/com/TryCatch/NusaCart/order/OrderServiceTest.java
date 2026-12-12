package com.TryCatch.NusaCart.order;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.dto.OrderCreateDTO;
import com.TryCatch.NusaCart.dto.OrderItemDTO;
import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.CartEntity;
import com.TryCatch.NusaCart.entity.CartItemEntity;
import com.TryCatch.NusaCart.entity.DiscountEntity;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.TrackingEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.repository.CartItemRepository;
import com.TryCatch.NusaCart.repository.CartRepository;
import com.TryCatch.NusaCart.repository.DiscountRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.TrackingRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.OrderService;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.TryCatch.NusaCart.service.order.OrderStateMachine;
import com.TryCatch.NusaCart.service.order.OrderStateMachine.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Checkout per toko, stok atomik, promo sekali per checkout, status yang aman, dan data lama yang tetap terbaca.
 * Sengaja tanpa @Transactional: setiap request/servis berjalan di transaksinya sendiri seperti di produksi.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderServiceTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired private MockMvc mockMvc;
    @Autowired private OrderService orderService;
    @Autowired private OrderStateMachine stateMachine;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private DiscountRepository discountRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private TokoRepository tokoRepository;
    @Autowired private AddressRepository addressRepository;
    @Autowired private PaymentMethodRepository paymentMethodRepository;
    @Autowired private CartRepository cartRepository;
    @Autowired private CartItemRepository cartItemRepository;
    @Autowired private TrackingRepository trackingRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PlatformTransactionManager txManager;
    @Autowired private AppProperties appProperties;
    @MockBean private WhatsAppClient whatsAppClient;

    // ---------------------------------------------------------------- validasi & harga

    @Test
    void rejectsNonPositiveQuantity() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();

        for (int qty : new int[] {0, -1}) {
            checkout(buyer, body(address, pm, null, product, qty))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.fieldErrors['items[0].quantity']").isString());
        }
        checkout(buyer, json(Map.of("addressId", address.getAddressId(), "paymentMethodId", pm.getId(),
                "items", List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.items").isString());

        assertThat(stockOf(product)).isEqualTo(5);
        assertThat(ordersOf(buyer)).isEmpty();
    }

    @Test
    void nullItemLineIsValidationError() throws Exception {
        UserEntity buyer = buyer();
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("addressId", address.getAddressId());
        request.put("paymentMethodId", pm.getId());
        request.put("items", java.util.Arrays.asList((Object) null));

        checkout(buyer, json(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void pricesComeFromDatabase() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 25_000, 5);
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", product.getProductId());
        item.put("quantity", 2);
        item.put("price", 1);
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("addressId", address.getAddressId());
        request.put("paymentMethodId", pm.getId());
        request.put("total", 1);
        request.put("items", List.of(item));

        JsonNode res = read(checkout(buyer, json(request)).andExpect(status().isCreated()));

        JsonNode order = res.path("orders").get(0);
        assertThat(order.path("total").asDouble()).isEqualTo(50_000);
        assertThat(order.path("subtotal").asDouble()).isEqualTo(50_000);
        assertThat(order.path("items").get(0).path("unitPrice").asDouble()).isEqualTo(25_000);
        assertThat(order.path("items").get(0).path("price").asDouble()).isEqualTo(25_000);
        assertThat(order.path("items").get(0).path("subtotal").asDouble()).isEqualTo(50_000);
        assertThat(res.path("grandTotal").asDouble()).isEqualTo(50_000);
    }

    @Test
    void duplicateProductLinesAreMerged() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        JsonNode res = placeOk(buyer, address(buyer), paymentMethod(), null, product, 1, product, 2);

        JsonNode items = res.path("orders").get(0).path("items");
        assertThat(items).hasSize(1);
        assertThat(items.get(0).path("quantity").asInt()).isEqualTo(3);
        assertThat(stockOf(product)).isEqualTo(2);
    }

    @Test
    void cannotBuyFromOwnStore() throws Exception {
        TokoEntity toko = store();
        UserEntity seller = toko.getSeller();
        ProductEntity product = product(toko, 10_000, 5);

        checkout(seller, body(address(seller), paymentMethod(), null, product, 1))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        assertThat(stockOf(product)).isEqualTo(5);
    }

    // ---------------------------------------------------------------- checkout per toko

    @Test
    void splitsCheckoutPerStore() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity a1 = product(store(), 10_000, 5);
        ProductEntity a2 = product(a1.getToko(), 2_500, 5);
        ProductEntity b1 = product(store(), 5_000, 5);

        LocalDateTime before = LocalDateTime.now();
        JsonNode res = placeOk(buyer, address(buyer), paymentMethod(), null, a1, 2, b1, 1, a2, 2);

        JsonNode orders = res.path("orders");
        assertThat(orders).hasSize(2);
        String checkoutId = res.path("checkoutId").asText();
        assertThat(checkoutId).isNotBlank();
        Set<String> storeIds = new HashSet<>();
        double sum = 0;
        for (JsonNode order : orders) {
            assertThat(order.path("checkoutId").asText()).isEqualTo(checkoutId);
            storeIds.add(order.path("storeId").asText());
            for (JsonNode item : order.path("items")) {
                assertThat(item.path("storeId").asText()).isEqualTo(order.path("storeId").asText());
            }
            sum += order.path("total").asDouble();
        }
        assertThat(storeIds).containsExactlyInAnyOrder(
                a1.getToko().getIdToko().toString(), b1.getToko().getIdToko().toString());
        assertThat(sum).isEqualTo(30_000);
        assertThat(res.path("grandTotal").asDouble()).isEqualTo(30_000);
        assertThat(res.path("orderIds")).hasSize(2);
        assertThat(res.path("paymentMethod").path("type").asText()).isEqualTo("BANK_TRANSFER");
        assertThat(res.path("paymentInstructions").path("amount").asDouble()).isEqualTo(30_000);
        assertThat(res.path("paymentInstructions").path("bankName").asText()).isNotBlank();
        assertThat(res.path("paymentInstructions").path("accountNumber").asText()).isNotBlank();
        assertThat(res.path("paymentInstructions").path("accountName").asText()).isNotBlank();
        LocalDateTime deadline = LocalDateTime.parse(res.path("paymentDeadline").asText());
        assertThat(Duration.between(before.plusHours(24), deadline).abs()).isLessThan(Duration.ofMinutes(1));

        JsonNode again = read(mockMvc.perform(get("/api/orders/checkout/" + checkoutId).with(as(buyer)))
                .andExpect(status().isOk()));
        assertThat(again.path("orderIds")).isEqualTo(res.path("orderIds"));
        assertThat(again.path("grandTotal").asDouble()).isEqualTo(30_000);
        assertThat(again.path("paymentInstructions").path("amount").asDouble()).isEqualTo(30_000);
        assertThat(again.path("orders")).hasSize(2);

        mockMvc.perform(get("/api/orders/checkout/" + checkoutId).with(as(buyer())))
                .andExpect(status().isNotFound());
    }

    @Test
    void newOrderIsPendingPayment() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        AddressEntity address = address(buyer);
        JsonNode res = placeOk(buyer, address, paymentMethod(), null, product, 1);

        JsonNode order = res.path("orders").get(0);
        assertThat(order.path("orderStatus").asText()).isEqualTo("PENDING_PAYMENT");
        assertThat(order.path("paymentStatus").asText()).isEqualTo("UNPAID");
        assertThat(order.path("buyerName").asText()).isEqualTo(buyer.getName());
        assertThat(order.path("address").asText()).contains(address.getJalan());

        OrderEntity saved = orderRepository.findById(order.path("id").asLong()).orElseThrow();
        assertThat(saved.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(saved.getPaymentDeadline()).isEqualTo(saved.getCreatedAt().plusHours(24));
        assertThat(saved.getAddressSnapshot()).contains(address.getJalan()).contains(address.getNamaPenerima());
        assertThat(saved.getToko().getIdToko()).isEqualTo(product.getToko().getIdToko());

        mockMvc.perform(get("/api/orders/" + saved.getId()).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.orderStatus").value("PENDING_PAYMENT"));
        mockMvc.perform(get("/api/orders/" + saved.getId()).with(as(buyer())))
                .andExpect(status().isNotFound());
    }

    @Test
    void cartItemsForOrderedProductsRemoved() throws Exception {
        UserEntity buyer = buyer();
        TokoEntity toko = store();
        ProductEntity ordered = product(toko, 10_000, 5);
        ProductEntity kept = product(toko, 20_000, 5);
        CartEntity cart = new CartEntity();
        cart.setUser(buyer);
        cart = cartRepository.save(cart);
        for (ProductEntity p : List.of(ordered, kept)) {
            CartItemEntity item = new CartItemEntity();
            item.setCart(cart);
            item.setProduct(p);
            item.setQuantity(1);
            cartItemRepository.save(item);
        }

        placeOk(buyer, address(buyer), paymentMethod(), null, ordered, 1);

        assertThat(cartItemRepository.findByCart(cart))
                .extracting(i -> i.getProduct().getProductId())
                .containsExactly(kept.getProductId());
    }

    // ---------------------------------------------------------------- stok

    @Test
    void insufficientStockRollsBackEverything() throws Exception {
        UserEntity buyer = buyer();
        TokoEntity toko = store();
        ProductEntity plenty = product(toko, 10_000, 5);
        ProductEntity scarce = product(toko, 10_000, 1);
        DiscountEntity promo = promo(10, 3, null, null);

        checkout(buyer, body(address(buyer), paymentMethod(), promo.getPromoCode(), plenty, 2, scarce, 3))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"))
                .andExpect(jsonPath("$.message").value("Stok " + scarce.getProductName() + " tidak mencukupi"));

        assertThat(stockOf(plenty)).isEqualTo(5);
        assertThat(stockOf(scarce)).isEqualTo(1);
        assertThat(usageOf(promo)).isEqualTo(3);
        assertThat(ordersOf(buyer)).isEmpty();
    }

    @Test
    void inactiveProductRejected() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        product.setIsActive(false);
        productRepository.save(product);

        checkout(buyer, body(address(buyer), paymentMethod(), null, product, 1))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        assertThat(stockOf(product)).isEqualTo(5);
        assertThat(ordersOf(buyer)).isEmpty();
    }

    @Test
    void concurrentCheckoutForLastUnitOnlyOneSucceeds() throws Exception {
        TokoEntity toko = store();
        PaymentMethodEntity pm = paymentMethod();
        // Beberapa putaran agar tumpang-tindih dua transaksi benar-benar terjadi.
        for (int round = 0; round < 5; round++) {
            ProductEntity product = product(toko, 10_000, 1);
            UserEntity first = buyer();
            UserEntity second = buyer();
            AddressEntity firstAddress = address(first);
            AddressEntity secondAddress = address(second);
            CyclicBarrier start = new CyclicBarrier(2);
            ExecutorService pool = Executors.newFixedThreadPool(2);
            int succeeded = 0;
            try {
                List<Future<Boolean>> results = List.of(
                        pool.submit(() -> attemptCheckout(start, first, firstAddress, pm, product)),
                        pool.submit(() -> attemptCheckout(start, second, secondAddress, pm, product)));
                for (Future<Boolean> result : results) {
                    if (result.get(30, TimeUnit.SECONDS)) {
                        succeeded++;
                    }
                }
            } finally {
                pool.shutdownNow();
            }
            assertThat(succeeded).as("putaran %d", round).isEqualTo(1);
            assertThat(stockOf(product)).isZero();
            assertThat(ordersOf(first).size() + ordersOf(second).size()).isEqualTo(1);
        }
    }

    private boolean attemptCheckout(CyclicBarrier start, UserEntity buyer, AddressEntity address,
            PaymentMethodEntity pm, ProductEntity product) throws Exception {
        start.await(10, TimeUnit.SECONDS);
        try {
            asUser(buyer, () -> orderService.placeOrder(dto(address, pm, product.getProductId(), 1)));
            return true;
        } catch (BusinessRuleException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- promo

    @Test
    void promoUsageDecrementedOncePerCheckoutAndRestoredOnCancel() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity a = product(store(), 20_000, 5);
        ProductEntity b = product(store(), 33_333, 5);
        DiscountEntity promo = promo(10, 1, null, null);

        JsonNode res = placeOk(buyer, address(buyer), paymentMethod(), promo.getPromoCode(), a, 1, b, 1);

        assertThat(usageOf(promo)).as("satu checkout multi-toko memakai satu kuota").isZero();
        double grandTotal = 0;
        for (JsonNode order : res.path("orders")) {
            double subtotal = order.path("subtotal").asDouble();
            double discount = order.path("discountAmount").asDouble();
            assertThat(discount).isEqualTo((double) Math.round(subtotal * 0.10));
            assertThat(order.path("total").asDouble()).isEqualTo(subtotal - discount);
            assertThat(order.path("discount").path("promoCode").asText()).isEqualTo(promo.getPromoCode());
            assertThat(order.path("discount").has("valid")).as("valid/usageLimit tidak ikut di respons pesanan").isFalse();
            assertThat(order.path("discount").has("usageLimit")).isFalse();
            grandTotal += order.path("total").asDouble();
        }
        // 20.000 - 2.000 + 33.333 - 3.333 (dibulatkan ke rupiah)
        assertThat(grandTotal).isEqualTo(48_000);
        assertThat(res.path("grandTotal").asDouble()).isEqualTo(48_000);

        UserEntity other = buyer();
        checkout(other, body(address(other), paymentMethod(), promo.getPromoCode(), a, 1))
                .andExpect(status().isUnprocessableEntity());

        Long first = res.path("orderIds").get(0).asLong();
        Long second = res.path("orderIds").get(1).asLong();
        cancel(buyer, first).andExpect(status().isOk());
        assertThat(usageOf(promo)).as("kuota belum kembali selama masih ada pesanan aktif").isZero();
        cancel(buyer, second).andExpect(status().isOk());
        assertThat(usageOf(promo)).as("kuota kembali sekali saat seluruh checkout batal").isEqualTo(1);
    }

    @Test
    void promoMinPurchaseEnforced() throws Exception {
        UserEntity buyer = buyer();
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();
        ProductEntity a = product(store(), 60_000, 5);
        ProductEntity b = product(store(), 50_000, 5);
        DiscountEntity promo = promo(10, 5, 100_000.0, null);

        checkout(buyer, body(address, pm, promo.getPromoCode(), a, 1))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        assertThat(usageOf(promo)).isEqualTo(5);
        assertThat(stockOf(a)).isEqualTo(5);

        // Minimal belanja dihitung dari subtotal seluruh checkout, bukan per toko.
        JsonNode res = placeOk(buyer, address, pm, promo.getPromoCode(), a, 1, b, 1);
        assertThat(res.path("grandTotal").asDouble()).isEqualTo(99_000);
        assertThat(usageOf(promo)).isEqualTo(4);
    }

    @Test
    void promoPerUserLimitEnforced() throws Exception {
        UserEntity buyer = buyer();
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();
        ProductEntity product = product(store(), 10_000, 10);
        DiscountEntity promo = promo(10, 10, null, 1);

        JsonNode first = placeOk(buyer, address, pm, promo.getPromoCode(), product, 1);
        checkout(buyer, body(address, pm, promo.getPromoCode(), product, 1))
                .andExpect(status().isUnprocessableEntity());

        cancel(buyer, first.path("orderIds").get(0).asLong()).andExpect(status().isOk());
        placeOk(buyer, address, pm, promo.getPromoCode(), product, 1);
    }


    @Test
    void concurrentCheckoutsBySameUserRespectPerUserLimit() throws Exception {
        // Catatan: H2 tidak bisa membuktikan perilaku isolasi MySQL. Di MySQL, hitungan per pengguna segar karena
        // placeOrder berjalan READ COMMITTED (lihat writePathsUseReadCommittedIsolation) dan kunci baris promo
        // membuat checkout dengan kode yang sama berurutan. Tes ini menjaga perilaku saat dua checkout paralel.
        UserEntity buyer = buyer();
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();
        ProductEntity product = product(store(), 10_000, 10);
        DiscountEntity promo = promo(10, 10, null, 1);
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        int succeeded = 0;
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(pool.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    OrderCreateDTO dto = dto(address, pm, product.getProductId(), 1);
                    dto.setPromoCode(promo.getPromoCode());
                    try {
                        asUser(buyer, () -> orderService.placeOrder(dto));
                        return true;
                    } catch (BusinessRuleException e) {
                        return false;
                    }
                }));
            }
            for (Future<Boolean> result : results) {
                if (result.get(30, TimeUnit.SECONDS)) {
                    succeeded++;
                }
            }
        } finally {
            pool.shutdownNow();
        }
        assertThat(succeeded).isEqualTo(1);
        assertThat(usageOf(promo)).isEqualTo(9);
        assertThat(stockOf(product)).isEqualTo(9);
    }

    /**
     * Di MySQL (REPEATABLE READ bawaan), locking read pada indeks non-unik memasang gap lock di celah tempat
     * pesanan baru disisipkan, sehingga checkout paralel bisa deadlock; hitungan biasa juga membaca snapshot
     * lama. Jalur tulis pesanan karena itu wajib READ COMMITTED. H2 sudah READ COMMITTED secara bawaan,
     * jadi tes ini memaku anotasinya dan membuktikan transaction manager benar-benar menerapkan isolasi
     * per transaksi ke koneksi JDBC.
     */
    @Test
    void writePathsUseReadCommittedIsolation() throws Exception {
        List<java.lang.reflect.Method> writePaths = List.of(
                OrderService.class.getMethod("placeOrder", OrderCreateDTO.class),
                OrderService.class.getMethod("markCheckoutPaid", String.class),
                OrderService.class.getMethod("cancelByBuyer", Long.class, String.class),
                OrderService.class.getMethod("completeByBuyer", Long.class));
        for (java.lang.reflect.Method method : writePaths) {
            org.springframework.transaction.annotation.Transactional tx =
                    method.getAnnotation(org.springframework.transaction.annotation.Transactional.class);
            assertThat(tx).as(method.getName()).isNotNull();
            assertThat(tx.isolation()).as(method.getName())
                    .isEqualTo(org.springframework.transaction.annotation.Isolation.READ_COMMITTED);
        }

        TransactionTemplate repeatableRead = new TransactionTemplate(txManager);
        repeatableRead.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
        Integer applied = repeatableRead.execute(s -> jdbcTemplate.execute(
                (ConnectionCallback<Integer>) java.sql.Connection::getTransactionIsolation));
        assertThat(applied).isEqualTo(java.sql.Connection.TRANSACTION_REPEATABLE_READ);
        Integer restored = new TransactionTemplate(txManager).execute(s -> jdbcTemplate.execute(
                (ConnectionCallback<Integer>) java.sql.Connection::getTransactionIsolation));
        assertThat(restored).as("isolasi dikembalikan setelah transaksi").isNotEqualTo(applied);
    }

    /** Pemanggil yang lupa READ COMMITTED gagal cepat, bahkan di H2 yang bawaannya sudah READ COMMITTED. */
    @Test
    void lockForTransitionRequiresReadCommitted() throws Exception {
        UserEntity buyer = buyer();
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product(store(), 10_000, 5), 1)
                .path("orderIds").get(0).asLong();

        for (int isolation : new int[] {TransactionDefinition.ISOLATION_DEFAULT,
                TransactionDefinition.ISOLATION_REPEATABLE_READ}) {
            TransactionTemplate tx = new TransactionTemplate(txManager);
            tx.setIsolationLevel(isolation);
            assertThatThrownBy(() -> tx.executeWithoutResult(s -> orderService.lockForTransition(orderId)))
                    .as("isolasi %d", isolation)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("READ_COMMITTED");
        }

        TransactionTemplate readCommitted = new TransactionTemplate(txManager);
        readCommitted.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        Long locked = readCommitted.execute(s -> orderService.lockForTransition(orderId).getId());
        assertThat(locked).isEqualTo(orderId);
    }

    /**
     * Pengguna yang bukan pembeli/penjual pesanan ditolak dari bacaan biasa, sebelum mengambil kunci promo atau
     * pesanan: permintaan mereka tidak menunggu (dan tidak bisa menahan) kunci yang dipegang transaksi lain.
     */
    @Test
    void foreignUsersAreRejectedBeforeTakingOrderLocks() throws Exception {
        UserEntity buyer = buyer();
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product(store(), 10_000, 5), 1)
                .path("orderIds").get(0).asLong();
        UserEntity stranger = buyer();
        UserEntity otherSeller = store().getSeller();

        java.util.concurrent.CountDownLatch locked = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        ExecutorService pool = Executors.newSingleThreadExecutor();
        try {
            Future<?> holder = pool.submit(() -> {
                TransactionTemplate tx = new TransactionTemplate(txManager);
                tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
                tx.executeWithoutResult(s -> {
                    orderService.lockForTransition(orderId);
                    locked.countDown();
                    try {
                        release.await(30, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            });
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            long started = System.nanoTime();
            cancel(stranger, orderId).andExpect(status().isNotFound());
            complete(stranger, orderId).andExpect(status().isNotFound());
            mockMvc.perform(put("/api/seller/orders/" + orderId + "/process").with(as(otherSeller)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/tracking/" + orderId).with(as(otherSeller))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json(Map.of("status", "PENDING_PAYMENT", "description", "catatan"))))
                    .andExpect(status().isForbidden());
            cancel(stranger, 999_999_999L).andExpect(status().isNotFound());
            mockMvc.perform(put("/api/seller/orders/999999999/process").with(as(otherSeller)))
                    .andExpect(status().isNotFound());
            assertThat(Duration.ofNanos(System.nanoTime() - started)).as("tidak menunggu kunci")
                    .isLessThan(Duration.ofSeconds(5));

            release.countDown();
            holder.get(10, TimeUnit.SECONDS);
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
        // Pemilik pesanan tetap bisa membatalkan setelah kunci dilepas.
        cancel(buyer, orderId).andExpect(status().isOk());
    }

    // ---------------------------------------------------------------- aksi pembeli

    @Test
    void buyerCancelRestoresStock() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product, 2)
                .path("orderIds").get(0).asLong();
        assertThat(stockOf(product)).isEqualTo(3);

        mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(as(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("reason", "Salah pilih ukuran"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Salah pilih ukuran"));

        assertThat(stockOf(product)).isEqualTo(5);
        assertThat(trackingStatuses(orderId)).endsWith("CANCELLED");

        cancel(buyer, orderId).andExpect(status().isUnprocessableEntity());
        assertThat(stockOf(product)).as("stok tidak dikembalikan dua kali").isEqualTo(5);
        cancel(buyer(), orderId).andExpect(status().isNotFound());
    }

    @Test
    void cancelWithLongReasonSucceeds() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product, 1)
                .path("orderIds").get(0).asLong();
        String reason = "a".repeat(500);

        mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(as(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("reason", reason))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value(reason));

        assertThat(orderRepository.findById(orderId).orElseThrow().getCancelReason()).isEqualTo(reason);
        assertThat(stockOf(product)).isEqualTo(5);
        mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(as(buyer))
                        .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("reason", reason + "b"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").isString());
    }

    @Test
    void buyerCannotCancelWhileWaitingConfirmation() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        JsonNode placed = placeOk(buyer, address(buyer), paymentMethod(), null, product, 1);
        Long orderId = placed.path("orderIds").get(0).asLong();
        mockMvc.perform(put("/api/orders/checkout/" + placed.path("checkoutId").asText() + "/mark-paid").with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders[0].buyerMarkedPaidAt").isString());

        cancel(buyer, orderId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"))
                .andExpect(jsonPath("$.message")
                        .value("Pembayaran sedang diverifikasi penjual. Hubungi penjual untuk membatalkan pesanan."));
        OrderEntity order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.WAITING_CONFIRMATION);
        assertThat(stockOf(product)).isEqualTo(4);

        // Seller tetap bisa membatalkan; pembeli mungkin sudah transfer sehingga perlu refund.
        advanceAsSeller(orderId, OrderStatus.CANCELLED);
        mockMvc.perform(get("/api/orders/" + orderId).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUND_REQUIRED"));
        assertThat(stockOf(product)).isEqualTo(5);
    }

    @Test
    void nonBankTransferMethodFallsBackToManualTransfer() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 12_000, 5);
        PaymentMethodEntity wallet = paymentMethod("E_WALLET");
        AppProperties.Manual account = appProperties.getPayment().getManual();

        JsonNode placed = placeOk(buyer, address(buyer), wallet, null, product, 1);
        assertThat(placed.path("paymentMethod").path("type").asText()).isEqualTo("E_WALLET");
        assertThat(placed.path("paymentInstructions").path("bankName").asText()).isEqualTo(account.getBankName());
        assertThat(placed.path("paymentInstructions").path("amount").asDouble()).isEqualTo(12_000);
        String checkoutId = placed.path("checkoutId").asText();

        // Pesanan lama/eksisting dengan tipe lain: GET checkout dan mark-paid tetap jalan.
        mockMvc.perform(get("/api/orders/checkout/" + checkoutId).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentInstructions.accountNumber").value(account.getAccountNumber()));
        mockMvc.perform(put("/api/orders/checkout/" + checkoutId + "/mark-paid").with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentInstructions.accountName").value(account.getAccountName()))
                .andExpect(jsonPath("$.orders[0].paymentStatus").value("WAITING_CONFIRMATION"));
    }

    @Test
    void buyerCancelOfPaidOrderRequiresRefund() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product, 1)
                .path("orderIds").get(0).asLong();
        advanceAsSeller(orderId, OrderStatus.PAID);

        cancel(buyer, orderId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUND_REQUIRED"));
        assertThat(stockOf(product)).isEqualTo(5);
    }

    @Test
    void buyerCannotCancelProcessingOrder() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity product = product(store(), 10_000, 5);
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product, 1)
                .path("orderIds").get(0).asLong();
        advanceAsSeller(orderId, OrderStatus.PAID, OrderStatus.PROCESSING);

        cancel(buyer, orderId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE"));
        assertThat(orderRepository.findById(orderId).orElseThrow().getOrderStatus()).isEqualTo(OrderStatus.PROCESSING);
        assertThat(stockOf(product)).isEqualTo(4);
    }

    @Test
    void markPaidSetsWaitingConfirmationNotPaid() throws Exception {
        UserEntity buyer = buyer();
        ProductEntity a = product(store(), 10_000, 5);
        ProductEntity b = product(store(), 15_000, 5);
        JsonNode placed = placeOk(buyer, address(buyer), paymentMethod(), null, a, 1, b, 1);
        String checkoutId = placed.path("checkoutId").asText();

        mockMvc.perform(put("/api/orders/checkout/" + checkoutId + "/mark-paid").with(as(buyer())))
                .andExpect(status().isNotFound());

        JsonNode res = read(mockMvc.perform(put("/api/orders/checkout/" + checkoutId + "/mark-paid").with(as(buyer)))
                .andExpect(status().isOk()));
        assertThat(res.path("checkoutId").asText()).isEqualTo(checkoutId);
        assertThat(res.path("paymentInstructions").path("amount").asDouble()).isEqualTo(25_000);
        assertThat(res.path("orders")).hasSize(2);
        for (JsonNode order : res.path("orders")) {
            assertThat(order.path("paymentStatus").asText()).isEqualTo("WAITING_CONFIRMATION");
            assertThat(order.path("orderStatus").asText()).isEqualTo("PENDING_PAYMENT");
            OrderEntity saved = orderRepository.findById(order.path("id").asLong()).orElseThrow();
            assertThat(saved.getPaymentStatus()).isEqualTo(PaymentStatus.WAITING_CONFIRMATION);
            assertThat(saved.getBuyerMarkedPaidAt()).isNotNull();
            assertThat(saved.getPaidAt()).isNull();
        }
    }

    @Test
    void completeOnlyFromShippedOrDelivered() throws Exception {
        UserEntity buyer = buyer();
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();
        ProductEntity product = product(store(), 10_000, 5);
        Long shipped = placeOk(buyer, address, pm, null, product, 1).path("orderIds").get(0).asLong();
        Long delivered = placeOk(buyer, address, pm, null, product, 1).path("orderIds").get(0).asLong();

        complete(buyer, shipped).andExpect(status().isUnprocessableEntity());
        advanceAsSeller(shipped, OrderStatus.PAID, OrderStatus.PROCESSING);
        complete(buyer, shipped).andExpect(status().isUnprocessableEntity());
        advanceAsSeller(shipped, OrderStatus.SHIPPED);
        complete(buyer(), shipped).andExpect(status().isNotFound());
        complete(buyer, shipped)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.courier").value("JNE"))
                .andExpect(jsonPath("$.trackingNumber").value("JNE-123"));
        assertThat(orderRepository.findById(shipped).orElseThrow().getCompletedAt()).isNotNull();

        advanceAsSeller(delivered, OrderStatus.PAID, OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.DELIVERED);
        complete(buyer, delivered).andExpect(status().isOk()).andExpect(jsonPath("$.orderStatus").value("COMPLETED"));
        complete(buyer, delivered).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void paymentStatusEndpointsRemoved() throws Exception {
        UserEntity buyer = buyer();
        Long orderId = placeOk(buyer, address(buyer), paymentMethod(), null, product(store(), 10_000, 5), 1)
                .path("orderIds").get(0).asLong();

        for (Long id : List.of(1L, orderId)) {
            mockMvc.perform(put("/api/payments/orders/" + id + "/payment-status").with(as(buyer))
                            .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("paymentStatus", "PAID"))))
                    .andExpect(status().isNotFound());
            mockMvc.perform(put("/api/payments/orders/" + id + "/order-status").with(as(buyer))
                            .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("orderStatus", "DELIVERED"))))
                    .andExpect(status().isNotFound());
        }
        OrderEntity order = orderRepository.findById(orderId).orElseThrow();
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.UNPAID);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
    }

    // ---------------------------------------------------------------- data lama

    @Test
    void legacyOrderRowsStillReadable() throws Exception {
        TokoEntity toko = store();
        ProductEntity product = product(toko, 15_000, 5);
        UserEntity buyer = buyer();
        AddressEntity address = address(buyer);
        PaymentMethodEntity pm = paymentMethod();

        // Baris seperti yang ditulis versi lama: tanpa toko, checkout, harga satuan, tenggat, maupun snapshot.
        LocalDateTime createdAt = LocalDateTime.of(2024, 3, 10, 9, 30);
        Long processing = insert("INSERT INTO orders (user_user_id, total, created_at, address_id, payment_method_id,"
                + " payment_status, order_status) VALUES (?, ?, ?, ?, ?, ?, ?)",
                buyer.getUserId(), 30_000.0, Timestamp.valueOf(createdAt), address.getAddressId(), pm.getId(),
                "PAID", "PROCESSING");
        insert("INSERT INTO order_items (order_id, product_product_id, quantity, price) VALUES (?, ?, ?, ?)",
                processing, product.getProductId(), 2, 30_000.0);
        Long confirmed = insert("INSERT INTO orders (user_user_id, total, created_at, address_id, payment_method_id,"
                + " payment_status, order_status) VALUES (?, ?, ?, ?, ?, ?, ?)",
                buyer.getUserId(), 15_000.0, Timestamp.valueOf(createdAt.plusDays(1)), address.getAddressId(),
                pm.getId(), "PENDING", "CONFIRMED");
        insert("INSERT INTO order_items (order_id, product_product_id, quantity, price) VALUES (?, ?, ?, ?)",
                confirmed, product.getProductId(), 1, 15_000.0);
        Long newest = placeOk(buyer, address, pm, null, product, 1).path("orderIds").get(0).asLong();

        JsonNode list = read(mockMvc.perform(get("/api/orders").with(as(buyer))).andExpect(status().isOk()));
        assertThat(list).hasSize(3);
        assertThat(list.get(0).path("id").asLong()).as("terbaru dulu").isEqualTo(newest);
        assertThat(list.get(1).path("id").asLong()).isEqualTo(confirmed);
        assertThat(list.get(2).path("id").asLong()).isEqualTo(processing);

        JsonNode legacy = list.get(2);
        assertThat(legacy.path("orderStatus").asText()).isEqualTo("PROCESSING");
        assertThat(legacy.path("paymentStatus").asText()).isEqualTo("PAID");
        assertThat(legacy.path("checkoutId").isNull()).isTrue();
        assertThat(legacy.path("storeId").asInt()).isEqualTo(toko.getIdToko());
        assertThat(legacy.path("storeName").asText()).isEqualTo(toko.getNamaToko());
        assertThat(legacy.path("subtotal").asDouble()).isEqualTo(30_000);
        assertThat(legacy.path("discountAmount").asDouble()).isEqualTo(0);
        assertThat(legacy.path("total").asDouble()).isEqualTo(30_000);
        assertThat(legacy.path("address").asText()).contains(address.getJalan());
        JsonNode item = legacy.path("items").get(0);
        assertThat(item.path("unitPrice").asDouble()).isEqualTo(15_000);
        assertThat(item.path("price").asDouble()).isEqualTo(15_000);
        assertThat(item.path("subtotal").asDouble()).isEqualTo(30_000);
        assertThat(item.path("quantity").asInt()).isEqualTo(2);

        assertThat(list.get(1).path("orderStatus").asText()).as("CONFIRMED dibaca sebagai PAID").isEqualTo("PAID");
        assertThat(list.get(1).path("paymentStatus").asText()).as("PENDING dibaca sebagai UNPAID").isEqualTo("UNPAID");

        mockMvc.perform(get("/api/orders/" + processing).with(as(buyer)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].unitPrice").value(15_000.0));

        // Sisi seller: jumlah terjual dan analitik membaca status lama tanpa error.
        mockMvc.perform(get("/api/products/" + product.getProductId()).with(as(buyer))).andExpect(status().isOk());
        mockMvc.perform(get("/api/seller/analytics/summary").with(as(toko.getSeller())))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/seller/analytics").param("startDate", "2024-01-01").param("endDate", "2024-12-31")
                        .with(as(toko.getSeller())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderStatusDistribution.PROCESSING").value(1))
                .andExpect(jsonPath("$.orderStatusDistribution.PAID").value(1));
    }

    // ---------------------------------------------------------------- fixture

    private UserEntity buyer() {
        return createVerifiedUser(userRepository, passwordEncoder, "Password1");
    }

    private TokoEntity store() {
        UserEntity seller = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        seller.setRoles(new HashSet<>(Set.of(UserRole.USER, UserRole.SELLER)));
        seller = userRepository.save(seller);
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
        return paymentMethod("BANK_TRANSFER");
    }

    private PaymentMethodEntity paymentMethod(String type) {
        return paymentMethodRepository.save(PaymentMethodEntity.builder()
                .name("Metode " + type).type(type).isActive(true).build());
    }

    private DiscountEntity promo(double percentage, int usageLimit, Double minPurchase, Integer perUserLimit) {
        DiscountEntity promo = DiscountEntity.builder()
                .promoCode("UJI" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .description("Promo uji").discountPercentage(percentage)
                .validUntil(new Date(System.currentTimeMillis() + 86_400_000L)).usageLimit(usageLimit)
                .minPurchase(minPurchase).perUserLimit(perUserLimit).build();
        return discountRepository.save(promo);
    }

    private int stockOf(ProductEntity product) {
        return productRepository.findById(product.getProductId()).orElseThrow().getStock();
    }

    private int usageOf(DiscountEntity promo) {
        return discountRepository.findByPromoCode(promo.getPromoCode()).orElseThrow().getUsageLimit();
    }

    private List<OrderEntity> ordersOf(UserEntity user) {
        return orderRepository.findByUserOrderByCreatedAtDesc(user);
    }

    private List<String> trackingStatuses(Long orderId) {
        return new TransactionTemplate(txManager).execute(s -> trackingRepository
                .findByOrder(orderRepository.findById(orderId).orElseThrow()).stream()
                .sorted((x, y) -> x.getTrackingId().compareTo(y.getTrackingId()))
                .map(TrackingEntity::getStatus).collect(Collectors.toList()));
    }

    /** Memajukan status lewat state machine sebagai seller (endpoint seller dibuat di Tugas 7). */
    private void advanceAsSeller(Long orderId, OrderStatus... steps) {
        TransactionTemplate tx = new TransactionTemplate(txManager);
        tx.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        tx.executeWithoutResult(s -> {
            OrderEntity order = orderService.lockForTransition(orderId);
            for (OrderStatus step : steps) {
                if (step == OrderStatus.SHIPPED) {
                    order.setCourier("JNE");
                    order.setTrackingNumber("JNE-123");
                }
                stateMachine.transition(order, step, Actor.SELLER);
            }
        });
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

    private static Authentication authOf(UserEntity user) {
        return new UsernamePasswordAuthenticationToken(user, null, user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList());
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor as(UserEntity user) {
        return authentication(authOf(user));
    }

    private static <T> T asUser(UserEntity user, Supplier<T> action) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authOf(user));
        SecurityContextHolder.setContext(context);
        try {
            return action.get();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static OrderCreateDTO dto(AddressEntity address, PaymentMethodEntity pm, Integer productId, int qty) {
        OrderItemDTO item = new OrderItemDTO();
        item.setProductId(productId);
        item.setQuantity(qty);
        OrderCreateDTO dto = new OrderCreateDTO();
        dto.setAddressId(address.getAddressId());
        dto.setPaymentMethodId(pm.getId());
        dto.setItems(List.of(item));
        return dto;
    }

    /** {@code lines} berisi pasangan (ProductEntity, Integer jumlah). */
    private static String body(AddressEntity address, PaymentMethodEntity pm, String promoCode, Object... lines)
            throws Exception {
        List<Map<String, Object>> items = new ArrayList<>();
        for (int i = 0; i < lines.length; i += 2) {
            items.add(Map.of("productId", ((ProductEntity) lines[i]).getProductId(), "quantity", lines[i + 1]));
        }
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("addressId", address.getAddressId());
        request.put("paymentMethodId", pm.getId());
        if (promoCode != null) {
            request.put("promoCode", promoCode);
        }
        request.put("items", items);
        return json(request);
    }

    private ResultActions checkout(UserEntity buyer, String body) throws Exception {
        return mockMvc.perform(post("/api/orders").with(as(buyer))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode placeOk(UserEntity buyer, AddressEntity address, PaymentMethodEntity pm, String promoCode,
            Object... lines) throws Exception {
        return read(checkout(buyer, body(address, pm, promoCode, lines)).andExpect(status().isCreated()));
    }

    private ResultActions cancel(UserEntity buyer, Long orderId) throws Exception {
        return mockMvc.perform(put("/api/orders/" + orderId + "/cancel").with(as(buyer)));
    }

    private ResultActions complete(UserEntity buyer, Long orderId) throws Exception {
        return mockMvc.perform(put("/api/orders/" + orderId + "/complete").with(as(buyer)));
    }

    private static String json(Object value) throws Exception {
        return JSON.writeValueAsString(value);
    }

    private static JsonNode read(ResultActions result) throws Exception {
        return JSON.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
