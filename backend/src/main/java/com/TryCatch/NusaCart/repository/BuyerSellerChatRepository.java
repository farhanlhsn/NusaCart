package com.TryCatch.NusaCart.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.TryCatch.NusaCart.entity.BuyerSellerChatEntity;

/**
 * Urutan pesan memakai {@code chatId}: kolom IDENTITY bertambah sesuai urutan kirim, termasuk baris lama yang
 * tidak punya {@code createdAt}.
 */
public interface BuyerSellerChatRepository extends JpaRepository<BuyerSellerChatEntity, Integer> {

    /** Semua pesan antara dua user, terlama dulu. */
    @Query("SELECT c FROM BuyerSellerChatEntity c WHERE (c.senderId = :userId AND c.receiverId = :partnerId)"
            + " OR (c.senderId = :partnerId AND c.receiverId = :userId) ORDER BY c.chatId ASC")
    List<BuyerSellerChatEntity> findConversation(@Param("userId") Integer userId,
            @Param("partnerId") Integer partnerId);

    /** Pesan terakhir yang dikirim user ke setiap lawan bicara: {@code [partnerId, chatId]}. */
    @Query("SELECT c.receiverId, MAX(c.chatId) FROM BuyerSellerChatEntity c"
            + " WHERE c.senderId = :userId AND c.receiverId <> :userId GROUP BY c.receiverId")
    List<Object[]> lastSentPerPartner(@Param("userId") Integer userId);

    /** Pesan terakhir yang diterima user dari setiap lawan bicara: {@code [partnerId, chatId]}. */
    @Query("SELECT c.senderId, MAX(c.chatId) FROM BuyerSellerChatEntity c"
            + " WHERE c.receiverId = :userId AND c.senderId <> :userId GROUP BY c.senderId")
    List<Object[]> lastReceivedPerPartner(@Param("userId") Integer userId);
}
