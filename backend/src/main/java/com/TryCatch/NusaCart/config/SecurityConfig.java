package com.TryCatch.NusaCart.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;
import java.util.List;

import com.TryCatch.NusaCart.security.JwtAuthenticationEntryPoint;
import com.TryCatch.NusaCart.security.JwtAuthenticationFilter;
import com.TryCatch.NusaCart.security.RateLimitFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** GET/HEAD khusus seller; harus dicocokkan sebelum {@link #PUBLIC_READS}. */
    private static final String[] SELLER_ONLY_READS = {
        "/api/toko/my-stores", "/api/categories/my-categories", "/api/products/my"
    };

    private static final String[] PUBLIC_READS = {
        "/uploads/**", "/api/discounts", "/api/discounts/*",
        "/api/products/**", "/api/toko/**", "/api/categories/**",
        "/api/general-categories/**", "/api/reviews/**", "/api/payment-methods/**"
    };

    @Autowired
    private JwtAuthenticationEntryPoint jwtAuthEntryPoint;
    
    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private AppProperties appProperties;

    @Value("${springdoc.api-docs.enabled:false}")
    private boolean swaggerEnabled;
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }
    
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }
    
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // CSRF dimatikan: sesi memakai cookie access_token dengan SameSite=Lax dan
        // CORS dibatasi ke origin frontend yang dikonfigurasi, sehingga permintaan
        // lintas-situs tidak membawa kredensial. Tidak ada form HTML bersesi server.
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(jwtAuthEntryPoint)
                .accessDeniedHandler(jwtAuthEntryPoint))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authorize -> {
                authorize
                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                    .requestMatchers("/error", "/favicon.ico", "/favicon.png").permitAll()
                    // Termasuk logout: harus tetap bisa saat access token sudah kedaluwarsa.
                    .requestMatchers("/api/auth/**").permitAll()
                    .requestMatchers("/api/public/**").permitAll();
                if (swaggerEnabled) {
                    authorize.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                }
                authorize
                    .requestMatchers("/api/admin/**").hasRole("ADMIN");
                // HEAD diperlakukan sama dengan GET (Spring MVC menjawab HEAD lewat handler GET).
                for (HttpMethod read : List.of(HttpMethod.GET, HttpMethod.HEAD)) {
                    authorize
                        // Endpoint khusus seller yang berupa GET harus didahulukan sebelum GET publik
                        .requestMatchers(read, SELLER_ONLY_READS).hasRole("SELLER")
                        .requestMatchers(read, PUBLIC_READS).permitAll();
                }
                authorize
                    // Promo: baca publik (di atas), tulis hanya ADMIN
                    .requestMatchers("/api/discounts/**").hasRole("ADMIN")
                    .requestMatchers(HttpMethod.POST, "/api/seller/register").hasRole("USER")
                    .requestMatchers("/api/seller/**").hasRole("SELLER")
                    .requestMatchers("/api/products/**", "/api/toko/**", "/api/categories/**").hasRole("SELLER")
                    .anyRequest().authenticated();
            });

        // Rate limit sebelum autentikasi: permintaan yang ditolak tidak menyentuh DB.
        http.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        http.addFilterBefore(rateLimitFilter, JwtAuthenticationFilter.class);
        
        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(appProperties.getCors().getAllowedOrigins());
        configuration.setAllowedMethods(Arrays.asList("GET", "HEAD", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}