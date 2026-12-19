package com.TryCatch.NusaCart.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.DynamicUpdate;

import com.TryCatch.NusaCart.entity.converter.UserRoleConverter;
import com.TryCatch.NusaCart.enums.UserRole;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import java.util.HashSet;
import java.util.Set;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "users")
// Hanya kolom yang berubah yang ditulis: entity yang dibaca sebelum reset password tidak menimpa hash baru.
@DynamicUpdate
public class UserEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer userId;

    private String name;

    @Column(unique = true, length = 64, nullable = false)
    private String email;

    /** Hash BCrypt; tidak pernah ikut toString() (log, pesan error). */
    @ToString.Exclude
    private String password;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    // Converter + VARCHAR, bukan @Enumerated (ENUM di MySQL); kolom lama diperlebar oleh SchemaCompatibility.
    @Convert(converter = UserRoleConverter.class)
    @Column(name = "roles", length = 32, nullable = false)
    @Builder.Default
    private Set<UserRole> roles = new HashSet<>(); 

    @Column(name = "registered_date", nullable = false, updatable = false) 
    private LocalDateTime registeredDate;

    @Column(name = "is_login")
    private boolean isLogin;

    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    private String profilePicture;

    @Column(name = "phone_number", unique = true)
    private String phoneNumber;

    @Column(name = "is_verified")
    @Builder.Default
    private boolean isVerified = false;

    /**
     * Versi sesi. Disematkan sebagai claim {@code tv} di setiap token; token dengan versi lama ditolak.
     * Dinaikkan saat login, logout, ganti password/email/nomor, reset password, dan saat refresh token
     * dipakai ulang. Kolom nullable untuk baris lama: null dianggap 0.
     * Hanya diubah lewat {@code UserRepository.incrementTokenVersion} (atomik); {@code updatable = false}
     * mencegah entity usang menulis balik nilai lama.
     */
    @JsonIgnore
    @ToString.Exclude
    @Column(name = "token_version", updatable = false)
    @Builder.Default
    private Integer tokenVersion = 0;

    // --- JPA Callback Method ---
    @PrePersist
    protected void onCreate() {
        if (this.registeredDate == null) {
            this.registeredDate = LocalDateTime.now();
        }
    }

    public void addRole(UserRole role) {
        roles.add(role);
    }

    public void removeRole(UserRole role) {
        roles.remove(role);
    }

    public int tokenVersionOrZero() {
        return tokenVersion == null ? 0 : tokenVersion;
    }

}