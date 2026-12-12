package com.TryCatch.NusaCart.dto;

import java.time.LocalDateTime;

import com.TryCatch.NusaCart.entity.ChatEntity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Pesan chat. Pada permintaan kirim hanya {@code receiverId}, {@code message}, {@code productId}, {@code orderId} dipakai. */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BuyerSellerChatDTO {

    private Integer chatId;

    /** Diisi server dari user yang login. */
    private Integer senderId;

    @NotNull(message = "Penerima wajib diisi")
    private Integer receiverId;

    @NotBlank(message = "Pesan tidak boleh kosong")
    @Size(max = ChatEntity.MAX_MESSAGE_LENGTH, message = "Pesan maksimal 2000 karakter")
    private String message;

    /** Jam kirim {@code "HH:mm"} (kompatibilitas); baris lama hanya punya nilai ini. */
    private String timestamp;

    /** Waktu kirim (ISO-8601, waktu lokal server); null untuk pesan lama. */
    private LocalDateTime createdAt;

    private Integer productId;

    private Integer orderId;
}
