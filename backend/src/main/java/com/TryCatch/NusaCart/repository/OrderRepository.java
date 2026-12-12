package com.TryCatch.NusaCart.repository;

import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.entity.TokoEntity;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    // Get all orders for a specific user
    List<OrderEntity> findByUser(UserEntity user);

    /** Riwayat pembeli, terbaru dulu (id sebagai penentu urutan untuk pesanan dari checkout yang sama). */
    @Query("SELECT o FROM OrderEntity o WHERE o.user = :user ORDER BY o.createdAt DESC, o.id DESC")
    List<OrderEntity> findByUserOrderByCreatedAtDesc(@Param("user") UserEntity user);

    List<OrderEntity> findByCheckoutIdAndUser(String checkoutId, UserEntity user);

    List<OrderEntity> findByCheckoutId(String checkoutId);

    /** {@code checkoutId} pesanan; kosong jika pesanan tidak ada atau pesanan lama tanpa checkout. */
    @Query("SELECT o.checkoutId FROM OrderEntity o WHERE o.id = :id")
    Optional<String> findCheckoutIdById(@Param("id") Long id);

    /** Mengunci semua pesanan satu checkout dengan urutan id yang sama di setiap transaksi (bebas deadlock). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderEntity o WHERE o.checkoutId = :checkoutId ORDER BY o.id")
    List<OrderEntity> lockByCheckoutId(@Param("checkoutId") String checkoutId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM OrderEntity o WHERE o.id = :id")
    Optional<OrderEntity> lockById(@Param("id") Long id);

    /** Apakah ada pesanan (apa pun statusnya) yang memakai kode promo ini. */
    boolean existsByDiscountPromoCode(String promoCode);

    /** Kode promo pesanan; kosong jika pesanan tidak ada atau tanpa promo. */
    @Query("SELECT o.discount.promoCode FROM OrderEntity o WHERE o.id = :id")
    Optional<String> findPromoCodeById(@Param("id") Long id);

    /**
     * Jumlah checkout user yang memakai kode promo dan belum batal seluruhnya. Pesanan lama tanpa
     * {@code checkoutId} dihitung per pesanan. Query biasa: dipanggil di transaksi READ COMMITTED setelah
     * baris promo terkunci, sehingga membaca pesanan terbaru tanpa gap lock.
     */
    @Query("SELECT COUNT(DISTINCT COALESCE(o.checkoutId, CAST(o.id AS String))) FROM OrderEntity o "
            + "WHERE o.user = :user AND o.discount.promoCode = :promoCode AND o.orderStatus <> :cancelled")
    long countActiveCheckoutsWithPromo(@Param("user") UserEntity user, @Param("promoCode") String promoCode,
            @Param("cancelled") OrderStatus cancelled);

    /**
     * Pesanan toko milik seller. Pesanan lama tanpa toko dimiliki toko produk pada item pertama (id terkecil),
     * sama seperti {@code OrderService.storeOf}.
     */
    String SELLER_ORDERS = "FROM OrderEntity o LEFT JOIN o.toko t WHERE (t.seller = :seller OR (o.toko IS NULL"
            + " AND EXISTS (SELECT 1 FROM OrderItemEntity i WHERE i.order = o AND i.product.toko.seller = :seller"
            + " AND i.id = (SELECT MIN(f.id) FROM OrderItemEntity f WHERE f.order = o))))";

    /** Pesanan seller, terbaru dulu. */
    @Query(value = "SELECT o " + SELLER_ORDERS + " ORDER BY o.createdAt DESC, o.id DESC",
            countQuery = "SELECT COUNT(o) " + SELLER_ORDERS)
    Page<OrderEntity> findSellerOrders(@Param("seller") UserEntity seller, Pageable pageable);

    /**
     * Pesanan seller dengan nilai kolom status mentah di {@code storedStatuses} (lihat
     * {@link OrderStatus#storedValues()}), agar baris lama seperti {@code CONFIRMED} ikut tersaring sebagai PAID.
     */
    @Query(value = "SELECT o " + SELLER_ORDERS + " AND CAST(o.orderStatus AS String) IN :storedStatuses"
            + " ORDER BY o.createdAt DESC, o.id DESC",
            countQuery = "SELECT COUNT(o) " + SELLER_ORDERS + " AND CAST(o.orderStatus AS String) IN :storedStatuses")
    Page<OrderEntity> findSellerOrdersByStatus(@Param("seller") UserEntity seller,
            @Param("storedStatuses") Collection<String> storedStatuses, Pageable pageable);

    /** Pesanan yang belum dibayar sama sekali dan sudah lewat tenggat bayar. Pesanan lama tanpa tenggat tidak ikut. */
    @Query("SELECT o.id FROM OrderEntity o WHERE o.orderStatus = com.TryCatch.NusaCart.enums.OrderStatus.PENDING_PAYMENT"
            + " AND o.paymentStatus = com.TryCatch.NusaCart.enums.PaymentStatus.UNPAID AND o.paymentDeadline < :now"
            + " ORDER BY o.paymentDeadline, o.id")
    List<Long> findOverdueUnpaidIds(@Param("now") LocalDateTime now);

    // Analytics queries for seller
    @Query("SELECT o FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko")
    List<OrderEntity> findOrdersByToko(@Param("toko") TokoEntity toko);

    @Query("SELECT o FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.createdAt BETWEEN :startDate AND :endDate")
    List<OrderEntity> findOrdersByTokoAndDateRange(@Param("toko") TokoEntity toko, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT o FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.orderStatus = :status")
    List<OrderEntity> findOrdersByTokoAndStatus(@Param("toko") TokoEntity toko, @Param("status") OrderStatus status);

    @Query("SELECT o FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.paymentStatus = :paymentStatus")
    List<OrderEntity> findOrdersByTokoAndPaymentStatus(@Param("toko") TokoEntity toko, @Param("paymentStatus") PaymentStatus paymentStatus);

    @Query("SELECT COUNT(DISTINCT o.user) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko")
    Long countDistinctCustomersByToko(@Param("toko") TokoEntity toko);

    @Query("SELECT COUNT(DISTINCT o.user) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.createdAt BETWEEN :startDate AND :endDate")
    Long countDistinctCustomersByTokoAndDateRange(@Param("toko") TokoEntity toko, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT SUM(o.total) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.paymentStatus = com.TryCatch.NusaCart.enums.PaymentStatus.PAID")
    Double sumTotalRevenueByToko(@Param("toko") TokoEntity toko);

    @Query("SELECT SUM(o.total) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.paymentStatus = com.TryCatch.NusaCart.enums.PaymentStatus.PAID AND o.createdAt BETWEEN :startDate AND :endDate")
    Double sumTotalRevenueByTokoAndDateRange(@Param("toko") TokoEntity toko, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT SUM(oi.quantity) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.paymentStatus = com.TryCatch.NusaCart.enums.PaymentStatus.PAID")
    Long sumTotalProductsSoldByToko(@Param("toko") TokoEntity toko);

    @Query("SELECT SUM(oi.quantity) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.paymentStatus = com.TryCatch.NusaCart.enums.PaymentStatus.PAID AND o.createdAt BETWEEN :startDate AND :endDate")
    Long sumTotalProductsSoldByTokoAndDateRange(@Param("toko") TokoEntity toko, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(o) FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.orderStatus = :status")
    Long countOrdersByTokoAndStatus(@Param("toko") TokoEntity toko, @Param("status") OrderStatus status);

    /** Status pesanan yang dihitung sebagai "terjual" di katalog. */
    List<OrderStatus> SOLD_STATUSES = List.of(OrderStatus.PAID, OrderStatus.PROCESSING, OrderStatus.SHIPPED,
            OrderStatus.DELIVERED, OrderStatus.COMPLETED);

    /**
     * Jumlah unit terjual per produk dalam satu query: {@code [productId, jumlah]}, hanya untuk produk yang
     * pernah terjual. Dihitung dari pesanan berstatus {@link #SOLD_STATUSES}, termasuk nilai lama seperti
     * {@code CONFIRMED}.
     */
    default List<Object[]> soldCountFor(Collection<Integer> productIds) {
        if (productIds.isEmpty()) {
            return List.of();
        }
        return sumQuantityByProduct(productIds,
                SOLD_STATUSES.stream().flatMap(status -> status.storedValues().stream()).toList());
    }

    @Query("SELECT i.product.productId, SUM(i.quantity) FROM OrderItemEntity i "
            + "WHERE i.product.productId IN :productIds AND CAST(i.order.orderStatus AS String) IN :storedStatuses "
            + "GROUP BY i.product.productId")
    List<Object[]> sumQuantityByProduct(@Param("productIds") Collection<Integer> productIds,
            @Param("storedStatuses") Collection<String> storedStatuses);

    /** Apakah ada pesanan (apa pun statusnya) dari toko ini. */
    boolean existsByToko(TokoEntity toko);
}
