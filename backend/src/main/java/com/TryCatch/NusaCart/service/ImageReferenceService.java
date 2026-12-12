package com.TryCatch.NusaCart.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;

/**
 * Mencegah klien "mengklaim" file milik entitas lain: URL gambar yang dikirim klien hanya diterima
 * bila belum dipakai entitas mana pun (file baru hasil upload) atau sudah milik entitas yang diubah.
 */
@Service
public class ImageReferenceService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokoRepository tokoRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ImageUploadService imageUploadService;

    /**
     * Menolak URL dari klien yang bukan file milik server untuk {@code type}, atau yang sudah dipakai
     * entitas lain. {@code currentUrl} adalah gambar entitas yang sedang diubah (boleh dikirim ulang).
     */
    public void requireClientUrl(String url, ImageUploadService.ImageType type, String currentUrl, String message) {
        if (!imageUploadService.isManagedUrl(url, type)
                || (!url.equals(currentUrl) && isReferenced(url))) {
            throw new IllegalArgumentException(message);
        }
    }

    public boolean isReferenced(String url) {
        return userRepository.existsByProfilePicture(url)
                || tokoRepository.existsByProfilePictureToko(url)
                || productRepository.existsByImageUrl(url);
    }
}
