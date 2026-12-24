package com.TryCatch.NusaCart.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Satu percakapan user yang login dengan satu lawan bicara (sebagai pembeli maupun seller). */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ConversationDTO {

    private Integer partnerId;

    private String partnerName;

    /** Foto profil lawan bicara (boleh null). */
    private String partnerAvatar;

    /** Toko milik lawan bicara; null bila lawan bicara tidak punya toko (mis. pembeli). */
    private Integer tokoId;

    private String tokoName;

    private String lastMessage;

    /** Waktu pesan terakhir (ISO-8601); null bila pesan terakhir berasal dari data lama tanpa tanggal. */
    private LocalDateTime lastMessageAt;
}
