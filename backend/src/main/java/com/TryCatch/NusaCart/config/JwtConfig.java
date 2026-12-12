package com.TryCatch.NusaCart.config;

import io.jsonwebtoken.SignatureAlgorithm;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

@Configuration
public class JwtConfig {

    private static final int MIN_SECRET_BYTES = 64;

    @Value("${jwt.expiration:36000000}")
    private long jwtExpiration;

    private final String secret;

    public JwtConfig(@Value("${jwt.secret:}") String secret) {
        this.secret = secret;
    }

    @PostConstruct
    public void validate() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET wajib diisi (minimal " + MIN_SECRET_BYTES + " byte)");
        }
        if (secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET terlalu pendek, minimal " + MIN_SECRET_BYTES + " byte");
        }
    }

    @Bean
    public SecretKey secretKey() {
        validate();
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        return new SecretKeySpec(keyBytes, SignatureAlgorithm.HS512.getJcaName());
    }

    public long getJwtExpiration() {
        return jwtExpiration;
    }

    public void setJwtExpiration(long jwtExpiration) {
        this.jwtExpiration = jwtExpiration;
    }
}
