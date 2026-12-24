package com.TryCatch.NusaCart.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.SalesAnalyticsDTO;
import com.TryCatch.NusaCart.dto.SalesSummaryResponseDTO;
import com.TryCatch.NusaCart.service.SalesAnalyticsService;

import lombok.RequiredArgsConstructor;

/**
 * Analitik penjualan toko seller yang login. Penjualan = pesanan berstatus PAID, PROCESSING, SHIPPED, DELIVERED,
 * atau COMPLETED; pendapatan = Σ harga satuan × jumlah untuk item toko ini (sebelum diskon). Waktu dalam WIB
 * (Asia/Jakarta).
 *
 * <p>Parameter rentang waktu (semua endpoint):
 * <ul>
 *   <li>{@code period}: {@code today} (sejak 00:00 hari ini), {@code 7_days}, {@code 30_days}, {@code 90_days},
 *       {@code 1_year} (mundur dari saat ini). Daftar ini juga dikembalikan di field {@code supportedPeriods}.
 *       Nilai lain → 400. Tanpa {@code period} dan tanpa tanggal → {@code 30_days}.</li>
 *   <li>{@code startDate} + {@code endDate} ({@code yyyy-MM-dd}, keduanya inklusif, wajib berpasangan):
 *       rentang kustom, didahulukan daripada {@code period}. Format salah atau startDate &gt; endDate → 400.</li>
 * </ul>
 * {@code growthRate} membandingkan pendapatan dengan periode tepat sebelumnya yang panjangnya sama (null bila
 * periode sebelumnya tanpa penjualan).
 */
@RestController
@RequestMapping("/api/seller/analytics")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SELLER')")
public class SalesAnalyticsController {

    private final SalesAnalyticsService salesAnalyticsService;

    /**
     * Analitik lengkap: ringkasan, penjualan harian/bulanan, produk terlaris, kategori, distribusi status
     * pesanan dan pembayaran (per pesanan, dalam rentang), dan ringkasan pendapatan.
     *
     * @param status opsional; membatasi grafik ke satu status penjualan (PAID, PROCESSING, SHIPPED, DELIVERED,
     *               COMPLETED). Status lain → 400.
     */
    @GetMapping
    public SalesAnalyticsDTO getFullAnalytics(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) String status) {
        return salesAnalyticsService.getFullAnalytics(period, startDate, endDate, status);
    }

    /**
     * Ringkasan dashboard. {@code pendingOrders} = PENDING_PAYMENT/PAID/PROCESSING/SHIPPED,
     * {@code completedOrders} = DELIVERED/COMPLETED, {@code cancelledOrders} = CANCELLED; semuanya dalam rentang.
     */
    @GetMapping("/summary")
    public SalesSummaryResponseDTO getSummary(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return salesAnalyticsService.getSummary(period, startDate, endDate);
    }

    /** Ringkasan untuk satu {@code period} (nilai sama seperti di atas). */
    @GetMapping("/quick/{period}")
    public SalesSummaryResponseDTO getQuickSummary(@PathVariable String period) {
        return salesAnalyticsService.getSummary(period, null, null);
    }
}
