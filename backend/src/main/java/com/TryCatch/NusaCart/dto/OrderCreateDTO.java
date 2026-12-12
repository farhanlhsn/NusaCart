package com.TryCatch.NusaCart.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body {@code POST /api/orders}. Harga dan total selalu dihitung server dari data produk. */
@Data
public class OrderCreateDTO {

    @NotNull(message = "Alamat pengiriman wajib dipilih")
    private Integer addressId;

    @NotNull(message = "Metode pembayaran wajib dipilih")
    private Integer paymentMethodId;

    @Size(max = 50, message = "Kode promo terlalu panjang")
    private String promoCode;

    @NotEmpty(message = "Pesanan harus berisi minimal satu produk")
    @Size(max = 100, message = "Maksimal 100 baris produk per checkout")
    private List<@NotNull(message = "Baris produk tidak boleh kosong") @Valid OrderItemDTO> items;
}
