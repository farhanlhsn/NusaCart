package com.TryCatch.NusaCart.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.config.JwtConfig;
import com.TryCatch.NusaCart.entity.UserEntity;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

/**
 * Membuat dan memeriksa JWT sesi. Access token dan refresh token ditandatangani dengan kunci yang sama,
 * jadi jenisnya (claim {@code tokenType}) selalu diperiksa. Keduanya membawa claim {@code tv}
 * (tokenVersion user saat token terbit); pemanggil menolak token yang versinya sudah lama.
 */
@Component
public class JwtUtil {

    public static final String USER_ID_CLAIM = "userId";
    public static final String TOKEN_TYPE_CLAIM = "tokenType";
    public static final String TOKEN_VERSION_CLAIM = "tv";
    private static final String ACCESS = "access";
    private static final String REFRESH = "refresh";

    private final SecretKey key;
    private final Duration accessTokenTtl;
    private final Duration refreshTokenTtl;

    public JwtUtil(SecretKey secretKey, JwtConfig jwtConfig) {
        this.key = secretKey;
        this.accessTokenTtl = jwtConfig.getAccessTokenTtl();
        this.refreshTokenTtl = jwtConfig.getRefreshTokenTtl();
    }

    public String generateAccessToken(UserEntity user) {
        return build(user, ACCESS, accessTokenTtl, null);
    }

    /** Refresh token membawa jti acak agar dua token yang terbit pada detik yang sama tetap berbeda. */
    public String generateRefreshToken(UserEntity user) {
        return build(user, REFRESH, refreshTokenTtl, UUID.randomUUID().toString());
    }

    /**
     * Memeriksa tanda tangan, masa berlaku, dan jenis token. Melempar {@link JwtException} (atau
     * {@link IllegalArgumentException} untuk token kosong) jika token kedaluwarsa, rusak, atau refresh token.
     */
    public Claims parseAccessToken(String token) {
        return parse(token, ACCESS);
    }

    /** Seperti {@link #parseAccessToken}, tetapi hanya menerima refresh token. */
    public Claims parseRefreshToken(String token) {
        return parse(token, REFRESH);
    }

    /** Melempar {@link JwtException} jika claim tidak ada atau tipenya salah. */
    public static int userIdOf(Claims claims) {
        return requiredInt(claims, USER_ID_CLAIM);
    }

    /** Melempar {@link JwtException} jika claim tidak ada atau tipenya salah. */
    public static int tokenVersionOf(Claims claims) {
        return requiredInt(claims, TOKEN_VERSION_CLAIM);
    }

    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    /** Hash SHA-256 (hex) dari token; hanya hash refresh token yang disimpan di DB. */
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }

    private String build(UserEntity user, String type, Duration ttl, String id) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(String.valueOf(user.getUserId()))
                .setId(id)
                .claim(USER_ID_CLAIM, user.getUserId())
                .claim(TOKEN_TYPE_CLAIM, type)
                .claim(TOKEN_VERSION_CLAIM, user.tokenVersionOrZero())
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(ttl)))
                .signWith(key, SignatureAlgorithm.HS512)
                .compact();
    }

    private Claims parse(String token, String type) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .require(TOKEN_TYPE_CLAIM, type)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private static int requiredInt(Claims claims, String name) {
        Integer value = claims.get(name, Integer.class);
        if (value == null) {
            throw new JwtException("Claim " + name + " tidak ada");
        }
        return value;
    }
}
