package com.TryCatch.NusaCart.entity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** toString() dipakai log dan pesan error; hash password tidak boleh ikut tercetak. */
class UserEntityTest {

    @Test
    void toStringOmitsPasswordHashAndTokenVersion() {
        UserEntity user = new UserEntity();
        user.setUserId(42);
        user.setEmail("pembeli@example.com");
        user.setPassword("$2a$12$rahasiaHashBcrypt");
        user.setTokenVersion(7);

        assertThat(user.toString()).contains("42").doesNotContain("$2a$12$rahasiaHashBcrypt")
                .doesNotContain("tokenVersion");
    }
}
