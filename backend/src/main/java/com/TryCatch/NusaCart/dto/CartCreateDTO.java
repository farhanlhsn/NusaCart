package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** Batas atas jumlah adalah stok produk; dicek di service. */
@Data
public class CartCreateDTO {

    @NotNull(message = "Produk wajib dipilih")
    private Integer productId;

    @NotNull(message = "Jumlah wajib diisi")
    @Min(value = 1, message = "Jumlah minimal 1")
    private Integer quantity;
}
