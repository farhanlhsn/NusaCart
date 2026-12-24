package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body opsional {@code PUT /api/orders/{id}/cancel}. */
@Data
public class OrderCancelDTO {

    @Size(max = 500, message = "Alasan pembatalan maksimal 500 karakter")
    private String reason;
}
