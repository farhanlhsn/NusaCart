package com.TryCatch.NusaCart.controller;

import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.ChatReportAdminDTO;
import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.enums.ChatReportStatus;
import com.TryCatch.NusaCart.service.ChatReportAdminService;

import lombok.RequiredArgsConstructor;

/** Laporan chat dari pengguna, untuk ditinjau admin. Terbaru dulu. */
@RestController
@RequestMapping("/api/admin/chat-reports")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminChatReportController {

    private final ChatReportAdminService service;

    /** {@code status} kosong berarti semua laporan; {@code page} mulai dari 0. */
    @GetMapping
    public PageResponseDTO<ChatReportAdminDTO> list(@RequestParam(required = false) ChatReportStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(status, Pagination.of(page, size, Sort.by(Sort.Direction.DESC, "reportId")));
    }

    @PutMapping("/{id}/resolve")
    public ChatReportAdminDTO resolve(@PathVariable Integer id) {
        return service.resolve(id);
    }

    @PutMapping("/{id}/reopen")
    public ChatReportAdminDTO reopen(@PathVariable Integer id) {
        return service.reopen(id);
    }
}
