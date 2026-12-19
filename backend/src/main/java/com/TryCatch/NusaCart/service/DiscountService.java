package com.TryCatch.NusaCart.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.DiscountDTO;
import com.TryCatch.NusaCart.entity.DiscountEntity;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.DiscountRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DiscountService {

    static final String QUOTA_CHANGED = "Kuota promo berubah sejak formulir dibuka. Muat ulang lalu coba lagi.";

    private final DiscountRepository repo;
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public DiscountDTO getPromotionByCode(String promoCode) {
        return toDto(find(promoCode));
    }

    @Transactional
    public DiscountDTO createPromotion(DiscountDTO dto) {
        String code = dto.getPromoCode().trim();
        if (repo.existsByPromoCode(code)) {
            throw new ConflictException("Kode promo " + code + " sudah dipakai");
        }
        DiscountEntity promo = DiscountEntity.builder()
                .promoCode(code)
                .description(dto.getDescription())
                .discountPercentage(dto.getDiscountPercentage())
                .validUntil(dto.getValidUntil())
                .usageLimit(dto.getUsageLimit())
                .minPurchase(dto.getMinPurchase())
                .perUserLimit(dto.getPerUserLimit())
                .active(dto.getActive() == null || dto.getActive())
                .build();
        try {
            return toDto(repo.saveAndFlush(promo));
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            throw new ConflictException("Kode promo " + code + " sudah dipakai");
        }
    }

    /**
     * Kuota ({@code usageLimit}) hanya ditulis bila admin mengubahnya dari nilai saat formulir dibuka
     * ({@code originalUsageLimit}), lewat UPDATE bersyarat: bila checkout sudah memakai/mengembalikan kuota sejak
     * itu, 409 dan tidak ada yang berubah. Kolom lain ditulis tanpa menyentuh kuota (@DynamicUpdate).
     */
    @Transactional
    public DiscountDTO updatePromotion(String promoCode, DiscountDTO dto) {
        DiscountEntity promo = find(promoCode);
        int requested = dto.getUsageLimit();
        int expected = dto.getOriginalUsageLimit() != null ? dto.getOriginalUsageLimit() : promo.getUsageLimit();
        if (requested != expected) {
            if (repo.replaceUsageLimit(promo.getPromoCode(), expected, requested) == 0) {
                throw new ConflictException(QUOTA_CHANGED);
            }
            promo.setUsageLimit(requested);
        }
        promo.setDiscountPercentage(dto.getDiscountPercentage());
        promo.setValidUntil(dto.getValidUntil());
        promo.setDescription(dto.getDescription());
        promo.setMinPurchase(dto.getMinPurchase());
        promo.setPerUserLimit(dto.getPerUserLimit());
        if (dto.getActive() != null) {
            promo.setActive(dto.getActive());
        }
        return toDto(repo.save(promo));
    }

    /** Promo yang masih bisa dipakai (aktif, kuota tersisa, belum kedaluwarsa), yang paling cepat berakhir dulu. */
    @Transactional(readOnly = true)
    public List<DiscountDTO> listPublicActive() {
        return repo.findAll().stream()
                .filter(DiscountEntity::isValid)
                .sorted(Comparator.comparing(DiscountEntity::getValidUntil))
                .map(this::toDto)
                .toList();
    }

    /**
     * Promo yang pernah dipakai pesanan hanya dinonaktifkan agar riwayat pesanan tetap utuh.
     *
     * <p>Baris promo dikunci lebih dulu: checkout memegang kunci baris yang sama saat memakai kuota, sehingga
     * pemeriksaan "sudah pernah dipakai" di bawah tidak bisa disalip checkout yang berjalan bersamaan (yang
     * sebelumnya berujung pelanggaran foreign key dan 500).
     */
    @Transactional
    public Map<String, String> deletePromotion(String promoCode) {
        DiscountEntity promo = repo.lockByPromoCode(promoCode)
                .orElseThrow(() -> new NotFoundException("Kode promo tidak ditemukan"));
        if (orderRepository.existsByDiscountPromoCode(promo.getPromoCode())) {
            promo.setActive(false);
            repo.save(promo);
            return Map.of("message", "Promo sudah pernah dipakai, sehingga dinonaktifkan");
        }
        repo.delete(promo);
        return Map.of("message", "Promo berhasil dihapus");
    }

    private DiscountEntity find(String promoCode) {
        return repo.findByPromoCode(promoCode).orElseThrow(() -> new NotFoundException("Kode promo tidak ditemukan"));
    }

    private DiscountDTO toDto(DiscountEntity promo) {
        return DiscountDTO.builder()
                .promoCode(promo.getPromoCode())
                .description(promo.getDescription())
                .discountPercentage(promo.getDiscountPercentage())
                .validUntil(promo.getValidUntil())
                .usageLimit(promo.getUsageLimit())
                .minPurchase(promo.getMinPurchase())
                .perUserLimit(promo.getPerUserLimit())
                .active(promo.isEnabled())
                .valid(promo.isValid())
                .build();
    }
}
