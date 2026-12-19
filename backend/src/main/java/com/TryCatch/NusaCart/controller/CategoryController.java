package com.TryCatch.NusaCart.controller;

import java.util.Map;

import org.springframework.data.domain.Sort;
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

import com.TryCatch.NusaCart.dto.CategoryCreateDTO;
import com.TryCatch.NusaCart.dto.CategoryDTO;
import com.TryCatch.NusaCart.dto.CategoryUpdateDTO;
import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.service.CategoryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Kategori toko. Semua daftar memakai {@link PageResponseDTO}. */
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private static final Sort ORDER = Sort.by("idCategory");

    private final CategoryService categoryService;

    @GetMapping
    public PageResponseDTO<CategoryDTO> getAllCategories(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return categoryService.search(null, null, Pagination.of(page, size, ORDER));
    }

    @GetMapping("/{idCategory}")
    public CategoryDTO getCategoryById(@PathVariable Integer idCategory) {
        return categoryService.getCategoryById(idCategory);
    }

    @GetMapping("/toko/{idToko}")
    public PageResponseDTO<CategoryDTO> getCategoriesByTokoId(
            @PathVariable Integer idToko,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return categoryService.getPaginatedCategoriesByTokoId(idToko, Pagination.of(page, size, ORDER));
    }

    /** {@code name} dan {@code toko} (ID toko) opsional. */
    @GetMapping("/search")
    public PageResponseDTO<CategoryDTO> searchCategories(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer toko,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return categoryService.search(name, toko, Pagination.of(page, size, ORDER));
    }

    @GetMapping("/my-categories")
    public PageResponseDTO<CategoryDTO> getMyCategories(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return categoryService.getPaginatedCategoriesForCurrentSeller(Pagination.of(page, size, ORDER));
    }

    @PostMapping
    public ResponseEntity<CategoryDTO> createCategory(@Valid @RequestBody CategoryCreateDTO categoryCreateDTO) {
        return new ResponseEntity<>(categoryService.createCategory(categoryCreateDTO), HttpStatus.CREATED);
    }

    @PutMapping("/{idCategory}")
    public Map<String, Object> updateCategory(
            @PathVariable Integer idCategory,
            @Valid @RequestBody CategoryUpdateDTO categoryUpdateDTO) {
        return categoryService.updateCategory(idCategory, categoryUpdateDTO);
    }

    @DeleteMapping("/{idCategory}")
    public Map<String, String> deleteCategory(@PathVariable Integer idCategory) {
        return categoryService.deleteCategory(idCategory);
    }
}
