package com.TryCatch.NusaCart.dto;

import java.util.List;

import com.TryCatch.NusaCart.enums.GeneralCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductCreateDTO {
    
    @NotBlank(message = "Nama produk tidak boleh kosong")
    @Size(max = 255, message = "Nama produk maksimal 255 karakter")
    private String productName;
    
    private String description;
    
    @NotNull(message = "Harga produk tidak boleh kosong")
    @Positive(message = "Harga produk harus lebih dari 0")
    private Double price;
    
    @NotNull(message = "Stok produk tidak boleh kosong")
    @PositiveOrZero(message = "Stok produk tidak boleh negatif")
    private Integer stock;
    
    @NotNull(message = "ID toko tidak boleh kosong")
    private Integer idToko;
    
    /** Diisi controller dari file yang diunggah pada request multipart. */
    @NotEmpty(message = "Produk harus memiliki minimal 1 foto")
    private List<String> imageUrls;
    
    private Integer idCategory;
    
    @NotNull(message = "Kategori umum tidak boleh kosong")
    private GeneralCategory generalCategory;
    
    @Builder.Default
    private Boolean isActive = true;
}
