package com.TryCatch.NusaCart.service;

import java.util.List;

import com.TryCatch.NusaCart.dto.BuyerSellerChatDTO;
import com.TryCatch.NusaCart.dto.ConversationDTO;
import com.TryCatch.NusaCart.dto.ReportChatDTO;

public interface ChatServiceInterface {

    /** Penerima harus ada dan bukan pengirim sendiri. */
    BuyerSellerChatDTO send(Integer senderId, BuyerSellerChatDTO dto);

    /** Yang dilaporkan harus ada dan bukan pelapor sendiri. */
    void report(Integer reporterId, ReportChatDTO dto);

    /** Riwayat pesan dua user, terlama dulu. */
    List<BuyerSellerChatDTO> getChatsBetween(Integer userId, Integer partnerId);

    /** Percakapan user (sebagai pembeli maupun seller), terbaru dulu. */
    List<ConversationDTO> getConversations(Integer userId);
}
