package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserRegisterDTO {
    // Batas panjang = panjang kolom DB; diperiksa sebelum OTP dikirim agar penyimpanan sesudah OTP tidak gagal.
    @NotBlank(message = "Nama tidak boleh kosong")
    @Size(max = 255, message = "Nama maksimal 255 karakter")
    private String name;

    @NotBlank(message = "Email tidak boleh kosong")
    @Email(message = "Format email tidak valid")
    @Size(max = 64, message = "Email maksimal 64 karakter")
    private String email;

    @NotBlank(message = "Password tidak boleh kosong")
    // Maksimal 72: BCrypt mengabaikan byte setelahnya.
    @Size(min = 8, max = 72, message = "Password minimal 8 dan maksimal 72 karakter")
    private String password;

    @NotBlank(message = "Nomor telepon tidak boleh kosong")
    @Pattern(
        regexp = "^(\\+?62|0)8[1-9]\\d{7,10}$", 
        message = "Format nomor telepon tidak valid. Gunakan format: 08xxxxxxxxx atau 62xxxxxxxxx"
    )
    private String phoneNumber;
}
