package com.TryCatch.NusaCart.service.notification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** Klien WhatsApp "log saja" hanya untuk pengembangan lokal: aktif bila log-only=true DAN profil dev. */
@ExtendWith(OutputCaptureExtension.class)
class WhatsAppClientConfigTest {

    @Test
    void logOnlyClientOnlyInDevProfile() {
        assertThat(WhatsAppClientConfig.useLogOnly(true, true)).isTrue();
        assertThat(WhatsAppClientConfig.useLogOnly(true, false)).as("profil default/prod").isFalse();
        assertThat(WhatsAppClientConfig.useLogOnly(false, true)).isFalse();
        assertThat(WhatsAppClientConfig.useLogOnly(false, false)).isFalse();
    }

    @Test
    void logOnlyClientLogsMaskedPhoneAndCodeInsteadOfSending(CapturedOutput output) {
        LogOnlyWhatsAppClient client = new LogOnlyWhatsAppClient();

        boolean sent = client.send("6281234567890", "Kode NusaCart untuk verifikasi pendaftaran akun: *123456*.");

        assertThat(sent).isTrue();
        assertThat(output.getOut()).contains("WARN").contains("0812****890").contains("123456")
                .doesNotContain("6281234567890");
    }
}
