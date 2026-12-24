package com.TryCatch.NusaCart.repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.TryCatch.NusaCart.entity.ReviewEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;

@Repository
public interface ReviewRepository extends JpaRepository<ReviewEntity, Integer> {
    
    // Cari review berdasarkan ID
    Optional<ReviewEntity> findByReviewId(Integer reviewId);
    
    // Cari semua review dari seorang user
    List<ReviewEntity> findByUser(UserEntity user);

    /** Ulasan satu produk beserta penulisnya (tanpa N+1), terbaru dulu. */
    @Query("SELECT r FROM ReviewEntity r JOIN FETCH r.user WHERE r.product.productId = :productId"
            + " ORDER BY r.createdAt DESC, r.reviewId DESC")
    List<ReviewEntity> findByProductIdWithUser(@Param("productId") Integer productId);

    // Cek apakah user sudah pernah review produk ini
    boolean existsByUserAndProduct(UserEntity user, ProductEntity product);

    /** Satu baris per produk yang punya ulasan: {@code [productId, rata-rata rating, jumlah ulasan]}. */
    @Query("SELECT r.product.productId, AVG(r.rating), COUNT(r) FROM ReviewEntity r "
            + "WHERE r.product.productId IN :productIds GROUP BY r.product.productId")
    List<Object[]> ratingStatsFor(@Param("productIds") Collection<Integer> productIds);

    /** {@link #ratingStatsFor} per productId; produk tanpa ulasan tidak ada di map (pakai {@link RatingSummary#NONE}). */
    default Map<Integer, RatingSummary> ratingSummaries(Collection<Integer> productIds) {
        Map<Integer, RatingSummary> summaries = new HashMap<>();
        if (productIds.isEmpty()) {
            return summaries;
        }
        for (Object[] row : ratingStatsFor(productIds)) {
            summaries.put((Integer) row[0],
                    new RatingSummary(((Number) row[1]).doubleValue(), ((Number) row[2]).longValue()));
        }
        return summaries;
    }

    /** Rata-rata rating ({@code null} jika belum ada ulasan) dan jumlah ulasan satu produk. */
    record RatingSummary(Double average, long count) {
        public static final RatingSummary NONE = new RatingSummary(null, 0);
    }
}
