package com.TryCatch.NusaCart.dto;

import lombok.Data;

/**
 * Satu item keranjang ({@code GET /api/cart} mengembalikan array item ini, urut waktu ditambahkan):
 * <pre>
 * {id, cartItemId, productId, productName, price, quantity, stock, isActive, imageUrl,
 *  storeId, storeName, storeLocation}
 * </pre>
 * {@code id} dan {@code cartItemId} sama (ID item untuk {@code PUT/DELETE /api/cart/{id}}); {@code id} dipertahankan
 * untuk frontend lama. {@code price} harga satuan saat ini, {@code stock} stok saat ini, {@code isActive} false jika
 * produk sudah dinonaktifkan/dihapus seller (tidak bisa di-checkout). {@code imageUrl} gambar pertama, null jika
 * produk tanpa gambar. {@code storeLocation} bagian kota dari alamat toko.
 */
@Data
public class CartResponseDTO {
    private Long id;
    private Long cartItemId;
    private Integer productId;
    private String productName;
    private Integer quantity;
    private Double price;
    private Integer stock;
    private Boolean isActive;
    private String imageUrl;
    
    // Store information
    private Integer storeId;
    private String storeName;
    private String storeLocation;
}
