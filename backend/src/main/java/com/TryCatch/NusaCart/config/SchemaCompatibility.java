package com.TryCatch.NusaCart.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.enums.UserRole;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Penyesuaian skema yang tidak dilakukan {@code ddl-auto=update}: kolom {@code user_roles.roles} lama dibuat
 * Hibernate (dulu {@code @Enumerated(STRING)}) sebagai {@code ENUM('SELLER','USER')} di MySQL, sehingga peran ADMIN
 * gagal disimpan dan login admin menjadi 500. Kolom itu diperlebar menjadi {@code VARCHAR(32)} (nilai lama tetap
 * utuh; satu-satunya perubahan tipe kolom yang diizinkan, lihat README). Idempoten: kolom yang sudah VARCHAR, atau
 * ENUM yang sudah memuat semua peran, dibiarkan. Hanya untuk MySQL/MariaDB; H2 (tes) dilewati.
 *
 * <p>Dijalankan setelah semua singleton (termasuk EntityManagerFactory, yang menjalankan ddl-auto) dibuat dan
 * sebelum server web menerima request.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SchemaCompatibility implements SmartInitializingSingleton {

    private static final Pattern ENUM_VALUE = Pattern.compile("'((?:[^']|'')*)'");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void afterSingletonsInstantiated() {
        List<String> roles = Arrays.stream(UserRole.values()).map(Enum::name).toList();
        widenEnumColumn("user_roles", "roles", roles);
    }

    private void widenEnumColumn(String table, String column, Collection<String> requiredValues) {
        try {
            String product = jdbcTemplate.execute(
                    (ConnectionCallback<String>) connection -> connection.getMetaData().getDatabaseProductName());
            if (!isMySql(product)) {
                return;
            }
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT DATA_TYPE, COLUMN_TYPE FROM information_schema.COLUMNS"
                            + " WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                    table, column);
            if (rows.isEmpty()) {
                return;
            }
            Map<String, Object> info = rows.get(0);
            Optional<String> statement = wideningStatement(product, table, column,
                    String.valueOf(info.get("DATA_TYPE")), String.valueOf(info.get("COLUMN_TYPE")), requiredValues);
            if (statement.isPresent()) {
                log.warn("Kolom {}.{} bertipe {}; diperlebar menjadi VARCHAR(32) agar semua nilai bisa disimpan",
                        table, column, info.get("COLUMN_TYPE"));
                jdbcTemplate.execute(statement.get());
            }
        } catch (DataAccessException e) {
            log.error("Gagal memeriksa/memperlebar kolom {}.{}; jalankan manual: ALTER TABLE {} MODIFY {} VARCHAR(32)"
                    + " NOT NULL", table, column, table, column, e);
        }
    }

    /**
     * Pernyataan ALTER bila kolom MySQL/MariaDB bertipe ENUM yang tidak memuat semua {@code requiredValues};
     * kosong untuk database lain, kolom yang tidak ada, VARCHAR, atau ENUM yang sudah lengkap.
     */
    static Optional<String> wideningStatement(String databaseProduct, String table, String column, String dataType,
            String columnType, Collection<String> requiredValues) {
        if (!isMySql(databaseProduct) || dataType == null || columnType == null
                || !"enum".equalsIgnoreCase(dataType.trim())) {
            return Optional.empty();
        }
        List<String> present = new ArrayList<>();
        Matcher matcher = ENUM_VALUE.matcher(columnType);
        while (matcher.find()) {
            present.add(matcher.group(1).replace("''", "'").toUpperCase(Locale.ROOT));
        }
        boolean complete = requiredValues.stream().allMatch(value -> present.contains(value.toUpperCase(Locale.ROOT)));
        if (complete) {
            return Optional.empty();
        }
        return Optional.of("ALTER TABLE " + table + " MODIFY " + column + " VARCHAR(32) NOT NULL");
    }

    private static boolean isMySql(String databaseProduct) {
        if (databaseProduct == null) {
            return false;
        }
        String product = databaseProduct.toLowerCase(Locale.ROOT);
        return product.contains("mysql") || product.contains("mariadb");
    }
}
