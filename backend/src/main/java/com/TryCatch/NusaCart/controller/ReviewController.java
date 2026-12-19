package com.TryCatch.NusaCart.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.ReviewDTO;
import com.TryCatch.NusaCart.dto.ReviewRequestDTO;
import com.TryCatch.NusaCart.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** GET publik; buat/ubah/hapus wajib login (lihat {@code SecurityConfig}). */
@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    /** Ulasan suatu produk, terbaru dulu. */
    @GetMapping("/product/{productId}")
    public List<ReviewDTO> getReviewsByProduct(@PathVariable Integer productId) {
        return reviewService.getReviewsByProduct(productId);
    }

    /** 422 jika belum ada pesanan selesai berisi produk ini, 409 jika sudah pernah mengulas. */
    @PostMapping("/product/{productId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDTO createReviewByProduct(@PathVariable Integer productId, @Valid @RequestBody ReviewRequestDTO dto) {
        return reviewService.createReview(productId, dto);
    }

    /** Hanya penulis ulasan (403 untuk user lain). */
    @PutMapping("/{reviewId}")
    public ReviewDTO updateReview(@PathVariable Integer reviewId, @Valid @RequestBody ReviewRequestDTO dto) {
        return reviewService.updateReview(reviewId, dto);
    }

    /** Hanya penulis ulasan (403 untuk user lain). */
    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReview(@PathVariable Integer reviewId) {
        reviewService.deleteReview(reviewId);
    }
}
