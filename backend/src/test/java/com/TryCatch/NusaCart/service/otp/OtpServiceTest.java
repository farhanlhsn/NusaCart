package com.TryCatch.NusaCart.service.otp;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.deliverOutsideTransactions;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.lastCodeSentTo;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.toE164;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueEmail;
import static com.TryCatch.NusaCart.auth.AuthTestSupport.uniqueLocalPhone;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import com.TryCatch.NusaCart.entity.OtpEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;
import com.TryCatch.NusaCart.exception.TooManyRequestsException;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

@SpringBootTest
@ActiveProfiles("test")
class OtpServiceTest {

    @Autowired
    private OtpService otpService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @MockBean
    private WhatsAppClient whatsAppClient;

    private String subject;
    private String phone;

    @BeforeEach
    void setUp() {
        deliverOutsideTransactions(whatsAppClient);
        subject = uniqueEmail("otp");
        phone = toE164(uniqueLocalPhone());
    }

    @Test
    void sixthIssueWithinHourIs429() {
        for (int i = 0; i < 5; i++) {
            ageCodes(Duration.ofSeconds(61)); // lewati jeda 60 detik, tetap di dalam jam yang sama
            otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "1", phone);
        }
        ageCodes(Duration.ofSeconds(61));

        assertThatThrownBy(() -> otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "1", phone))
                .isInstanceOf(TooManyRequestsException.class);
        assertThatThrownBy(() -> otpService.issueDecoy(OtpPurpose.PASSWORD_RESET, subject))
                .isInstanceOf(TooManyRequestsException.class);
        verify(whatsAppClient, times(5)).send(eq(phone), anyString());

        // Jendela bergulir: setelah satu jam, kode baru boleh diminta lagi.
        ageCodes(Duration.ofMinutes(61));
        otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "1", phone);
        verify(whatsAppClient, times(6)).send(eq(phone), anyString());
    }

    @Test
    void subjectLockedAfterFifteenFailuresIn24h() {
        // 4 + 4 + 4 + 3 salah: kode terakhir masih punya sisa percobaan, jadi penolakan berikutnya
        // berasal dari kunci per subjek, bukan dari batas 5 percobaan per kode.
        String code = null;
        for (int failures : new int[] {4, 4, 4, 3}) {
            ageCodes(Duration.ofSeconds(61));
            otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "42", phone);
            code = lastCodeSentTo(whatsAppClient, phone);
            String wrong = code.equals("000000") ? "111111" : "000000";
            for (int i = 0; i < failures; i++) {
                assertThat(otpService.verify(OtpPurpose.PASSWORD_RESET, subject, wrong)).isEmpty();
            }
        }
        String lastCode = code;

        assertThatThrownBy(() -> otpService.verify(OtpPurpose.PASSWORD_RESET, subject, lastCode))
                .isInstanceOf(TooManyRequestsException.class);
        ageCodes(Duration.ofSeconds(61));
        assertThatThrownBy(() -> otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "42", phone))
                .isInstanceOf(TooManyRequestsException.class);
        assertThatThrownBy(() -> otpService.issueDecoy(OtpPurpose.PASSWORD_RESET, subject))
                .isInstanceOf(TooManyRequestsException.class);
        verify(whatsAppClient, times(4)).send(eq(phone), anyString());

        // Setelah 24 jam berlalu, subjek bisa meminta dan memakai kode lagi.
        ageCodes(Duration.ofHours(24).plusMinutes(1));
        otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "42", phone);
        assertThat(otpService.verify(OtpPurpose.PASSWORD_RESET, subject, lastCodeSentTo(whatsAppClient, phone)))
                .contains("42");
    }

    @Test
    void consumedRowsKeepNoPayload() {
        otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "data-pribadi", phone);
        assertThat(otpService.verify(OtpPurpose.PASSWORD_RESET, subject, lastCodeSentTo(whatsAppClient, phone)))
                .contains("data-pribadi");

        String resetToken = otpService.issueToken(OtpPurpose.RESET_TOKEN, subject, "token-data");
        assertThat(otpService.consumeToken(OtpPurpose.RESET_TOKEN, resetToken).map(OtpEntity::getPayload))
                .contains("token-data");

        // Token yang diganti token baru dan token yang dibatalkan juga tidak menyimpan payload lagi.
        otpService.issueToken(OtpPurpose.REGISTRATION_TOKEN, subject, "pendaftaran-1");
        otpService.issueToken(OtpPurpose.REGISTRATION_TOKEN, subject, "pendaftaran-2");
        otpService.invalidate(OtpPurpose.REGISTRATION_TOKEN, subject);

        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from otp_codes where subject = ? and payload is not null", Long.class, subject))
                .isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from otp_codes where subject = ?", Long.class, subject))
                .as("baris tetap ada untuk penghitung batas").isEqualTo(4);
    }

    @Test
    void purgeRemovesHistoryOlderThan24h() {
        otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "1", phone);
        ageCodes(Duration.ofHours(24).plusMinutes(1));

        otpService.purgeOldCodes();

        assertThat(jdbcTemplate.queryForObject("select count(*) from otp_codes where subject = ?", Long.class, subject))
                .isZero();
    }

    @Test
    void otpCallsRefuseToRunInsideCallerTransaction() {
        // Dipanggil dari dalam transaksi berarti: hitungan percobaan ikut di-rollback, koneksi kedua
        // dari pool, atau WhatsApp dikirim sambil menahan transaksi. Semuanya ditolak.
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                status -> otpService.verify(OtpPurpose.PASSWORD_RESET, subject, "123456")))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(
                status -> otpService.issue(OtpPurpose.PASSWORD_RESET, subject, "1", phone)))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    /** Memundurkan waktu pembuatan semua kode subjek ini, untuk mensimulasikan waktu berlalu. */
    private void ageCodes(Duration age) {
        jdbcTemplate.update("update otp_codes set created_at = ? where subject = ?",
                Timestamp.valueOf(LocalDateTime.now().minus(age)), subject);
    }
}
