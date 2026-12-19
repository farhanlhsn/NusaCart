package com.TryCatch.NusaCart.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.BuyerSellerChatDTO;
import com.TryCatch.NusaCart.dto.ConversationDTO;
import com.TryCatch.NusaCart.dto.ReportChatDTO;
import com.TryCatch.NusaCart.security.CurrentUser;
import com.TryCatch.NusaCart.service.ChatServiceInterface;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Chat pembeli–seller untuk user yang login. */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatServiceInterface chatService;

    /** Isi 1..2000 karakter; penerima harus ada (404) dan bukan diri sendiri (422). */
    @PostMapping("/send")
    public BuyerSellerChatDTO sendBuyerSellerChat(@Valid @RequestBody BuyerSellerChatDTO dto) {
        return chatService.send(CurrentUser.requireId(), dto);
    }

    @PostMapping("/report")
    public Map<String, String> reportChat(@Valid @RequestBody ReportChatDTO dto) {
        chatService.report(CurrentUser.requireId(), dto);
        return Map.of("message", "Laporan berhasil dikirim");
    }

    /** Riwayat dengan satu lawan bicara, terlama dulu; setiap item punya {@code createdAt} (null untuk data lama). */
    @GetMapping("/history")
    public List<BuyerSellerChatDTO> getChatHistory(@RequestParam Integer receiverId) {
        return chatService.getChatsBetween(CurrentUser.requireId(), receiverId);
    }

    /** Daftar percakapan user, terbaru dulu. */
    @GetMapping("/conversations")
    public List<ConversationDTO> getConversations() {
        return chatService.getConversations(CurrentUser.requireId());
    }
}
