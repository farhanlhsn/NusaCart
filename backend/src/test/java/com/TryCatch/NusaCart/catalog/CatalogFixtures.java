package com.TryCatch.NusaCart.catalog;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.ReviewEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.repository.CategoryRepository;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.ReviewRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.persistence.EntityManagerFactory;

/** Data uji katalog yang dibuat langsung lewat repository (DB H2 dipakai bersama semua tes). */
final class CatalogFixtures {

    static final ObjectMapper JSON = new ObjectMapper();

    private final UserRepository users;
    private final TokoRepository tokos;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final ReviewRepository reviews;
    private final AddressRepository addresses;
    private final PaymentMethodRepository paymentMethods;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;
    private final Statistics statistics;

    CatalogFixtures(ApplicationContext context) {
        this.users = context.getBean(UserRepository.class);
        this.tokos = context.getBean(TokoRepository.class);
        this.categories = context.getBean(CategoryRepository.class);
        this.products = context.getBean(ProductRepository.class);
        this.reviews = context.getBean(ReviewRepository.class);
        this.addresses = context.getBean(AddressRepository.class);
        this.paymentMethods = context.getBean(PaymentMethodRepository.class);
        this.passwordEncoder = context.getBean(PasswordEncoder.class);
        this.jdbc = context.getBean(JdbcTemplate.class);
        this.statistics = context.getBean(EntityManagerFactory.class).unwrap(SessionFactory.class).getStatistics();
    }

    static String token() {
        return "uji" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
    }

    UserEntity buyer() {
        return createVerifiedUser(users, passwordEncoder, "Password1");
    }

    UserEntity seller() {
        UserEntity seller = buyer();
        seller.setRoles(new HashSet<>(Set.of(UserRole.USER, UserRole.SELLER)));
        return users.save(seller);
    }

    TokoEntity store() {
        return store(seller());
    }

    TokoEntity store(UserEntity seller) {
        TokoEntity toko = new TokoEntity();
        toko.setNamaToko("Toko " + UUID.randomUUID());
        toko.setAlamatToko("Jl. Uji 1, Kota Bandung, Jawa Barat");
        toko.setSeller(seller);
        toko.setNoTelpToko("081234567890");
        toko.setEmailToko(UUID.randomUUID() + "@toko.test");
        return tokos.save(toko);
    }

    CategoryEntity category(TokoEntity toko) {
        CategoryEntity category = new CategoryEntity();
        category.setNamaCategory("Kategori " + UUID.randomUUID().toString().substring(0, 8));
        category.setToko(toko);
        return categories.save(category);
    }

    ProductEntity product(TokoEntity toko, String name) {
        return product(toko, name, 10_000, 10, true, null);
    }

    ProductEntity product(TokoEntity toko, String name, double price, int stock, boolean active,
            CategoryEntity category) {
        return products.save(ProductEntity.builder()
                .productName(name).description("d").price(price).stock(stock).toko(toko).category(category)
                .imageUrls(new ArrayList<>(List.of("/uploads/products/uji.png")))
                .generalCategory(GeneralCategory.values()[0]).isActive(active).build());
    }

    ProductEntity imagelessProduct(TokoEntity toko) {
        return products.save(ProductEntity.builder()
                .productName("Tanpa Gambar " + token()).description("d").price(5_000.0).stock(5).toko(toko)
                .imageUrls(new ArrayList<>())
                .generalCategory(GeneralCategory.values()[0]).isActive(true).build());
    }

    void review(UserEntity user, ProductEntity product, int rating) {
        reviews.save(ReviewEntity.builder().user(user).product(product).rating(rating).comment("Ulasan uji").build());
    }

    AddressEntity address(UserEntity user) {
        return addresses.save(AddressEntity.builder()
                .user(user).namaPenerima("Penerima").jalan("Jl. Melati 1").kelurahan("Kel").kecamatan("Kec")
                .kotaKabupaten("Kota").provinsi("Prov").kodePos("12345").phoneNumber("081200000000")
                .isUtama(true).build());
    }

    PaymentMethodEntity paymentMethod() {
        return paymentMethods.save(PaymentMethodEntity.builder()
                .name("Transfer Bank").type("BANK_TRANSFER").isActive(true).build());
    }

    /** Pesanan satu item dengan nilai kolom status mentah (termasuk nilai lama seperti CONFIRMED). */
    Long order(UserEntity buyer, String orderStatus, String paymentStatus, ProductEntity product, int quantity) {
        Long orderId = insert("INSERT INTO orders (user_user_id, total, created_at, address_id, payment_method_id,"
                + " payment_status, order_status) VALUES (?, ?, ?, ?, ?, ?, ?)",
                buyer.getUserId(), product.getPrice() * quantity, Timestamp.valueOf(LocalDateTime.now()),
                address(buyer).getAddressId(), paymentMethod().getId(), paymentStatus, orderStatus);
        insert("INSERT INTO order_items (order_id, product_product_id, quantity, price) VALUES (?, ?, ?, ?)",
                orderId, product.getProductId(), quantity, product.getPrice() * quantity);
        return orderId;
    }

    private Long insert(String sql, Object... args) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[] {"id"});
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    /** Statistik Hibernate dinyalakan hanya selama {@code action}; mengembalikan statistiknya. */
    Statistics measure(ThrowingRunnable action) throws Exception {
        statistics.clear();
        statistics.setStatisticsEnabled(true);
        try {
            action.run();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
        return statistics;
    }

    interface ThrowingRunnable {
        void run() throws Exception;
    }

    static RequestPostProcessor as(UserEntity user) {
        return authentication(new UsernamePasswordAuthenticationToken(user, null, user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList()));
    }

    static String json(Object value) throws Exception {
        return JSON.writeValueAsString(value);
    }

    static JsonNode read(String body) throws Exception {
        return JSON.readTree(body);
    }

    static byte[] png() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    /** Nilai {@code field} setiap elemen {@code content} halaman, berurutan. */
    static List<String> column(JsonNode page, String field) {
        List<String> values = new ArrayList<>();
        page.path("content").forEach(node -> values.add(node.path(field).asText()));
        return values;
    }
}
