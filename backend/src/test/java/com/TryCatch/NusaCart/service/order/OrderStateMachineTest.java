package com.TryCatch.NusaCart.service.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.TrackingEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.repository.TrackingRepository;
import com.TryCatch.NusaCart.service.OrderService;
import com.TryCatch.NusaCart.service.order.OrderStateMachine.Actor;

/** Tabel transisi di kontrak API, termasuk baris untuk seller dan job kedaluwarsa (dipakai Tugas 7). */
class OrderStateMachineTest {

    /**
     * Satu-satunya transisi yang sah selama pesanan belum ditandai bayar ({@code UNPAID}), ditulis ulang
     * dari tabel kontrak: "DARI>KE:AKTOR".
     */
    private static final Set<String> CONTRACT_UNPAID = Set.of(
            "PENDING_PAYMENT>PAID:SELLER",
            "PENDING_PAYMENT>CANCELLED:BUYER",
            "PENDING_PAYMENT>CANCELLED:SELLER",
            "PENDING_PAYMENT>CANCELLED:SYSTEM",
            "PAID>PROCESSING:SELLER",
            "PAID>CANCELLED:BUYER",
            "PAID>CANCELLED:SELLER",
            "PROCESSING>SHIPPED:SELLER",
            "PROCESSING>CANCELLED:SELLER",
            "SHIPPED>DELIVERED:SELLER",
            "SHIPPED>COMPLETED:BUYER",
            "DELIVERED>COMPLETED:BUYER");

    /** Ruling R10: saat pembayaran sedang diverifikasi, pembeli tidak bisa membatalkan pesanan PENDING_PAYMENT. */
    private static final Set<String> CONTRACT_WAITING_CONFIRMATION = Set.of(
            "PENDING_PAYMENT>PAID:SELLER",
            "PENDING_PAYMENT>CANCELLED:SELLER",
            "PENDING_PAYMENT>CANCELLED:SYSTEM",
            "PAID>PROCESSING:SELLER",
            "PAID>CANCELLED:BUYER",
            "PAID>CANCELLED:SELLER",
            "PROCESSING>SHIPPED:SELLER",
            "PROCESSING>CANCELLED:SELLER",
            "SHIPPED>DELIVERED:SELLER",
            "SHIPPED>COMPLETED:BUYER",
            "DELIVERED>COMPLETED:BUYER");

    // Id unik per pesanan: kesetaraan OrderEntity berdasarkan id.
    private static final AtomicLong IDS = new AtomicLong();

    private TrackingRepository trackingRepository;
    private OrderService orderService;
    private OrderStateMachine machine;

    @BeforeEach
    void setUp() {
        trackingRepository = mock(TrackingRepository.class);
        orderService = mock(OrderService.class);
        machine = new OrderStateMachine(trackingRepository, orderService);
    }

    private static OrderEntity order(OrderStatus status, PaymentStatus paymentStatus) {
        OrderEntity order = new OrderEntity();
        order.setId(IDS.incrementAndGet());
        order.setOrderStatus(status);
        order.setPaymentStatus(paymentStatus);
        order.setCourier("JNE");
        order.setTrackingNumber("JNE-123");
        return order;
    }

    @Test
    void transitionTableMatchesContract() {
        assertThat(allowedTransitions(PaymentStatus.UNPAID)).containsExactlyInAnyOrderElementsOf(CONTRACT_UNPAID);
        assertThat(allowedTransitions(PaymentStatus.WAITING_CONFIRMATION))
                .containsExactlyInAnyOrderElementsOf(CONTRACT_WAITING_CONFIRMATION);
        assertThat(OrderStateMachine.isAllowed(OrderStatus.PAID, OrderStatus.PROCESSING, Actor.SELLER)).isTrue();
        assertThat(OrderStateMachine.isAllowed(OrderStatus.PROCESSING, OrderStatus.CANCELLED, Actor.BUYER)).isFalse();
    }

    private Set<String> allowedTransitions(PaymentStatus paymentStatus) {
        Set<String> allowed = new HashSet<>();
        for (OrderStatus from : OrderStatus.values()) {
            for (OrderStatus to : OrderStatus.values()) {
                for (Actor actor : Actor.values()) {
                    OrderEntity order = order(from, paymentStatus);
                    try {
                        machine.transition(order, to, actor);
                        allowed.add(from + ">" + to + ":" + actor);
                        assertThat(order.getOrderStatus()).isEqualTo(to);
                    } catch (BusinessRuleException e) {
                        assertThat(order.getOrderStatus()).as("status tidak berubah saat ditolak").isEqualTo(from);
                        assertThat(order.getPaymentStatus()).isEqualTo(paymentStatus);
                        assertThat(e.getMessage()).isNotBlank();
                    }
                }
            }
        }
        return allowed;
    }

