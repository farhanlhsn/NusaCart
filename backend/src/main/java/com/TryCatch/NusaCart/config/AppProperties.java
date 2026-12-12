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
    private Payment payment = new Payment();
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
        /** Job pembatalan otomatis pesanan tak dibayar (interval: {@code app.order.expiry-check-ms}). */
        private boolean expiryEnabled = true;
    }

    @Getter
    @Setter
    public static class Payment {
        private Manual manual = new Manual();
    }

    /** Rekening tujuan transfer manual. Default sengaja berupa placeholder: wajib diatur lewat env. */
    @Getter
    @Setter
    public static class Manual {
        private String bankName = "ATUR_DI_ENV";
        private String accountNumber = "ATUR_DI_ENV";
        private String accountName = "ATUR_DI_ENV";
    }

    @Getter
    @Setter
    public static class RateLimit {
        /** Batas per IP pada endpoint autentikasi (lihat RateLimitFilter). Dimatikan hanya di profil test. */
        private boolean enabled = true;
    }
}
