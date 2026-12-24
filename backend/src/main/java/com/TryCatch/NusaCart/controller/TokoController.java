package com.TryCatch.NusaCart.controller;

import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.dto.TokoDTO;
import com.TryCatch.NusaCart.dto.TokoUpdateDTO;
import com.TryCatch.NusaCart.service.TokoService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Toko dibuat lewat {@code POST /api/seller/register}. Daftar dan pencarian memakai {@link PageResponseDTO}. */
@RestController
@RequestMapping("/api/toko")
@RequiredArgsConstructor
public class TokoController {

    private static final Sort ORDER = Sort.by("idToko");

    private final TokoService tokoService;

    @GetMapping
    public PageResponseDTO<TokoDTO> getAllStores(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return tokoService.getPaginatedToko(Pagination.of(page, size, ORDER));
    }

    @GetMapping("/{idToko}")
    public TokoDTO getStoreById(@PathVariable Integer idToko) {
        return tokoService.getTokoById(idToko);
    }

    @GetMapping("/my-stores")
    public List<TokoDTO> getMyStores() {
        return tokoService.getTokoByCurrentSeller();
    }

    /** Tanpa {@code name}: semua toko. */
    @GetMapping("/search")
    public PageResponseDTO<TokoDTO> searchStores(
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (name == null || name.isBlank()) {
            return tokoService.getPaginatedToko(Pagination.of(page, size, ORDER));
        }
        return tokoService.searchTokoByNamePaginated(name, Pagination.of(page, size, ORDER));
    }

    @PutMapping("/{idToko}")
    public TokoDTO updateStore(@PathVariable Integer idToko, @Valid @RequestBody TokoUpdateDTO tokoUpdateDTO) {
        return tokoService.updateToko(idToko, tokoUpdateDTO);
    }

    @DeleteMapping("/{idToko}")
    public Map<String, String> deleteStore(@PathVariable Integer idToko) {
        return tokoService.deleteToko(idToko);
    }
}
