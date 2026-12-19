package com.TryCatch.NusaCart.config;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class JwtConfigTest {

    @Test
    void rejectsShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtConfig("pendek").validate());
    }

    @Test
    void rejectsEmptySecret() {
        assertThrows(IllegalStateException.class, () -> new JwtConfig("").validate());
    }
}
