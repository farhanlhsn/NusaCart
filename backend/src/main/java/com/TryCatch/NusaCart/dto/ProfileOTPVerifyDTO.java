package com.TryCatch.NusaCart.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body POST /api/user/verify-profile-otp. {@code updateData} hanya dipakai (dan wajib) untuk PASSWORD. */
@Data
public class ProfileOTPVerifyDTO {

    // String, bukan angka: kode berawalan nol harus tetap utuh.
    @NotBlank(message = "Kode verifikasi wajib diisi")
    @Pattern(regexp = "\\d{6}", message = "Kode verifikasi harus 6 digit angka")
    private String verificationCode;

    @NotBlank(message = "Jenis perubahan wajib diisi")
    @Pattern(regexp = "(?i)PHONE|EMAIL|PASSWORD", message = "Jenis perubahan harus PHONE, EMAIL, atau PASSWORD")
    private String changeType;

    @Valid
    private UpdateData updateData;

    @Data
    public static class UpdateData {
        @Size(min = 8, max = 72, message = "Password minimal 8 dan maksimal 72 karakter")
        private String newPassword;

        private String confirmPassword;
    }
}
