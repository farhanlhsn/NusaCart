package com.TryCatch.NusaCart.dto;

import lombok.Data;

@Data
public class OrderItemResponseDTO {
    private Integer productId;
    private String productName;
    private Integer quantity;
    /** Harga satuan saat dibeli. */
    private Double unitPrice;
    /** {@code unitPrice × quantity}. */
    private Double subtotal;
    /** Alias {@link #unitPrice} untuk kompatibilitas klien lama. */
    private Double price;
    private Integer storeId;
    private String storeName;
    private String imageUrl;
}
