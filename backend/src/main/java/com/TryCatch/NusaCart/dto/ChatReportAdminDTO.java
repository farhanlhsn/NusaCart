package com.TryCatch.NusaCart.dto;

import java.time.LocalDateTime;

import com.TryCatch.NusaCart.enums.ChatReportStatus;

/**
 * Laporan chat untuk halaman admin. {@code createdAt} null untuk laporan lama yang hanya menyimpan jam
 * ({@code legacyTime}). {@code reportedUserReportCount} adalah jumlah seluruh laporan terhadap pengguna itu.
 */
public record ChatReportAdminDTO(Integer reportId, Party reporter, Party reportedUser, String reason,
        String description, LocalDateTime createdAt, String legacyTime, ChatReportStatus status,
        LocalDateTime handledAt, Party handledBy, long reportedUserReportCount) {

    /** Pihak dalam laporan; {@code name}/{@code email} null bila akunnya sudah tidak ada. */
    public record Party(Integer userId, String name, String email) {
    }
}
