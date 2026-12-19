package com.TryCatch.NusaCart.repository;

import com.TryCatch.NusaCart.entity.CartEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CartRepository extends JpaRepository<CartEntity, Long> {

    /** Cart user. Data lama bisa punya lebih dari satu cart per user: yang tertua dipakai. */
    Optional<CartEntity> findFirstByUserOrderByIdAsc(UserEntity user);
}
