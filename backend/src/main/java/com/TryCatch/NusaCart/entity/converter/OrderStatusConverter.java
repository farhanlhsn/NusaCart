package com.TryCatch.NusaCart.entity.converter;

import com.TryCatch.NusaCart.enums.OrderStatus;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/** Kolom tetap String: menulis {@code name()}, membaca lewat {@link OrderStatus#fromDb(String)} agar nilai lama terbaca. */
@Converter
public class OrderStatusConverter implements AttributeConverter<OrderStatus, String> {

    @Override
    public String convertToDatabaseColumn(OrderStatus attribute) {
        return attribute == null ? null : attribute.name();
    }

    @Override
    public OrderStatus convertToEntityAttribute(String dbData) {
        return OrderStatus.fromDb(dbData);
    }
}
