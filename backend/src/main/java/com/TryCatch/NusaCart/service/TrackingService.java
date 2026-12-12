package com.TryCatch.NusaCart.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.TryCatch.NusaCart.dto.TrackingDTO;
import com.TryCatch.NusaCart.entity.OrderEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.TrackingRepository;
import com.TryCatch.NusaCart.service.order.OrderStateMachine;

import lombok.RequiredArgsConstructor;

/**
 * Riwayat tracking pesanan. Setiap transisi status sudah menulis satu baris lewat {@link OrderStateMachine};
 * di sini seller pemilik toko bisa menambah catatan untuk status pesanan saat ini.
 */
@Service
@RequiredArgsConstructor
public class TrackingService {

    private static final String ORDER_NOT_FOUND = "Pesanan tidak ditemukan";

    private final TrackingRepository trackingRepository;
    private final OrderRepository orderRepository;
    private final OrderService orderService;
    private final OrderStateMachine stateMachine;
    private final UserService userService;

    /**
     * Catatan tracking dari seller pemilik toko. {@code status} harus sama dengan status pesanan saat ini:
     * catatan tidak mengubah status (perubahan status lewat endpoint seller). Pesanan dikunci agar status
     * tidak berubah di antara pengecekan dan penulisan.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void addTracking(Long orderId, OrderStatus status, String description) {
        if (!StringUtils.hasText(description)) {
            throw new IllegalArgumentException("Keterangan pelacakan wajib diisi");
        }
        UserEntity seller = userService.getCurrentUser();
        OrderEntity order = orderService.lockForTransition(orderId);
        if (!orderService.isSoldBy(order, seller)) {
            throw new ForbiddenException("Hanya penjual pesanan ini yang bisa menambah info pelacakan");
        }
        if (status != order.getOrderStatus()) {
            throw new BusinessRuleException("Status pelacakan harus sama dengan status pesanan saat ini ("
                    + order.getOrderStatus().name() + ")");
        }
        // record() juga memotong teks agar muat di kolom (batas 255 sudah divalidasi di DTO).
        stateMachine.record(order, description.trim());
    }

    /** Hanya pembeli pesanan atau seller pemilik tokonya; selain itu 404 agar keberadaan pesanan tidak bocor. */
    @Transactional(readOnly = true)
    public List<TrackingDTO> getTrackingByOrderId(Long orderId) {
        UserEntity user = userService.getCurrentUser();
        OrderEntity order = orderRepository.findById(orderId)
                .filter(o -> orderService.isBoughtBy(o, user) || orderService.isSoldBy(o, user))
                .orElseThrow(() -> new NotFoundException(ORDER_NOT_FOUND));

        return trackingRepository.findByOrderOrderByTrackingIdAsc(order).stream()
                .map(t -> TrackingDTO.builder()
                        .trackingId(t.getTrackingId())
                        .status(t.getStatus())
                        .description(t.getDescription())
                        .updatedAt(t.getUpdatedAt())
                        .build())
                .toList();
    }
}
