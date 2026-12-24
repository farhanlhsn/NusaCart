package com.TryCatch.NusaCart.security;

import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.config.JwtConfig;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

/**
 * Cookie sesi: HttpOnly, SameSite=Lax, Secure dari {@code app.cookie.secure}, umur sama dengan token.
 * Refresh token hanya dikirim browser ke {@code /api/auth} (refresh dan logout).
 */
@Component
@RequiredArgsConstructor
public class AuthCookies {

    public static final String ACCESS_TOKEN = "access_token";
    public static final String REFRESH_TOKEN = "refresh_token";
    private static final String ACCESS_PATH = "/";
    private static final String REFRESH_PATH = "/api/auth";

    private final AppProperties appProperties;
    private final JwtConfig jwtConfig;

    public void write(HttpServletResponse response, String accessToken, String refreshToken) {
        add(response, ACCESS_TOKEN, accessToken, ACCESS_PATH, jwtConfig.getAccessTokenTtl());
        add(response, REFRESH_TOKEN, refreshToken, REFRESH_PATH, jwtConfig.getRefreshTokenTtl());
    }

    public void clear(HttpServletResponse response) {
        add(response, ACCESS_TOKEN, "", ACCESS_PATH, Duration.ZERO);
        add(response, REFRESH_TOKEN, "", REFRESH_PATH, Duration.ZERO);
    }

    public static String read(HttpServletRequest request, String name) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private void add(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(appProperties.getCookie().isSecure())
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
