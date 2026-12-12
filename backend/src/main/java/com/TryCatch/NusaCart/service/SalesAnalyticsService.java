package com.TryCatch.NusaCart.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.TryCatch.NusaCart.config.AppProperties;
import com.TryCatch.NusaCart.dto.SalesAnalyticsDTO;
import com.TryCatch.NusaCart.dto.SalesSummaryResponseDTO;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.OrderStatus;
import com.TryCatch.NusaCart.enums.PaymentStatus;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Analitik penjualan toko milik seller yang login.
 * <ul>
 *   <li>Penjualan = pesanan berstatus {@link OrderRepository#SOLD_STATUSES} (PAID..COMPLETED, termasuk nilai lama
 *       seperti CONFIRMED).</li>
 *   <li>Pendapatan = Σ {@code unitPrice × quantity} item milik toko ini (baris lama: {@code price}), sebelum
 *       diskon; item toko lain pada pesanan lama multi-toko tidak dihitung.</li>
 *   <li>Waktu mengikuti WIB (Asia/Jakarta) di zona JVM mana pun. {@code createdAt} adalah waktu lokal zona JVM
 *       ({@code LocalDateTime.now()}); parameter query diikat dalam zona JVM (driver JDBC yang mengonversinya ke zona
 *       koneksi, mis. {@code serverTimezone=UTC}), jadi batas rentang (dihitung dalam WIB) dikonversi ke zona JVM.
 *       Penjualan harian dikelompokkan per jam di DB, yaitu pada nilai DATETIME mentah dalam zona DB
 *       ({@code app.time.db-zone} / {@code DB_TIME_ZONE}, bawaan = zona JVM), lalu dipindah ke tanggal WIB. Tepat untuk
 *       zona yang selisihnya dengan WIB kelipatan jam (UTC, WIB/WITA/WIT, dst.); untuk selisih setengah jam
 *       (mis. Asia/Kolkata) satu jam bisa jatuh ke tanggal WIB yang salah, dan peringatan dicatat saat start.</li>
 *   <li>Semua agregat dihitung di DB.</li>
 * </ul>
 */
