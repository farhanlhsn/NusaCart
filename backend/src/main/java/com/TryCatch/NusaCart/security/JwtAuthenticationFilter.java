package com.TryCatch.NusaCart.security;

import java.io.IOException;
import java.util.stream.Collectors;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Mengautentikasi request dari cookie {@code access_token}. Token yang rusak, kedaluwarsa, berjenis
 * refresh, atau versinya ({@code tv}) sudah dicabut membuat request tetap anonim; aturan
 * {@code authorizeHttpRequests} yang memutuskan 401. Kegagalan lain (mis. DB) tidak ditelan.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!isPublicEndpoint(request.getRequestURI())) {
            authenticate(request);
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(HttpServletRequest request) {
        String token = AuthCookies.read(request, AuthCookies.ACCESS_TOKEN);
        if (!StringUtils.hasText(token)) {
            return;
        }
        int userId;
        int tokenVersion;
        try {
            Claims claims = jwtUtil.parseAccessToken(token);
            userId = JwtUtil.userIdOf(claims);
            tokenVersion = JwtUtil.tokenVersionOf(claims);
        } catch (JwtException | IllegalArgumentException e) {
            // Nilai cookie tidak pernah di-log.
            log.debug("Token diabaikan ({}) untuk {}", e.getClass().getSimpleName(), request.getRequestURI());
            return;
        }

        userRepository.findByUserId(userId)
                .filter(user -> user.tokenVersionOrZero() == tokenVersion)
                .ifPresentOrElse(
                        user -> setAuthentication(user, request),
                        () -> log.debug("Sesi user {} sudah dicabut", userId));
    }

    private static void setAuthentication(UserEntity user, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                user,
                null,
                user.getRoles().stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                        .collect(Collectors.toList()));
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * Endpoint /api/auth/** tidak membaca access token, kecuali logout (untuk mencabut sesi user yang login).
     * Berkas /uploads/** publik dan dimuat berkali-kali per halaman, jadi tidak perlu query user per gambar.
     */
    private static boolean isPublicEndpoint(String requestURI) {
        if (requestURI.equals("/api/auth/logout")) {
            return false;
        }
        return requestURI.startsWith("/api/auth/")
                || requestURI.startsWith("/uploads/")
                || requestURI.equals("/error")
                || requestURI.equals("/favicon.ico")
                || requestURI.startsWith("/api/public/");
    }
}
