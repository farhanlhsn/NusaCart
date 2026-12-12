package com.TryCatch.NusaCart.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;

@Repository
public interface TokoRepository extends JpaRepository<TokoEntity, Integer> {

    boolean existsByProfilePictureToko(String profilePictureToko);

    // Find store by ID
    Optional<TokoEntity> findByIdToko(Integer idToko);
    
    // Find stores by seller
    List<TokoEntity> findBySeller(UserEntity seller);

    /** Toko milik beberapa seller sekaligus (mis. lawan bicara di daftar percakapan chat). */
    List<TokoEntity> findBySellerUserIdIn(Collection<Integer> sellerIds);

    /** Satu seller hanya boleh punya satu toko. */
    boolean existsBySeller(UserEntity seller);
    
    // Find store by name (for search functionality)
    Page<TokoEntity> findByNamaTokoContainingIgnoreCase(String namaToko, Pageable pageable);
    
    // Check if store name exists
    boolean existsByNamaToko(String namaToko);
    
    // Check if email is already used
    boolean existsByEmailToko(String emailToko);
}
