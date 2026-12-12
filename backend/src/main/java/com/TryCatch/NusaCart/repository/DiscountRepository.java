package com.TryCatch.NusaCart.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.DiscountEntity;

@Repository
public interface DiscountRepository extends JpaRepository<DiscountEntity, String> {

    // Cari promo berdasarkan kode
    Optional<DiscountEntity> findByPromoCode(String promoCode);

    // Cek apakah promo dengan kode tertentu tersedia
    boolean existsByPromoCode(String promoCode);

    /** Memakai satu kuota secara atomik. Mengembalikan 0 jika kuota habis atau promo kedaluwarsa. */
    @Modifying
    @Query("UPDATE DiscountEntity d SET d.usageLimit = d.usageLimit - 1 "
            + "WHERE d.promoCode = :code AND d.usageLimit > 0 AND d.validUntil > CURRENT_TIMESTAMP")
    int decrementUsage(@Param("code") String code);

    /** Mengembalikan satu kuota (seluruh pesanan checkout dibatalkan). */
    @Modifying
    @Query("UPDATE DiscountEntity d SET d.usageLimit = d.usageLimit + 1 WHERE d.promoCode = :code")
    int incrementUsage(@Param("code") String code);
}
