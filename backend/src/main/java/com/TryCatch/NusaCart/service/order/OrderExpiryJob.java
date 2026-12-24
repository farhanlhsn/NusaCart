package com.TryCatch.NusaCart.service.order;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.service.OrderService;
import com.TryCatch.NusaCart.service.order.OrderStateMachine.Actor;

import lombok.extern.slf4j.Slf4j;

/**
 * Membatalkan pesanan {@code PENDING_PAYMENT} yang belum dibayar sama sekali ({@code UNPAID}) dan sudah lewat
 * tenggat bayar; stok dan kuota promo kembali lewat {@link OrderStateMachine}. Pesanan yang sudah ditandai bayar
 * ({@code WAITING_CONFIRMATION}) tidak disentuh: seller yang memutuskan.
 *
 * <p>Setiap pesanan dibatalkan dalam transaksi READ COMMITTED sendiri. Satu transaksi untuk banyak pesanan akan
 * mengunci promo dan pesanan berselang-seling (promo → pesanan → promo lain), melanggar urutan kunci
 * promo → pesanan → produk sehingga bisa deadlock dengan checkout. Kegagalan satu pesanan tidak menghentikan
 * yang lain; pesanan itu dicoba lagi pada putaran berikutnya.
 */
@Component
@Slf4j
public class OrderExpiryJob {

    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final OrderStateMachine stateMachine;
    private final AppProperties appProperties;
    private final TransactionTemplate perOrderTransaction;

    public OrderExpiryJob(OrderRepository orderRepository, OrderService orderService, OrderStateMachine stateMachine,
            AppProperties appProperties, PlatformTransactionManager transactionManager) {
        this.orderRepository = orderRepository;
        this.orderService = orderService;
        this.stateMachine = stateMachine;
        this.appProperties = appProperties;
        this.perOrderTransaction = new TransactionTemplate(transactionManager);
        this.perOrderTransaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        this.perOrderTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Dimatikan lewat {@code app.order.expiry-enabled=false} (profil test). */
    @Scheduled(fixedDelayString = "${app.order.expiry-check-ms:60000}")
    public void runScheduled() {
        if (!appProperties.getOrder().isExpiryEnabled()) {
            return;
        }
        int cancelled = expireOverdue(LocalDateTime.now());
        if (cancelled > 0) {
            log.info("{} pesanan dibatalkan otomatis karena melewati batas waktu pembayaran", cancelled);
        }
    }

    /** @return jumlah pesanan yang dibatalkan */
    public int expireOverdue(LocalDateTime now) {
        List<Long> overdue = orderRepository.findOverdueUnpaidIds(now);
        int cancelled = 0;
        for (Long orderId : overdue) {
            try {
                if (Boolean.TRUE.equals(perOrderTransaction.execute(status -> expire(orderId, now)))) {
                    cancelled++;
                }
            } catch (PessimisticLockingFailureException e) {
                log.warn("Pesanan {} sedang dikunci transaksi lain; dicoba lagi pada putaran berikutnya", orderId);
            } catch (RuntimeException e) {
                log.error("Gagal membatalkan otomatis pesanan {}", orderId, e);
            }
        }
        return cancelled;
    }

    /** Syarat diperiksa ulang setelah dikunci: pembeli bisa saja baru menandai bayar atau seller baru konfirmasi. */
    private boolean expire(Long orderId, LocalDateTime now) {
        OrderEntity order = orderService.lockForTransition(orderId);
        boolean stillOverdue = order.getOrderStatus() == OrderStatus.PENDING_PAYMENT
                && order.getPaymentStatus() == PaymentStatus.UNPAID
                && order.getPaymentDeadline() != null
                && order.getPaymentDeadline().isBefore(now);
        if (!stillOverdue) {
            return false;
        }
        stateMachine.transition(order, OrderStatus.CANCELLED, Actor.SYSTEM);
        return true;
    }
}
