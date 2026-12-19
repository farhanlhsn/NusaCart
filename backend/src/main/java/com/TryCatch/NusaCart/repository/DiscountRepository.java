package com.TryCatch.NusaCart.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.DiscountEntity;

import jakarta.persistence.LockModeType;

@Repository
public interface DiscountRepository extends JpaRepository<DiscountEntity, String> {

    // Cari promo berdasarkan kode
    Optional<DiscountEntity> findByPromoCode(String promoCode);

    // Cek apakah promo dengan kode tertentu tersedia
    boolean existsByPromoCode(String promoCode);

    /** Mengunci baris promo (urutan kunci: promo → pesanan → produk). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DiscountEntity d WHERE d.promoCode = :code")
    Optional<DiscountEntity> lockByPromoCode(@Param("code") String code);

    /** Memakai satu kuota secara atomik. Mengembalikan 0 jika kuota habis, promo kedaluwarsa, atau dinonaktifkan. */
    @Modifying
    @Query("UPDATE DiscountEntity d SET d.usageLimit = d.usageLimit - 1 "
            + "WHERE d.promoCode = :code AND d.usageLimit > 0 AND d.validUntil > CURRENT_TIMESTAMP "
            + "AND (d.active IS NULL OR d.active = true)")
    int decrementUsage(@Param("code") String code);

    /**
     * Mengganti kuota dari formulir admin hanya jika kuota di DB masih {@code expected} (nilai saat formulir dibuka).
     * Mengembalikan 0 jika kuota sudah berubah (dipakai/dikembalikan checkout) sejak itu.
     */
    @Modifying
    @Query("UPDATE DiscountEntity d SET d.usageLimit = :limit WHERE d.promoCode = :code AND d.usageLimit = :expected")
    int replaceUsageLimit(@Param("code") String code, @Param("expected") int expected, @Param("limit") int limit);

    /** Mengembalikan satu kuota (seluruh pesanan checkout dibatalkan). */
    @Modifying
    @Query("UPDATE DiscountEntity d SET d.usageLimit = d.usageLimit + 1 WHERE d.promoCode = :code")
    int incrementUsage(@Param("code") String code);
}
