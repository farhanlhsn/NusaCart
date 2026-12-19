package com.TryCatch.NusaCart.service.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import com.TryCatch.NusaCart.config.AppProperties;

import lombok.extern.slf4j.Slf4j;

/**
 * Memilih implementasi {@link WhatsAppClient}: gateway HTTP, atau {@link LogOnlyWhatsAppClient} bila
 * {@code app.whatsapp.log-only=true} DAN profil {@code dev} aktif. Di profil lain flag itu diabaikan (dengan peringatan),
 * sehingga kode OTP tidak pernah berakhir di log produksi.
 */
@Configuration
@Slf4j
public class WhatsAppClientConfig {

    static boolean useLogOnly(boolean logOnly, boolean devProfile) {
        return logOnly && devProfile;
    }

    @Bean
    public WhatsAppClient whatsAppClient(AppProperties appProperties, Environment environment,
            @Value("${whatsapp.api.url:}") String apiUrl,
            @Value("${whatsapp.api.username:}") String username,
            @Value("${whatsapp.api.password:}") String password,
            RestTemplateBuilder builder) {
        boolean logOnly = appProperties.getWhatsapp().isLogOnly();
        if (useLogOnly(logOnly, environment.acceptsProfiles(Profiles.of("dev")))) {
            log.warn("WhatsApp mode log saja (profil dev): OTP TIDAK dikirim, kode dicatat di log");
            return new LogOnlyWhatsAppClient();
        }
        if (logOnly) {
            log.warn("app.whatsapp.log-only diabaikan: hanya berlaku di profil dev");
        }
        return new HttpWhatsAppClient(apiUrl, username, password, builder);
    }
}
