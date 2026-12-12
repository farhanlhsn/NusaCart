package com.TryCatch.NusaCart.entity;

import java.util.Date;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "discount_promotion")
public class DiscountEntity {

    @Id
    @Column(name = "promo_code", nullable = false, unique = true, length = 50)
    @NotBlank
    private String promoCode;

    @Column(length = 255)
    private String description;

    @Column(name = "discount_percentage", nullable = false)
    @Min(value = 0)
    @Max(value = 100)
    private double discountPercentage;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "valid_until", nullable = false)
    @NotNull
    private Date validUntil;

    @Column(name = "usage_limit")
    @Min(value = 0)
    private int usageLimit;

    /** Minimal subtotal seluruh checkout agar promo berlaku. Null = tanpa minimal. */
    @Column(name = "min_purchase")
    private Double minPurchase;

    /** Batas checkout (yang belum batal) per pengguna untuk kode ini. Null = tanpa batas. */
    @Column(name = "per_user_limit")
    private Integer perUserLimit;

    /** Promo dinonaktifkan admin (atau dihapus soft karena sudah dipakai). Null (data lama) = aktif. */
    @Column(name = "active")
    @Builder.Default
    private Boolean active = true;

    /** Null pada baris lama dianggap aktif. */
    public boolean isEnabled() {
        return active == null || active;
    }

    // Promo masih bisa dipakai: aktif, kuota tersisa, dan belum kedaluwarsa.
    public boolean isValid() {
        return isEnabled() && usageLimit > 0 && validUntil.after(new Date());
    }


    // Update discount percentage and optionally reset usage limit and/or validity.
    public void updateDiscount(double newPercentage, int newUsageLimit, Date newValidUntil) {
        this.discountPercentage = newPercentage;
        this.usageLimit = newUsageLimit;
        this.validUntil = newValidUntil;
    }
}
