package com.TryCatch.NusaCart.entity.converter;

import com.TryCatch.NusaCart.enums.PaymentStatus;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Kolom tetap String: menulis {@code name()}, membaca lewat {@link PaymentStatus#fromDb(String)} agar nilai lama terbaca. */
@Converter
public class PaymentStatusConverter implements AttributeConverter<PaymentStatus, String> {

    @Override
    public String convertToDatabaseColumn(PaymentStatus attribute) {
        return attribute == null ? null : attribute.name();
    }

    @Override
    public PaymentStatus convertToEntityAttribute(String dbData) {
        return PaymentStatus.fromDb(dbData);
    }
}
