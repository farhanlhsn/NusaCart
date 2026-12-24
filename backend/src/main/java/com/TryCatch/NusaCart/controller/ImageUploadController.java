package com.TryCatch.NusaCart.controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.TryCatch.NusaCart.service.ImageUploadService;
import com.TryCatch.NusaCart.service.ImageUploadService.ImageType;
import com.TryCatch.NusaCart.service.UserService;

import lombok.extern.slf4j.Slf4j;

/**
 * Endpoint upload gambar. Upload hanya menyimpan file baru dan mengembalikan URL-nya; tidak ada
 * file lama yang dihapus atas permintaan klien (parameter {@code oldImageUrl}/{@code oldImageUrls}
 * diabaikan). Penghapusan dilakukan service pemilik entitas setelah commit.
 */
@RestController
@RequestMapping("/api/images")
@Slf4j
public class ImageUploadController {

    @Autowired
    private ImageUploadService imageUploadService;

    @Autowired
    private UserService userService;

    /** Upload gambar profil pengguna; URL langsung disimpan ke profil, file lama dihapus setelah commit. */
    @PostMapping("/upload/profile")
    public ResponseEntity<Map<String, String>> uploadProfileImage(@RequestParam("file") MultipartFile file) {
        String imageUrl = imageUploadService.store(file, ImageType.PROFILE);
        try {
            Map<String, String> response = new HashMap<>(userService.updateProfileImage(imageUrl));
            response.put("fileName", imageUrl.substring(imageUrl.lastIndexOf('/') + 1));
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            imageUploadService.deleteQuietly(imageUrl);
            throw e;
        }
    }

    @PostMapping("/upload/product")
    public ResponseEntity<Map<String, String>> uploadProductImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(uploaded(imageUploadService.store(file, ImageType.PRODUCT)));
    }

    @PostMapping("/upload/store")
    public ResponseEntity<Map<String, String>> uploadStoreImage(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(uploaded(imageUploadService.store(file, ImageType.STORE)));
    }

    @PostMapping("/upload/product/multiple")
    public ResponseEntity<Map<String, Object>> uploadMultipleProductImages(
            @RequestParam("files") MultipartFile[] files) {
        if (files == null || files.length == 0) {
            throw new IllegalArgumentException("Minimal harus upload 1 foto produk");
        }
        if (files.length > 5) {
            throw new IllegalArgumentException("Maksimal hanya bisa upload 5 foto produk");
        }
        List<String> urls = new ArrayList<>();
        try {
            for (MultipartFile file : files) {
                urls.add(imageUploadService.store(file, ImageType.PRODUCT));
            }
        } catch (RuntimeException e) {
            urls.forEach(imageUploadService::deleteQuietly);
            throw e;
        }
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Semua gambar berhasil diupload",
                "imageUrls", urls));
    }

    /** Upload universal; {@code type} = PROFILE, PRODUCT, atau STORE. */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, String>> uploadImage(
            @RequestParam("file") MultipartFile file, @RequestParam("type") String type) {
        ImageType imageType;
        try {
            imageType = ImageType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Tipe gambar tidak valid. Gunakan: PROFILE, PRODUCT, atau STORE");
        }
        return ResponseEntity.ok(uploaded(imageUploadService.store(file, imageType)));
    }

    private Map<String, String> uploaded(String imageUrl) {
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Gambar berhasil diupload dan dikompres");
        response.put("imageUrl", imageUrl);
        response.put("fileName", imageUrl.substring(imageUrl.lastIndexOf('/') + 1));
        return response;
    }
}
