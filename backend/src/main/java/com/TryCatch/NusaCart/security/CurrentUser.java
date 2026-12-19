package com.TryCatch.NusaCart.security;

import java.util.Optional;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.TryCatch.NusaCart.entity.UserEntity;

/**
 * ID user yang sedang login, dibaca dari principal tanpa query DB. Principal adalah salinan lepas dari
 * filter JWT: pakai hanya ID-nya, jangan simpan entity itu (lihat {@code UserService.getCurrentUser()}).
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** Kosong untuk tamu. */
    public static Optional<Integer> id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserEntity user) {
            return Optional.ofNullable(user.getUserId());
        }
        return Optional.empty();
    }

    /** Seperti {@link #id()}, tetapi tamu ditolak dengan 401. */
    public static Integer requireId() {
        return id().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Silakan login terlebih dahulu"));
    }
}
