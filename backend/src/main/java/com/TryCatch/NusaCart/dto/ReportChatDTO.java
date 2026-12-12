package com.TryCatch.NusaCart.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Laporan terhadap lawan chat. Pelapor diambil dari user yang login. */
@Data
public class ReportChatDTO {

    @NotNull(message = "Pengguna yang dilaporkan wajib diisi")
    private Integer reportedUserId;

    @NotBlank(message = "Alasan laporan wajib diisi")
    @Size(max = 255, message = "Alasan maksimal 255 karakter")
    private String reason;

    @Size(max = 255, message = "Deskripsi maksimal 255 karakter")
    private String description;
}
