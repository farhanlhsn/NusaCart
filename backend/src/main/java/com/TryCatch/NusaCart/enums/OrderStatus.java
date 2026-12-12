package com.TryCatch.NusaCart.enums;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Status pesanan. Transisi yang sah ada di {@code OrderStateMachine}. */
public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    COMPLETED,
    CANCELLED;

    /** Nilai kolom {@code order_status} versi lama dan status yang diwakilinya. */
    private static final Map<String, OrderStatus> LEGACY_VALUES =
            Map.of("CONFIRMED", PAID, "PENDING", PENDING_PAYMENT, "FAILED", CANCELLED);

    /**
     * Membaca nilai kolom {@code order_status}, termasuk nilai versi lama:
     * {@code CONFIRMED} → {@link #PAID}, {@code PENDING} → {@link #PENDING_PAYMENT}, {@code FAILED} → {@link #CANCELLED}.
     */
    public static OrderStatus fromDb(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        OrderStatus legacy = LEGACY_VALUES.get(normalized);
        return legacy != null ? legacy : valueOf(normalized);
    }

    /**
     * Semua nilai kolom yang dibaca sebagai status ini, mis. {@code PAID} → {@code [PAID, CONFIRMED]}.
     * Filter di DB memakai ini agar baris lama ikut cocok (parameter enum di JPQL hanya menjadi {@link #name()}).
     */
    public List<String> storedValues() {
        List<String> values = new ArrayList<>(List.of(name()));
        LEGACY_VALUES.forEach((legacy, status) -> {
            if (status == this) {
                values.add(legacy);
            }
        });
        return values;
    }
}
