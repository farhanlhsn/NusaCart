package com.TryCatch.NusaCart.dto;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonInclude;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * Promo untuk API promo dan ringkasan di respons pesanan. Field yang tidak relevan bernilai null dan
 * tidak diserialisasi (mis. {@code usageLimit}/{@code valid} di dalam pesanan).
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DiscountDTO {
    @NotBlank(message = "Kode promo wajib diisi")
    private String promoCode;
    private String description;
    @Min(value = 1, message = "Persentase diskon minimal 1")
    @Max(value = 100, message = "Persentase diskon maksimal 100")
    private double discountPercentage;
    @NotNull(message = "Tanggal berakhir wajib diisi")
    private Date validUntil;
    @NotNull(message = "Batas penggunaan wajib diisi")
    @Min(value = 0, message = "Batas penggunaan tidak boleh negatif")
    private Integer usageLimit;
    /**
     * Hanya di request ubah promo: kuota yang ditampilkan saat formulir dibuka. Kuota hanya ditulis bila
     * {@code usageLimit} berbeda dari nilai ini, dan ditolak 409 bila kuota di DB sudah berubah sejak itu.
     */
    @Min(value = 0, message = "Batas penggunaan awal tidak boleh negatif")
    private Integer originalUsageLimit;
    @Min(value = 0, message = "Minimal belanja tidak boleh negatif")
    private Double minPurchase;
    @Min(value = 1, message = "Batas per pengguna minimal 1")
    private Integer perUserLimit;
    /** Null saat request berarti aktif. */
    private Boolean active;
    /** Hasil isValid(); hanya diisi oleh API promo. */
    private Boolean valid;
}
