package com.TryCatch.NusaCart.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "report_chat")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReportChatEntity {

    @jakarta.persistence.Id
    @jakarta.persistence.GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Integer reportId;

    @Column(name = "reporter_id")
    private Integer reporterId;

    @Column(name = "reported_user_id")
    private Integer reportedUserId;

    @Column(name = "reason")
    private String reason;

    @Column(name = "description")
    private String description;

    /** Jam laporan versi lama ({@code "HH:mm"}); baris baru memakai {@link #createdAt}. */
    @Column(name = "timestamp")
    private String timestamp;

    /** Waktu laporan; null untuk baris lama. */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /** Waktu admin menandai laporan selesai; null berarti laporan masih terbuka. */
    @Column(name = "handled_at")
    private LocalDateTime handledAt;

    /** Admin yang menandai laporan selesai; null selama laporan terbuka. */
    @Column(name = "handled_by")
    private Integer handledBy;
}
