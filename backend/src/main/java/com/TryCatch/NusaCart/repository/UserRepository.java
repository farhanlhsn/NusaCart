package com.TryCatch.NusaCart.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;

import com.TryCatch.NusaCart.entity.UserEntity;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Integer> {
    // Mencari user berdasarkan email (untuk login dan validasi)
    Optional<UserEntity> findByEmail(String email);

    // Mencari user berdasarkan userId (untuk mendapatkan informasi user)
    Optional<UserEntity> findByUserId(Integer userId);

    // Cek apakah email sudah terdaftar (untuk validasi registrasi)
    boolean existsByEmail(String email);

    // Mencari user berdasarkan nomor telepon
    Optional<UserEntity> findByPhoneNumber(String phoneNumber);
    
    // Cek apakah nomor telepon sudah terdaftar (untuk validasi registrasi)
    boolean existsByPhoneNumber(String phoneNumber);

    /**
     * Membaca user sambil mengunci barisnya sampai transaksi selesai. Dipakai login dan refresh agar
     * reset password atau pencabutan sesi yang berjalan bersamaan menunggu, bukan saling menimpa.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.email = :email")
    Optional<UserEntity> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from UserEntity u where u.userId = :userId")
    Optional<UserEntity> findByUserIdForUpdate(@Param("userId") Integer userId);

    /** Kenaikan atomik di DB; tidak ada kenaikan yang hilang walaupun entity di memori sudah usang. */
    @Modifying(flushAutomatically = true)
    @Query("update UserEntity u set u.tokenVersion = coalesce(u.tokenVersion, 0) + 1 where u.userId = :userId")
    int incrementTokenVersion(@Param("userId") Integer userId);

    @Query("select coalesce(u.tokenVersion, 0) from UserEntity u where u.userId = :userId")
    int findTokenVersion(@Param("userId") Integer userId);

}
