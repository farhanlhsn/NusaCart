package com.TryCatch.NusaCart.repository;

import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.entity.WishlistEntity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface WishlistRepository extends JpaRepository<WishlistEntity, Integer> {

    Optional<WishlistEntity> findByUserId(UserEntity userId);

    @Query("SELECT w FROM WishlistEntity w WHERE w.userId.userId = :userId")
    Optional<WishlistEntity> findByOwnerId(@Param("userId") Integer userId);

    @Query("SELECT COUNT(p) > 0 FROM WishlistEntity w JOIN w.products p "
            + "WHERE w = :wishlist AND p.productId = :productId")
    boolean containsProduct(@Param("wishlist") WishlistEntity wishlist, @Param("productId") Integer productId);

    /** productId dari {@code productIds} yang ada di wishlist user (satu query untuk satu halaman listing). */
    @Query("SELECT p.productId FROM WishlistEntity w JOIN w.products p "
            + "WHERE w.userId.userId = :userId AND p.productId IN :productIds")
    List<Integer> findWishlistedProductIds(@Param("userId") Integer userId,
            @Param("productIds") Collection<Integer> productIds);
}
