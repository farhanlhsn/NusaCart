package com.TryCatch.NusaCart.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.TryCatch.NusaCart.entity.ReportChatEntity;

public interface ReportChatRepository extends JpaRepository<ReportChatEntity, Integer> {

    /** Laporan yang belum ditangani admin. */
    Page<ReportChatEntity> findByHandledAtIsNull(Pageable pageable);

    /** Laporan yang sudah ditandai selesai. */
    Page<ReportChatEntity> findByHandledAtIsNotNull(Pageable pageable);

    /** Jumlah seluruh laporan per pengguna yang dilaporkan: {@code [reportedUserId, jumlah]}. */
    @Query("SELECT r.reportedUserId, COUNT(r) FROM ReportChatEntity r WHERE r.reportedUserId IN :userIds"
            + " GROUP BY r.reportedUserId")
    List<Object[]> countByReportedUserIds(@Param("userIds") Collection<Integer> userIds);
}
