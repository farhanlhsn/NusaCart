package com.TryCatch.NusaCart.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.ChatReportAdminDTO;
import com.TryCatch.NusaCart.dto.ChatReportAdminDTO.Party;
import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.entity.ReportChatEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.ChatReportStatus;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.ReportChatRepository;
import com.TryCatch.NusaCart.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Daftar dan penanganan laporan chat oleh admin. Isi percakapan tidak dibuka di sini. */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatReportAdminService {

    private final ReportChatRepository reportRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    /** {@code status} null berarti semua laporan. Jumlah query tetap, berapa pun ukuran halamannya. */
    @Transactional(readOnly = true)
    public PageResponseDTO<ChatReportAdminDTO> list(ChatReportStatus status, Pageable pageable) {
        Page<ReportChatEntity> page;
        if (status == ChatReportStatus.OPEN) {
            page = reportRepository.findByHandledAtIsNull(pageable);
        } else if (status == ChatReportStatus.RESOLVED) {
            page = reportRepository.findByHandledAtIsNotNull(pageable);
        } else {
            page = reportRepository.findAll(pageable);
        }

        Set<Integer> userIds = new HashSet<>();
        Set<Integer> reportedIds = new HashSet<>();
        for (ReportChatEntity report : page.getContent()) {
            userIds.add(report.getReporterId());
            userIds.add(report.getReportedUserId());
            userIds.add(report.getHandledBy());
            reportedIds.add(report.getReportedUserId());
        }
        userIds.remove(null);
        reportedIds.remove(null);

        Map<Integer, UserEntity> users = new HashMap<>();
        userRepository.findAllById(userIds).forEach(user -> users.put(user.getUserId(), user));
        Map<Integer, Long> counts = new HashMap<>();
        if (!reportedIds.isEmpty()) {
            reportRepository.countByReportedUserIds(reportedIds)
                    .forEach(row -> counts.put((Integer) row[0], (Long) row[1]));
        }
        return PageResponseDTO.of(page.map(report -> toDto(report, users, counts)));
    }

    @Transactional
    public ChatReportAdminDTO resolve(Integer reportId) {
        ReportChatEntity report = find(reportId);
        if (report.getHandledAt() == null) {
            Integer adminId = userService.getCurrentUser().getUserId();
            report.setHandledAt(LocalDateTime.now());
            report.setHandledBy(adminId);
            reportRepository.save(report);
            log.info("Laporan chat {} ditandai selesai oleh admin {}", reportId, adminId);
        }
        return single(report);
    }

    @Transactional
    public ChatReportAdminDTO reopen(Integer reportId) {
        ReportChatEntity report = find(reportId);
        if (report.getHandledAt() != null) {
            report.setHandledAt(null);
            report.setHandledBy(null);
            reportRepository.save(report);
            log.info("Laporan chat {} dibuka kembali oleh admin {}", reportId,
                    userService.getCurrentUser().getUserId());
        }
        return single(report);
    }

    private ReportChatEntity find(Integer reportId) {
        return reportRepository.findById(reportId)
                .orElseThrow(() -> new NotFoundException("Laporan tidak ditemukan"));
    }

    private ChatReportAdminDTO single(ReportChatEntity report) {
        Map<Integer, UserEntity> users = new HashMap<>();
        userRepository.findAllById(java.util.stream.Stream
                        .of(report.getReporterId(), report.getReportedUserId(), report.getHandledBy())
                        .filter(Objects::nonNull).toList())
                .forEach(user -> users.put(user.getUserId(), user));
        Map<Integer, Long> counts = new HashMap<>();
        if (report.getReportedUserId() != null) {
            reportRepository.countByReportedUserIds(Set.of(report.getReportedUserId()))
                    .forEach(row -> counts.put((Integer) row[0], (Long) row[1]));
        }
        return toDto(report, users, counts);
    }

    private static ChatReportAdminDTO toDto(ReportChatEntity report, Map<Integer, UserEntity> users,
            Map<Integer, Long> counts) {
        return new ChatReportAdminDTO(report.getReportId(), party(report.getReporterId(), users),
                party(report.getReportedUserId(), users), report.getReason(), report.getDescription(),
                report.getCreatedAt(), report.getTimestamp(),
                report.getHandledAt() == null ? ChatReportStatus.OPEN : ChatReportStatus.RESOLVED,
                report.getHandledAt(), party(report.getHandledBy(), users),
                counts.getOrDefault(report.getReportedUserId(), 0L));
    }

    private static Party party(Integer userId, Map<Integer, UserEntity> users) {
        if (userId == null) {
            return null;
        }
        UserEntity user = users.get(userId);
        return user == null ? new Party(userId, null, null) : new Party(userId, user.getName(), user.getEmail());
    }
}
