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

    /** Mengklaim satu percobaan; 0 berarti batas percobaan sudah habis. */
    @Modifying(flushAutomatically = true)
    @Query("update OtpEntity o set o.attempts = o.attempts + 1 where o.id = :id and o.attempts < :max")
    int incrementAttempts(@Param("id") Long id, @Param("max") int max);

    /** Menandai sudah dipakai; 0 berarti sudah dipakai sebelumnya. */
    @Modifying(flushAutomatically = true)
    @Query("update OtpEntity o set o.consumedAt = :now where o.id = :id and o.consumedAt is null")
    int markConsumed(@Param("id") Long id, @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true)
    @Query("delete from OtpEntity o where o.purpose = :purpose and o.subject = :subject")
    void deleteByPurposeAndSubject(@Param("purpose") OtpPurpose purpose, @Param("subject") String subject);

    @Modifying(flushAutomatically = true)
    @Query("delete from OtpEntity o where o.expiresAt < :now")
    void deleteExpired(@Param("now") LocalDateTime now);
}
