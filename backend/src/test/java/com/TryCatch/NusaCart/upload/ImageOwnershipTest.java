package com.TryCatch.NusaCart.upload;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.TryCatch.NusaCart.service.ImageUploadService;
import com.TryCatch.NusaCart.service.ImageUploadService.ImageType;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;

/** Upload tidak menghapus file; file lama dihapus setelah commit dan hanya jika milik entitas yang diubah. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ImageOwnershipTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private TokoRepository tokoRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private ImageUploadService imageUploadService;
    @Value("${app.upload.dir}") private String uploadDir;
    @Autowired private PlatformTransactionManager txManager;
    @MockBean private WhatsAppClient whatsAppClient;

    private Path file(String url) {
        return Paths.get(uploadDir).toAbsolutePath().normalize().resolve(url.substring("/uploads/".length()));
    }

    private String newFile(ImageType type) throws Exception {
        return imageUploadService.store(
                new MockMultipartFile("file", "x.png", "image/png", ImageUploadServiceTest.image("png")), type);
    }

    private static UsernamePasswordAuthenticationToken auth(UserEntity user, String role) {
        return new UsernamePasswordAuthenticationToken(user, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private UserEntity seller() {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        user.setRoles(new HashSet<>(Set.of(UserRole.USER, UserRole.SELLER)));
        return userRepository.save(user);
    }

    private TokoEntity toko(UserEntity seller, String image) {
        TokoEntity toko = new TokoEntity();
        toko.setNamaToko("Toko " + UUID.randomUUID());
        toko.setAlamatToko("Jl. Uji 1");
        toko.setSeller(seller);
        toko.setNoTelpToko("081234567890");
        toko.setEmailToko(UUID.randomUUID() + "@toko.test");
        toko.setProfilePictureToko(image);
        toko.setCreatedAt(LocalDateTime.now());
        return tokoRepository.save(toko);
    }

    private ProductEntity product(TokoEntity toko, List<String> images) {
        return productRepository.save(ProductEntity.builder()
                .productName("Produk " + UUID.randomUUID()).description("d").price(1000.0).stock(5)
                .toko(toko).imageUrls(new ArrayList<>(images)).generalCategory(GeneralCategory.values()[0])
                .isActive(true).build());
    }

    @Test
    void uploadDoesNotDeleteOldFiles() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        String victim = newFile(ImageType.PRODUCT);
        String victimStore = newFile(ImageType.STORE);

        mockMvc.perform(multipart("/api/images/upload/product")
                .file(new MockMultipartFile("file", "x.png", "image/png", ImageUploadServiceTest.image("png")))
                .param("oldImageUrl", victim).with(authentication(auth(user, "USER"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.imageUrl").isString());
        mockMvc.perform(multipart("/api/images/upload/store")
                .file(new MockMultipartFile("file", "x.png", "image/png", ImageUploadServiceTest.image("png")))
                .param("oldImageUrl", victimStore).with(authentication(auth(user, "USER"))))
                .andExpect(status().isOk());
        mockMvc.perform(multipart("/api/images/upload/product/multiple")
                .file(new MockMultipartFile("files", "x.png", "image/png", ImageUploadServiceTest.image("png")))
                .param("oldImageUrls", victim, "/uploads/../pom.xml").with(authentication(auth(user, "USER"))))
                .andExpect(status().isOk());

        assertThat(file(victim)).exists();
        assertThat(file(victimStore)).exists();
    }

    @Test
    void uploadRejectsFakeImage() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        mockMvc.perform(multipart("/api/images/upload/product")
                .file(new MockMultipartFile("file", "x.png", "image/png", "<svg/>".getBytes()))
                .with(authentication(auth(user, "USER"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void profileUploadDeletesOwnPreviousPictureAfterCommit() throws Exception {
        UserEntity user = createVerifiedUser(userRepository, passwordEncoder, "Password1");
        String old = newFile(ImageType.PROFILE);
        user.setProfilePicture(old);
        userRepository.save(user);

        String body = mockMvc.perform(multipart("/api/images/upload/profile")
                .file(new MockMultipartFile("file", "x.png", "image/png", ImageUploadServiceTest.image("png")))
                .param("oldImageUrl", "/uploads/../pom.xml").with(authentication(auth(user, "USER"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        String fresh = userRepository.findByUserId(user.getUserId()).orElseThrow().getProfilePicture();
        assertThat(fresh).isNotEqualTo(old);
        assertThat(body).contains(fresh).doesNotContain(old);
        assertThat(file(fresh)).exists();
        assertThat(file(old)).doesNotExist();
    }

    @Test
    void tokoUpdateDeletesOldPictureOnlyAfterCommitAndRejectsForeignUrls() throws Exception {
        UserEntity seller = seller();
        String old = newFile(ImageType.STORE);
        TokoEntity toko = toko(seller, old);
        String otherStoreFile = newFile(ImageType.STORE);
        toko(seller(), otherStoreFile);

        // URL eksternal, path traversal, dan file toko lain ditolak; file lama tetap ada
        for (String bad : List.of("https://evil.example/a.png", "/uploads/../pom.xml", otherStoreFile)) {
            putToko(seller, toko, bad).andExpect(status().isBadRequest());
        }
        assertThat(file(old)).exists();
        assertThat(file(otherStoreFile)).exists();

        String fresh = newFile(ImageType.STORE);
        putToko(seller, toko, fresh).andExpect(status().isOk());

        assertThat(tokoRepository.findByIdToko(toko.getIdToko()).orElseThrow().getProfilePictureToko()).isEqualTo(fresh);
        assertThat(file(old)).doesNotExist();
        assertThat(file(fresh)).exists();
    }

    @Test
    void productUpdateHonoursExistingImageUrlsAndDeletesRemovedFilesAfterCommit() throws Exception {
        UserEntity seller = seller();
        String a = newFile(ImageType.PRODUCT);
        String b = newFile(ImageType.PRODUCT);
        ProductEntity product = product(toko(seller, null), List.of(a, b));

        // Hanya kirim existingImageUrls (tanpa file baru): b dihapus
        putProduct(seller, product, "{\"existingImageUrls\":[\"" + a + "\"]}", null).andExpect(status().isOk());
        assertThat(imagesOf(product))
                .containsExactly(a);
        assertThat(file(a)).exists();
        assertThat(file(b)).doesNotExist();

        // Gambar baru ditambahkan, yang dipertahankan tetap ada
        putProduct(seller, product, "{\"existingImageUrls\":[\"" + a + "\"]}",
                new MockMultipartFile("images", "n.png", "image/png", ImageUploadServiceTest.image("png")))
                .andExpect(status().isOk());
        List<String> after = imagesOf(product);
        assertThat(after).hasSize(2).contains(a);
        after.forEach(url -> assertThat(file(url)).exists());
    }

    @Test
    void productUpdateCannotAdoptOrDeleteOthersFilesAndFailureKeepsFiles() throws Exception {
        UserEntity seller = seller();
        String mine = newFile(ImageType.PRODUCT);
        String theirs = newFile(ImageType.PRODUCT);
        ProductEntity product = product(toko(seller, null), List.of(mine));
        product(toko(seller(), null), List.of(theirs));

        putProduct(seller, product, "{\"existingImageUrls\":[\"" + theirs + "\"]}", null)
                .andExpect(status().isBadRequest());
        putProduct(seller, product, "{\"existingImageUrls\":[\"/uploads/../pom.xml\"]}", null)
                .andExpect(status().isBadRequest());
        putProduct(seller, product, "{\"existingImageUrls\":[]}", null).andExpect(status().isBadRequest());

        assertThat(imagesOf(product))
                .containsExactly(mine);
        assertThat(file(mine)).exists();
        assertThat(file(theirs)).exists();
    }

    @Test
    void storeResaveKeepsLegacyExternalPicture() throws Exception {
        UserEntity seller = seller();
        String legacy = "https://cdn.example/lama.png";
        TokoEntity toko = toko(seller, legacy);

        mockMvc.perform(put("/api/toko/" + toko.getIdToko()).with(authentication(auth(seller, "SELLER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"namaToko\":\"Nama Baru " + UUID.randomUUID() + "\",\"profilePictureToko\":\"" + legacy + "\"}"))
                .andExpect(status().isOk());

        assertThat(tokoRepository.findByIdToko(toko.getIdToko()).orElseThrow().getProfilePictureToko()).isEqualTo(legacy);
    }

    @Test
    void productUpdateKeepsLegacyImageUrl() throws Exception {
        UserEntity seller = seller();
        String legacy = "/uploads/products/gambar-lama.PNG";
        String b = newFile(ImageType.PRODUCT);
        ProductEntity product = product(toko(seller, null), List.of(legacy, b));

        putProduct(seller, product, "{\"existingImageUrls\":[\"" + legacy + "\"]}", null).andExpect(status().isOk());

        assertThat(imagesOf(product)).containsExactly(legacy);
        assertThat(file(b)).doesNotExist();
    }

    private List<String> imagesOf(ProductEntity product) {
        return new TransactionTemplate(txManager).execute(status -> new ArrayList<>(
                productRepository.findByProductId(product.getProductId()).orElseThrow().getImageUrls()));
    }

    private ResultActions putToko(UserEntity seller, TokoEntity toko, String picture) throws Exception {
        return mockMvc.perform(put("/api/toko/" + toko.getIdToko()).with(authentication(auth(seller, "SELLER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"profilePictureToko\":\"" + picture + "\"}"));
    }

    private ResultActions putProduct(UserEntity seller, ProductEntity product, String data, MockMultipartFile image)
            throws Exception {
        MockMultipartHttpServletRequestBuilder multipart = multipart(HttpMethod.PUT, "/api/products/" + product.getProductId());
        if (image != null) {
            multipart.file(image);
        }
        var req = multipart.param("productData", data).with(authentication(auth(seller, "SELLER")));
        return mockMvc.perform(req);
    }
}
