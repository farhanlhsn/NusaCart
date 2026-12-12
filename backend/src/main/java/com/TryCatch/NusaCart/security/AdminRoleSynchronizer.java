package com.TryCatch.NusaCart.security;

import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;

import lombok.RequiredArgsConstructor;

/**
 * Menyamakan peran ADMIN dengan daftar app.admin.emails (tanpa peka huruf besar/kecil).
 * Peran ditambah jika email terdaftar dan dicabut jika tidak.
 */
@Component
@RequiredArgsConstructor
public class AdminRoleSynchronizer {

    private final AppProperties appProperties;

    public void sync(UserEntity user) {
        if (user == null || user.getEmail() == null) {
            return;
        }
        String email = user.getEmail().trim();
        boolean shouldBeAdmin = appProperties.getAdmin().getEmails().stream()
                .anyMatch(e -> e != null && e.trim().equalsIgnoreCase(email));
        if (shouldBeAdmin) {
            user.addRole(UserRole.ADMIN);
        } else {
            user.removeRole(UserRole.ADMIN);
        }
    }
}
