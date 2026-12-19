package com.TryCatch.NusaCart.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.RefreshTokenEntity;
import com.TryCatch.NusaCart.entity.UserEntity;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Integer> {

    boolean existsByUserAndTokenHash(UserEntity user, String tokenHash);

    /**
     * Baris terbaru milik user: expiredAt menandai waktu rotasi terakhir (rotasi + TTL) dan
     * predecessorMarker menandai token yang ditukar pada rotasi itu.
     */
    Optional<RefreshTokenEntity> findFirstByUserOrderByExpiredAtDesc(UserEntity user);

    /**
     * Rotasi atomik: mengganti hash hanya jika hash lama masih tersimpan, dan mencatat penanda token
     * lama sebagai pendahulu. 0 berarti token itu sudah dirotasi atau dicabut oleh permintaan lain.
     */
    @Modifying(flushAutomatically = true)
    @Query("update RefreshTokenEntity r set r.tokenHash = :newHash, r.expiredAt = :expiredAt, "
            + "r.predecessorMarker = :predecessorMarker where r.user = :user and r.tokenHash = :oldHash")
    int rotate(@Param("user") UserEntity user, @Param("oldHash") String oldHash,
               @Param("newHash") String newHash, @Param("expiredAt") LocalDateTime expiredAt,
               @Param("predecessorMarker") LocalDateTime predecessorMarker);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshTokenEntity r where r.user = :user")
    int deleteByUser(@Param("user") UserEntity user);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshTokenEntity r where r.expiredAt < :now")
    int deleteExpired(@Param("now") LocalDateTime now);
}
