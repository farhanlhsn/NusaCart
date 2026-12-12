package com.TryCatch.NusaCart.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.DynamicUpdate;

import com.TryCatch.NusaCart.enums.OtpPurpose;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Converter;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Kode OTP atau token sekali pakai. Hanya hash SHA-256 yang disimpan, bukan nilai aslinya. */
@Entity
@Table(name = "otp_codes", indexes = {
        @Index(name = "idx_otp_purpose_subject", columnList = "purpose, subject"),
        @Index(name = "idx_otp_code_hash", columnList = "code_hash"),
        @Index(name = "idx_otp_expires_at", columnList = "expires_at")
})
// attempts/consumed_at diubah lewat query atomik; jangan timpa kolom yang tidak berubah.
@DynamicUpdate
@Getter
@Setter
@NoArgsConstructor
public class OtpEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Converter, bukan @Enumerated: Hibernate akan membuat ENUM/CHECK di MySQL sehingga nilai baru
    // butuh ALTER TABLE yang tidak dilakukan ddl-auto=update.
    @Convert(converter = PurposeConverter.class)
    @Column(name = "purpose", nullable = false, length = 32)
    private OtpPurpose purpose;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "code_hash", nullable = false, length = 64)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "consumed_at")
    private LocalDateTime consumedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    @Converter
    public static class PurposeConverter implements AttributeConverter<OtpPurpose, String> {
        @Override
        public String convertToDatabaseColumn(OtpPurpose purpose) {
            return purpose == null ? null : purpose.name();
        }

        @Override
        public OtpPurpose convertToEntityAttribute(String value) {
            return value == null ? null : OtpPurpose.valueOf(value);
        }
    }
}
