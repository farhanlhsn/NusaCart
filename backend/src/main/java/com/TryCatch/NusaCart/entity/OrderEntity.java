package com.TryCatch.NusaCart.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.TryCatch.NusaCart.entity.converter.OrderStatusConverter;
import com.TryCatch.NusaCart.entity.converter.PaymentStatusConverter;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Satu pesanan untuk satu toko. Pesanan dari satu checkout berbagi {@link #checkoutId}.
 * Pesanan lama (sebelum checkout per toko) bisa punya {@code toko}, {@code checkoutId}, {@code subtotal},
 * {@code discountAmount}, {@code paymentDeadline}, dan {@code addressSnapshot} bernilai null.
 */
@Entity
@Table(name = "orders", indexes = @Index(name = "idx_orders_checkout_id", columnList = "checkout_id"))
@Getter
@Setter
@ToString(exclude = "items")
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@NoArgsConstructor
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @ManyToOne(optional = false)
    private UserEntity user;

    /** Urut id: item pertama menentukan toko pesanan lama (lihat {@code OrderService.storeOf}). */
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    @OrderBy("id ASC")
    private List<OrderItemEntity> items = new ArrayList<>();

    /** Toko penjual. Null untuk pesanan lama; gunakan toko produk pada item pertama. */
    @ManyToOne
    @JoinColumn(name = "toko_id")
    private TokoEntity toko;

    @Column(name = "checkout_id", length = 36)
    private String checkoutId;

    /** Jumlah subtotal item sebelum diskon (rupiah bulat). */
    private Double subtotal;

    private Double discountAmount;

    /** Yang harus dibayar: {@code subtotal - discountAmount}. */
    private Double total;

    private LocalDateTime createdAt;

    private LocalDateTime paymentDeadline;

    @ManyToOne(optional = false)
    @JoinColumn(name = "address_id", nullable = false)
    private AddressEntity address;

    /** Alamat kirim saat checkout; perubahan alamat sesudahnya tidak mengubah pesanan. */
    @Column(columnDefinition = "TEXT")
    private String addressSnapshot;

    @ManyToOne(optional = false)
    @JoinColumn(name = "payment_method_id", nullable = false)
    private PaymentMethodEntity paymentMethod;

    @Convert(converter = PaymentStatusConverter.class)
    @Column(name = "payment_status", nullable = false, length = 50)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Convert(converter = OrderStatusConverter.class)
    @Column(name = "order_status", nullable = false, length = 50)
    private OrderStatus orderStatus = OrderStatus.PENDING_PAYMENT;

    @ManyToOne
    private DiscountEntity discount;

    private LocalDateTime paidAt;

    private LocalDateTime buyerMarkedPaidAt;

    private LocalDateTime shippedAt;

    private LocalDateTime completedAt;

    @Column(length = 100)
    private String courier;

    @Column(length = 100)
    private String trackingNumber;

    @Column(length = 500)
    private String cancelReason;
}
