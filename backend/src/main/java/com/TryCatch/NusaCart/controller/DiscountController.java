package com.TryCatch.NusaCart.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.TryCatch.NusaCart.dto.DiscountDTO;
import com.TryCatch.NusaCart.service.DiscountService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/discounts")
@RequiredArgsConstructor
public class DiscountController {

    private final DiscountService discountService;

    // Publik: validasi satu kode promo
    @GetMapping("/{promoCode}")
    public DiscountDTO getPromotion(@PathVariable String promoCode) {
        return discountService.getPromotionByCode(promoCode);
    }

    // Publik: hanya promo yang masih berlaku
    @GetMapping
    public List<DiscountDTO> getAllPromotions() {
        return discountService.listPublicActive();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public DiscountDTO createPromotion(@Valid @RequestBody DiscountDTO dto) {
        return discountService.createPromotion(dto);
    }

    @PutMapping("/{promoCode}")
    @PreAuthorize("hasRole('ADMIN')")
    public DiscountDTO updatePromotion(@PathVariable String promoCode, @Valid @RequestBody DiscountDTO dto) {
        return discountService.updatePromotion(promoCode, dto);
    }

    @DeleteMapping("/{promoCode}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> deletePromotion(@PathVariable String promoCode) {
        return discountService.deletePromotion(promoCode);
    }
}
