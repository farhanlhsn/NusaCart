package com.TryCatch.NusaCart.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.TryCatch.NusaCart.entity.converter.UserRoleConverter;
import com.TryCatch.NusaCart.enums.UserRole;

/**
 * Kolom {@code user_roles.roles} lama dibuat Hibernate sebagai ENUM('SELLER','USER') di MySQL; ddl-auto=update
 * tidak pernah mengubahnya, sehingga peran ADMIN gagal disimpan. Langkah start-up melebarkannya ke VARCHAR.
 */
class SchemaCompatibilityTest {

    private static final List<String> ROLES = List.of("USER", "SELLER", "ADMIN");

    @Test
    void enumLackingAdminIsWidenedToVarchar() {
        assertThat(SchemaCompatibility.wideningStatement("MySQL", "user_roles", "roles",
                "enum", "enum('SELLER','USER')", ROLES))
                .contains("ALTER TABLE user_roles MODIFY roles VARCHAR(32) NOT NULL");
        // Huruf besar/kecil dari information_schema tidak berpengaruh; MariaDB juga punya ENUM.
        assertThat(SchemaCompatibility.wideningStatement("MariaDB", "user_roles", "roles",
                "ENUM", "ENUM('SELLER','USER')", ROLES)).isPresent();
    }

    @Test
    void varcharOrCompleteEnumIsLeftAlone() {
        assertThat(SchemaCompatibility.wideningStatement("MySQL", "user_roles", "roles",
                "varchar", "varchar(32)", ROLES)).isEmpty();
        assertThat(SchemaCompatibility.wideningStatement("MySQL", "user_roles", "roles",
                "enum", "enum('ADMIN','SELLER','USER')", ROLES)).isEmpty();
    }

    @Test
    void nonMySqlDatabasesAndMissingColumnsAreSkipped() {
        assertThat(SchemaCompatibility.wideningStatement("H2", "user_roles", "roles",
                "enum", "enum('SELLER','USER')", ROLES)).isEmpty();
        assertThat(SchemaCompatibility.wideningStatement("MySQL", "user_roles", "roles",
                null, null, ROLES)).isEmpty();
    }

    @Test
    void roleConverterWritesNameAndReadsCaseInsensitively() {
        UserRoleConverter converter = new UserRoleConverter();
        assertThat(converter.convertToDatabaseColumn(UserRole.ADMIN)).isEqualTo("ADMIN");
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute("SELLER")).isEqualTo(UserRole.SELLER);
        assertThat(converter.convertToEntityAttribute(" user ")).isEqualTo(UserRole.USER);
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}
