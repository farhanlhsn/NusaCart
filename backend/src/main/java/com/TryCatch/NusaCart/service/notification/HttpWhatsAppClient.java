package com.TryCatch.NusaCart.service.notification;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import lombok.extern.slf4j.Slf4j;

/** Pengiriman lewat gateway WhatsApp HTTP; dibuat oleh {@link WhatsAppClientConfig}. */
@Slf4j
public class HttpWhatsAppClient implements WhatsAppClient {

    static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    private final String apiUrl;
    private final String username;
    private final String password;
    private final RestTemplate restTemplate;

    public HttpWhatsAppClient(String apiUrl, String username, String password, RestTemplateBuilder builder) {
        this.apiUrl = apiUrl;
        this.username = username;
        this.password = password;
        // Timeout pendek: request yang menunggu gateway menahan thread dan (open-in-view) koneksi DB.
        this.restTemplate = builder
                .setConnectTimeout(CONNECT_TIMEOUT)
                .setReadTimeout(READ_TIMEOUT)
                .build();
    }

    @Override
    public boolean send(String phoneE164, String message) {
        if (apiUrl == null || apiUrl.isBlank()) {
            log.warn("WHATSAPP_API_URL belum dikonfigurasi, pesan tidak dikirim");
            return false;
        }
        if (phoneE164 == null || phoneE164.isBlank() || message == null || message.isBlank()) {
            return false;
        }
        Map<String, String> body = new HashMap<>();
        body.put("phone", phoneE164 + "@s.whatsapp.net");
        body.put("message", message);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBasicAuth(username, password);
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
            if (response.getStatusCode().is2xxSuccessful()) {
                return true;
            }
            log.error("Gagal mengirim WhatsApp, status: {}", response.getStatusCode());
            return false;
        } catch (Exception e) {
            log.error("Gagal mengirim WhatsApp: {}", e.getClass().getSimpleName());
            return false;
        }
    }
}
