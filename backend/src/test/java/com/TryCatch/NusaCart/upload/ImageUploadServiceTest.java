package com.TryCatch.NusaCart.upload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import com.TryCatch.NusaCart.service.ImageUploadService;
import com.TryCatch.NusaCart.service.ImageUploadService.ImageType;

class ImageUploadServiceTest {

    @TempDir
    Path tempDir;

    private Path uploads;
    private ImageUploadService service;

    @BeforeEach
    void setUp() throws Exception {
        uploads = tempDir.resolve("uploads");
        Files.createDirectories(uploads);
        service = new ImageUploadService(uploads.toString());
    }

    static byte[] image(String format) throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, format, out);
        return out.toByteArray();
    }

    static byte[] blankPng(int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    /** Dimensi dibaca dari header sebelum di-decode: file kecil berdimensi raksasa tidak boleh menghabiskan memori. */
    @Test
    void rejectsOversizedDimensionsBeforeDecoding() throws Exception {
        for (int[] size : new int[][] {{8001, 1}, {1, 8001}, {6400, 6400}}) {
            byte[] bytes = blankPng(size[0], size[1]);
            assertThat(bytes.length).isLessThan(5 * 1024 * 1024);
            MockMultipartFile file = new MockMultipartFile("file", "besar.png", "image/png", bytes);
            assertThatThrownBy(() -> service.store(file, ImageType.PRODUCT))
                    .as("%dx%d", size[0], size[1])
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Dimensi gambar terlalu besar");
        }
        MockMultipartFile ok = new MockMultipartFile("file", "ok.png", "image/png", blankPng(4000, 3000));
        assertThat(service.store(ok, ImageType.PRODUCT)).startsWith("/uploads/products/");
    }

    @Test
    void rejectsTraversalUrl() throws Exception {
        Path secret = tempDir.resolve("secret.txt");
        Files.writeString(secret, "rahasia");

        assertThatThrownBy(() -> service.deleteManagedFile("/uploads/../secret.txt"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.deleteManagedFile("/uploads/products/../../../secret.txt"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.deleteManagedFile("/uploads/products/" + UUID.randomUUID() + ".png/../../x"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(secret).exists();
    }

    @Test
    void deleteManagedFileOnlyAcceptsServerShapedUrls() {
        assertThat(service.isManagedUrl("/uploads/products/" + UUID.randomUUID() + ".png")).isTrue();
        assertThat(service.isManagedUrl("/uploads/profiles/" + UUID.randomUUID() + ".JPG")).isTrue();
        assertThat(service.isManagedUrl("/uploads/other/" + UUID.randomUUID() + ".png")).isFalse();
        assertThat(service.isManagedUrl("/uploads/products/nama-bebas.png")).isFalse();
        assertThat(service.isManagedUrl("/uploads/products/" + UUID.randomUUID() + ".svg")).isFalse();
        assertThat(service.isManagedUrl("https://evil.example/uploads/products/" + UUID.randomUUID() + ".png")).isFalse();
        assertThat(service.isManagedUrl(null)).isFalse();
    }

    @Test
    void rejectsSvgAndFakeContentType() {
        MockMultipartFile fakePng = new MockMultipartFile(
                "file", "a.png", "image/png", "bukan gambar".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile svg = new MockMultipartFile("file", "a.svg", "image/svg+xml",
                "<svg xmlns=\"http://www.w3.org/2000/svg\"><script>alert(1)</script></svg>".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.store(fakePng, ImageType.PRODUCT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.store(svg, ImageType.PRODUCT))
                .isInstanceOf(IllegalArgumentException.class);
        // Magic bytes PNG tapi isi rusak: ImageIO tidak bisa mendekode
        byte[] truncated = new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};
        assertThatThrownBy(() -> service.store(
                new MockMultipartFile("file", "a.png", "image/png", truncated), ImageType.PRODUCT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(uploads.resolve("products")).satisfiesAnyOf(
                dir -> assertThat(dir).doesNotExist(),
                dir -> assertThat(dir.toFile().list()).isEmpty());
    }

    @Test
    void acceptsRealPng() throws Exception {
        // Nama dan Content-Type dari klien tidak dipercaya: ekstensi ditentukan dari isi file
        MockMultipartFile png = new MockMultipartFile("file", "../../evil.php", "text/plain", image("png"));

        String url = service.store(png, ImageType.PRODUCT);

        assertThat(url).matches("/uploads/products/[0-9a-f-]{36}\\.png");
        assertThat(service.isManagedUrl(url)).isTrue();
        assertThat(uploads.resolve(url.substring("/uploads/".length()))).exists();
    }

    @Test
    void acceptsJpegAndGifAndWebp() throws Exception {
        assertThat(service.store(new MockMultipartFile("file", "x", "image/jpeg", image("jpg")), ImageType.PROFILE))
                .endsWith(".jpg");
        assertThat(service.store(new MockMultipartFile("file", "x", "image/gif", image("gif")), ImageType.STORE))
                .endsWith(".gif");
        byte[] webp = "RIFF\u0010\u0000\u0000\u0000WEBPVP8 ".getBytes(StandardCharsets.ISO_8859_1);
        assertThat(service.store(new MockMultipartFile("file", "x", "image/webp", webp), ImageType.PRODUCT))
                .endsWith(".webp");
    }

    @Test
    void rejectsFileOverFiveMegabytes() {
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        assertThatThrownBy(() -> service.store(new MockMultipartFile("file", "x.png", "image/png", big), ImageType.PRODUCT))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void deletesOwnFile() throws Exception {
        String url = service.store(new MockMultipartFile("file", "x", "image/png", image("png")), ImageType.STORE);
        Path file = uploads.resolve(url.substring("/uploads/".length()));
        assertThat(file).exists();

        service.deleteManagedFile(url);

        assertThat(file).doesNotExist();
    }
}
