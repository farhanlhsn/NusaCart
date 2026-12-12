package com.TryCatch.NusaCart.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;

import lombok.Data;

/** Satu pesanan (satu toko). Bentuk mengikuti kontrak API bersama. */
@Data
public class OrderResponseDTO {
    private Long id;
    private String checkoutId;
    private LocalDateTime createdAt;
    private LocalDateTime paymentDeadline;
    /** Kapan pembeli menandai sudah transfer; null jika belum. */
    private LocalDateTime buyerMarkedPaidAt;
    private Double subtotal;
    private Double discountAmount;
    private Double total;
    private String address;
    private PaymentMethodDTO paymentMethod;
    private PaymentStatus paymentStatus;
    private OrderStatus orderStatus;
    private Integer storeId;
    private String storeName;
    private String buyerName;
    private String courier;
    private String trackingNumber;
    private String cancelReason;
    private DiscountDTO discount;
    private List<OrderItemResponseDTO> items;
}
