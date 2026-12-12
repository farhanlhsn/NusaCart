package com.TryCatch.NusaCart.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Component
@ConfigurationProperties("app")
@Getter
@Setter
public class AppProperties {

    private Admin admin = new Admin();
    private Cors cors = new Cors();
    private Cookie cookie = new Cookie();
    private Upload upload = new Upload();
    private Order order = new Order();
    private RateLimit rateLimit = new RateLimit();

    @Getter
    @Setter
    public static class Admin {
        private List<String> emails = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Getter
    @Setter
    public static class Cookie {
        private boolean secure = false;
    }

    @Getter
    @Setter
    public static class Upload {
        private String dir = "../backend/uploads";
    }

    @Getter
    @Setter
    public static class Order {
        private int paymentDeadlineHours = 24;
    }

    @Getter
    @Setter
    public static class RateLimit {
        /** Batas per IP pada endpoint autentikasi (lihat RateLimitFilter). Dimatikan hanya di profil test. */
        private boolean enabled = true;
    }
}
