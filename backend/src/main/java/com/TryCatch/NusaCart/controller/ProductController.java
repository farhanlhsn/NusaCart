package com.TryCatch.NusaCart.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.dto.ProductCreateDTO;
import com.TryCatch.NusaCart.dto.ProductDTO;
import com.TryCatch.NusaCart.dto.ProductUpdateDTO;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.service.ImageUploadService;
import com.TryCatch.NusaCart.service.ProductService;
import com.TryCatch.NusaCart.service.ProductService.ProductFilter;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Semua GET publik dan hanya menampilkan produk aktif, kecuali {@code GET /my} (produk seller sendiri).
 * Listing memakai {@link PageResponseDTO}. Tulis hanya untuk SELLER pemilik toko.
 */
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductService productService;
    private final ImageUploadService imageUploadService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @GetMapping
    public PageResponseDTO<ProductDTO> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(required = false) Integer tokoId,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Integer minStock,
            @RequestParam(required = false) String productName,
            @RequestParam(required = false) GeneralCategory generalCategory,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDirection) {
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new IllegalArgumentException("Harga minimum tidak boleh lebih besar dari harga maksimum");
        }
        ProductFilter filter = new ProductFilter(categoryId, tokoId, null, minPrice, maxPrice, minStock, productName,
                generalCategory);
        return productService.listPublic(filter, Pagination.of(page, size, ProductService.sort(sortBy, sortDirection)));
    }

    /** Produk milik seller yang login (termasuk nonaktif), terbaru dulu. */
    @GetMapping("/my")
    public PageResponseDTO<ProductDTO> getMyProducts(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return productService.listMine(search, Pagination.of(page, size, ProductService.sort(null, null)));
    }

    @GetMapping("/{productId}")
    public ProductDTO getProductById(@PathVariable Integer productId) {
        return productService.getProductById(productId);
    }

    @GetMapping("/toko/{idToko}")
    public PageResponseDTO<ProductDTO> getProductsByTokoId(
            @PathVariable Integer idToko,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDirection) {
        return productService.listByToko(idToko, Pagination.of(page, size, ProductService.sort(sortBy, sortDirection)));
    }

    @GetMapping("/category/{idCategory}")
    public PageResponseDTO<ProductDTO> getProductsByCategoryId(
            @PathVariable Integer idCategory,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return productService.listByCategory(idCategory, Pagination.of(page, size, ProductService.sort(null, null)));
    }

    @GetMapping("/search")
    public PageResponseDTO<ProductDTO> searchProductsByName(
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortDirection) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Kata kunci pencarian wajib diisi");
        }
        return productService.listPublic(ProductFilter.byName(name),
                Pagination.of(page, size, ProductService.sort(sortBy, sortDirection)));
    }

    @GetMapping("/active")
    public PageResponseDTO<ProductDTO> getActiveProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return productService.listPublic(ProductFilter.none(), Pagination.of(page, size, ProductService.sort(null, null)));
    }

    @GetMapping("/seller/{sellerId}")
    public PageResponseDTO<ProductDTO> getProductsBySellerUserId(
            @PathVariable Integer sellerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return productService.listPublic(ProductFilter.bySeller(sellerId),
                Pagination.of(page, size, ProductService.sort(null, null)));
    }

    /**
     * Multipart: {@code productData} (JSON {@link ProductCreateDTO} tanpa imageUrls) dan 1..5 file {@code images}.
     * Data divalidasi sebelum file disimpan; file yang sudah tersimpan dihapus lagi jika pembuatan gagal.
     */
    @PostMapping
    public ResponseEntity<ProductDTO> createProduct(
            @RequestParam("productData") String productDataJson,
            @RequestParam(value = "images", required = false) MultipartFile[] images) {
        ProductCreateDTO dto = parse(productDataJson, ProductCreateDTO.class);
        validate(dto, "imageUrls");
        if (images == null || images.length == 0) {
            throw new IllegalArgumentException("Produk harus memiliki minimal 1 foto");
        }
        requireAtMostMaxImages(images);

        List<String> imageUrls = store(images);
        dto.setImageUrls(imageUrls);
        try {
            return new ResponseEntity<>(productService.createProduct(dto), HttpStatus.CREATED);
        } catch (RuntimeException e) {
            imageUrls.forEach(imageUploadService::deleteQuietly);
            throw e;
        }
    }

    /**
     * Multipart: {@code productData} (JSON {@link ProductUpdateDTO}, field null = tidak diubah) dan file
     * {@code images} baru (opsional). Gambar akhir = {@code existingImageUrls} + gambar baru.
     */
    @PutMapping("/{productId}")
    public ProductDTO updateProduct(
            @PathVariable Integer productId,
            @RequestParam("productData") String productDataJson,
            @RequestParam(value = "images", required = false) MultipartFile[] images) {
        ProductUpdateDTO dto = parse(productDataJson, ProductUpdateDTO.class);
        validate(dto);
        if (images == null || images.length == 0) {
            return productService.updateProduct(productId, dto);
        }
        requireAtMostMaxImages(images);

        List<String> newImageUrls = store(images);
        // Gambar yang dipertahankan (existingImageUrls) + gambar baru; yang tidak dikirim akan dihapus
        // oleh service setelah commit (hanya jika memang milik produk ini).
        List<String> allImageUrls = new ArrayList<>();
        if (dto.getExistingImageUrls() != null) {
            allImageUrls.addAll(dto.getExistingImageUrls());
        }
        allImageUrls.addAll(newImageUrls);
        dto.setImageUrls(allImageUrls);
        try {
            return productService.updateProduct(productId, dto);
        } catch (RuntimeException e) {
            newImageUrls.forEach(imageUploadService::deleteQuietly);
            throw e;
        }
    }

    /** Update tanpa file (JSON). */
    @PutMapping("/{productId}/json")
    public ProductDTO updateProductJson(@PathVariable Integer productId,
            @Valid @RequestBody ProductUpdateDTO productUpdateDTO) {
        return productService.updateProduct(productId, productUpdateDTO);
    }

    /** Soft delete. */
    @DeleteMapping("/{productId}")
    public Map<String, String> deleteProduct(@PathVariable Integer productId) {
        return productService.deleteProduct(productId);
    }

    // ---------------------------------------------------------------- helpers

    private <T> T parse(String json, Class<T> type) {
        try {
            T value = objectMapper.readValue(json, type);
            if (value == null) {
                throw new IllegalArgumentException("Data produk wajib diisi");
            }
            return value;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Data produk tidak valid");
        }
    }

    /** Validasi bean DTO dari part multipart; pelanggaran menjadi 400 dengan {@code fieldErrors}. */
    private void validate(Object dto, String... ignoredFields) {
        Set<String> ignored = Set.of(ignoredFields);
        Set<ConstraintViolation<Object>> violations = new HashSet<>(validator.validate(dto));
        violations.removeIf(violation -> ignored.contains(violation.getPropertyPath().toString()));
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    private static void requireAtMostMaxImages(MultipartFile[] images) {
        if (images.length > ProductService.MAX_IMAGES) {
            throw new IllegalArgumentException("Maksimal " + ProductService.MAX_IMAGES + " foto produk");
        }
    }

    /** Menyimpan semua file; jika satu gagal, file yang sudah tersimpan dihapus lagi. */
    private List<String> store(MultipartFile[] images) {
        List<String> urls = new ArrayList<>();
        try {
            for (MultipartFile image : Arrays.asList(images)) {
                urls.add(imageUploadService.store(image, ImageUploadService.ImageType.PRODUCT));
            }
        } catch (RuntimeException e) {
            urls.forEach(imageUploadService::deleteQuietly);
            throw e;
        }
        return urls;
    }
}
