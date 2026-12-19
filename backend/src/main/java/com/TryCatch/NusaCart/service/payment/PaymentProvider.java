package com.TryCatch.NusaCart.service.payment;

import java.util.List;

import com.TryCatch.NusaCart.entity.OrderEntity;

/** Cara pembayaran. {@link #code()} dicocokkan dengan {@code PaymentMethodEntity.type}. */
public interface PaymentProvider {

    String code();

    /** Instruksi bayar untuk pesanan-pesanan yang dibayar sekaligus (satu checkout). */
    PaymentInstructions instructionsFor(List<OrderEntity> orders);
}
