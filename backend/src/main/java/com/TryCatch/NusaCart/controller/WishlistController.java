package com.TryCatch.NusaCart.controller;

import com.TryCatch.NusaCart.dto.WishlistResponseDTO;
import com.TryCatch.NusaCart.service.WishlistService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Wishlist user yang login: {@code {status:"success", message, data:{wishlistId, userId, products}}}.
 * Error memakai format umum (404 produk/item tidak ada, 409 produk sudah ada di wishlist).
 */
@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlistService;

    @GetMapping
    public WishlistResponseDTO getCurrentUserWishlist() {
        return new WishlistResponseDTO("Berhasil mengambil data wishlist", wishlistService.getCurrentUserWishlist());
    }

    @PostMapping("/{productId}")
    public ResponseEntity<WishlistResponseDTO> addProduct(@PathVariable Integer productId) {
        WishlistResponseDTO wishlist = wishlistService.addProductToCurrentUserWishlist(productId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new WishlistResponseDTO("Produk berhasil ditambahkan ke wishlist", wishlist));
    }

    @DeleteMapping("/{productId}")
    public WishlistResponseDTO removeProduct(@PathVariable Integer productId) {
        return new WishlistResponseDTO("Produk berhasil dihapus dari wishlist",
                wishlistService.removeProductFromCurrentUserWishlist(productId));
    }
}
