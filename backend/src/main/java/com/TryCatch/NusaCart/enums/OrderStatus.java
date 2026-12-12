package com.TryCatch.NusaCart.enums;

import java.util.Locale;

/** Status pesanan. Transisi yang sah ada di {@code OrderStateMachine}. */
public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    COMPLETED,
    CANCELLED;

    /**
     * Membaca nilai kolom {@code order_status}, termasuk nilai versi lama:
     * {@code CONFIRMED} → {@link #PAID}, {@code PENDING} → {@link #PENDING_PAYMENT}, {@code FAILED} → {@link #CANCELLED}.
     */
    public static OrderStatus fromDb(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "CONFIRMED" -> PAID;
            case "PENDING" -> PENDING_PAYMENT;
            case "FAILED" -> CANCELLED;
            default -> valueOf(normalized);
        };
    }
}
