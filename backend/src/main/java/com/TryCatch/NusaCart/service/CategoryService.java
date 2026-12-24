package com.TryCatch.NusaCart.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.CategoryCreateDTO;
import com.TryCatch.NusaCart.dto.CategoryDTO;
import com.TryCatch.NusaCart.dto.CategoryUpdateDTO;
import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.CategoryRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.security.CurrentUser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Kategori milik toko. Semua daftar dipaginasi di DB. */
@Service
@Slf4j
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TokoRepository tokoRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    /** Semua kategori; {@code name} dan {@code idToko} opsional. */
    @Transactional(readOnly = true)
    public PageResponseDTO<CategoryDTO> search(String name, Integer idToko, Pageable pageable) {
        String term = name == null || name.isBlank() ? null : name.trim();
        return toPage(categoryRepository.search(term, idToko, pageable));
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<CategoryDTO> getPaginatedCategoriesByTokoId(Integer idToko, Pageable pageable) {
        if (!tokoRepository.existsById(idToko)) {
            throw new NotFoundException("Toko tidak ditemukan");
        }
        return search(null, idToko, pageable);
    }

    /** Kategori semua toko milik seller yang login. */
    @Transactional(readOnly = true)
    public PageResponseDTO<CategoryDTO> getPaginatedCategoriesForCurrentSeller(Pageable pageable) {
        return toPage(categoryRepository.findByTokoSeller(
                userRepository.getReferenceById(CurrentUser.requireId()), pageable));
    }

    public CategoryDTO getCategoryById(Integer idCategory) {
        return new CategoryDTO(findCategory(idCategory));
    }

    @Transactional
    public CategoryDTO createCategory(CategoryCreateDTO categoryCreateDTO) {
        TokoEntity toko = tokoRepository.findByIdToko(categoryCreateDTO.getIdToko())
                .orElseThrow(() -> new NotFoundException("Toko tidak ditemukan"));
        requireOwner(toko, "Tidak dapat membuat kategori untuk toko milik orang lain");

        if (categoryRepository.existsByNamaCategoryAndToko(categoryCreateDTO.getNamaCategory(), toko)) {
            throw new ConflictException(
                    "Kategori dengan nama '" + categoryCreateDTO.getNamaCategory() + "' sudah ada di toko ini");
        }
        CategoryEntity category = new CategoryEntity();
        category.setNamaCategory(categoryCreateDTO.getNamaCategory());
        category.setToko(toko);

        CategoryEntity savedCategory = categoryRepository.save(category);
        log.info("Kategori {} dibuat di toko {}", savedCategory.getIdCategory(), toko.getIdToko());
        return new CategoryDTO(savedCategory);
    }

    @Transactional
    public Map<String, Object> updateCategory(Integer idCategory, CategoryUpdateDTO categoryUpdateDTO) {
        CategoryEntity category = ownedCategory(idCategory, "Tidak dapat mengupdate kategori untuk toko milik orang lain");

        if (!category.getNamaCategory().equals(categoryUpdateDTO.getNamaCategory())
                && categoryRepository.existsByNamaCategoryAndToko(categoryUpdateDTO.getNamaCategory(), category.getToko())) {
            throw new ConflictException(
                    "Kategori dengan nama '" + categoryUpdateDTO.getNamaCategory() + "' sudah ada di toko ini");
        }
        category.setNamaCategory(categoryUpdateDTO.getNamaCategory());
        CategoryEntity updatedCategory = categoryRepository.save(category);
        log.info("Kategori {} diperbarui", updatedCategory.getIdCategory());

        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Kategori berhasil diperbarui");
        response.put("data", new CategoryDTO(updatedCategory));
        return response;
    }

    /** Kategori yang masih dipakai produk aktif tidak bisa dihapus; produk nonaktif kehilangan kategorinya. */
    @Transactional
    public Map<String, String> deleteCategory(Integer idCategory) {
        CategoryEntity category = ownedCategory(idCategory, "Tidak dapat menghapus kategori untuk toko milik orang lain");
        // Hanya produk aktif yang menghalangi; produk nonaktif (termasuk yang dihapus soft) dilepas dari kategori.
        long products = productRepository.countByCategoryAndIsActiveTrue(category);
        if (products > 0) {
            throw new ConflictException("Kategori masih dipakai oleh " + products
                    + " produk. Pindahkan produk ke kategori lain terlebih dahulu.");
        }
        productRepository.detachInactiveFromCategory(category);
        categoryRepository.delete(category);
        log.info("Kategori {} dihapus", idCategory);
        return Map.of("status", "success", "message", "Kategori berhasil dihapus");
    }

    private CategoryEntity findCategory(Integer idCategory) {
        return categoryRepository.findByIdCategory(idCategory)
                .orElseThrow(() -> new NotFoundException("Kategori tidak ditemukan"));
    }

    private CategoryEntity ownedCategory(Integer idCategory, String forbiddenMessage) {
        CategoryEntity category = findCategory(idCategory);
        requireOwner(category.getToko(), forbiddenMessage);
        return category;
    }

    private static void requireOwner(TokoEntity toko, String message) {
        if (!toko.getSeller().getUserId().equals(CurrentUser.requireId())) {
            throw new ForbiddenException(message);
        }
    }

    private static PageResponseDTO<CategoryDTO> toPage(Page<CategoryEntity> page) {
        return PageResponseDTO.of(page.map(CategoryDTO::new));
    }
}
