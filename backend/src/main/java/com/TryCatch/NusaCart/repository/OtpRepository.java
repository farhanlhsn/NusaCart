package com.TryCatch.NusaCart.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.OtpEntity;
import com.TryCatch.NusaCart.enums.OtpPurpose;

@Repository
public interface OtpRepository extends JpaRepository<OtpEntity, Long> {

    Optional<OtpEntity> findFirstByPurposeAndSubjectOrderByCreatedAtDescIdDesc(OtpPurpose purpose, String subject);

    Optional<OtpEntity> findFirstByPurposeAndCodeHashAndConsumedAtIsNull(OtpPurpose purpose, String codeHash);

    /** Jumlah kode yang diterbitkan untuk subjek ini sejak {@code since}. */
    long countByPurposeAndSubjectAndCreatedAtAfter(OtpPurpose purpose, String subject, LocalDateTime since);

    /** Jumlah verifikasi salah pada kode yang diterbitkan sejak {@code since}. */
    @Query("select coalesce(sum(o.failures), 0) from OtpEntity o "
            + "where o.purpose = :purpose and o.subject = :subject and o.createdAt > :since")
    long sumFailuresSince(@Param("purpose") OtpPurpose purpose, @Param("subject") String subject,
                          @Param("since") LocalDateTime since);

    /** Mengklaim satu percobaan; 0 berarti batas percobaan sudah habis. */
    @Modifying(flushAutomatically = true)
    @Query("update OtpEntity o set o.attempts = o.attempts + 1 where o.id = :id and o.attempts < :max")
    int incrementAttempts(@Param("id") Long id, @Param("max") int max);

    @Modifying(flushAutomatically = true)
    @Query("update OtpEntity o set o.failures = o.failures + 1 where o.id = :id")
    void incrementFailures(@Param("id") Long id);

    /**
     * Menandai sudah dipakai; 0 berarti sudah dipakai sebelumnya. Payload (data pribadi) ikut dihapus:
     * penghitung batas hanya butuh purpose, subject, created_at, dan failures.
     */
    @Modifying(flushAutomatically = true)
    @Query("update OtpEntity o set o.consumedAt = :now, o.payload = null where o.id = :id and o.consumedAt is null")
    int markConsumed(@Param("id") Long id, @Param("now") LocalDateTime now);

    /**
     * Menonaktifkan semua kode aktif untuk subjek ini; barisnya tetap ada untuk penghitung batas, tetapi
     * payload-nya dihapus.
     */
    @Modifying(flushAutomatically = true)
    @Query("update OtpEntity o set o.consumedAt = :now, o.payload = null "
            + "where o.purpose = :purpose and o.subject = :subject and o.consumedAt is null")
    void markAllConsumed(@Param("purpose") OtpPurpose purpose, @Param("subject") String subject,
                         @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true)
    @Query("delete from OtpEntity o where o.createdAt < :cutoff")
    int deleteCreatedBefore(@Param("cutoff") LocalDateTime cutoff);
}
