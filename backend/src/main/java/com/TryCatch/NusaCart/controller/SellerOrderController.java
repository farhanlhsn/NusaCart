package com.TryCatch.NusaCart.controller;

import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.OrderResponseDTO;
import com.TryCatch.NusaCart.dto.OrderShipDTO;
import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.dto.SellerOrderCancelDTO;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Pesanan masuk untuk toko milik seller yang login. Pesanan toko lain → 403; transisi tidak sah → 422. */
@RestController
@RequestMapping("/api/seller/orders")
@PreAuthorize("hasRole('SELLER')")
@RequiredArgsConstructor
public class SellerOrderController {

    static final int MAX_PAGE_SIZE = 100;

    private final OrderService orderService;

    /** {@code status} kosong berarti semua status; {@code page} mulai dari 0. */
    @GetMapping
    public PageResponseDTO<OrderResponseDTO> list(@RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Nomor halaman tidak boleh negatif");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Ukuran halaman harus antara 1 dan " + MAX_PAGE_SIZE);
        }
        return orderService.listSellerOrders(status, PageRequest.of(page, size));
    }

    @PutMapping("/{id}/confirm-payment")
    public OrderResponseDTO confirmPayment(@PathVariable Long id) {
        return orderService.sellerConfirmPayment(id);
    }

    @PutMapping("/{id}/process")
    public OrderResponseDTO process(@PathVariable Long id) {
        return orderService.sellerProcess(id);
    }

    @PutMapping("/{id}/ship")
    public OrderResponseDTO ship(@PathVariable Long id, @Valid @RequestBody OrderShipDTO body) {
        return orderService.sellerShip(id, body.getCourier(), body.getTrackingNumber());
    }

    @PutMapping("/{id}/deliver")
    public OrderResponseDTO deliver(@PathVariable Long id) {
        return orderService.sellerDeliver(id);
    }

    @PutMapping("/{id}/cancel")
    public OrderResponseDTO cancel(@PathVariable Long id, @Valid @RequestBody SellerOrderCancelDTO body) {
        return orderService.sellerCancel(id, body.getReason());
    }
}
