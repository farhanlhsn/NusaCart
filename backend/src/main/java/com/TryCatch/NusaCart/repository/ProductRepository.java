package com.TryCatch.NusaCart.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;

@Repository
public interface ProductRepository extends JpaRepository<ProductEntity, Integer> {
    
    Optional<ProductEntity> findByProductId(Integer productId);

    @Query("select count(p) > 0 from ProductEntity p join p.imageUrls u where u = :url")
    boolean existsByImageUrl(@Param("url") String url);

    /**
     * Mengurangi stok secara atomik. Mengembalikan 0 jika stok kurang atau produk nonaktif;
     * baris dikunci sampai transaksi selesai sehingga checkout bersamaan tidak bisa oversell.
     * Catatan: ProductEntity yang sudah dimuat di transaksi yang sama tidak ikut diperbarui, jadi jangan
     * {@code save()} entity itu sesudahnya (stok lama akan menimpa hasil update ini).
     */
    @Modifying
    @Query("UPDATE ProductEntity p SET p.stock = p.stock - :qty "
            + "WHERE p.productId = :id AND p.stock >= :qty AND p.isActive = true")
    int decrementStock(@Param("id") Integer id, @Param("qty") int qty);

    /**
     * Mengganti stok dari formulir seller hanya jika stok di DB masih {@code expected} (nilai saat formulir dibuka).
     * Mengembalikan 0 jika stok sudah berubah (mis. checkout) sejak itu.
     */
    @Modifying
    @Query("UPDATE ProductEntity p SET p.stock = :stock WHERE p.productId = :id AND p.stock = :expected")
    int replaceStock(@Param("id") Integer id, @Param("expected") int expected, @Param("stock") int stock);

    /** Mengembalikan stok (pembatalan pesanan), termasuk untuk produk yang sudah nonaktif. */
    @Modifying
    @Query("UPDATE ProductEntity p SET p.stock = p.stock + :qty WHERE p.productId = :id")
    int incrementStock(@Param("id") Integer id, @Param("qty") int qty);
    
    boolean existsByProductNameAndToko(String productName, TokoEntity toko);

    boolean existsByToko(TokoEntity toko);

    /** Produk aktif di kategori ini; produk nonaktif (termasuk hapus soft) tidak menghalangi penghapusan kategori. */
    long countByCategoryAndIsActiveTrue(CategoryEntity category);

    /** Melepas kategori dari produk nonaktif sebelum kategori dihapus (FK products.id_category). */
    @Modifying
    @Query("UPDATE ProductEntity p SET p.category = NULL WHERE p.category = :category AND p.isActive = false")
    int detachInactiveFromCategory(@Param("category") CategoryEntity category);

    /**
     * Listing produk dengan filter opsional (null = tidak difilter), pagination dan urutan di DB.
     * {@code activeOnly=false} hanya dipakai untuk produk milik seller sendiri ({@code sellerId}).
     */
    @Query("SELECT p FROM ProductEntity p WHERE "
            + "(:categoryId IS NULL OR p.category.idCategory = :categoryId) AND "
            + "(:tokoId IS NULL OR p.toko.idToko = :tokoId) AND "
            + "(:sellerId IS NULL OR p.toko.seller.userId = :sellerId) AND "
            + "(:minPrice IS NULL OR p.price >= :minPrice) AND "
            + "(:maxPrice IS NULL OR p.price <= :maxPrice) AND "
            + "(:minStock IS NULL OR p.stock >= :minStock) AND "
            + "(:productName IS NULL OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :productName, '%'))) AND "
            + "(:generalCategory IS NULL OR p.generalCategory = :generalCategory) AND "
            + "(:activeOnly = false OR p.isActive = true)")
    Page<ProductEntity> findProductsWithFilters(
            @Param("categoryId") Integer categoryId,
            @Param("tokoId") Integer tokoId,
            @Param("sellerId") Integer sellerId,
            @Param("minPrice") Double minPrice,
            @Param("maxPrice") Double maxPrice,
            @Param("minStock") Integer minStock,
            @Param("productName") String productName,
            @Param("generalCategory") GeneralCategory generalCategory,
            @Param("activeOnly") boolean activeOnly,
            Pageable pageable);
}