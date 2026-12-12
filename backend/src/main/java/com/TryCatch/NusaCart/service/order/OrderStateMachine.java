package com.TryCatch.NusaCart.service.order;

import static com.TryCatch.NusaCart.enums.OrderStatus.CANCELLED;
import static com.TryCatch.NusaCart.enums.OrderStatus.COMPLETED;
import static com.TryCatch.NusaCart.enums.OrderStatus.DELIVERED;
import static com.TryCatch.NusaCart.enums.OrderStatus.PAID;
import static com.TryCatch.NusaCart.enums.OrderStatus.PENDING_PAYMENT;
import static com.TryCatch.NusaCart.enums.OrderStatus.PROCESSING;
import static com.TryCatch.NusaCart.enums.OrderStatus.SHIPPED;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.TrackingEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.repository.TrackingRepository;
import com.TryCatch.NusaCart.service.OrderService;

/**
 * Satu-satunya tempat status pesanan berubah. Tabel transisi mengikuti kontrak API; transisi lain → 422.
 * Pemanggil bertanggung jawab atas otorisasi (pesanan milik pembeli/toko seller) dan mengunci pesanan
 * lewat {@link OrderService#lockForTransition(Long)} sebelum memanggil {@link #transition}.
 */
@Component
public class OrderStateMachine {

    public enum Actor { BUYER, SELLER, SYSTEM }

    static final String PAYMENT_UNDER_VERIFICATION =
            "Pembayaran sedang diverifikasi penjual. Hubungi penjual untuk membatalkan pesanan.";

    /** Panjang kolom {@code tracking.description} (VARCHAR 255; skema lama tidak diubah). */
    private static final int DESCRIPTION_MAX_LENGTH = 255;

    private record Rule(OrderStatus from, OrderStatus to, Set<Actor> actors) {
    }

    private static final List<Rule> RULES = List.of(
            new Rule(PENDING_PAYMENT, PAID, EnumSet.of(Actor.SELLER)),
            new Rule(PENDING_PAYMENT, CANCELLED, EnumSet.of(Actor.BUYER, Actor.SELLER, Actor.SYSTEM)),
            new Rule(PAID, PROCESSING, EnumSet.of(Actor.SELLER)),
            new Rule(PAID, CANCELLED, EnumSet.of(Actor.BUYER, Actor.SELLER)),
            new Rule(PROCESSING, SHIPPED, EnumSet.of(Actor.SELLER)),
            new Rule(PROCESSING, CANCELLED, EnumSet.of(Actor.SELLER)),
            new Rule(SHIPPED, DELIVERED, EnumSet.of(Actor.SELLER)),
            new Rule(SHIPPED, COMPLETED, EnumSet.of(Actor.BUYER)),
            new Rule(DELIVERED, COMPLETED, EnumSet.of(Actor.BUYER)));

    private final TrackingRepository trackingRepository;
    private final OrderService orderService;

    // @Lazy: OrderService juga memakai state machine ini.
    public OrderStateMachine(TrackingRepository trackingRepository, @Lazy OrderService orderService) {
        this.trackingRepository = trackingRepository;
        this.orderService = orderService;
    }

    public static boolean isAllowed(OrderStatus from, OrderStatus to, Actor actor) {
        return RULES.stream().anyMatch(rule -> rule.from() == from && rule.to() == to && rule.actors().contains(actor));
    }

