package com.TryCatch.NusaCart.security;

import java.io.IOException;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

import com.TryCatch.NusaCart.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Batas per IP untuk endpoint autentikasi yang bisa di-brute-force atau memicu pesan WhatsApp.
 * Lewat batas: 429 dengan format error kontrak dan header {@code Retry-After}.
 *
 * <p>IP klien diambil dari {@code getRemoteAddr()}; header {@code X-Forwarded-For} dari klien tidak
 * dipercaya. Di balik reverse proxy, set {@code server.forward-headers-strategy=native} agar Tomcat
 * mengambil IP asli dari proxy internal yang tepercaya. Alamat IPv6 dikelompokkan per /64, karena satu
 * pelanggan biasanya memegang seluruh /64.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Duration MINUTE = Duration.ofMinutes(1);
    private static final Map<String, Integer> LIMITS_PER_MINUTE = Map.ofEntries(
            Map.entry("/api/auth/login", 10),
            Map.entry("/api/auth/register", 5),
            Map.entry("/api/auth/forget_password", 5),
            Map.entry("/api/auth/resend-registration-otp", 5),
            // Keduanya mengirim OTP WhatsApp (ke nomor baru / nomor pendaftar).
            Map.entry("/api/auth/update-phone-registration", 5),
            Map.entry("/api/auth/update-email-registration", 5),
            Map.entry("/api/user/request-profile-otp", 5),
            Map.entry("/api/auth/verify_reset_otp", 10),
            Map.entry("/api/auth/verify-registration", 10),
            Map.entry("/api/user/verify-profile-otp", 10));

    private final RateLimiter rateLimiter;
    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !appProperties.getRateLimit().isEnabled()
                || !"POST".equals(request.getMethod())
                || !LIMITS_PER_MINUTE.containsKey(path(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = path(request);
        long retryAfter = rateLimiter.tryAcquire(path, clientKey(request.getRemoteAddr()),
                LIMITS_PER_MINUTE.get(path), MINUTE);
        if (retryAfter > 0) {
            log.debug("Rate limit tercapai untuk {} dari {}", path, request.getRemoteAddr());
            reject(response, retryAfter);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, long retryAfterSeconds) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "error");
        body.put("message", "Terlalu banyak permintaan. Coba lagi dalam " + retryAfterSeconds + " detik.");
        body.put("code", "TOO_MANY_REQUESTS");
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }

    /** Path yang sudah di-decode, sama seperti yang dicocokkan Spring MVC (mis. %6Cogin menjadi login). */
    private static String path(HttpServletRequest request) {
        return UrlPathHelper.defaultInstance.getPathWithinApplication(request);
    }

    /** IPv4 apa adanya; IPv6 dipotong ke prefiks /64. */
    static String clientKey(String remoteAddr) {
        if (remoteAddr == null || remoteAddr.indexOf(':') < 0) {
            return String.valueOf(remoteAddr);
        }
        try {
            // Literal IPv6 diurai tanpa DNS lookup; alamat IPv4-mapped menjadi Inet4Address.
            InetAddress address = InetAddress.getByName(remoteAddr);
            if (address instanceof Inet6Address) {
                byte[] prefix = new byte[8];
                System.arraycopy(address.getAddress(), 0, prefix, 0, 8);
                return HexFormat.of().formatHex(prefix) + "::/64";
            }
            return address.getHostAddress();
        } catch (UnknownHostException e) {
            return remoteAddr;
        }
    }
}
