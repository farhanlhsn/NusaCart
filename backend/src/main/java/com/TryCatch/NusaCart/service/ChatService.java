package com.TryCatch.NusaCart.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.BuyerSellerChatDTO;
import com.TryCatch.NusaCart.dto.ConversationDTO;
import com.TryCatch.NusaCart.dto.ReportChatDTO;
import com.TryCatch.NusaCart.entity.BuyerSellerChatEntity;
import com.TryCatch.NusaCart.entity.ReportChatEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.exception.BusinessRuleException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.BuyerSellerChatRepository;
import com.TryCatch.NusaCart.repository.ReportChatRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ChatService implements ChatServiceInterface {

    private static final DateTimeFormatter HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm");

    private final BuyerSellerChatRepository chatRepository;
    private final ReportChatRepository reportChatRepository;
    private final UserRepository userRepository;
    private final TokoRepository tokoRepository;

    @Override
    @Transactional
    public BuyerSellerChatDTO send(Integer senderId, BuyerSellerChatDTO dto) {
        requireOtherUser(senderId, dto.getReceiverId(), "Tidak bisa mengirim pesan ke diri sendiri",
                "Penerima pesan tidak ditemukan");
        BuyerSellerChatEntity entity = new BuyerSellerChatEntity();
        entity.setSenderId(senderId);
        entity.setReceiverId(dto.getReceiverId());
        entity.setMessage(dto.getMessage());
        entity.setCreatedAt(LocalDateTime.now());
        entity.setProductId(dto.getProductId());
        entity.setOrderId(dto.getOrderId());
        return toDTO(chatRepository.save(entity));
    }

    @Override
    @Transactional
    public void report(Integer reporterId, ReportChatDTO dto) {
        requireOtherUser(reporterId, dto.getReportedUserId(), "Tidak bisa melaporkan diri sendiri",
                "Pengguna yang dilaporkan tidak ditemukan");
        reportChatRepository.save(ReportChatEntity.builder()
                .reporterId(reporterId)
                .reportedUserId(dto.getReportedUserId())
                .reason(dto.getReason().trim())
                .description(dto.getDescription())
                .createdAt(LocalDateTime.now())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BuyerSellerChatDTO> getChatsBetween(Integer userId, Integer partnerId) {
        return chatRepository.findConversation(userId, partnerId).stream().map(ChatService::toDTO).toList();
    }

    /**
     * Lawan bicara diambil dari pesan terakhir per pasangan (dikirim maupun diterima). Jumlah query tetap,
     * berapa pun banyaknya percakapan. Lawan bicara yang akunnya sudah tidak ada dilewati.
     */
    @Override
    @Transactional(readOnly = true)
    public List<ConversationDTO> getConversations(Integer userId) {
        Map<Integer, Integer> lastChatIdByPartner = new HashMap<>();
        Stream.concat(chatRepository.lastSentPerPartner(userId).stream(),
                        chatRepository.lastReceivedPerPartner(userId).stream())
                .forEach(row -> lastChatIdByPartner.merge((Integer) row[0], (Integer) row[1], Math::max));
        if (lastChatIdByPartner.isEmpty()) {
            return List.of();
        }

        Map<Integer, BuyerSellerChatEntity> lastChats = chatRepository.findAllById(lastChatIdByPartner.values())
                .stream().collect(Collectors.toMap(BuyerSellerChatEntity::getChatId, Function.identity()));
        Map<Integer, UserEntity> partners = userRepository.findAllById(lastChatIdByPartner.keySet()).stream()
                .collect(Collectors.toMap(UserEntity::getUserId, Function.identity()));
        Map<Integer, TokoEntity> stores = tokoRepository.findBySellerUserIdIn(partners.keySet()).stream()
                .collect(Collectors.toMap(toko -> toko.getSeller().getUserId(), Function.identity(),
                        (first, second) -> first.getIdToko() < second.getIdToko() ? first : second));

        return lastChatIdByPartner.entrySet().stream()
                .filter(entry -> partners.containsKey(entry.getKey()))
                .sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed())
                .map(entry -> {
                    UserEntity partner = partners.get(entry.getKey());
                    TokoEntity toko = stores.get(partner.getUserId());
                    BuyerSellerChatEntity last = lastChats.get(entry.getValue());
                    return ConversationDTO.builder()
                            .partnerId(partner.getUserId())
                            .partnerName(partner.getName())
                            .partnerAvatar(partner.getProfilePicture())
                            .tokoId(toko != null ? toko.getIdToko() : null)
                            .tokoName(toko != null ? toko.getNamaToko() : null)
                            .lastMessage(last.getMessage())
                            .lastMessageAt(last.getCreatedAt())
                            .build();
                })
                .toList();
    }

    private void requireOtherUser(Integer selfId, Integer otherId, String selfMessage, String missingMessage) {
        if (selfId.equals(otherId)) {
            throw new BusinessRuleException(selfMessage);
        }
        if (!userRepository.existsById(otherId)) {
            throw new NotFoundException(missingMessage);
        }
    }

    /** Baris lama tanpa {@code createdAt} memakai jam {@code "HH:mm"} yang tersimpan. */
    private static BuyerSellerChatDTO toDTO(BuyerSellerChatEntity entity) {
        LocalDateTime createdAt = entity.getCreatedAt();
        return BuyerSellerChatDTO.builder()
                .chatId(entity.getChatId())
                .senderId(entity.getSenderId())
                .receiverId(entity.getReceiverId())
                .message(entity.getMessage())
                .createdAt(createdAt)
                .timestamp(createdAt != null ? createdAt.format(HOUR_MINUTE) : entity.getLegacyTimestamp())
                .productId(entity.getProductId())
                .orderId(entity.getOrderId())
                .build();
    }
}
