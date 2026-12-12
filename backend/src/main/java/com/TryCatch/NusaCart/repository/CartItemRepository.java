package com.TryCatch.NusaCart.repository;

import com.TryCatch.NusaCart.entity.CartEntity;
import com.TryCatch.NusaCart.entity.CartItemEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {

    List<CartItemEntity> findByCart(CartEntity cart);

    List<CartItemEntity> findByCartAndProduct(CartEntity cart, ProductEntity product);

    Optional<CartItemEntity> findFirstByCartAndProductOrderByIdAsc(CartEntity cart, ProductEntity product);

    void deleteByCartAndProduct(CartEntity cart, ProductEntity product);

    /** Semua item di keranjang user, urut waktu ditambahkan. */
    @Query("SELECT i FROM CartItemEntity i WHERE i.cart.user.userId = :userId ORDER BY i.id")
    List<CartItemEntity> findAllOfUser(@Param("userId") Integer userId);

    /** Item hanya jika milik keranjang user tersebut; item user lain dianggap tidak ada. */
    @Query("SELECT i FROM CartItemEntity i WHERE i.id = :id AND i.cart.user.userId = :userId")
    Optional<CartItemEntity> findOwned(@Param("id") Long id, @Param("userId") Integer userId);
}
