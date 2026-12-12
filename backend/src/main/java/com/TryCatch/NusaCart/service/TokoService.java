package com.TryCatch.NusaCart.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.TryCatch.NusaCart.dto.PageResponseDTO;
import com.TryCatch.NusaCart.dto.SellerRegisterDTO;
import com.TryCatch.NusaCart.dto.TokoDTO;
import com.TryCatch.NusaCart.dto.TokoUpdateDTO;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.exception.ConflictException;
import com.TryCatch.NusaCart.exception.ForbiddenException;
import com.TryCatch.NusaCart.exception.NotFoundException;
import com.TryCatch.NusaCart.repository.CategoryRepository;
import com.TryCatch.NusaCart.repository.OrderRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.security.CurrentUser;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/** Toko. Satu seller hanya punya satu toko; daftar toko dipaginasi di DB. */
@Service
@Slf4j
@RequiredArgsConstructor
public class TokoService {

    private final TokoRepository tokoRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final UserService userService;
    private final ImageUploadService imageUploadService;
    private final ImageReferenceService imageReferenceService;

    @Transactional(readOnly = true)
    public PageResponseDTO<TokoDTO> getPaginatedToko(Pageable pageable) {
        return toPage(tokoRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<TokoDTO> searchTokoByNamePaginated(String namaToko, Pageable pageable) {
        return toPage(tokoRepository.findByNamaTokoContainingIgnoreCase(namaToko.trim(), pageable));
    }

    public TokoDTO getTokoById(Integer idToko) {
        return new TokoDTO(findToko(idToko));
    }

    public List<TokoDTO> getTokoByCurrentSeller() {
        UserEntity currentUser = userService.getCurrentUser();
        return tokoRepository.findBySeller(currentUser).stream().map(TokoDTO::new).toList();
    }

    /**
     * Satu-satunya jalur pembuatan toko ({@code POST /api/seller/register}). Baris user dikunci agar dua
     * pendaftaran bersamaan tidak sama-sama lolos pengecekan; pemanggil harus berjalan di transaksi
     * READ COMMITTED supaya pengecekan sesudah kunci membaca data terbaru.
     */
    @Transactional
    public TokoEntity createStoreFor(UserEntity seller, SellerRegisterDTO request) {
        userRepository.findByUserIdForUpdate(seller.getUserId())
                .orElseThrow(() -> new NotFoundException("Pengguna tidak ditemukan"));
        if (tokoRepository.existsBySeller(seller)) {
            throw new ConflictException("Anda sudah memiliki toko");
        }
        if (tokoRepository.existsByNamaToko(request.getNamaToko())) {
            throw new ConflictException("Nama toko " + request.getNamaToko() + " sudah digunakan");
        }
        if (tokoRepository.existsByEmailToko(request.getEmailToko())) {
            throw new ConflictException("Email toko " + request.getEmailToko() + " sudah digunakan");
        }

        TokoEntity toko = new TokoEntity();
        toko.setNamaToko(request.getNamaToko());
        toko.setDeskripsiToko(request.getDescriptionToko());
        toko.setAlamatToko(request.getAlamatToko());
        toko.setSeller(seller);
        toko.setNoTelpToko(request.getNoTelpToko());
        toko.setEmailToko(request.getEmailToko());
        toko.setProfilePictureToko(validatedStoreImage(request.getProfilePictureTokoURL(), null));

        TokoEntity saved = tokoRepository.save(toko);
        log.info("Toko {} dibuat untuk user {}", saved.getIdToko(), seller.getUserId());
        return saved;
    }

    @Transactional
    public TokoDTO updateToko(Integer idToko, TokoUpdateDTO tokoUpdateDTO) {
        TokoEntity toko = ownedToko(idToko, "Tidak dapat mengupdate toko milik orang lain");

        if (tokoUpdateDTO.getNamaToko() != null
                && !toko.getNamaToko().equals(tokoUpdateDTO.getNamaToko())
                && tokoRepository.existsByNamaToko(tokoUpdateDTO.getNamaToko())) {
            throw new ConflictException("Nama toko sudah digunakan");
        }
        if (tokoUpdateDTO.getEmailToko() != null
                && !toko.getEmailToko().equals(tokoUpdateDTO.getEmailToko())
                && tokoRepository.existsByEmailToko(tokoUpdateDTO.getEmailToko())) {
            throw new ConflictException("Email toko sudah digunakan");
        }

        if (tokoUpdateDTO.getNamaToko() != null) {
            toko.setNamaToko(tokoUpdateDTO.getNamaToko());
        }
        if (tokoUpdateDTO.getDeskripsiToko() != null) {
            toko.setDeskripsiToko(tokoUpdateDTO.getDeskripsiToko());
        }
        if (tokoUpdateDTO.getAlamatToko() != null) {
            toko.setAlamatToko(tokoUpdateDTO.getAlamatToko());
        }
        if (tokoUpdateDTO.getNoTelpToko() != null) {
            toko.setNoTelpToko(tokoUpdateDTO.getNoTelpToko());
        }
        if (tokoUpdateDTO.getEmailToko() != null) {
            toko.setEmailToko(tokoUpdateDTO.getEmailToko());
        }
        if (tokoUpdateDTO.getProfilePictureToko() != null) {
            String oldImage = toko.getProfilePictureToko();
            String newImage = validatedStoreImage(tokoUpdateDTO.getProfilePictureToko(), oldImage);
            toko.setProfilePictureToko(newImage);
            // Hanya foto toko ini sendiri yang dihapus, dan baru setelah commit
            if (oldImage != null && !oldImage.equals(newImage)) {
                imageUploadService.deleteAfterCommit(List.of(oldImage));
            }
        }
        toko.setUpdatedAt(LocalDateTime.now());

        TokoEntity updatedToko = tokoRepository.save(toko);
        log.info("Toko {} diperbarui", updatedToko.getIdToko());
        return new TokoDTO(updatedToko);
    }

    /**
     * URL foto toko dari klien harus file milik server di /uploads/stores/ yang belum dipakai entitas
     * lain (atau sudah foto toko ini). Nilai kosong berarti tanpa foto.
     */
    private String validatedStoreImage(String url, String currentImage) {
        if (url == null || url.isBlank()) {
            return null;
        }
        imageReferenceService.requireClientUrl(
                url, ImageUploadService.ImageType.STORE, currentImage, "URL foto toko tidak valid");
        return url;
    }

    /** Hanya toko kosong yang bisa dihapus; produk, kategori, dan pesanan mereferensikan toko. */
    @Transactional
    public Map<String, String> deleteToko(Integer idToko) {
        TokoEntity toko = ownedToko(idToko, "Tidak dapat menghapus toko milik orang lain");
        if (productRepository.existsByToko(toko) || categoryRepository.existsByToko(toko)
                || orderRepository.existsByToko(toko)) {
            throw new ConflictException(
                    "Toko masih memiliki produk, kategori, atau pesanan sehingga tidak dapat dihapus");
        }
        tokoRepository.delete(toko);
        log.info("Toko {} dihapus", idToko);
        return Map.of("status", "success", "message", "Toko berhasil dihapus");
    }

    private TokoEntity findToko(Integer idToko) {
        return tokoRepository.findByIdToko(idToko).orElseThrow(() -> new NotFoundException("Toko tidak ditemukan"));
    }

    private TokoEntity ownedToko(Integer idToko, String forbiddenMessage) {
        TokoEntity toko = findToko(idToko);
        if (!toko.getSeller().getUserId().equals(CurrentUser.requireId())) {
            throw new ForbiddenException(forbiddenMessage);
        }
        return toko;
    }

    private static PageResponseDTO<TokoDTO> toPage(Page<TokoEntity> page) {
        return PageResponseDTO.of(page.map(TokoDTO::new));
    }
}
