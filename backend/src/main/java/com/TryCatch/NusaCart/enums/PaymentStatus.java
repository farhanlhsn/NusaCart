package com.TryCatch.NusaCart.enums;

import java.util.Locale;

/**
 * Status pembayaran transfer manual. Pembeli hanya bisa mengubah {@link #UNPAID} menjadi
 * {@link #WAITING_CONFIRMATION}; {@link #PAID} hanya lewat konfirmasi seller.
 */
public enum PaymentStatus {
    UNPAID,
    WAITING_CONFIRMATION,
    PAID,
    REFUND_REQUIRED,
    CANCELLED;

    /** Membaca nilai kolom {@code payment_status}, termasuk nilai lama {@code PENDING} → UNPAID dan {@code FAILED} → CANCELLED. */
    public static PaymentStatus fromDb(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "PENDING" -> UNPAID;
            case "FAILED" -> CANCELLED;
            default -> valueOf(normalized);
        };
    }
}
