package com.TryCatch.NusaCart.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SalesSummaryResponseDTO {
    private Long totalOrders;
    private Double totalRevenue;
    private Long totalProductsSold;
    private Double averageOrderValue;
    private Long totalCustomers;
    /** Pesanan yang belum selesai: PENDING_PAYMENT, PAID, PROCESSING, SHIPPED. */
    private Long pendingOrders;
    /** DELIVERED dan COMPLETED. */
    private Long completedOrders;
    private Long cancelledOrders;
    /** Persentase perubahan pendapatan dibanding periode sebelumnya; null bila periode itu tanpa penjualan. */
    private Double growthRate;
    /** Label rentang, mis. "30 hari terakhir" atau "2025-03-10 s.d. 2025-03-11". */
    private String period;
    /** Nilai parameter {@code period} yang diterima endpoint analitik. */
    private List<String> supportedPeriods;
}