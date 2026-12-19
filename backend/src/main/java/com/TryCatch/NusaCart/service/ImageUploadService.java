package com.TryCatch.NusaCart.service;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import com.TryCatch.NusaCart.config.AppProperties;

import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;

/**
 * Menyimpan gambar unggahan dan menghapus file milik aplikasi. Path file selalu dibuat server
 * (UUID + ekstensi dari isi file, bukan dari klien) dan penghapusan hanya menerima URL berbentuk
 * {@code /uploads/{profiles|stores|products}/{uuid}.{ext}}.
 */
@Service
@Slf4j
public class ImageUploadService {

    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;
    static final int MAX_DIMENSION = 8000;
    static final long MAX_PIXELS = 40_000_000L;

    /** URL file milik aplikasi; satu-satunya bentuk yang boleh disimpan atau dihapus. */
    private static final Pattern MANAGED_URL = Pattern.compile(
            "^/uploads/(profiles|stores|products)/"
                    + "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
                    + "\\.(?i:jpg|jpeg|png|gif|webp)$");

    private final Path baseDir;

    @Autowired
    public ImageUploadService(AppProperties appProperties) {
        this(appProperties.getUpload().getDir());
    }

    public ImageUploadService(String uploadDir) {
        this.baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public enum ImageType {
        PROFILE("profiles", 640, 640, 0.85f),
        PRODUCT("products", 800, 800, 0.85f),
        STORE("stores", 640, 640, 0.85f);

        private final String subDirectory;
        private final int maxWidth;
        private final int maxHeight;
        private final float quality;

        ImageType(String subDirectory, int maxWidth, int maxHeight, float quality) {
            this.subDirectory = subDirectory;
            this.maxWidth = maxWidth;
            this.maxHeight = maxHeight;
            this.quality = quality;
        }

        public String getSubDirectory() { return subDirectory; }
        public int getMaxWidth() { return maxWidth; }
        public int getMaxHeight() { return maxHeight; }
        public float getQuality() { return quality; }
    }

    /**
     * Memvalidasi isi file (bukan Content-Type/ekstensi dari klien), mengompresnya, lalu menyimpannya.
     *
     * @return URL {@code /uploads/...} file baru
     * @throws IllegalArgumentException jika file kosong, terlalu besar, atau bukan gambar JPEG/PNG/GIF/WebP
     */
    public String store(MultipartFile file, ImageType type) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File gambar tidak boleh kosong");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Ukuran file tidak boleh lebih dari 5MB");
        }
        try {
            byte[] bytes = file.getBytes();
            String ext = detectExtension(bytes);
            if (ext == null) {
                throw new IllegalArgumentException("File harus berupa gambar JPEG, PNG, WebP, atau GIF");
            }
            BufferedImage image = null;
            if (!ext.equals("webp")) {
                // ImageIO tidak punya decoder WebP bawaan; WebP hanya divalidasi lewat header RIFF.
                image = decodeWithinLimits(bytes);
                if (image == null) {
                    throw new IllegalArgumentException("File harus berupa gambar JPEG, PNG, WebP, atau GIF");
                }
            }

            Path dir = baseDir.resolve(type.getSubDirectory());
            Files.createDirectories(dir);
            String fileName = UUID.randomUUID() + "." + ext;
            Path target = dir.resolve(fileName).normalize();
            if (!target.startsWith(baseDir)) {
                throw new IllegalArgumentException("Path file tidak valid");
            }
            if (image == null) {
                Files.write(target, bytes);
            } else {
                Thumbnails.of(image)
                        .size(type.getMaxWidth(), type.getMaxHeight())
                        .outputQuality(type.getQuality())
                        .keepAspectRatio(true)
                        .toFile(target.toFile());
            }
            String url = "/uploads/" + type.getSubDirectory() + "/" + fileName;
            log.info("Image stored: {}", url);
            return url;
        } catch (IOException e) {
            log.error("Gagal menyimpan gambar: {}", e.getMessage(), e);
            throw new IllegalStateException("Gagal menyimpan gambar", e);
        }
    }

    /**
     * Membaca dimensi dari header lalu men-decode. Gambar di atas {@value #MAX_DIMENSION} piksel per sisi atau
     * {@value #MAX_PIXELS} piksel total ditolak sebelum di-decode: file kecil berdimensi raksasa ("decompression
     * bomb") akan menghabiskan memori saat di-decode. Null jika isi file rusak atau formatnya tidak dikenali.
     */
    private static BufferedImage decodeWithinLimits(byte[] bytes) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = input == null ? null : ImageIO.getImageReaders(input);
            if (readers == null || !readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_DIMENSION || height > MAX_DIMENSION || (long) width * height > MAX_PIXELS) {
                    throw new IllegalArgumentException("Dimensi gambar terlalu besar (maksimal " + MAX_DIMENSION
                            + "x" + MAX_DIMENSION + " piksel dan " + MAX_PIXELS / 1_000_000 + " megapiksel)");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | IndexOutOfBoundsException | IllegalStateException e) {
            return null; // header cocok tetapi isi rusak
        }
    }

    public boolean isManagedUrl(String url) {
        return url != null && MANAGED_URL.matcher(url).matches();
    }

    /** True jika {@code url} adalah URL file milik aplikasi untuk tipe {@code type}. */
    public boolean isManagedUrl(String url, ImageType type) {
        return isManagedUrl(url) && url.startsWith("/uploads/" + type.getSubDirectory() + "/");
    }

    /**
     * Menghapus file milik aplikasi. Hanya dipanggil dengan URL yang tersimpan di entitas yang sedang
     * diubah, atau file yang baru saja dibuat server; tidak pernah dengan path pilihan klien.
     *
     * @throws IllegalArgumentException jika {@code url} bukan URL file milik aplikasi
     */
    public void deleteManagedFile(String url) {
        if (!isManagedUrl(url)) {
            throw new IllegalArgumentException("URL gambar tidak valid");
        }
        Path path = baseDir.resolve(url.substring("/uploads/".length())).normalize();
        if (!path.startsWith(baseDir)) {
            throw new IllegalArgumentException("URL gambar tidak valid");
        }
        try {
            if (Files.deleteIfExists(path)) {
                log.info("Deleted image: {}", url);
            }
        } catch (IOException e) {
            log.warn("Could not delete image {}: {}", url, e.getMessage());
        }
    }

    /** Menghapus file bila URL-nya milik aplikasi; URL lain (kosong, eksternal, data lama) dilewati. */
    public void deleteQuietly(String url) {
        if (isManagedUrl(url)) {
            deleteManagedFile(url);
        }
    }

    /**
     * Menghapus file lama setelah transaksi yang mengubah URL-nya commit. Wajib dipanggil di dalam
     * transaksi aktif; bila transaksi rollback, file tetap ada.
     */
    public void deleteAfterCommit(Collection<String> urls) {
        List<String> managed = urls.stream().filter(this::isManagedUrl).distinct().toList();
        if (managed.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException("Penghapusan file harus dijadwalkan dari dalam transaksi");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                managed.forEach(ImageUploadService.this::deleteQuietly);
            }
        });
    }

    /** Mengenali format dari magic bytes; null jika bukan JPEG/PNG/GIF/WebP. */
    private static String detectExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "png";
        }
        if (b.length >= 6 && new String(b, 0, 6, StandardCharsets.US_ASCII).startsWith("GIF8")) {
            return "gif";
        }
        if (b.length >= 12 && new String(b, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                && new String(b, 8, 4, StandardCharsets.US_ASCII).equals("WEBP")) {
            return "webp";
        }
        return null;
    }
}