    /**
     * Memindahkan pesanan ke {@code to} dan menjalankan efek samping status: waktu bayar/kirim/selesai,
     * status pembayaran, pengembalian stok & kuota promo saat batal, dan satu baris tracking.
     * Selain tabel status, pembeli hanya bisa membatalkan pesanan {@code PENDING_PAYMENT} yang masih
     * {@code UNPAID} (Ruling R10).
     *
     * @throws BusinessRuleException jika transisi tidak sah untuk aktor ini atau data pengiriman belum lengkap
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void transition(OrderEntity order, OrderStatus to, Actor actor) {
        OrderStatus from = order.getOrderStatus();
        if (!isAllowed(from, to, actor)) {
            throw new BusinessRuleException(rejection(from, to, actor));
        }
        if (actor == Actor.BUYER && to == CANCELLED && from == PENDING_PAYMENT
                && order.getPaymentStatus() != PaymentStatus.UNPAID) {
            throw new BusinessRuleException(order.getPaymentStatus() == PaymentStatus.WAITING_CONFIRMATION
                    ? PAYMENT_UNDER_VERIFICATION
                    : rejection(from, to, actor));
        }
        if (to == SHIPPED && (!StringUtils.hasText(order.getCourier()) || !StringUtils.hasText(order.getTrackingNumber()))) {
            throw new BusinessRuleException("Kurir dan nomor resi wajib diisi untuk mengirim pesanan");
        }

        LocalDateTime now = LocalDateTime.now();
        switch (to) {
            case PAID -> {
                order.setPaymentStatus(PaymentStatus.PAID);
                order.setPaidAt(now);
            }
            case SHIPPED -> order.setShippedAt(now);
            case COMPLETED -> order.setCompletedAt(now);
            // Pembeli yang sudah menandai bayar mungkin sudah transfer: perlu refund, bukan sekadar batal.
            case CANCELLED -> order.setPaymentStatus(from == PENDING_PAYMENT && order.getBuyerMarkedPaidAt() == null
                    ? PaymentStatus.CANCELLED
                    : PaymentStatus.REFUND_REQUIRED);
            default -> {
                // PROCESSING, DELIVERED: tidak ada efek samping selain status dan tracking.
            }
        }
        order.setOrderStatus(to);
        if (to == CANCELLED) {
            orderService.restoreInventory(order);
        }
        record(order, describe(order, to, actor));
    }

    /**
     * Menulis satu baris tracking dengan status pesanan saat ini. Deskripsi dipotong agar muat di kolom
     * {@code tracking.description} (VARCHAR 255); teks lengkap (mis. alasan batal) tetap di pesanan.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(OrderEntity order, String description) {
        trackingRepository.save(TrackingEntity.builder()
                .order(order)
                .status(order.getOrderStatus().name())
                .description(fitDescription(description))
                .updatedAt(LocalDateTime.now())
                .build());
    }

    private static String fitDescription(String description) {
        if (description == null || description.length() <= DESCRIPTION_MAX_LENGTH) {
            return description;
        }
        int end = DESCRIPTION_MAX_LENGTH - 1;
        if (Character.isHighSurrogate(description.charAt(end - 1))) {
            end--;
        }
        return description.substring(0, end) + "\u2026";
    }

    private static String describe(OrderEntity order, OrderStatus to, Actor actor) {
        return switch (to) {
            case PAID -> "Pembayaran dikonfirmasi penjual";
            case PROCESSING -> "Pesanan sedang diproses penjual";
            case SHIPPED -> "Pesanan dikirim lewat " + order.getCourier() + " dengan nomor resi " + order.getTrackingNumber();
            case DELIVERED -> "Pesanan telah sampai di alamat tujuan";
            case COMPLETED -> "Pesanan selesai";
            case CANCELLED -> {
                String by = switch (actor) {
                    case BUYER -> "Dibatalkan oleh pembeli";
                    case SELLER -> "Dibatalkan oleh penjual";
                    case SYSTEM -> "Dibatalkan otomatis karena melewati batas waktu pembayaran";
                };
                yield StringUtils.hasText(order.getCancelReason()) ? by + ": " + order.getCancelReason() : by;
            }
            case PENDING_PAYMENT -> "Menunggu pembayaran";
        };
    }

    private static String rejection(OrderStatus from, OrderStatus to, Actor actor) {
        if (from == to) {
            return "Pesanan sudah berstatus " + label(to);
        }
        if (to == CANCELLED && actor == Actor.BUYER) {
            return "Pesanan berstatus " + label(from) + " tidak bisa dibatalkan oleh pembeli";
        }
        if (to == COMPLETED && actor == Actor.BUYER) {
            return "Pesanan hanya bisa diselesaikan setelah dikirim";
        }
        return "Status pesanan tidak bisa diubah dari " + label(from) + " menjadi " + label(to);
    }

    private static String label(OrderStatus status) {
        return switch (status) {
            case PENDING_PAYMENT -> "Menunggu Pembayaran";
            case PAID -> "Dibayar";
            case PROCESSING -> "Diproses";
            case SHIPPED -> "Dikirim";
            case DELIVERED -> "Sampai Tujuan";
            case COMPLETED -> "Selesai";
            case CANCELLED -> "Dibatalkan";
        };
    }
}
