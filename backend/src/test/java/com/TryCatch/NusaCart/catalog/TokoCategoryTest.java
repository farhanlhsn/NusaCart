package com.TryCatch.NusaCart.catalog;

import static com.TryCatch.NusaCart.catalog.CatalogFixtures.as;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.column;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.json;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.read;
import static com.TryCatch.NusaCart.catalog.CatalogFixtures.token;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.repository.CategoryRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.service.notification.WhatsAppClient;
import com.fasterxml.jackson.databind.JsonNode;

/** Toko (satu per seller, pagination di DB) dan kategori (hapus yang masih dipakai, pagination). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TokoCategoryTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ApplicationContext context;
    @Autowired private TokoRepository tokoRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @MockBean private WhatsAppClient whatsAppClient;

    private CatalogFixtures fx;

    @BeforeEach
    void setUp() {
        fx = new CatalogFixtures(context);
    }

    @Test
    void secondStoreForSellerIs409() throws Exception {
        UserEntity user = fx.buyer();

        registerSeller(user).andExpect(status().isCreated());
        registerSeller(user)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value("Anda sudah memiliki toko"));
        assertThat(tokoRepository.findBySeller(user)).hasSize(1);

        // Nama toko yang sudah dipakai juga konflik.
        String takenName = tokoRepository.findBySeller(user).get(0).getNamaToko();
        registerSeller(fx.buyer(), takenName, UUID.randomUUID() + "@toko.test")
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentSellerRegistrationCreatesOneStore() throws Exception {
        UserEntity user = fx.buyer();
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Integer> statuses = new ArrayList<>();
        try {
            List<Future<Integer>> results = List.of(
                    pool.submit(() -> {
                        start.await(10, TimeUnit.SECONDS);
                        return registerSeller(user).andReturn().getResponse().getStatus();
                    }),
                    pool.submit(() -> {
                        start.await(10, TimeUnit.SECONDS);
                        return registerSeller(user).andReturn().getResponse().getStatus();
                    }));
            for (Future<Integer> result : results) {
                statuses.add(result.get(30, TimeUnit.SECONDS));
            }
        } finally {
            pool.shutdownNow();
        }
        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
        assertThat(tokoRepository.findBySeller(user)).hasSize(1);
    }

    @Test
    void deleteCategoryWithProductsIs409() throws Exception {
        TokoEntity toko = fx.store();
        UserEntity seller = toko.getSeller();
        CategoryEntity used = fx.category(toko);
        CategoryEntity empty = fx.category(toko);
        fx.product(toko, "Aktif " + token(), 10_000, 1, true, used);
        fx.product(toko, "Nonaktif " + token(), 10_000, 1, false, used);

        mockMvc.perform(delete("/api/categories/" + used.getIdCategory()).with(as(seller)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"))
                .andExpect(jsonPath("$.message").value(
                        "Kategori masih dipakai oleh 1 produk. Pindahkan produk ke kategori lain terlebih dahulu."));
        assertThat(categoryRepository.findById(used.getIdCategory())).isPresent();

        mockMvc.perform(delete("/api/categories/" + empty.getIdCategory()).with(as(fx.store().getSeller())))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/categories/" + empty.getIdCategory()).with(as(seller)))
                .andExpect(status().isOk());
        assertThat(categoryRepository.findById(empty.getIdCategory())).isEmpty();
        mockMvc.perform(delete("/api/categories/" + empty.getIdCategory()).with(as(seller)))
                .andExpect(status().isNotFound());
    }

    /** Produk nonaktif (termasuk yang dihapus soft) tidak menghalangi; kategorinya dikosongkan. */
    @Test
    void categoryUsedOnlyByInactiveProductsCanBeDeleted() throws Exception {
        TokoEntity toko = fx.store();
        CategoryEntity category = fx.category(toko);
        ProductEntity inactive = fx.product(toko, "Nonaktif " + token(), 10_000, 1, false, category);

        mockMvc.perform(delete("/api/categories/" + category.getIdCategory()).with(as(toko.getSeller())))
                .andExpect(status().isOk());

        assertThat(categoryRepository.findById(category.getIdCategory())).isEmpty();
        ProductEntity stored = productRepository.findByProductId(inactive.getProductId()).orElseThrow();
        assertThat(stored.getCategory()).isNull();
        assertThat(stored.getIsActive()).isFalse();
    }

    @Test
    void deleteStoreInUseIs409() throws Exception {
        TokoEntity withProduct = fx.store();
        fx.product(withProduct, "Masih Dijual " + token());
        TokoEntity withCategory = fx.store();
        fx.category(withCategory);
        TokoEntity empty = fx.store();

        for (TokoEntity toko : List.of(withProduct, withCategory)) {
            mockMvc.perform(delete("/api/toko/" + toko.getIdToko()).with(as(toko.getSeller())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CONFLICT"));
            assertThat(tokoRepository.findById(toko.getIdToko())).isPresent();
        }
        mockMvc.perform(delete("/api/toko/" + empty.getIdToko()).with(as(withProduct.getSeller())))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/toko/" + empty.getIdToko()).with(as(empty.getSeller())))
                .andExpect(status().isOk());
        assertThat(tokoRepository.findById(empty.getIdToko())).isEmpty();
    }

    @Test
    void tokoListPaginatesInDb() throws Exception {
        String token = token();
        for (int i = 0; i < 3; i++) {
            TokoEntity toko = fx.store();
            toko.setNamaToko("Toko " + token + " " + i);
            tokoRepository.save(toko);
        }

        Statistics stats = fx.measure(() -> {
            JsonNode page = getJson("/api/toko?page=0&size=2");
            assertThat(page.path("content")).hasSize(2);
            assertThat(page.path("page").asInt()).isZero();
            assertThat(page.path("size").asInt()).isEqualTo(2);
            assertThat(page.path("totalElements").asLong()).isEqualTo(tokoRepository.count());
            assertThat(page.path("totalPages").asInt()).isEqualTo((int) Math.ceil(tokoRepository.count() / 2.0));
            assertThat(page.has("totalItems")).isFalse();
        });
        assertThat(stats.getEntityStatistics(TokoEntity.class.getName()).getLoadCount())
                .as("hanya toko di halaman yang dimuat").isLessThanOrEqualTo(2);

        JsonNode first = getJson("/api/toko/search?name=" + token + "&page=0&size=2");
        assertThat(first.path("totalElements").asLong()).isEqualTo(3);
        assertThat(first.path("totalPages").asInt()).isEqualTo(2);
        assertThat(column(first, "namaToko")).containsExactly("Toko " + token + " 0", "Toko " + token + " 1");
        JsonNode second = getJson("/api/toko/search?name=" + token + "&page=1&size=2");
        assertThat(column(second, "namaToko")).containsExactly("Toko " + token + " 2");

        mockMvc.perform(get("/api/toko?size=101")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        mockMvc.perform(get("/api/toko?page=-1")).andExpect(status().isBadRequest());
    }

    @Test
    void categoryListsPaginateInDb() throws Exception {
        TokoEntity toko = fx.store();
        for (int i = 0; i < 3; i++) {
            fx.category(toko);
        }
        fx.category(fx.store());

        JsonNode byToko = getJson("/api/categories/toko/" + toko.getIdToko() + "?page=1&size=2");
        assertThat(byToko.path("content")).hasSize(1);
        assertThat(byToko.path("totalElements").asLong()).isEqualTo(3);
        assertThat(byToko.path("totalPages").asInt()).isEqualTo(2);

        JsonNode mine = read(mockMvc.perform(get("/api/categories/my-categories?size=10").with(as(toko.getSeller())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(mine.path("totalElements").asLong()).isEqualTo(3);
        assertThat(column(mine, "idToko")).containsOnly(String.valueOf(toko.getIdToko()));

        JsonNode all = getJson("/api/categories?page=0&size=2");
        assertThat(all.path("content")).hasSize(2);
        assertThat(all.path("totalElements").asLong()).isEqualTo(categoryRepository.count());

        mockMvc.perform(get("/api/categories/toko/999999999")).andExpect(status().isNotFound());
    }

    @Test
    void generalCategoriesArePublic() throws Exception {
        mockMvc.perform(get("/api/general-categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].value").value("ELEKTRONIK"))
                .andExpect(jsonPath("$[0].displayName").isNotEmpty());
    }

    // ---------------------------------------------------------------- helpers

    private ResultActions registerSeller(UserEntity user) throws Exception {
        return registerSeller(user, "Toko " + UUID.randomUUID(), UUID.randomUUID() + "@toko.test");
    }

    private ResultActions registerSeller(UserEntity user, String name, String email) throws Exception {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                user, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
        return mockMvc.perform(post("/api/seller/register").with(authentication(auth))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of(
                        "namaToko", name,
                        "alamatToko", "Jl. Merdeka 1, Bandung",
                        "noTelpToko", "081234567890",
                        "emailToko", email,
                        "descriptionToko", "Toko uji"))));
    }

    private JsonNode getJson(String url) throws Exception {
        return read(mockMvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString());
    }
}
