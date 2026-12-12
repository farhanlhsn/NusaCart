package com.TryCatch.NusaCart.service;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.dto.CheckoutResponseDTO;
import com.TryCatch.NusaCart.dto.DiscountDTO;
import com.TryCatch.NusaCart.dto.OrderCreateDTO;
import com.TryCatch.NusaCart.dto.OrderItemDTO;
import com.TryCatch.NusaCart.dto.OrderItemResponseDTO;
import com.TryCatch.NusaCart.dto.OrderResponseDTO;
import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.dto.PaymentMethodDTO;
import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.DiscountEntity;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.OrderItemEntity;
import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.repository.CartItemRepository;
import com.TryCatch.NusaCart.repository.CartRepository;
import com.TryCatch.NusaCart.repository.DiscountRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.service.order.OrderStateMachine;
import com.TryCatch.NusaCart.service.order.OrderStateMachine.Actor;
import com.TryCatch.NusaCart.service.payment.ManualTransferProvider;
import com.TryCatch.NusaCart.service.payment.PaymentProvider;

import lombok.RequiredArgsConstructor;

/**
 * Pesanan sisi pembeli (checkout per toko, riwayat, tandai sudah bayar, batal, selesai) dan sisi seller
 * (daftar pesanan toko, konfirmasi bayar, proses, kirim, sampai, batal).
 * Perubahan status lewat {@link OrderStateMachine}; pemetaan ke DTO lewat {@link #toResponseDTO(OrderEntity)}.
 * Semua nilai uang dibulatkan ke rupiah bulat.
 *
 * <p>Jalur tulis berjalan {@code READ_COMMITTED}. Di MySQL (bawaan REPEATABLE READ), {@code SELECT ... FOR UPDATE}
 * pada indeks non-unik ({@code checkout_id}) memasang gap lock di celah tempat checkout lain menyisipkan pesanan
 * baru, dan SELECT biasa membaca snapshot dari awal transaksi. Dengan READ COMMITTED, InnoDB hanya mengunci baris
 * yang cocok (tanpa gap lock) dan setiap statement membaca data terbaru yang sudah di-commit. Tes H2 tidak bisa
 * membuktikan perilaku isolasi MySQL ini. Server MySQL harus memakai {@code binlog_format} ROW atau MIXED
 * (bawaan MySQL 8: ROW), karena READ COMMITTED tidak didukung dengan binlog STATEMENT.
 */
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final String ORDER_NOT_FOUND = "Pesanan tidak ditemukan";
    private static final String CHECKOUT_NOT_FOUND = "Checkout tidak ditemukan";

    private final OrderRepository orderRepository;
    private final AddressRepository addressRepository;
    private final ProductRepository productRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final DiscountRepository discountRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserService userService;
    private final OrderStateMachine stateMachine;
    private final List<PaymentProvider> paymentProviders;
    private final ManualTransferProvider manualTransferProvider;
    private final AppProperties appProperties;

    // ------------------------------------------------------------------ checkout

    /**
     * Membuat satu pesanan per toko dengan {@code checkoutId} yang sama. Harga dari DB, stok dan kuota promo
     * dikurangi secara atomik; jika satu langkah gagal, seluruh checkout di-rollback.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckoutResponseDTO placeOrder(OrderCreateDTO dto) {
        UserEntity buyer = userService.getCurrentUser();
        AddressEntity address = addressRepository.findByAddressIdAndUser(dto.getAddressId(), buyer)
                .orElseThrow(() -> new NotFoundException("Alamat pengiriman tidak ditemukan"));
        PaymentMethodEntity paymentMethod = paymentMethodRepository.findById(dto.getPaymentMethodId())
                .filter(method -> Boolean.TRUE.equals(method.getIsActive()))
                .orElseThrow(() -> new BusinessRuleException("Metode pembayaran tidak tersedia"));
        PaymentProvider provider = providerFor(paymentMethod);

        Map<Integer, Integer> quantities = mergeQuantities(dto.getItems());
        Map<Integer, ProductEntity> products = loadPurchasableProducts(quantities.keySet(), buyer);
        double checkoutSubtotal = quantities.entrySet().stream()
                .mapToDouble(e -> lineSubtotal(products.get(e.getKey()).getPrice(), e.getValue()))
                .sum();

        // Urutan kunci tetap (promo, lalu produk menurut id) agar checkout bersamaan tidak saling deadlock.
        DiscountEntity discount = claimPromo(dto.getPromoCode(), buyer, checkoutSubtotal);
        quantities.forEach((productId, quantity) -> {
            if (productRepository.decrementStock(productId, quantity) == 0) {
                throw new BusinessRuleException("Stok " + products.get(productId).getProductName() + " tidak mencukupi");
            }
        });

        String checkoutId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deadline = now.plusHours(appProperties.getOrder().getPaymentDeadlineHours());
        String addressSnapshot = formatAddress(address);

        Map<Integer, List<ProductEntity>> productsByStore = products.values().stream()
                .collect(Collectors.groupingBy(p -> p.getToko().getIdToko(), LinkedHashMap::new, Collectors.toList()));
        List<OrderEntity> orders = new ArrayList<>();
        for (List<ProductEntity> storeProducts : productsByStore.values()) {
            OrderEntity order = new OrderEntity();
            order.setUser(buyer);
            order.setToko(storeProducts.get(0).getToko());
            order.setCheckoutId(checkoutId);
            order.setCreatedAt(now);
            order.setPaymentDeadline(deadline);
            order.setAddress(address);
            order.setAddressSnapshot(addressSnapshot);
            order.setPaymentMethod(paymentMethod);
            order.setPaymentStatus(PaymentStatus.UNPAID);
            order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
            order.setDiscount(discount);

            double subtotal = 0;
            for (ProductEntity product : storeProducts) {
                int quantity = quantities.get(product.getProductId());
                OrderItemEntity item = new OrderItemEntity();
                item.setOrder(order);
                item.setProduct(product);
                item.setQuantity(quantity);
                item.setUnitPrice(product.getPrice());
                item.setPrice(lineSubtotal(product.getPrice(), quantity));
                order.getItems().add(item);
                subtotal += item.getPrice();
            }
            double discountAmount = discount == null ? 0 : rupiah(subtotal * discount.getDiscountPercentage() / 100.0);
            order.setSubtotal(subtotal);
            order.setDiscountAmount(discountAmount);
            order.setTotal(subtotal - discountAmount);
            orders.add(order);
        }
        orderRepository.saveAll(orders);
        orders.forEach(order -> stateMachine.record(order, "Pesanan dibuat, menunggu pembayaran"));

        cartRepository.findFirstByUserOrderByIdAsc(buyer).ifPresent(cart ->
                products.values().forEach(product -> cartItemRepository.deleteByCartAndProduct(cart, product)));

        return toCheckoutResponse(orders, provider);
    }

    /** Menggabungkan baris produk yang sama; urut menurut productId (urutan penguncian baris stok). */
    private static Map<Integer, Integer> mergeQuantities(List<OrderItemDTO> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Pesanan harus berisi minimal satu produk");
        }
        Map<Integer, Integer> merged = new TreeMap<>();
        for (OrderItemDTO item : items) {
            if (item.getProductId() == null || item.getQuantity() == null || item.getQuantity() < 1) {
                throw new IllegalArgumentException("Produk dan jumlah (minimal 1) wajib diisi");
            }
            long total = (long) merged.getOrDefault(item.getProductId(), 0) + item.getQuantity();
            if (total > Integer.MAX_VALUE) {
                throw new BusinessRuleException("Jumlah produk terlalu besar");
            }
            merged.put(item.getProductId(), (int) total);
        }
        return merged;
    }

    private Map<Integer, ProductEntity> loadPurchasableProducts(Collection<Integer> productIds, UserEntity buyer) {
        Map<Integer, ProductEntity> products = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(ProductEntity::getProductId, Function.identity()));
        Map<Integer, ProductEntity> ordered = new LinkedHashMap<>();
        for (Integer productId : productIds) {
            ProductEntity product = products.get(productId);
            if (product == null) {
                throw new NotFoundException("Produk tidak ditemukan");
            }
            if (!Boolean.TRUE.equals(product.getIsActive())) {
                throw new BusinessRuleException("Produk " + product.getProductName() + " sudah tidak tersedia");
            }
            if (product.getToko().getSeller().getUserId().equals(buyer.getUserId())) {
                throw new BusinessRuleException("Anda tidak bisa membeli produk dari toko sendiri");
            }
            ordered.put(productId, product);
        }
        return ordered;
    }

    /** Validasi promo sekali per checkout lalu memakai satu kuotanya. Null jika tanpa kode promo. */
    private DiscountEntity claimPromo(String promoCode, UserEntity buyer, double checkoutSubtotal) {
        if (!StringUtils.hasText(promoCode)) {
            return null;
        }
        DiscountEntity discount = discountRepository.findByPromoCode(promoCode.trim())
                .filter(DiscountEntity::isValid)
                .orElseThrow(() -> new BusinessRuleException("Kode promo tidak valid atau sudah tidak berlaku"));
        String code = discount.getPromoCode();
        if (discount.getMinPurchase() != null && checkoutSubtotal < discount.getMinPurchase()) {
            throw new BusinessRuleException("Promo " + code + " berlaku untuk minimal belanja Rp"
                    + String.format(Locale.forLanguageTag("id-ID"), "%,.0f", discount.getMinPurchase()));
        }
        // Kuota dipakai dulu: kunci baris promo membuat checkout dengan kode yang sama berurutan. Karena
        // placeOrder berjalan READ COMMITTED, hitungan per pengguna di bawah (query biasa, tanpa gap lock)
        // sudah melihat pesanan checkout sebelumnya yang sudah di-commit. Di REPEATABLE READ hitungan ini
        // akan membaca snapshot lama. Jika gagal, transaksi rollback dan kuota kembali.
        if (discountRepository.decrementUsage(code) == 0) {
            throw new BusinessRuleException("Kuota promo " + code + " sudah habis");
        }
        if (discount.getPerUserLimit() != null
                && orderRepository.countActiveCheckoutsWithPromo(buyer, code, OrderStatus.CANCELLED)
                        >= discount.getPerUserLimit()) {
            throw new BusinessRuleException("Anda sudah mencapai batas pemakaian promo " + code);
        }
        return discount;
    }

    // ------------------------------------------------------------------ baca

    @Transactional(readOnly = true)
    public List<OrderResponseDTO> getOrders() {
        UserEntity buyer = userService.getCurrentUser();
        return orderRepository.findByUserOrderByCreatedAtDesc(buyer).stream().map(this::toResponseDTO).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponseDTO getOrder(Long orderId) {
        UserEntity buyer = userService.getCurrentUser();
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException(ORDER_NOT_FOUND));
        return toResponseDTO(ownedBy(order, buyer));
    }

    @Transactional(readOnly = true)
    public CheckoutResponseDTO getCheckout(String checkoutId) {
        UserEntity buyer = userService.getCurrentUser();
        List<OrderEntity> orders = orderRepository.findByCheckoutIdAndUser(checkoutId, buyer);
        if (orders.isEmpty()) {
            throw new NotFoundException(CHECKOUT_NOT_FOUND);
        }
        return toCheckoutResponse(orders, providerFor(orders.get(0).getPaymentMethod()));
    }

    // ------------------------------------------------------------------ aksi pembeli

    /**
     * Pembeli menandai sudah transfer: semua pesanan UNPAID di checkout menjadi WAITING_CONFIRMATION.
     * Status PAID hanya bisa diberikan seller. Pemanggilan ulang tidak mengubah apa pun.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckoutResponseDTO markCheckoutPaid(String checkoutId) {
        UserEntity buyer = userService.getCurrentUser();
        // Kepemilikan dicek tanpa kunci dulu: checkout orang lain tidak pernah dikunci oleh permintaan ini.
        if (!orderRepository.existsByCheckoutIdAndUser(checkoutId, buyer)) {
            throw new NotFoundException(CHECKOUT_NOT_FOUND);
        }
        List<OrderEntity> orders = orderRepository.lockByCheckoutId(checkoutId).stream()
                .filter(order -> isOwner(order, buyer))
                .toList();
        if (orders.isEmpty()) {
            throw new NotFoundException(CHECKOUT_NOT_FOUND);
        }
        List<OrderEntity> unpaid = orders.stream()
                .filter(o -> o.getOrderStatus() == OrderStatus.PENDING_PAYMENT && o.getPaymentStatus() == PaymentStatus.UNPAID)
                .toList();
        boolean alreadyMarked = orders.stream().anyMatch(o -> o.getOrderStatus() == OrderStatus.PENDING_PAYMENT
                && o.getPaymentStatus() == PaymentStatus.WAITING_CONFIRMATION);
        if (unpaid.isEmpty() && !alreadyMarked) {
            throw new BusinessRuleException("Tidak ada pesanan yang menunggu pembayaran pada checkout ini");
        }
        LocalDateTime now = LocalDateTime.now();
        if (unpaid.stream().anyMatch(o -> o.getPaymentDeadline() != null && now.isAfter(o.getPaymentDeadline()))) {
            throw new BusinessRuleException("Batas waktu pembayaran sudah lewat");
        }
        for (OrderEntity order : unpaid) {
            order.setPaymentStatus(PaymentStatus.WAITING_CONFIRMATION);
            order.setBuyerMarkedPaidAt(now);
            stateMachine.record(order, "Pembeli menandai pesanan sudah dibayar, menunggu konfirmasi penjual");
        }
        return toCheckoutResponse(orders, providerFor(orders.get(0).getPaymentMethod()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO cancelByBuyer(Long orderId, String reason) {
        UserEntity buyer = userService.getCurrentUser();
        OrderEntity order = lockBoughtBy(orderId, buyer);
        order.setCancelReason(StringUtils.hasText(reason) ? reason.trim() : null);
        stateMachine.transition(order, OrderStatus.CANCELLED, Actor.BUYER);
        return toResponseDTO(order);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO completeByBuyer(Long orderId) {
        UserEntity buyer = userService.getCurrentUser();
        OrderEntity order = lockBoughtBy(orderId, buyer);
        stateMachine.transition(order, OrderStatus.COMPLETED, Actor.BUYER);
        return toResponseDTO(order);
    }

    // ------------------------------------------------------------------ seller

    /** Pesanan semua toko milik seller yang login, terbaru dulu. {@code status} null berarti semua status. */
    @Transactional(readOnly = true)
    public PageResponseDTO<OrderResponseDTO> listSellerOrders(OrderStatus status, Pageable pageable) {
        UserEntity seller = userService.getCurrentUser();
        Page<OrderEntity> orders = status == null
                ? orderRepository.findSellerOrders(seller, pageable)
                : orderRepository.findSellerOrdersByStatus(seller, status.storedValues(), pageable);
        return PageResponseDTO.of(orders.map(this::toResponseDTO));
    }

    /** Transfer pembeli sudah diterima: PENDING_PAYMENT → PAID. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO sellerConfirmPayment(Long orderId) {
        return transitionAsSeller(orderId, OrderStatus.PAID, order -> { });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO sellerProcess(Long orderId) {
        return transitionAsSeller(orderId, OrderStatus.PROCESSING, order -> { });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO sellerShip(Long orderId, String courier, String trackingNumber) {
        return transitionAsSeller(orderId, OrderStatus.SHIPPED, order -> {
            order.setCourier(trimToNull(courier));
            order.setTrackingNumber(trimToNull(trackingNumber));
        });
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO sellerDeliver(Long orderId) {
        return transitionAsSeller(orderId, OrderStatus.DELIVERED, order -> { });
    }

    /** Batal oleh seller; pesanan yang sudah (atau mungkin sudah) dibayar menjadi REFUND_REQUIRED. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponseDTO sellerCancel(Long orderId, String reason) {
        return transitionAsSeller(orderId, OrderStatus.CANCELLED, order -> order.setCancelReason(trimToNull(reason)));
    }

    /** Dipanggil dari method seller ber-{@code @Transactional(READ_COMMITTED)}; data pengiriman diisi sebelum transisi. */
    private OrderResponseDTO transitionAsSeller(Long orderId, OrderStatus to, Consumer<OrderEntity> prepare) {
        UserEntity seller = userService.getCurrentUser();
        OrderEntity order = lockSoldBy(orderId, seller, "Pesanan ini bukan milik toko Anda");
        prepare.accept(order);
        stateMachine.transition(order, to, Actor.SELLER);
        return toResponseDTO(order);
    }

    /** Pesanan dijual oleh toko milik {@code seller} (pesanan lama: toko produk pada item pertama). */
    public boolean isSoldBy(OrderEntity order, UserEntity seller) {
        TokoEntity toko = storeOf(order);
        return toko != null && toko.getSeller() != null && toko.getSeller().getUserId().equals(seller.getUserId());
    }

    /** {@code user} adalah pembeli pesanan. */
    public boolean isBoughtBy(OrderEntity order, UserEntity user) {
        return isOwner(order, user);
    }

    // ------------------------------------------------------------------ dipakai state machine, seller & tracking

    /**
     * Pesanan pembeli, dikunci untuk transisi. Kepemilikan diperiksa dulu lewat bacaan biasa: pesanan yang tidak ada
     * atau milik orang lain menjadi 404 tanpa mengambil kunci promo/pesanan, lalu diperiksa lagi setelah dikunci.
     */
    private OrderEntity lockBoughtBy(Long orderId, UserEntity buyer) {
        if (!orderRepository.isBoughtBy(orderId, buyer)) {
            throw new NotFoundException(ORDER_NOT_FOUND);
        }
        return ownedBy(lockForTransition(orderId), buyer);
    }

    /**
     * Pesanan toko milik seller, dikunci untuk transisi. Sebelum mengunci (bacaan biasa): pesanan yang tidak ada 404,
     * pesanan toko lain 403 ({@code forbiddenMessage}); diperiksa lagi setelah dikunci. Transaksi pemanggil wajib
     * READ COMMITTED (lihat {@link #lockForTransition}).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public OrderEntity lockSoldBy(Long orderId, UserEntity seller, String forbiddenMessage) {
        if (!orderRepository.existsById(orderId)) {
            throw new NotFoundException(ORDER_NOT_FOUND);
        }
        if (!orderRepository.isSoldBy(orderId, seller)) {
            throw new ForbiddenException(forbiddenMessage);
        }
        OrderEntity order = lockForTransition(orderId);
        if (!isSoldBy(order, seller)) {
            throw new ForbiddenException(forbiddenMessage);
        }
        return order;
    }

    /**
     * Mengunci pesanan sebelum transisi status. Semua pesanan dalam checkout yang sama dikunci sekaligus
     * (urut id) agar transisi paralel di checkout itu berurutan dan keputusan pengembalian promo tepat.
     * Urutan kunci sama dengan checkout (promo → pesanan → produk): baris promo dikunci lebih dulu, karena
     * pembatalan mengembalikan stok lalu kuota promo, sementara checkout memegang kunci promo lalu mengunci
     * produk. Urutan berbeda bisa saling menunggu (deadlock).
     * Transaksi pemanggil wajib {@code @Transactional(isolation = Isolation.READ_COMMITTED)} (lihat Javadoc kelas).
     * Method ini bergabung ke transaksi itu sehingga tidak bisa menyetel isolasinya sendiri; pemanggil yang lupa
     * langsung gagal, juga di H2 yang bawaannya sudah READ COMMITTED.
     *
     * @throws IllegalStateException jika transaksi pemanggil tidak READ_COMMITTED
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public OrderEntity lockForTransition(Long orderId) {
        Integer isolation = TransactionSynchronizationManager.getCurrentTransactionIsolationLevel();
        if (isolation == null || isolation != Connection.TRANSACTION_READ_COMMITTED) {
            throw new IllegalStateException("lockForTransition wajib dipanggil dalam transaksi "
                    + "@Transactional(isolation = Isolation.READ_COMMITTED)");
        }
        orderRepository.findPromoCodeById(orderId).ifPresent(discountRepository::lockByPromoCode);
        Optional<String> checkoutId = orderRepository.findCheckoutIdById(orderId);
        if (checkoutId.isPresent()) {
            return orderRepository.lockByCheckoutId(checkoutId.get()).stream()
                    .filter(order -> order.getId().equals(orderId))
                    .findFirst()
                    .orElseThrow(() -> new NotFoundException(ORDER_NOT_FOUND));
        }
        return orderRepository.lockById(orderId).orElseThrow(() -> new NotFoundException(ORDER_NOT_FOUND));
    }

    /**
     * Mengembalikan stok setiap item pesanan yang dibatalkan. Kuota promo dikembalikan sekali per checkout,
     * yaitu saat pesanan terakhir yang masih aktif di checkout itu dibatalkan. Pesanan lama tanpa
     * {@code checkoutId} memakai satu kuota per pesanan.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void restoreInventory(OrderEntity order) {
        order.getItems().stream()
                .filter(item -> item.getQuantity() != null && item.getQuantity() > 0)
                .sorted(Comparator.comparing((OrderItemEntity item) -> item.getProduct().getProductId()))
                .forEach(item -> productRepository.incrementStock(item.getProduct().getProductId(), item.getQuantity()));

        DiscountEntity discount = order.getDiscount();
        if (discount != null && wholeCheckoutCancelled(order)) {
            discountRepository.incrementUsage(discount.getPromoCode());
        }
    }

    private boolean wholeCheckoutCancelled(OrderEntity order) {
        if (order.getCheckoutId() == null) {
            return order.getOrderStatus() == OrderStatus.CANCELLED;
        }
        return orderRepository.findByCheckoutId(order.getCheckoutId()).stream()
                .allMatch(o -> o.getOrderStatus() == OrderStatus.CANCELLED);
    }

    /** Toko penjual pesanan; untuk pesanan lama tanpa toko, toko produk pada item pertama. */
    public TokoEntity storeOf(OrderEntity order) {
        if (order.getToko() != null) {
            return order.getToko();
        }
        return order.getItems().stream()
                .map(OrderItemEntity::getProduct)
                .filter(Objects::nonNull)
                .map(ProductEntity::getToko)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    // ------------------------------------------------------------------ pemetaan

    public OrderResponseDTO toResponseDTO(OrderEntity order) {
        OrderResponseDTO dto = new OrderResponseDTO();
        dto.setId(order.getId());
        dto.setCheckoutId(order.getCheckoutId());
        dto.setCreatedAt(order.getCreatedAt());
        dto.setPaymentDeadline(order.getPaymentDeadline());
        dto.setBuyerMarkedPaidAt(order.getBuyerMarkedPaidAt());

        List<OrderItemResponseDTO> items = order.getItems().stream().map(this::toItemDTO).toList();
        dto.setItems(items);
        double itemsSubtotal = items.stream()
                .map(OrderItemResponseDTO::getSubtotal)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum();
        double subtotal = order.getSubtotal() != null ? order.getSubtotal() : itemsSubtotal;
        dto.setSubtotal(subtotal);
        if (order.getDiscountAmount() != null) {
            dto.setDiscountAmount(order.getDiscountAmount());
        } else {
            // Pesanan lama hanya menyimpan total setelah diskon.
            dto.setDiscountAmount(order.getTotal() == null ? 0.0 : Math.max(0.0, rupiah(subtotal - order.getTotal())));
        }
        dto.setTotal(order.getTotal());

        dto.setAddress(order.getAddressSnapshot() != null ? order.getAddressSnapshot() : formatAddress(order.getAddress()));
        dto.setPaymentMethod(toPaymentMethodDTO(order.getPaymentMethod()));
        dto.setPaymentStatus(order.getPaymentStatus());
        dto.setOrderStatus(order.getOrderStatus());
        TokoEntity toko = storeOf(order);
        if (toko != null) {
            dto.setStoreId(toko.getIdToko());
            dto.setStoreName(toko.getNamaToko());
        }
        dto.setBuyerName(order.getUser() != null ? order.getUser().getName() : null);
        dto.setCourier(order.getCourier());
        dto.setTrackingNumber(order.getTrackingNumber());
        dto.setCancelReason(order.getCancelReason());

        DiscountEntity discount = order.getDiscount();
        if (discount != null) {
            dto.setDiscount(DiscountDTO.builder()
                    .promoCode(discount.getPromoCode())
                    .description(discount.getDescription())
                    .discountPercentage(discount.getDiscountPercentage())
                    .validUntil(discount.getValidUntil())
                    .build());
        }
        return dto;
    }

    private OrderItemResponseDTO toItemDTO(OrderItemEntity item) {
        OrderItemResponseDTO dto = new OrderItemResponseDTO();
        ProductEntity product = item.getProduct();
        Double unitPrice = unitPriceOf(item);
        Double subtotal = item.getPrice();
        if (subtotal == null && unitPrice != null && item.getQuantity() != null) {
            subtotal = rupiah(unitPrice * item.getQuantity());
        }
        dto.setProductId(product.getProductId());
        dto.setProductName(product.getProductName());
        dto.setQuantity(item.getQuantity());
        dto.setUnitPrice(unitPrice);
        dto.setPrice(unitPrice);
        dto.setSubtotal(subtotal);
        if (product.getToko() != null) {
            dto.setStoreId(product.getToko().getIdToko());
            dto.setStoreName(product.getToko().getNamaToko());
        }
        if (product.getImageUrls() != null && !product.getImageUrls().isEmpty()) {
            dto.setImageUrl(product.getImageUrls().get(0));
        }
        return dto;
    }

    /** Baris lama menyimpan subtotal baris di {@code price} tanpa harga satuan. */
    private static Double unitPriceOf(OrderItemEntity item) {
        if (item.getUnitPrice() != null) {
            return item.getUnitPrice();
        }
        if (item.getPrice() == null) {
            return null;
        }
        Integer quantity = item.getQuantity();
        return quantity == null || quantity == 0 ? item.getPrice() : item.getPrice() / quantity;
    }

    private CheckoutResponseDTO toCheckoutResponse(List<OrderEntity> orders, PaymentProvider provider) {
        List<OrderEntity> sorted = orders.stream().sorted(Comparator.comparing(OrderEntity::getId)).toList();
        OrderEntity first = sorted.get(0);
        return CheckoutResponseDTO.builder()
                .checkoutId(first.getCheckoutId())
                .orderIds(sorted.stream().map(OrderEntity::getId).toList())
                .grandTotal(sorted.stream().map(OrderEntity::getTotal).filter(Objects::nonNull)
                        .mapToDouble(Double::doubleValue).sum())
                .paymentDeadline(first.getPaymentDeadline())
                .paymentMethod(toPaymentMethodDTO(first.getPaymentMethod()))
                .paymentInstructions(provider.instructionsFor(sorted))
                .orders(sorted.stream().map(this::toResponseDTO).toList())
                .build();
    }

    /**
     * Penyedia untuk tipe metode pembayaran. Tipe tanpa penyedia (mis. metode lama di DB produksi) memakai
     * transfer manual: satu-satunya cara bayar yang didukung, agar checkout dan halaman bayar tidak gagal.
     */
    private PaymentProvider providerFor(PaymentMethodEntity method) {
        return paymentProviders.stream()
                .filter(provider -> provider.code().equalsIgnoreCase(method.getType()))
                .findFirst()
                .orElse(manualTransferProvider);
    }

    private static PaymentMethodDTO toPaymentMethodDTO(PaymentMethodEntity method) {
        if (method == null) {
            return null;
        }
        return PaymentMethodDTO.builder()
                .id(method.getId())
                .name(method.getName())
                .description(method.getDescription())
                .iconUrl(method.getIconUrl())
                .isActive(method.getIsActive())
                .type(method.getType())
                .build();
    }

    private static String formatAddress(AddressEntity address) {
        if (address == null) {
            return null;
        }
        return String.format("%s (%s), %s, %s, %s, %s, %s %s",
                address.getNamaPenerima(), address.getPhoneNumber(), address.getJalan(), address.getKelurahan(),
                address.getKecamatan(), address.getKotaKabupaten(), address.getProvinsi(), address.getKodePos());
    }

    // Pesanan lain (atau pesanan yang tidak ada) sama-sama 404 agar keberadaannya tidak bocor.
    private static OrderEntity ownedBy(OrderEntity order, UserEntity buyer) {
        if (!isOwner(order, buyer)) {
            throw new NotFoundException(ORDER_NOT_FOUND);
        }
        return order;
    }

    private static boolean isOwner(OrderEntity order, UserEntity buyer) {
        return order.getUser() != null && order.getUser().getUserId().equals(buyer.getUserId());
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static double lineSubtotal(Double unitPrice, int quantity) {
        return rupiah(unitPrice * quantity);
    }

    private static double rupiah(double amount) {
        return Math.round(amount);
    }
}
