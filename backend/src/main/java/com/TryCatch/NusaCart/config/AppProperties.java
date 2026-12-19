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
    private Time time = new Time();
    private Whatsapp whatsapp = new Whatsapp();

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

    /** Lihat README "Cutover zona waktu". */
    @Getter
    @Setter
    public static class Time {
        /**
         * Zona waktu nilai DATETIME mentah di DB (env {@code DB_TIME_ZONE}), dipakai analitik saat mengelompokkan
         * penjualan per jam di DB. Kosong = zona JVM. Isi {@code UTC} bila DB_URL memakai {@code serverTimezone=UTC}.
         */
        private String dbZone = "";
    }

    @Getter
    @Setter
    public static class Whatsapp {
        /**
         * Hanya pengembangan lokal: OTP tidak dikirim, tetapi dicatat di log (WARN). Hanya berlaku di profil
         * {@code dev}; diabaikan di profil lain.
         */
        private boolean logOnly = false;
    }

    @Getter
    @Setter
    public static class RateLimit {
        /** Batas per IP pada endpoint autentikasi (lihat RateLimitFilter). Dimatikan hanya di profil test. */
        private boolean enabled = true;
    }
}
