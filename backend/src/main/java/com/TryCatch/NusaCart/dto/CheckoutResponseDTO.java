package com.TryCatch.NusaCart.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.TryCatch.NusaCart.service.payment.PaymentInstructions;

import lombok.Builder;
import lombok.Value;

/** Respons POST /api/orders, GET /api/orders/checkout/{id}, dan PUT .../mark-paid. */
@Value
@Builder
public class CheckoutResponseDTO {
    String checkoutId;
    List<Long> orderIds;
    /** Jumlah total semua pesanan dalam checkout. */
    Double grandTotal;
    LocalDateTime paymentDeadline;
    PaymentMethodDTO paymentMethod;
    /** Rekening tujuan dan nominal yang masih harus ditransfer (pesanan yang belum dibatalkan). */
    PaymentInstructions paymentInstructions;
    List<OrderResponseDTO> orders;
}
