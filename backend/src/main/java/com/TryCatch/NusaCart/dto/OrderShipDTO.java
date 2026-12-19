package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body {@code PUT /api/seller/orders/{id}/ship}. Panjang maksimal mengikuti kolom pesanan. */
@Data
public class OrderShipDTO {

    @NotBlank(message = "Kurir wajib diisi")
    @Size(max = 100, message = "Kurir maksimal 100 karakter")
    private String courier;

    @NotBlank(message = "Nomor resi wajib diisi")
    @Size(max = 100, message = "Nomor resi maksimal 100 karakter")
    private String trackingNumber;
}
