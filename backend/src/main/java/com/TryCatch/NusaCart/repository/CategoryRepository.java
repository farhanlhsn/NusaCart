package com.TryCatch.NusaCart.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;

@Repository
public interface CategoryRepository extends JpaRepository<CategoryEntity, Integer> {
    
    // Find category by ID
    Optional<CategoryEntity> findByIdCategory(Integer idCategory);
    
    // Check if category exists by name and toko
    boolean existsByNamaCategoryAndToko(String namaCategory, TokoEntity toko);

    boolean existsByToko(TokoEntity toko);

    /** Kategori semua toko milik seller. */
    Page<CategoryEntity> findByTokoSeller(UserEntity seller, Pageable pageable);

    /** Kategori dengan filter opsional nama (mengandung, tanpa beda huruf besar/kecil) dan toko. */
    @Query("SELECT c FROM CategoryEntity c WHERE "
            + "(:name IS NULL OR LOWER(c.namaCategory) LIKE LOWER(CONCAT('%', :name, '%'))) AND "
            + "(:tokoId IS NULL OR c.toko.idToko = :tokoId)")
    Page<CategoryEntity> search(@Param("name") String name, @Param("tokoId") Integer tokoId, Pageable pageable);
}
