package com.TryCatch.NusaCart.dto;

import com.TryCatch.NusaCart.enums.OrderStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body {@code POST /api/tracking/{orderId}}: catatan seller untuk status pesanan saat ini. */
@Data
public class TrackingCreateDTO {

    @NotNull(message = "Status wajib diisi")
    private OrderStatus status;

    /** Panjang kolom {@code tracking.description} (VARCHAR 255). */
    @NotBlank(message = "Keterangan wajib diisi")
    @Size(max = 255, message = "Keterangan maksimal 255 karakter")
    private String description;
}
