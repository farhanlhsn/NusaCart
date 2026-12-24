package com.TryCatch.NusaCart.repository;

import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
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

    /**
     * Pemeriksaan kepemilikan sebelum mengunci: bacaan biasa yang tidak memuat entity pesanan ke persistence
     * context (entity yang dimuat sebelum kunci akan tetap berisi status lama setelah {@code lockByCheckoutId}).
     */
    @Query("SELECT COUNT(o) > 0 FROM OrderEntity o WHERE o.id = :id AND o.user = :buyer")
    boolean isBoughtBy(@Param("id") Long id, @Param("buyer") UserEntity buyer);

    boolean existsByCheckoutIdAndUser(String checkoutId, UserEntity user);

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

    /** Pesanan ini dijual toko milik seller (aturan sama dengan {@link #SELLER_ORDERS}); tanpa memuat entity. */
    @Query("SELECT COUNT(o) > 0 " + SELLER_ORDERS + " AND o.id = :id")
    boolean isSoldBy(@Param("id") Long id, @Param("seller") UserEntity seller);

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

    /**
     * Jumlah baris item dari pesanan selesai milik user yang berisi produk ini (syarat memberi ulasan).
     * Selesai = {@code COMPLETED}, atau {@code DELIVERED} untuk pesanan lama tanpa {@code checkoutId} (dibuat
     * sebelum status COMPLETED ada).
     */
    @Query("SELECT COUNT(i) FROM OrderItemEntity i WHERE i.order.user.userId = :userId"
            + " AND i.product.productId = :productId"
            + " AND (i.order.orderStatus = com.TryCatch.NusaCart.enums.OrderStatus.COMPLETED"
            + " OR (i.order.orderStatus = com.TryCatch.NusaCart.enums.OrderStatus.DELIVERED"
            + " AND i.order.checkoutId IS NULL))")
    long countCompletedPurchases(@Param("userId") Integer userId, @Param("productId") Integer productId);

    default boolean hasCompletedPurchase(Integer userId, Integer productId) {
        return countCompletedPurchases(userId, productId) > 0;
    }

    // ---------------------------------------------------------------- analitik seller
    // Semua agregat dihitung di DB per baris item milik toko (i.product.toko), sehingga item toko lain pada
    // pesanan lama multi-toko tidak ikut, dan setiap pesanan dihitung sekali (COUNT DISTINCT). Rentang waktu
    // setengah terbuka [start, end). storedStatuses = nilai kolom mentah (lihat OrderStatus#storedValues).

    /** Pendapatan satu baris item: harga satuan × jumlah; baris lama tanpa harga satuan memakai price (subtotal). */
    String LINE_REVENUE = "COALESCE(i.unitPrice * i.quantity, i.price)";

    String STORE_SALES_ITEMS = " FROM OrderItemEntity i JOIN i.order o JOIN i.product p WHERE p.toko = :toko"
            + " AND o.createdAt >= :start AND o.createdAt < :end AND CAST(o.orderStatus AS String) IN :storedStatuses";

    /** Satu baris: {@code [jumlah pesanan, pendapatan, unit terjual, jumlah pembeli]}. */
    @Query("SELECT COUNT(DISTINCT o.id), SUM(" + LINE_REVENUE + "), SUM(i.quantity), COUNT(DISTINCT o.user.userId)"
            + STORE_SALES_ITEMS)
    List<Object[]> salesTotals(@Param("toko") TokoEntity toko, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end, @Param("storedStatuses") Collection<String> storedStatuses);

    /**
     * Per jam {@code createdAt} (waktu lokal zona JVM): {@code [tahun, bulan, tanggal, jam, jumlah pesanan,
     * pendapatan, unit terjual]}. Per jam, bukan per hari, agar service bisa memindahkannya ke tanggal WIB.
     */
    @Query("SELECT YEAR(o.createdAt), MONTH(o.createdAt), DAY(o.createdAt), HOUR(o.createdAt), COUNT(DISTINCT o.id),"
            + " SUM(" + LINE_REVENUE + "), SUM(i.quantity)" + STORE_SALES_ITEMS
            + " GROUP BY YEAR(o.createdAt), MONTH(o.createdAt), DAY(o.createdAt), HOUR(o.createdAt)")
    List<Object[]> salesByHour(@Param("toko") TokoEntity toko, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end, @Param("storedStatuses") Collection<String> storedStatuses);

    /** Produk terlaris: {@code [productId, nama, harga, unit terjual, pendapatan]}, urut unit terjual. */
    @Query("SELECT p.productId, p.productName, p.price, SUM(i.quantity), SUM(" + LINE_REVENUE + ")"
            + STORE_SALES_ITEMS + " GROUP BY p.productId, p.productName, p.price"
            + " ORDER BY SUM(i.quantity) DESC, SUM(" + LINE_REVENUE + ") DESC, p.productId")
    List<Object[]> topProducts(@Param("toko") TokoEntity toko, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end, @Param("storedStatuses") Collection<String> storedStatuses,
            Pageable limit);

    /** Per kategori toko: {@code [nama kategori (null = tanpa kategori), jumlah pesanan, pendapatan, unit]}. */
    @Query("SELECT c.namaCategory, COUNT(DISTINCT o.id), SUM(" + LINE_REVENUE + "), SUM(i.quantity)"
            + " FROM OrderItemEntity i JOIN i.order o JOIN i.product p LEFT JOIN p.category c WHERE p.toko = :toko"
            + " AND o.createdAt >= :start AND o.createdAt < :end AND CAST(o.orderStatus AS String) IN :storedStatuses"
            + " GROUP BY c.idCategory, c.namaCategory ORDER BY SUM(" + LINE_REVENUE + ") DESC, c.idCategory")
    List<Object[]> salesByCategory(@Param("toko") TokoEntity toko, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end, @Param("storedStatuses") Collection<String> storedStatuses);

    /**
     * Pesanan (semua status) yang berisi item toko ini, per pasangan status: {@code [OrderStatus, PaymentStatus,
     * jumlah]}. Nilai lama (mis. CONFIRMED) sudah dibaca converter, jadi satu status bisa muncul di beberapa baris.
     */
    @Query("SELECT o.orderStatus, o.paymentStatus, COUNT(o) FROM OrderEntity o"
            + " WHERE o.createdAt >= :start AND o.createdAt < :end"
            + " AND EXISTS (SELECT 1 FROM OrderItemEntity i WHERE i.order = o AND i.product.toko = :toko)"
            + " GROUP BY o.orderStatus, o.paymentStatus")
    List<Object[]> countByStatus(@Param("toko") TokoEntity toko, @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /** Status pesanan yang dihitung sebagai penjualan: jumlah "terjual" di katalog dan analitik seller. */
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
