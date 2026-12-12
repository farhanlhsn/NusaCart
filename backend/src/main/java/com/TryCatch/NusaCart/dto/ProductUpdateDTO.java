package com.TryCatch.NusaCart.dto;

import java.util.List;

import com.TryCatch.NusaCart.enums.GeneralCategory;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Field null berarti tidak diubah. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductUpdateDTO {
    
    @Pattern(regexp = "(?s).*\\S.*", message = "Nama produk tidak boleh kosong")
    @Size(max = 255, message = "Nama produk maksimal 255 karakter")
    private String productName;
    
    private String description;
    
    @Positive(message = "Harga produk harus lebih dari 0")
    private Double price;
    
    @PositiveOrZero(message = "Stok produk tidak boleh negatif")
    private Integer stock;

    /**
     * Stok yang ditampilkan saat formulir dibuka. Stok hanya ditulis bila {@code stock} berbeda dari nilai ini, dan
     * ditolak 409 bila stok di DB sudah berubah sejak itu (checkout/pembatalan). Null: dibandingkan dengan stok saat ini.
     */
    @PositiveOrZero(message = "Stok awal tidak boleh negatif")
    private Integer originalStock;
    
    private List<String> imageUrls;
    
    private List<String> existingImageUrls;
    
    private Integer idCategory;
    
    private GeneralCategory generalCategory;
    
    private Boolean isActive;
}
