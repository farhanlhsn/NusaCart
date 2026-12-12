package com.TryCatch.NusaCart.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.UserRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.http.Cookie;

class JwtAuthenticationFilterTest {

    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, userRepository);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void invalidTokenContinuesAnonymously() throws Exception {
        when(jwtUtil.parseAccessToken("rusak")).thenThrow(new MalformedJwtException("rusak"));
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(requestWithToken("rusak"), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void databaseFailureIsNotSwallowed() {
        when(jwtUtil.parseAccessToken("token")).thenReturn(claims(7, 0));
        when(userRepository.findByUserId(7)).thenThrow(new DataAccessResourceFailureException("db mati"));
        MockFilterChain chain = new MockFilterChain();

        assertThatThrownBy(() -> filter.doFilter(requestWithToken("token"), new MockHttpServletResponse(), chain))
                .isInstanceOf(DataAccessResourceFailureException.class);
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void onlyCurrentTokenVersionAuthenticates() throws Exception {
        UserEntity user = new UserEntity();
        user.setUserId(7);
        user.setTokenVersion(3);
        user.setRoles(new HashSet<>(Set.of(UserRole.USER)));
        when(userRepository.findByUserId(7)).thenReturn(Optional.of(user));
        when(jwtUtil.parseAccessToken("lama")).thenReturn(claims(7, 2));
        when(jwtUtil.parseAccessToken("baru")).thenReturn(claims(7, 3));

        filter.doFilter(requestWithToken("lama"), new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();

        filter.doFilter(requestWithToken("baru"), new MockHttpServletResponse(), new MockFilterChain());
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isSameAs(user);
    }

    /** Gambar publik dimuat berkali-kali per halaman; tidak perlu parse token maupun query user. */
    @Test
    void uploadsAreServedWithoutUserLookup() throws Exception {
        MockHttpServletRequest request = requestWithToken("token");
        request.setRequestURI("/uploads/products/foto.png");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(jwtUtil, userRepository);
    }

    private static MockHttpServletRequest requestWithToken(String token) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/user/profile");
        request.setCookies(new Cookie("access_token", token));
        return request;
    }

    private static Claims claims(int userId, int tokenVersion) {
        Claims claims = Jwts.claims();
        claims.put("userId", userId);
        claims.put("tv", tokenVersion);
        return claims;
    }
}
