package com.TryCatch.NusaCart.service.notification;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.TryCatch.NusaCart.service.UserService;

import lombok.extern.slf4j.Slf4j;

/**
 * Klien WhatsApp untuk pengembangan lokal saja (profil {@code dev} + {@code app.whatsapp.log-only=true}): pesan tidak
 * dikirim, kode OTP dicatat di log WARN bersama nomor yang disamarkan agar pendaftaran bisa dicoba tanpa gateway.
 * Tidak pernah dipakai di profil default/produksi (lihat {@link WhatsAppClientConfig}).
 */
@Slf4j
public class LogOnlyWhatsAppClient implements WhatsAppClient {

    private static final Pattern CODE = Pattern.compile("\\b(\\d{6})\\b");

    @Override
    public boolean send(String phoneE164, String message) {
        Matcher matcher = CODE.matcher(message == null ? "" : message);
        String code = matcher.find() ? matcher.group(1) : "(tanpa kode)";
        log.warn("[DEV] WhatsApp tidak dikirim (app.whatsapp.log-only). Kode untuk {}: {}",
                UserService.maskPhone(phoneE164), code);
        return true;
    }
}
