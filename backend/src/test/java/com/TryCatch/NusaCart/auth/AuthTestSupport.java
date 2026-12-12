package com.TryCatch.NusaCart.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Bantuan bersama untuk tes alur autentikasi. */
public final class AuthTestSupport {

    private static final Pattern SIX_DIGITS = Pattern.compile("\\b(\\d{6})\\b");
    private static final ObjectMapper JSON = new ObjectMapper();

    private AuthTestSupport() {
    }

    public static String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    /** Nomor HP lokal acak, mis. 081212345678 (tersimpan sebagai 6281212345678). */
    public static String uniqueLocalPhone() {
        return String.format("0812%08d", ThreadLocalRandom.current().nextInt(100_000_000));
    }

    public static String toE164(String localPhone) {
        return "62" + localPhone.substring(1);
    }

    public static UserEntity createVerifiedUser(UserRepository repo, PasswordEncoder encoder, String rawPassword) {
        UserEntity user = new UserEntity();
        user.setName("Pengguna Uji");
        user.setEmail(uniqueEmail("user"));
        user.setPassword(encoder.encode(rawPassword));
        user.setPhoneNumber(toE164(uniqueLocalPhone()));
        user.setRoles(new HashSet<>(Set.of(UserRole.USER)));
        user.setRegisteredDate(LocalDateTime.now());
        user.setVerified(true);
        return repo.save(user);
    }

    /**
     * Mock WhatsApp yang berhasil mengirim, tetapi gagal keras jika dipanggil di dalam transaksi DB:
     * panggilan HTTP ke gateway tidak boleh menahan transaksi/kunci.
     */
    public static void deliverOutsideTransactions(WhatsAppClient whatsAppClient) {
        when(whatsAppClient.send(anyString(), anyString())).thenAnswer(invocation -> {
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                throw new AssertionError("WhatsApp dikirim di dalam transaksi DB");
            }
            return true;
        });
    }

    /** Mengambil OTP 6 digit dari pesan WhatsApp terakhir yang dikirim ke nomor tersebut. */
    public static String lastCodeSentTo(WhatsAppClient whatsAppClient, String phoneE164) {
        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(whatsAppClient, atLeastOnce()).send(eq(phoneE164), message.capture());
        Matcher matcher = SIX_DIGITS.matcher(message.getValue());
        assertThat(matcher.find()).as("pesan berisi kode 6 digit").isTrue();
        return matcher.group(1);
    }

    public static String json(Object... keyValues) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            body.put((String) keyValues[i], keyValues[i + 1]);
        }
        return JSON.writeValueAsString(body);
    }

    public static String read(String body, String field) throws Exception {
        return JSON.readTree(body).path(field).asText(null);
    }
}
