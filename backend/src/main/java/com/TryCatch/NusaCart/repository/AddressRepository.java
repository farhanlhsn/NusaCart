package com.TryCatch.NusaCart.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.UserEntity;

/** Query alamat milik user hanya mengembalikan alamat yang belum dihapus (soft delete). */
@Repository
public interface AddressRepository extends JpaRepository<AddressEntity, Integer> {

    String ACTIVE = "(a.deleted IS NULL OR a.deleted = false)";

    /** Alamat aktif milik user, urut id (alamat terlama dulu). */
    @Query("SELECT a FROM AddressEntity a WHERE a.user = :user AND " + ACTIVE + " ORDER BY a.addressId")
    List<AddressEntity> findActiveByUser(@Param("user") UserEntity user);

    /** Alamat aktif milik user; alamat yang sudah dihapus dianggap tidak ada (juga saat checkout). */
    @Query("SELECT a FROM AddressEntity a WHERE a.addressId = :addressId AND a.user = :user AND " + ACTIVE)
    Optional<AddressEntity> findByAddressIdAndUser(@Param("addressId") Integer addressId,
            @Param("user") UserEntity user);
}
