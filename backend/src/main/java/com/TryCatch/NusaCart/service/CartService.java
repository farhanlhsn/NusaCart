package com.TryCatch.NusaCart.service;

import com.TryCatch.NusaCart.dto.CartCreateDTO;
import com.TryCatch.NusaCart.dto.CartResponseDTO;
import com.TryCatch.NusaCart.entity.*;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.CartItemRepository;
import com.TryCatch.NusaCart.repository.CartRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.security.CurrentUser;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Keranjang user yang login. Setiap perubahan mengunci baris user lebih dulu (READ COMMITTED, sehingga
 * pembacaan sesudah kunci melihat data terbaru): request bersamaan dari user yang sama berjalan satu per satu,
 * jadi hanya ada satu cart dan satu item per produk, dan penjumlahan quantity tidak hilang.
 * Item milik user lain diperlakukan sebagai tidak ada (404).
 */
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<CartResponseDTO> getUserCart() {
        return cartItemRepository.findAllOfUser(CurrentUser.requireId()).stream()
                .map(CartService::toResponse)
                .toList();
    }

    /** Menambah produk aktif; jika produk sudah ada di keranjang, jumlahnya digabung (maksimal stok). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void addToCart(CartCreateDTO dto) {
        UserEntity user = lockCurrentUser();
        ProductEntity product = productRepository.findByProductId(dto.getProductId())
                .orElseThrow(() -> new NotFoundException("Produk tidak ditemukan"));
        requireAvailable(product);

        CartEntity cart = cartRepository.findFirstByUserOrderByIdAsc(user)
                .orElseGet(() -> cartRepository.save(new CartEntity(user)));
        CartItemEntity item = cartItemRepository.findFirstByCartAndProductOrderByIdAsc(cart, product)
                .orElse(null);
        long quantity = (item == null ? 0L : item.getQuantity()) + dto.getQuantity();
        requireStock(product, quantity);

        if (item == null) {
            item = new CartItemEntity();
            item.setCart(cart);
            item.setProduct(product);
        }
        item.setQuantity((int) quantity);
        cartItemRepository.save(item);
    }

    /** Mengganti jumlah item (1..stok). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateCartItemQuantity(Long itemId, Integer quantity) {
        if (quantity == null || quantity < 1) {
            throw new IllegalArgumentException("Jumlah minimal 1");
        }
        UserEntity user = lockCurrentUser();
        CartItemEntity item = ownedItem(itemId, user);
        requireAvailable(item.getProduct());
        requireStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void removeCartItem(Long itemId) {
        UserEntity user = lockCurrentUser();
        cartItemRepository.delete(ownedItem(itemId, user));
    }

    // ---------------------------------------------------------------- helpers

    private UserEntity lockCurrentUser() {
        return userRepository.findByUserIdForUpdate(CurrentUser.requireId())
                .orElseThrow(() -> new NotFoundException("Pengguna tidak ditemukan"));
    }

    private CartItemEntity ownedItem(Long itemId, UserEntity user) {
        return cartItemRepository.findOwned(itemId, user.getUserId())
                .orElseThrow(() -> new NotFoundException("Item keranjang tidak ditemukan"));
    }

    private static void requireAvailable(ProductEntity product) {
        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new BusinessRuleException("Produk tidak tersedia");
        }
    }

    private static void requireStock(ProductEntity product, long quantity) {
        if (quantity > product.getStock()) {
            throw new BusinessRuleException("Stok tidak mencukupi. Stok tersedia: " + product.getStock());
        }
    }

    private static CartResponseDTO toResponse(CartItemEntity item) {
        ProductEntity product = item.getProduct();
        TokoEntity toko = product.getToko();
        List<String> images = product.getImageUrls();

        CartResponseDTO dto = new CartResponseDTO();
        dto.setId(item.getId());
        dto.setCartItemId(item.getId());
        dto.setProductId(product.getProductId());
        dto.setProductName(product.getProductName());
        dto.setQuantity(item.getQuantity());
        dto.setPrice(product.getPrice());
        dto.setStock(product.getStock());
        dto.setIsActive(product.getIsActive());
        dto.setImageUrl(images == null || images.isEmpty() ? null : images.get(0));
        dto.setStoreId(toko.getIdToko());
        dto.setStoreName(toko.getNamaToko());
        dto.setStoreLocation(cityOf(toko.getAlamatToko()));
        return dto;
    }

    /** Bagian kedua alamat "jalan, kota, provinsi"; seluruh alamat jika tidak berformat begitu. */
    private static String cityOf(String address) {
        if (address == null) {
            return null;
        }
        String[] parts = address.split(",");
        return parts.length > 1 ? parts[1].trim() : address.trim();
    }
}
