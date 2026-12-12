package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Body POST /api/user/request-profile-otp. Password saat ini wajib untuk semua jenis perubahan. */
@Data
public class ProfileOTPRequestDTO {

    @NotBlank(message = "Jenis perubahan wajib diisi")
    @Pattern(regexp = "(?i)PHONE|EMAIL|PASSWORD", message = "Jenis perubahan harus PHONE, EMAIL, atau PASSWORD")
    private String changeType;

    @NotBlank(message = "Password saat ini wajib diisi")
    private String currentPassword;

    /** Wajib untuk PHONE; kode dikirim ke nomor ini. */
    private String newPhoneNumber;

    /** Wajib untuk EMAIL; kode dikirim ke nomor yang terdaftar. */
    @Email(message = "Format email tidak valid")
    @Size(max = 64, message = "Email maksimal 64 karakter")
    private String newEmail;
}
