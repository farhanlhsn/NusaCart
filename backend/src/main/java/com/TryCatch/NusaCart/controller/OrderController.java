package com.TryCatch.NusaCart.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.CheckoutResponseDTO;
import com.TryCatch.NusaCart.dto.OrderCancelDTO;
import com.TryCatch.NusaCart.dto.OrderCreateDTO;
import com.TryCatch.NusaCart.dto.OrderResponseDTO;
import com.TryCatch.NusaCart.service.OrderService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Pesanan milik pembeli yang sedang login. Pesanan milik orang lain → 404. */
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<CheckoutResponseDTO> placeOrder(@Valid @RequestBody OrderCreateDTO dto) {
        CheckoutResponseDTO checkout = orderService.placeOrder(dto);
        return ResponseEntity.created(URI.create("/api/orders/checkout/" + checkout.getCheckoutId())).body(checkout);
    }

    /** Riwayat pesanan, terbaru dulu. */
    @GetMapping
    public List<OrderResponseDTO> getOrders() {
        return orderService.getOrders();
    }

    @GetMapping("/{id}")
    public OrderResponseDTO getOrder(@PathVariable Long id) {
        return orderService.getOrder(id);
    }

    @GetMapping("/checkout/{checkoutId}")
    public CheckoutResponseDTO getCheckout(@PathVariable String checkoutId) {
        return orderService.getCheckout(checkoutId);
    }

    /** Pembeli sudah transfer: pesanan UNPAID → WAITING_CONFIRMATION (PAID hanya oleh seller). */
    @PutMapping("/checkout/{checkoutId}/mark-paid")
    public CheckoutResponseDTO markCheckoutPaid(@PathVariable String checkoutId) {
        return orderService.markCheckoutPaid(checkoutId);
    }

    @PutMapping("/{id}/cancel")
    public OrderResponseDTO cancel(@PathVariable Long id, @Valid @RequestBody(required = false) OrderCancelDTO body) {
        return orderService.cancelByBuyer(id, body == null ? null : body.getReason());
    }

    @PutMapping("/{id}/complete")
    public OrderResponseDTO complete(@PathVariable Long id) {
        return orderService.completeByBuyer(id);
    }
}
