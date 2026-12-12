package com.TryCatch.NusaCart.entity.converter;

import java.util.Locale;

import com.TryCatch.NusaCart.enums.UserRole;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Peran disimpan sebagai VARCHAR berisi {@code name()}. Converter, bukan {@code @Enumerated}: di MySQL Hibernate
 * membuat kolom ENUM('SELLER','USER') yang tidak pernah diperlebar ddl-auto=update, sehingga peran baru (ADMIN)
 * gagal disimpan. Lihat juga {@code SchemaCompatibility}.
 */
@Converter
public class UserRoleConverter implements AttributeConverter<UserRole, String> {

    @Override
    public String convertToDatabaseColumn(UserRole role) {
        return role == null ? null : role.name();
    }

    @Override
    public UserRole convertToEntityAttribute(String value) {
        return value == null ? null : UserRole.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
