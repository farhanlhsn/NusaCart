package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResetPasswordDTO {
    @NotBlank(message = "Token reset tidak boleh kosong")
    private String resetToken;

    // Aturan sama dengan password pada UserRegisterDTO.
    @NotBlank(message = "Password tidak boleh kosong")
    // Maksimal 72: BCrypt mengabaikan byte setelahnya.
    @Size(min = 8, max = 72, message = "Password minimal 8 dan maksimal 72 karakter")
    private String newPassword;
}
