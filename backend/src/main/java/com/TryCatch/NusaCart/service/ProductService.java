package com.TryCatch.NusaCart.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.dto.ProductCreateDTO;
import com.TryCatch.NusaCart.dto.ProductDTO;
import com.TryCatch.NusaCart.dto.ProductUpdateDTO;
import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.CategoryRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.ReviewRepository;
import com.TryCatch.NusaCart.repository.ReviewRepository.RatingSummary;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.security.CurrentUser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Katalog produk. Listing publik hanya berisi produk aktif; produk dihapus dengan soft delete
 * ({@code isActive=false}) karena pesanan mereferensikannya. Data turunan (terjual, rating, wishlist) diambil
 * dengan satu query agregat per halaman.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ProductService {

    public static final int MAX_IMAGES = 5;

    static final String STOCK_CHANGED = "Stok berubah sejak formulir dibuka. Muat ulang lalu coba lagi.";

    /** Nilai {@code sortBy} yang diterima → properti entity. */
    private static final Map<String, String> SORT_FIELDS = Map.of(
            "price", "price",
            "name", "productName",
            "productname", "productName",
            "stock", "stock",
            "created", "createdAt",
            "createdat", "createdAt");

    private final ProductRepository productRepository;
    private final TokoRepository tokoRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final WishlistService wishlistService;
    private final ImageUploadService imageUploadService;
    private final ImageReferenceService imageReferenceService;

    /** Filter listing; semua opsional (null = tidak difilter). */
    public record ProductFilter(Integer categoryId, Integer tokoId, Integer sellerId, Double minPrice,
            Double maxPrice, Integer minStock, String productName, GeneralCategory generalCategory) {

        public static ProductFilter none() {
            return new ProductFilter(null, null, null, null, null, null, null, null);
        }

        public static ProductFilter byToko(Integer tokoId) {
            return new ProductFilter(null, tokoId, null, null, null, null, null, null);
        }

        public static ProductFilter byCategory(Integer categoryId) {
            return new ProductFilter(categoryId, null, null, null, null, null, null, null);
        }

        public static ProductFilter bySeller(Integer sellerId) {
            return new ProductFilter(null, null, sellerId, null, null, null, null, null);
        }

        public static ProductFilter byName(String productName) {
            return new ProductFilter(null, null, null, null, null, null, productName, null);
        }
    }

    /**
     * Urutan listing. {@code sortBy} kosong = terbaru dulu; {@code name} dan {@code productName} sama. Nilai lain
     * ditolak (400). Arah default untuk {@code sortBy} yang diisi adalah naik.
     */
    public static Sort sort(String sortBy, String sortDirection) {
        Sort.Direction direction = Sort.Direction.ASC;
        if (sortDirection != null && !sortDirection.isBlank()) {
            direction = switch (sortDirection.trim().toLowerCase(Locale.ROOT)) {
                case "asc" -> Sort.Direction.ASC;
                case "desc" -> Sort.Direction.DESC;
                default -> throw new IllegalArgumentException("Arah urutan harus 'asc' atau 'desc'");
            };
        }
        Sort.Order order;
        if (sortBy == null || sortBy.isBlank()) {
            order = Sort.Order.desc("createdAt");
        } else {
            String property = SORT_FIELDS.get(sortBy.trim().toLowerCase(Locale.ROOT));
            if (property == null) {
                throw new IllegalArgumentException("Urutan tidak dikenal: " + sortBy);
            }
            order = new Sort.Order(direction, property);
            if (property.equals("productName")) {
                order = order.ignoreCase();
            }
        }
        // productId sebagai penentu urutan agar halaman stabil saat nilai urutan sama.
        return Sort.by(order, new Sort.Order(order.getDirection(), "productId"));
    }

    /** Listing publik: hanya produk aktif. */
    @Transactional(readOnly = true)
    public PageResponseDTO<ProductDTO> listPublic(ProductFilter filter, Pageable pageable) {
        return toPage(find(filter, true, pageable));
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<ProductDTO> listByToko(Integer idToko, Pageable pageable) {
        if (!tokoRepository.existsById(idToko)) {
            throw new NotFoundException("Toko tidak ditemukan");
        }
        return listPublic(ProductFilter.byToko(idToko), pageable);
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<ProductDTO> listByCategory(Integer idCategory, Pageable pageable) {
        if (!categoryRepository.existsById(idCategory)) {
            throw new NotFoundException("Kategori tidak ditemukan");
        }
        return listPublic(ProductFilter.byCategory(idCategory), pageable);
    }

    /** Produk semua toko milik seller yang login, termasuk yang nonaktif. */
    @Transactional(readOnly = true)
    public PageResponseDTO<ProductDTO> listMine(String search, Pageable pageable) {
        ProductFilter filter = new ProductFilter(null, null, CurrentUser.requireId(), null, null, null, search, null);
        return toPage(find(filter, false, pageable));
    }

    /** Detail produk; produk nonaktif tetap bisa dibuka (riwayat pesanan, wishlist) dengan {@code isActive=false}. */
    @Transactional(readOnly = true)
    public ProductDTO getProductById(Integer productId) {
        ProductEntity product = productRepository.findByProductId(productId)
                .orElseThrow(() -> new NotFoundException("Produk tidak ditemukan"));
        return toDtos(List.of(product)).get(0);
    }

    @Transactional
    public ProductDTO createProduct(ProductCreateDTO dto) {
        TokoEntity toko = tokoRepository.findByIdToko(dto.getIdToko())
                .orElseThrow(() -> new NotFoundException("Toko tidak ditemukan"));
        requireOwner(toko, "Anda tidak memiliki akses untuk menambah produk di toko ini");

        String name = dto.getProductName().trim();
        if (productRepository.existsByProductNameAndToko(name, toko)) {
            throw new ConflictException("Produk dengan nama tersebut sudah ada di toko ini");
        }
        CategoryEntity category = categoryOfStore(dto.getIdCategory(), toko);
        List<String> imageUrls = validatedImageUrls(dto.getImageUrls(), List.of());

        ProductEntity product = ProductEntity.builder()
                .productName(name)
                .description(dto.getDescription())
                .price(dto.getPrice())
                .stock(dto.getStock())
                .toko(toko)
                .imageUrls(imageUrls)
                .category(category)
                .generalCategory(dto.getGeneralCategory())
                .isActive(dto.getIsActive() == null || dto.getIsActive())
                .build();
        ProductEntity saved = productRepository.save(product);
        log.info("Produk {} dibuat di toko {}", saved.getProductId(), toko.getIdToko());
        return toDtos(List.of(saved)).get(0);
    }

    /**
     * Daftar gambar dari klien: 1 sampai 5 URL file produk milik server, tanpa duplikat, dan tidak boleh
     * memakai file entitas lain. {@code currentUrls} adalah gambar produk yang sedang diubah.
     */
    private List<String> validatedImageUrls(List<String> urls, List<String> currentUrls) {
        if (urls == null || urls.isEmpty()) {
            throw new IllegalArgumentException("Produk harus memiliki minimal 1 foto");
        }
        List<String> distinct = urls.stream().distinct().toList();
        if (distinct.size() > MAX_IMAGES) {
            throw new IllegalArgumentException("Maksimal " + MAX_IMAGES + " foto produk");
        }
        for (String url : distinct) {
            imageReferenceService.requireClientUrl(url, ImageUploadService.ImageType.PRODUCT,
                    currentUrls.contains(url) ? url : null, "URL foto produk tidak valid");
        }
        return new ArrayList<>(distinct);
    }

    /**
     * Field null tidak diubah. Stok hanya ditulis bila seller mengubahnya dari nilai saat formulir dibuka
     * ({@code originalStock}), lewat UPDATE bersyarat: bila checkout/pembatalan sudah mengubah stok sejak itu,
     * 409 dan tidak ada yang berubah. Kolom lain ditulis tanpa menyentuh stok (@DynamicUpdate).
     */
    @Transactional
    public ProductDTO updateProduct(Integer productId, ProductUpdateDTO dto) {
        ProductEntity product = ownedProduct(productId, "Anda tidak memiliki akses untuk mengubah produk ini");

        if (dto.getStock() != null) {
            int expected = dto.getOriginalStock() != null ? dto.getOriginalStock() : product.getStock();
            if (dto.getStock() != expected) {
                if (productRepository.replaceStock(productId, expected, dto.getStock()) == 0) {
                    throw new ConflictException(STOCK_CHANGED);
                }
                product.setStock(dto.getStock());
            }
        }

        if (dto.getProductName() != null) {
            String name = dto.getProductName().trim();
            if (!product.getProductName().equals(name)
                    && productRepository.existsByProductNameAndToko(name, product.getToko())) {
                throw new ConflictException("Produk dengan nama tersebut sudah ada di toko ini");
            }
            product.setProductName(name);
        }
        if (dto.getDescription() != null) {
            product.setDescription(dto.getDescription());
        }
        if (dto.getPrice() != null) {
            product.setPrice(dto.getPrice());
        }
        if (dto.getIdCategory() != null) {
            product.setCategory(categoryOfStore(dto.getIdCategory(), product.getToko()));
        }

        // imageUrls = daftar lengkap baru; jika tidak dikirim, existingImageUrls (gambar yang dipertahankan)
        // berlaku sendiri sehingga gambar bisa dihapus tanpa mengunggah yang baru.
        List<String> requestedImages = dto.getImageUrls() != null ? dto.getImageUrls() : dto.getExistingImageUrls();
        if (requestedImages != null) {
            List<String> oldImageUrls = product.getImageUrls() == null
                    ? List.of() : new ArrayList<>(product.getImageUrls());
            List<String> newImageUrls = validatedImageUrls(requestedImages, oldImageUrls);

            // Hanya gambar milik produk ini yang tidak lagi dipakai yang dihapus, setelah commit
            imageUploadService.deleteAfterCommit(
                    oldImageUrls.stream().filter(url -> !newImageUrls.contains(url)).toList());

            product.setImageUrls(newImageUrls);
        }
        if (dto.getGeneralCategory() != null) {
            product.setGeneralCategory(dto.getGeneralCategory());
        }
        if (dto.getIsActive() != null) {
            product.setIsActive(dto.getIsActive());
        }

        ProductEntity saved = productRepository.save(product);
        log.info("Produk {} diperbarui", saved.getProductId());
        return toDtos(List.of(saved)).get(0);
    }

    /**
     * Soft delete: produk dinonaktifkan, tidak dihapus, karena item pesanan, keranjang, ulasan, dan wishlist
     * mereferensikannya. Gambarnya tetap disimpan untuk riwayat pesanan.
     */
    @Transactional
    public Map<String, String> deleteProduct(Integer productId) {
        ProductEntity product = ownedProduct(productId, "Anda tidak memiliki akses untuk menghapus produk ini");
        product.setIsActive(false);
        log.info("Produk {} dinonaktifkan (soft delete)", productId);
        return Map.of("status", "success", "message", "Produk berhasil dihapus");
    }

    // ---------------------------------------------------------------- helpers

    private Page<ProductEntity> find(ProductFilter filter, boolean activeOnly, Pageable pageable) {
        String name = filter.productName() == null || filter.productName().isBlank()
                ? null : filter.productName().trim();
        return productRepository.findProductsWithFilters(filter.categoryId(), filter.tokoId(), filter.sellerId(),
                filter.minPrice(), filter.maxPrice(), filter.minStock(), name, filter.generalCategory(),
                activeOnly, pageable);
    }

    private PageResponseDTO<ProductDTO> toPage(Page<ProductEntity> page) {
        return new PageResponseDTO<>(toDtos(page.getContent()), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    /** Satu query per jenis data untuk semua produk sekaligus: terjual, rating, dan status wishlist. */
    private List<ProductDTO> toDtos(List<ProductEntity> products) {
        if (products.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = products.stream().map(ProductEntity::getProductId).toList();
        Map<Integer, Long> sold = new HashMap<>();
        for (Object[] row : orderRepository.soldCountFor(ids)) {
            sold.put((Integer) row[0], ((Number) row[1]).longValue());
        }
        Map<Integer, RatingSummary> ratings = reviewRepository.ratingSummaries(ids);
        Set<Integer> wishlisted = CurrentUser.id()
                .map(userId -> wishlistService.wishlistedAmong(userId, ids))
                .orElse(Set.of());

        return products.stream().map(product -> {
            Integer id = product.getProductId();
            RatingSummary rating = ratings.getOrDefault(id, RatingSummary.NONE);
            ProductDTO dto = new ProductDTO(product);
            dto.setTerjual(sold.getOrDefault(id, 0L));
            dto.setRatingAvg(rating.average());
            dto.setRatingCount(rating.count());
            dto.setIsWishlisted(wishlisted.contains(id));
            return dto;
        }).toList();
    }

    private ProductEntity ownedProduct(Integer productId, String forbiddenMessage) {
        ProductEntity product = productRepository.findByProductId(productId)
                .orElseThrow(() -> new NotFoundException("Produk tidak ditemukan"));
        requireOwner(product.getToko(), forbiddenMessage);
        return product;
    }

    private static void requireOwner(TokoEntity toko, String message) {
        if (!toko.getSeller().getUserId().equals(CurrentUser.requireId())) {
            throw new ForbiddenException(message);
        }
    }

    /** Kategori produk wajib milik toko produk itu sendiri; {@code null} berarti tanpa kategori. */
    private CategoryEntity categoryOfStore(Integer idCategory, TokoEntity toko) {
        if (idCategory == null) {
            return null;
        }
        CategoryEntity category = categoryRepository.findByIdCategory(idCategory)
                .orElseThrow(() -> new NotFoundException("Kategori tidak ditemukan"));
        if (!category.getToko().getIdToko().equals(toko.getIdToko())) {
            throw new ForbiddenException("Kategori bukan milik toko Anda");
        }
        return category;
    }
}
