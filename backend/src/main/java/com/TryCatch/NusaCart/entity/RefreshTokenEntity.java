package com.TryCatch.NusaCart.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Refresh token yang berlaku untuk satu user (satu sesi aktif per akun). Yang disimpan hanya hash
 * SHA-256 dari token; saat refresh, baris ini diperbarui ke hash token baru (rotasi) dan
 * {@link #predecessorMarker} ke penanda token yang baru saja ditukar.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "refresh_tokens")
public class RefreshTokenEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    // Kolom lama "token" dipakai ulang untuk hash (64 karakter hex); token asli tidak pernah disimpan.
    @Column(name = "token", nullable = false, unique = true)
    private String tokenHash;

    @OneToOne
    @JoinColumn(name = "user_id", referencedColumnName = "userId")
    private UserEntity user;

    /**
     * Kolom lama {@code created_at}, dipakai ulang tanpa mengubah skema: penanda refresh token
     * pendahulu (token yang ditukar pada rotasi terakhir), diturunkan dari hash-nya. Saat sesi dimulai
     * belum ada pendahulu, jadi berisi waktu login. Dipakai untuk masa tenggang rotasi di
     * {@code AuthService#refreshSession}.
     */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime predecessorMarker;

    @Column(nullable = false)
    private LocalDateTime expiredAt;
}
