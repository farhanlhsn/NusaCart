package com.TryCatch.NusaCart.service;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.ReviewDTO;
import com.TryCatch.NusaCart.dto.ReviewRequestDTO;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.ReviewEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.ReviewRepository;
import com.TryCatch.NusaCart.security.CurrentUser;

import lombok.RequiredArgsConstructor;

/**
 * Ulasan produk. Hanya pembeli dengan pesanan selesai berisi produk itu yang bisa mengulas, satu ulasan per
 * produk, dan hanya penulisnya yang bisa mengubah atau menghapus.
 */
@Service
@RequiredArgsConstructor
public class ReviewService {

    private static final String DUPLICATE = "Anda sudah memberi ulasan untuk produk ini";

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final UserService userService;

    /** Publik; {@code isMine} terisi untuk user yang login. */
    @Transactional(readOnly = true)
    public List<ReviewDTO> getReviewsByProduct(Integer productId) {
        if (!productRepository.existsById(productId)) {
            throw new NotFoundException("Produk tidak ditemukan");
        }
        Integer viewerId = CurrentUser.id().orElse(null);
        return reviewRepository.findByProductIdWithUser(productId).stream()
                .map(review -> toDTO(review, viewerId))
                .toList();
    }

    @Transactional
    public ReviewDTO createReview(Integer productId, ReviewRequestDTO dto) {
        UserEntity user = userService.getCurrentUser();
        ProductEntity product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Produk tidak ditemukan"));
        if (!orderRepository.hasCompletedPurchase(user.getUserId(), productId)) {
            throw new BusinessRuleException(
                    "Ulasan hanya bisa diberikan setelah pesanan berisi produk ini selesai");
        }
        if (reviewRepository.existsByUserAndProduct(user, product)) {
            throw new ConflictException(DUPLICATE);
        }
        ReviewEntity review = ReviewEntity.builder()
                .user(user)
                .product(product)
                .rating(dto.getRating())
                .comment(dto.getComment().trim())
                .build();
        try {
            review = reviewRepository.saveAndFlush(review);
        } catch (DataIntegrityViolationException e) {
            // Dua permintaan bersamaan: constraint unik (user_id, product_id) menolak yang kedua.
            throw new ConflictException(DUPLICATE);
        }
        return toDTO(review, user.getUserId());
    }

    @Transactional
    public ReviewDTO updateReview(Integer reviewId, ReviewRequestDTO dto) {
        ReviewEntity review = ownReview(reviewId);
        review.editReview(dto.getComment().trim(), dto.getRating());
        return toDTO(review, review.getUser().getUserId());
    }

    @Transactional
    public void deleteReview(Integer reviewId) {
        reviewRepository.delete(ownReview(reviewId));
    }

    /** Ulasan milik user yang login; 404 jika tidak ada, 403 jika milik orang lain. */
    private ReviewEntity ownReview(Integer reviewId) {
        Integer userId = CurrentUser.requireId();
        ReviewEntity review = reviewRepository.findByReviewId(reviewId)
                .orElseThrow(() -> new NotFoundException("Ulasan tidak ditemukan"));
        if (!review.getUser().getUserId().equals(userId)) {
            throw new ForbiddenException("Anda hanya bisa mengubah atau menghapus ulasan milik Anda sendiri");
        }
        return review;
    }

    private static ReviewDTO toDTO(ReviewEntity review, Integer viewerId) {
        UserEntity author = review.getUser();
        return ReviewDTO.builder()
                .reviewId(review.getReviewId())
                .userId(author.getUserId())
                .userName(author.getName())
                .productId(review.getProduct().getProductId())
                .rating(review.getRating())
                .comment(review.getComment())
                .createdAt(review.getCreatedAt())
                .isMine(author.getUserId().equals(viewerId))
                .build();
    }
}