@Service
@Slf4j
public class SalesAnalyticsService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Jakarta");

    /** Nilai parameter {@code period} yang diterima, sesuai urutan tampilan. */
    public static final List<String> SUPPORTED_PERIODS = List.of("today", "7_days", "30_days", "90_days", "1_year");

    private static final String DEFAULT_PERIOD = "30_days";

    private static final int TOP_PRODUCTS = 10;

    private static final String NO_CATEGORY = "Tanpa Kategori";

    private static final String NO_DAY = "N/A";

    private static final Set<OrderStatus> PENDING = Set.of(OrderStatus.PENDING_PAYMENT, OrderStatus.PAID,
            OrderStatus.PROCESSING, OrderStatus.SHIPPED);

    private static final Set<OrderStatus> COMPLETED = Set.of(OrderStatus.DELIVERED, OrderStatus.COMPLETED);

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final TokoRepository tokoRepository;
    private final UserService userService;
    private final Clock clock;
    /** Zona {@code LocalDateTime} entity dan parameter query (zona JVM). */
    private final ZoneId storageZone;
    /** Zona nilai DATETIME mentah di DB, untuk agregat per jam yang dihitung di DB. */
    private final ZoneId dbZone;

    @Autowired
    public SalesAnalyticsService(OrderRepository orderRepository, ProductRepository productRepository,
            TokoRepository tokoRepository, UserService userService, AppProperties appProperties) {
        this(orderRepository, productRepository, tokoRepository, userService, Clock.system(ZONE),
                ZoneId.systemDefault(), dbZone(appProperties.getTime().getDbZone(), ZoneId.systemDefault()));
    }

    /** Zona DB sama dengan zona JVM (DB_URL tanpa {@code serverTimezone}). */
    public SalesAnalyticsService(OrderRepository orderRepository, ProductRepository productRepository,
            TokoRepository tokoRepository, UserService userService, Clock clock, ZoneId storageZone) {
        this(orderRepository, productRepository, tokoRepository, userService, clock, storageZone, storageZone);
    }

    /**
     * @param clock       sumber "saat ini" untuk {@code period}
     * @param storageZone zona waktu lokal {@code createdAt} pesanan (zona JVM; tes memakai zona lain)
     * @param dbZone      zona nilai DATETIME mentah di DB (lihat {@code app.time.db-zone})
     */
    public SalesAnalyticsService(OrderRepository orderRepository, ProductRepository productRepository,
            TokoRepository tokoRepository, UserService userService, Clock clock, ZoneId storageZone, ZoneId dbZone) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.tokoRepository = tokoRepository;
        this.userService = userService;
        this.clock = clock;
        this.storageZone = storageZone;
        this.dbZone = dbZone;
        Instant now = clock.instant();
        for (ZoneId zone : List.of(storageZone, dbZone)) {
            int offsetDifference = zone.getRules().getOffset(now).getTotalSeconds()
                    - ZONE.getRules().getOffset(now).getTotalSeconds();
            if (offsetDifference % 3600 != 0) {
                log.warn("Zona {} tidak berselisih kelipatan jam dengan Asia/Jakarta: penjualan harian di analitik bisa"
                        + " masuk ke tanggal WIB yang salah. Jalankan server dengan TZ=Asia/Jakarta.", zone);
            }
        }
    }

    /** Zona DB dari konfigurasi; kosong berarti {@code fallback} (zona JVM). Nilai tidak dikenal menggagalkan start. */
    public static ZoneId dbZone(String configured, ZoneId fallback) {
        if (!StringUtils.hasText(configured)) {
            return fallback;
        }
        try {
            return ZoneId.of(configured.trim());
        } catch (java.time.DateTimeException e) {
            throw new IllegalStateException("DB_TIME_ZONE (app.time.db-zone) bukan zona waktu yang dikenal: "
                    + configured, e);
        }
    }

    /**
     * @param status filter grafik (harian, bulanan, produk, kategori, pendapatan) ke satu status penjualan;
     *               ringkasan dan distribusi status tidak terpengaruh
     */
    @Transactional(readOnly = true)
    public SalesAnalyticsDTO getFullAnalytics(String period, String startDate, String endDate, String status) {
        DateRange range = resolveRange(period, startDate, endDate);
        Collection<String> chartStatuses = chartStatuses(status);
        TokoEntity toko = currentSellerStore();

        Totals totals = totals(toko, range, salesStatuses());
        List<SalesAnalyticsDTO.DailySalesDTO> daily = dailySales(toko, range, chartStatuses);
        Map<OrderStatus, Long> orderStatuses = new EnumMap<>(OrderStatus.class);
        Map<PaymentStatus, Long> paymentStatuses = new EnumMap<>(PaymentStatus.class);
        countStatuses(toko, range, orderStatuses, paymentStatuses);

        return SalesAnalyticsDTO.builder()
                .summary(SalesAnalyticsDTO.SalesSummaryDTO.builder()
                        .totalOrders(totals.orders())
                        .totalRevenue(totals.revenue())
                        .totalProductsSold(totals.productsSold())
                        .averageOrderValue(totals.averageOrderValue())
                        .totalCustomers(totals.customers())
                        .growthRate(growthRate(toko, range, totals))
                        .build())
                .dailySales(daily)
                .topProducts(topProducts(toko, range, chartStatuses))
                .categorySales(categorySales(toko, range, chartStatuses))
                .monthlySales(monthlySales(daily))
                .orderStatusDistribution(byName(orderStatuses))
                .paymentStatusDistribution(byName(paymentStatuses))
                .revenueAnalytics(revenueAnalytics(daily))
                .supportedPeriods(SUPPORTED_PERIODS)
                .build();
    }

    @Transactional(readOnly = true)
    public SalesSummaryResponseDTO getSummary(String period, String startDate, String endDate) {
        DateRange range = resolveRange(period, startDate, endDate);
        TokoEntity toko = currentSellerStore();

        Totals totals = totals(toko, range, salesStatuses());
        Map<OrderStatus, Long> orderStatuses = new EnumMap<>(OrderStatus.class);
        countStatuses(toko, range, orderStatuses, new EnumMap<>(PaymentStatus.class));

        return SalesSummaryResponseDTO.builder()
                .totalOrders(totals.orders())
                .totalRevenue(totals.revenue())
                .totalProductsSold(totals.productsSold())
                .averageOrderValue(totals.averageOrderValue())
                .totalCustomers(totals.customers())
                .pendingOrders(sum(orderStatuses, PENDING))
                .completedOrders(sum(orderStatuses, COMPLETED))
                .cancelledOrders(orderStatuses.getOrDefault(OrderStatus.CANCELLED, 0L))
                .growthRate(growthRate(toko, range, totals))
                .period(range.label())
                .supportedPeriods(SUPPORTED_PERIODS)
                .build();
    }

    // ---------------------------------------------------------------- rentang & filter

    /** Rentang setengah terbuka {@code [start, end)} dalam waktu lokal WIB (lihat {@link #stored}). */
    private record DateRange(LocalDateTime start, LocalDateTime end, String label) {

        /** Periode tepat sebelum rentang ini dengan panjang yang sama, tanpa tumpang tindih. */
        DateRange previous() {
            Duration length = Duration.between(start, end);
            return new DateRange(start.minus(length), start, null);
        }
    }

    /** Tanggal kustom ({@code yyyy-MM-dd}, keduanya wajib) didahulukan; tanpa keduanya dipakai {@code period}. */
    private DateRange resolveRange(String period, String startDate, String endDate) {
        String normalized = StringUtils.hasText(period) ? period.trim().toLowerCase(Locale.ROOT) : null;
        if (normalized != null && !SUPPORTED_PERIODS.contains(normalized)) {
            throw new IllegalArgumentException(
                    "Periode tidak dikenal. Pilihan: " + String.join(", ", SUPPORTED_PERIODS));
        }
        boolean hasStart = StringUtils.hasText(startDate);
        boolean hasEnd = StringUtils.hasText(endDate);
        if (hasStart || hasEnd) {
            if (!hasStart || !hasEnd) {
                throw new IllegalArgumentException("startDate dan endDate harus diisi bersamaan");
            }
            LocalDate from = parseDate(startDate, "startDate");
            LocalDate to = parseDate(endDate, "endDate");
            if (from.isAfter(to)) {
                throw new IllegalArgumentException("startDate tidak boleh setelah endDate");
            }
            return new DateRange(from.atStartOfDay(), to.plusDays(1).atStartOfDay(), from + " s.d. " + to);
        }

        String effective = normalized != null ? normalized : DEFAULT_PERIOD;
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), ZONE);
        return switch (effective) {
            case "today" -> new DateRange(now.toLocalDate().atStartOfDay(), now, "Hari ini");
            case "7_days" -> new DateRange(now.minusDays(7), now, "7 hari terakhir");
            case "30_days" -> new DateRange(now.minusDays(30), now, "30 hari terakhir");
            case "90_days" -> new DateRange(now.minusDays(90), now, "90 hari terakhir");
            case "1_year" -> new DateRange(now.minusYears(1), now, "1 tahun terakhir");
            default -> throw new IllegalStateException("Periode belum ditangani: " + effective);
        };
    }

    private static LocalDate parseDate(String value, String name) {
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(name + " harus berformat yyyy-MM-dd");
        }
    }

    private static List<String> salesStatuses() {
        return storedValues(OrderRepository.SOLD_STATUSES);
    }

    /** Status untuk grafik: semua status penjualan, atau satu status penjualan bila {@code status} diisi. */
    private static Collection<String> chartStatuses(String status) {
        if (!StringUtils.hasText(status)) {
            return salesStatuses();
        }
        OrderStatus requested;
        try {
            requested = OrderStatus.fromDb(status);
        } catch (IllegalArgumentException e) {
            requested = null;
        }
        if (requested == null || !OrderRepository.SOLD_STATUSES.contains(requested)) {
            throw new IllegalArgumentException("Filter status harus salah satu dari: "
                    + OrderRepository.SOLD_STATUSES.stream().map(Enum::name).collect(Collectors.joining(", ")));
        }
        return requested.storedValues();
    }

    private static List<String> storedValues(Collection<OrderStatus> statuses) {
        return statuses.stream().flatMap(status -> status.storedValues().stream()).toList();
    }

    private TokoEntity currentSellerStore() {
        UserEntity seller = userService.getCurrentUser();
        return tokoRepository.findBySeller(seller).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Anda belum memiliki toko"));
    }

    // ---------------------------------------------------------------- agregat

    private record Totals(long orders, double revenue, long productsSold, long customers) {

        double averageOrderValue() {
            return orders == 0 ? 0.0 : revenue / orders;
        }
    }

    /** Waktu WIB sebagai waktu lokal zona penyimpanan, untuk dibandingkan dengan {@code createdAt} di DB. */
    private LocalDateTime stored(LocalDateTime wib) {
        return wib.atZone(ZONE).withZoneSameInstant(storageZone).toLocalDateTime();
    }

    /** Jam dari agregat DB (nilai mentah dalam zona DB) sebagai tanggal WIB. */
    private LocalDate wibDate(LocalDateTime dbValue) {
        return dbValue.atZone(dbZone).withZoneSameInstant(ZONE).toLocalDate();
    }

    private Totals totals(TokoEntity toko, DateRange range, Collection<String> statuses) {
        Object[] row = orderRepository.salesTotals(toko, stored(range.start()), stored(range.end()), statuses).get(0);
        return new Totals(asLong(row[0]), asDouble(row[1]), asLong(row[2]), asLong(row[3]));
    }

    /** Persentase perubahan pendapatan terhadap periode sebelumnya; null bila periode sebelumnya tanpa penjualan. */
    private Double growthRate(TokoEntity toko, DateRange range, Totals current) {
        double previous = totals(toko, range.previous(), salesStatuses()).revenue();
        if (previous == 0) {
            return null;
        }
        return (current.revenue() - previous) / previous * 100;
    }

    /**
     * Agregat per jam dari DB dipindah ke tanggal WIB lalu dijumlahkan per hari. Setiap pesanan hanya ada di satu
     * jam, jadi jumlah pesanan per hari tetap tepat.
     */
    private List<SalesAnalyticsDTO.DailySalesDTO> dailySales(TokoEntity toko, DateRange range,
            Collection<String> statuses) {
        Map<LocalDate, SalesAnalyticsDTO.DailySalesDTO> days = new TreeMap<>();
        for (Object[] row : orderRepository.salesByHour(toko, stored(range.start()), stored(range.end()), statuses)) {
            LocalDate day = wibDate(LocalDateTime.of(asInt(row[0]), asInt(row[1]), asInt(row[2]), asInt(row[3]), 0));
            SalesAnalyticsDTO.DailySalesDTO total = days.computeIfAbsent(day,
                    key -> new SalesAnalyticsDTO.DailySalesDTO(key.toString(), 0L, 0.0, 0L));
            total.setOrderCount(total.getOrderCount() + asLong(row[4]));
            total.setRevenue(total.getRevenue() + asDouble(row[5]));
            total.setProductsSold(total.getProductsSold() + asLong(row[6]));
        }
        return new ArrayList<>(days.values());
    }

    /** Dijumlahkan dari data harian: setiap pesanan hanya ada di satu hari, jadi jumlah pesanannya tetap tepat. */
    private static List<SalesAnalyticsDTO.MonthlySalesDTO> monthlySales(List<SalesAnalyticsDTO.DailySalesDTO> daily) {
        Map<String, SalesAnalyticsDTO.MonthlySalesDTO> months = new LinkedHashMap<>();
        for (SalesAnalyticsDTO.DailySalesDTO day : daily) {
            SalesAnalyticsDTO.MonthlySalesDTO month = months.computeIfAbsent(day.getDate().substring(0, 7),
                    key -> new SalesAnalyticsDTO.MonthlySalesDTO(key, 0L, 0.0, 0L));
            month.setOrderCount(month.getOrderCount() + day.getOrderCount());
            month.setRevenue(month.getRevenue() + day.getRevenue());
            month.setProductsSold(month.getProductsSold() + day.getProductsSold());
        }
        return new ArrayList<>(months.values());
    }

    private List<SalesAnalyticsDTO.ProductSalesDTO> topProducts(TokoEntity toko, DateRange range,
            Collection<String> statuses) {
        List<Object[]> rows = orderRepository.topProducts(toko, stored(range.start()), stored(range.end()), statuses,
                PageRequest.of(0, TOP_PRODUCTS));
        Map<Integer, ProductEntity> products = productRepository
                .findAllById(rows.stream().map(row -> (Integer) row[0]).toList()).stream()
                .collect(Collectors.toMap(ProductEntity::getProductId, Function.identity()));
        return rows.stream()
                .map(row -> SalesAnalyticsDTO.ProductSalesDTO.builder()
                        .productId((Integer) row[0])
                        .productName((String) row[1])
                        .price(row[2] == null ? null : asDouble(row[2]))
                        .quantitySold(asLong(row[3]))
                        .revenue(asDouble(row[4]))
                        .imageUrl(Optional.ofNullable(products.get((Integer) row[0]))
                                .map(ProductEntity::getImageUrls)
                                .filter(urls -> !urls.isEmpty())
                                .map(urls -> urls.get(0))
                                .orElse(null))
                        .build())
                .toList();
    }

    private List<SalesAnalyticsDTO.CategorySalesDTO> categorySales(TokoEntity toko, DateRange range,
            Collection<String> statuses) {
        return orderRepository.salesByCategory(toko, stored(range.start()), stored(range.end()), statuses).stream()
                .map(row -> SalesAnalyticsDTO.CategorySalesDTO.builder()
                        .categoryName(row[0] != null ? (String) row[0] : NO_CATEGORY)
                        .orderCount(asLong(row[1]))
                        .revenue(asDouble(row[2]))
                        .productsSold(asLong(row[3]))
                        .build())
                .toList();
    }

    /** Jumlah pesanan per status (dan per status bayar) di rentang ini, dihitung per pesanan. */
    private void countStatuses(TokoEntity toko, DateRange range, Map<OrderStatus, Long> orderStatuses,
            Map<PaymentStatus, Long> paymentStatuses) {
        for (Object[] row : orderRepository.countByStatus(toko, stored(range.start()), stored(range.end()))) {
            long count = asLong(row[2]);
            orderStatuses.merge((OrderStatus) row[0], count, Long::sum);
            paymentStatuses.merge((PaymentStatus) row[1], count, Long::sum);
        }
    }

    private static SalesAnalyticsDTO.RevenueAnalyticsDTO revenueAnalytics(
            List<SalesAnalyticsDTO.DailySalesDTO> daily) {
        Comparator<SalesAnalyticsDTO.DailySalesDTO> byRevenue =
                Comparator.comparing(SalesAnalyticsDTO.DailySalesDTO::getRevenue);
        Optional<SalesAnalyticsDTO.DailySalesDTO> best = daily.stream().max(byRevenue);
        Optional<SalesAnalyticsDTO.DailySalesDTO> worst = daily.stream().min(byRevenue);
        double total = daily.stream().mapToDouble(SalesAnalyticsDTO.DailySalesDTO::getRevenue).sum();
        return SalesAnalyticsDTO.RevenueAnalyticsDTO.builder()
                .totalRevenue(total)
                .averageDailyRevenue(daily.isEmpty() ? 0.0 : total / daily.size())
                .highestDayRevenue(best.map(SalesAnalyticsDTO.DailySalesDTO::getRevenue).orElse(0.0))
                .lowestDayRevenue(worst.map(SalesAnalyticsDTO.DailySalesDTO::getRevenue).orElse(0.0))
                .bestPerformingDay(best.map(SalesAnalyticsDTO.DailySalesDTO::getDate).orElse(NO_DAY))
                .worstPerformingDay(worst.map(SalesAnalyticsDTO.DailySalesDTO::getDate).orElse(NO_DAY))
                .build();
    }

    private static long sum(Map<OrderStatus, Long> counts, Set<OrderStatus> statuses) {
        return statuses.stream().mapToLong(status -> counts.getOrDefault(status, 0L)).sum();
    }

    private static <E extends Enum<E>> Map<String, Long> byName(Map<E, Long> counts) {
        Map<String, Long> named = new LinkedHashMap<>();
        counts.forEach((status, count) -> named.put(status.name(), count));
        return named;
    }

    private static long asLong(Object value) {
        return value == null ? 0L : ((Number) value).longValue();
    }

    private static double asDouble(Object value) {
        return value == null ? 0.0 : ((Number) value).doubleValue();
    }

    private static int asInt(Object value) {
        return ((Number) value).intValue();
    }
}
