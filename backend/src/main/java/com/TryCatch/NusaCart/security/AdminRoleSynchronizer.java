package com.TryCatch.NusaCart.security;

import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;

import lombok.RequiredArgsConstructor;

/**
 * Menyamakan peran ADMIN dengan daftar app.admin.emails (tanpa peka huruf besar/kecil).
 * Peran ditambah jika email terdaftar dan dicabut jika tidak. Dipanggil saat login dan saat refresh token.
 *
 * <p>Email tidak pernah diverifikasi, jadi alamat di daftar ini dicadangkan: pendaftaran dan ganti email ke
 * alamat tersebut ditolak (lihat {@link #isAdminEmail}). Akun admin harus sudah terdaftar sebelum emailnya
 * dimasukkan ke ADMIN_EMAILS.
 */
@Component
@RequiredArgsConstructor
public class AdminRoleSynchronizer {

    private final AppProperties appProperties;

    /** True jika {@code email} tercantum di app.admin.emails (spasi di tepi dan huruf besar/kecil diabaikan). */
    public boolean isAdminEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        String normalized = email.trim();
        return appProperties.getAdmin().getEmails().stream()
                .anyMatch(e -> e != null && e.trim().equalsIgnoreCase(normalized));
    }

    public void sync(UserEntity user) {
        if (user == null || user.getEmail() == null) {
            return;
        }
        if (isAdminEmail(user.getEmail())) {
            user.addRole(UserRole.ADMIN);
        } else {
            user.removeRole(UserRole.ADMIN);
        }
    }
}
