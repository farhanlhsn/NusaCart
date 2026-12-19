package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderItemDTO {

    @NotNull(message = "Produk wajib diisi")
    private Integer productId;

    @NotNull(message = "Jumlah wajib diisi")
    @Min(value = 1, message = "Jumlah minimal 1")
    private Integer quantity;
}
