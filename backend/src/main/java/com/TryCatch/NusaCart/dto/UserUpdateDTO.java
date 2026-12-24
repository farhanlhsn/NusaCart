package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Body PUT /api/user/update_profile: hanya nama. Email, nomor HP, dan password diubah lewat
 * request-profile-otp/verify-profile-otp; field lain di body diabaikan.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateDTO {

    @NotBlank(message = "Nama tidak boleh kosong")
    @Size(max = 255, message = "Nama maksimal 255 karakter")
    private String name;
}