    @Test
    void buyerCannotCancelWhileWaitingConfirmation() {
        OrderEntity order = order(OrderStatus.PENDING_PAYMENT, PaymentStatus.WAITING_CONFIRMATION);
        order.setBuyerMarkedPaidAt(LocalDateTime.now());

        assertThatThrownBy(() -> machine.transition(order, OrderStatus.CANCELLED, Actor.BUYER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Pembayaran sedang diverifikasi penjual. Hubungi penjual untuk membatalkan pesanan.");
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        verify(orderService, never()).restoreInventory(any());
        verify(trackingRepository, never()).save(any());
    }

    @Test
    void sellerCancelAfterBuyerMarkedPaidSetsRefundRequired() {
        for (Actor actor : new Actor[] {Actor.SELLER, Actor.SYSTEM}) {
            OrderEntity order = order(OrderStatus.PENDING_PAYMENT, PaymentStatus.WAITING_CONFIRMATION);
            order.setBuyerMarkedPaidAt(LocalDateTime.now().minusHours(1));

            machine.transition(order, OrderStatus.CANCELLED, actor);

            assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.getPaymentStatus()).as("pembeli mungkin sudah transfer").isEqualTo(PaymentStatus.REFUND_REQUIRED);
            verify(orderService).restoreInventory(order);
        }
    }

    @Test
    void trackingDescriptionFitsColumn() {
        OrderEntity order = order(OrderStatus.PAID, PaymentStatus.PAID);
        order.setCancelReason("x".repeat(500));
        machine.transition(order, OrderStatus.CANCELLED, Actor.SELLER);

        ArgumentCaptor<TrackingEntity> tracking = ArgumentCaptor.forClass(TrackingEntity.class);
        verify(trackingRepository).save(tracking.capture());
        assertThat(tracking.getValue().getDescription())
                .startsWith("Dibatalkan oleh penjual: xxx")
                .hasSizeLessThanOrEqualTo(255);
        assertThat(order.getCancelReason()).as("alasan lengkap tetap di pesanan").hasSize(500);

        // Karakter di luar BMP tidak boleh terpotong di tengah pasangan surrogate.
        machine.record(order, "y".repeat(253) + "\uD83D\uDE00\uD83D\uDE00");
        verify(trackingRepository, times(2)).save(tracking.capture());
        String cut = tracking.getValue().getDescription();
        assertThat(cut).hasSizeLessThanOrEqualTo(255);
        assertThat(cut.codePoints().noneMatch(cp -> cp >= Character.MIN_SURROGATE && cp <= Character.MAX_SURROGATE))
                .as("tidak ada surrogate yatim").isTrue();
    }

    @Test
    void confirmPaymentMarksPaid() {
        OrderEntity order = order(OrderStatus.PENDING_PAYMENT, PaymentStatus.WAITING_CONFIRMATION);
        machine.transition(order, OrderStatus.PAID, Actor.SELLER);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getPaidAt()).isNotNull();
        verify(orderService, never()).restoreInventory(any());
    }

    @Test
    void cancelBeforePaymentCancelsPaymentAndRestoresInventory() {
        for (Actor actor : new Actor[] {Actor.BUYER, Actor.SELLER, Actor.SYSTEM}) {
            OrderEntity order = order(OrderStatus.PENDING_PAYMENT, PaymentStatus.UNPAID);
            machine.transition(order, OrderStatus.CANCELLED, actor);

            assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.CANCELLED);
            verify(orderService).restoreInventory(order);
        }
    }

    @Test
    void cancelAfterPaymentRequiresRefund() {
        OrderEntity paid = order(OrderStatus.PAID, PaymentStatus.PAID);
        machine.transition(paid, OrderStatus.CANCELLED, Actor.BUYER);
        assertThat(paid.getPaymentStatus()).isEqualTo(PaymentStatus.REFUND_REQUIRED);
        verify(orderService).restoreInventory(paid);

        OrderEntity processing = order(OrderStatus.PROCESSING, PaymentStatus.PAID);
        machine.transition(processing, OrderStatus.CANCELLED, Actor.SELLER);
        assertThat(processing.getPaymentStatus()).isEqualTo(PaymentStatus.REFUND_REQUIRED);
        verify(orderService).restoreInventory(processing);
    }

    @Test
    void shipRequiresCourierAndTrackingNumber() {
        OrderEntity order = order(OrderStatus.PROCESSING, PaymentStatus.PAID);
        order.setTrackingNumber(" ");
        assertThatThrownBy(() -> machine.transition(order, OrderStatus.SHIPPED, Actor.SELLER))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PROCESSING);

        order.setTrackingNumber("JNE-123");
        machine.transition(order, OrderStatus.SHIPPED, Actor.SELLER);
        assertThat(order.getShippedAt()).isNotNull();
    }

    @Test
    void completeSetsCompletedAt() {
        OrderEntity order = order(OrderStatus.DELIVERED, PaymentStatus.PAID);
        machine.transition(order, OrderStatus.COMPLETED, Actor.BUYER);
        assertThat(order.getCompletedAt()).isNotNull();
    }

    @Test
    void everyTransitionWritesOneTrackingRow() {
        OrderEntity order = order(OrderStatus.PENDING_PAYMENT, PaymentStatus.UNPAID);
        machine.transition(order, OrderStatus.PAID, Actor.SELLER);

        ArgumentCaptor<TrackingEntity> tracking = ArgumentCaptor.forClass(TrackingEntity.class);
        verify(trackingRepository).save(tracking.capture());
        assertThat(tracking.getValue().getOrder()).isSameAs(order);
        assertThat(tracking.getValue().getStatus()).isEqualTo("PAID");
        assertThat(tracking.getValue().getDescription()).isNotBlank();
        assertThat(tracking.getValue().getUpdatedAt()).isNotNull();
    }

    @Test
    void rejectedTransitionWritesNothing() {
        OrderEntity order = order(OrderStatus.PROCESSING, PaymentStatus.PAID);
        assertThatThrownBy(() -> machine.transition(order, OrderStatus.CANCELLED, Actor.BUYER))
                .isInstanceOf(BusinessRuleException.class);
        verify(trackingRepository, never()).save(any());
        verify(orderService, never()).restoreInventory(any());
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
    }
}
