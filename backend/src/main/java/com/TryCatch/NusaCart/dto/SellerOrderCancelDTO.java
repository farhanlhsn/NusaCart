package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body {@code PUT /api/seller/orders/{id}/cancel}: seller wajib memberi alasan kepada pembeli. */
@Data
public class SellerOrderCancelDTO {

    @NotBlank(message = "Alasan pembatalan wajib diisi")
    @Size(max = 500, message = "Alasan pembatalan maksimal 500 karakter")
    private String reason;
}
