package com.TryCatch.NusaCart.service.notification;

public interface WhatsAppClient {
    /**
     * Mengirim pesan WhatsApp. Mengembalikan false jika gagal.
     * Implementasi tidak boleh me-log isi pesan (dapat berisi OTP); satu-satunya pengecualian adalah
     * {@link LogOnlyWhatsAppClient}, yang hanya aktif di profil dev.
     */
    boolean send(String phoneE164, String message);
}
