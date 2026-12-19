package com.TryCatch.NusaCart.service;

import com.TryCatch.NusaCart.dto.ProductResponseDTO;
import com.TryCatch.NusaCart.dto.WishlistResponseDTO;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.entity.WishlistEntity;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.ReviewRepository;
import com.TryCatch.NusaCart.repository.ReviewRepository.RatingSummary;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.repository.WishlistRepository;
import com.TryCatch.NusaCart.security.CurrentUser;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import lombok.RequiredArgsConstructor;

/**
 * Wishlist user yang login. Pembuatan dan perubahan wishlist diserialkan per user lewat kunci baris user
 * (READ COMMITTED agar pengecekan sesudah kunci membaca data terbaru), sehingga tidak ada wishlist atau
 * produk ganda dari request bersamaan.
 */
@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public WishlistResponseDTO getCurrentUserWishlist() {
        Integer userId = CurrentUser.requireId();
        WishlistEntity wishlist = wishlistRepository.findByOwnerId(userId)
                .orElseGet(() -> findOrCreate(lockUser(userId)));
        return toResponse(wishlist);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public WishlistResponseDTO addProductToCurrentUserWishlist(Integer productId) {
        UserEntity user = lockUser(CurrentUser.requireId());
        ProductEntity product = productRepository.findByProductId(productId)
                .orElseThrow(() -> new NotFoundException("Produk tidak ditemukan"));
        WishlistEntity wishlist = findOrCreate(user);
        if (wishlistRepository.containsProduct(wishlist, productId)) {
            throw new ConflictException("Produk sudah ada di wishlist");
        }
        wishlist.addToWishlist(product);
        return toResponse(wishlistRepository.save(wishlist));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public WishlistResponseDTO removeProductFromCurrentUserWishlist(Integer productId) {
        UserEntity user = lockUser(CurrentUser.requireId());
        WishlistEntity wishlist = wishlistRepository.findByUserId(user)
                .filter(found -> wishlistRepository.containsProduct(found, productId))
                .orElseThrow(() -> new NotFoundException("Produk tidak ada di wishlist"));
        wishlist.removeFromWishlist(productId);
        return toResponse(wishlistRepository.save(wishlist));
    }

    /** productId dari {@code productIds} yang ada di wishlist user, dalam satu query. */
    public Set<Integer> wishlistedAmong(Integer userId, Collection<Integer> productIds) {
        if (productIds.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(wishlistRepository.findWishlistedProductIds(userId, productIds));
    }

    private UserEntity lockUser(Integer userId) {
        return userRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new NotFoundException("Pengguna tidak ditemukan"));
    }

    /** Dipanggil setelah baris user dikunci. */
    private WishlistEntity findOrCreate(UserEntity user) {
        return wishlistRepository.findByUserId(user).orElseGet(() -> {
            WishlistEntity wishlist = new WishlistEntity();
            wishlist.setUserId(user);
            return wishlistRepository.save(wishlist);
        });
    }

    private WishlistResponseDTO toResponse(WishlistEntity entity) {
        List<Integer> ids = entity.getProducts().stream().map(ProductEntity::getProductId).toList();
        Map<Integer, RatingSummary> ratings = reviewRepository.ratingSummaries(ids);
        List<ProductResponseDTO> products = entity.getProducts().stream().map(product -> {
            RatingSummary rating = ratings.getOrDefault(product.getProductId(), RatingSummary.NONE);
            ProductResponseDTO.ProductResponseDTOBuilder builder = ProductResponseDTO.builder()
                    .productId(product.getProductId())
                    .productName(product.getProductName())
                    .description(product.getDescription())
                    .price(product.getPrice())
                    .stock(product.getStock())
                    .imageUrls(product.getImageUrls())
                    .generalCategory(product.getGeneralCategory())
                    .isActive(product.getIsActive())
                    .createdAt(product.getCreatedAt())
                    .updatedAt(product.getUpdatedAt())
                    .ratingAvg(rating.average())
                    .ratingCount(rating.count());
            if (product.getToko() != null) {
                builder.idToko(product.getToko().getIdToko()).namaToko(product.getToko().getNamaToko());
            }
            if (product.getCategory() != null) {
                builder.idCategory(product.getCategory().getIdCategory())
                        .categoryName(product.getCategory().getNamaCategory());
            }
            return builder.build();
        }).toList();

        return WishlistResponseDTO.builder()
                .wishlistId(entity.getWishlistId())
                .userId(entity.getUserId().getUserId())
                .products(products)
                .build();
    }
}
