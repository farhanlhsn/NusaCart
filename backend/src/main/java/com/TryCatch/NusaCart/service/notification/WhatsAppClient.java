package com.TryCatch.NusaCart.service.notification;

public interface WhatsAppClient {
    /**
     * Mengirim pesan WhatsApp. Mengembalikan false jika gagal.
     * Implementasi tidak boleh me-log isi pesan (dapat berisi OTP).
     */
    boolean send(String phoneE164, String message);
}
