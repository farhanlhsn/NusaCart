package com.TryCatch.NusaCart.support;

import static com.TryCatch.NusaCart.auth.AuthTestSupport.createVerifiedUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.TryCatch.NusaCart.entity.AddressEntity;
import com.TryCatch.NusaCart.entity.CategoryEntity;
import com.TryCatch.NusaCart.entity.PaymentMethodEntity;
import com.TryCatch.NusaCart.entity.ProductEntity;
import com.TryCatch.NusaCart.entity.TokoEntity;
import com.TryCatch.NusaCart.entity.UserEntity;
import com.TryCatch.NusaCart.enums.GeneralCategory;
import com.TryCatch.NusaCart.enums.UserRole;
import com.TryCatch.NusaCart.repository.AddressRepository;
import com.TryCatch.NusaCart.repository.CategoryRepository;
import com.TryCatch.NusaCart.repository.PaymentMethodRepository;
import com.TryCatch.NusaCart.repository.ProductRepository;
import com.TryCatch.NusaCart.repository.TokoRepository;
import com.TryCatch.NusaCart.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Data uji ulasan, chat, alamat, dan analitik. Dibuat langsung lewat repository/JDBC; DB H2 dipakai bersama
 * semua tes, jadi setiap tes memakai user dan toko baru.
 */
public final class Fixtures {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final ZoneId WIB = ZoneId.of("Asia/Jakarta");

    private final UserRepository users;
    private final TokoRepository tokos;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final AddressRepository addresses;
    private final PaymentMethodRepository paymentMethods;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    public Fixtures(ApplicationContext context) {
        this.users = context.getBean(UserRepository.class);
        this.tokos = context.getBean(TokoRepository.class);
        this.categories = context.getBean(CategoryRepository.class);
        this.products = context.getBean(ProductRepository.class);
        this.addresses = context.getBean(AddressRepository.class);
        this.paymentMethods = context.getBean(PaymentMethodRepository.class);
        this.passwordEncoder = context.getBean(PasswordEncoder.class);
        this.jdbc = context.getBean(JdbcTemplate.class);
    }

    public UserEntity buyer() {
        return createVerifiedUser(users, passwordEncoder, "Password1");
    }

    /** Toko baru dengan seller baru. */
    public TokoEntity store() {
        UserEntity seller = buyer();
        seller.setRoles(new HashSet<>(Set.of(UserRole.USER, UserRole.SELLER)));
        seller = users.save(seller);
        TokoEntity toko = new TokoEntity();
        toko.setNamaToko("Toko " + UUID.randomUUID());
        toko.setAlamatToko("Jl. Uji 1, Kota Bandung, Jawa Barat");
        toko.setSeller(seller);
        toko.setNoTelpToko("081234567890");
        toko.setEmailToko(UUID.randomUUID() + "@toko.test");
        return tokos.save(toko);
    }

    public CategoryEntity category(TokoEntity toko, String name) {
        CategoryEntity category = new CategoryEntity();
        category.setNamaCategory(name + " " + UUID.randomUUID().toString().substring(0, 8));
        category.setToko(toko);
        return categories.save(category);
    }

    public ProductEntity product(TokoEntity toko, double price) {
        return product(toko, price, null);
    }

    public ProductEntity product(TokoEntity toko, double price, CategoryEntity category) {
        return products.save(ProductEntity.builder()
                .productName("Produk " + UUID.randomUUID()).description("d").price(price).stock(100).toko(toko)
                .category(category).imageUrls(new ArrayList<>(List.of("/uploads/products/uji.png")))
                .generalCategory(GeneralCategory.values()[0]).isActive(true).build());
    }

    /** Alamat utama baru milik user, langsung lewat repository. */
    public AddressEntity address(UserEntity user) {
        return addresses.save(AddressEntity.builder()
                .user(user).namaPenerima("Penerima").jalan("Jl. Melati 1").kelurahan("Kel").kecamatan("Kec")
                .kotaKabupaten("Kota").provinsi("Prov").kodePos("12345").phoneNumber("081200000000")
                .isUtama(true).build());
    }

    public PaymentMethodEntity paymentMethod() {
        return paymentMethods.save(PaymentMethodEntity.builder()
                .name("Transfer Bank").type("BANK_TRANSFER").isActive(true).build());
    }

    /** Pesanan yang ditulis langsung ke tabel; nilai kolom status mentah (termasuk nilai lama). */
    public OrderRow order(UserEntity buyer, String orderStatus) {
        return new OrderRow(buyer, orderStatus);
    }

    /** Pembangun baris {@code orders} + {@code order_items}. Default: pesanan baru (toko & checkoutId terisi). */
    public final class OrderRow {
        private final UserEntity buyer;
        private final String orderStatus;
        private String paymentStatus = "PAID";
        private LocalDateTime createdAt = LocalDateTime.of(2025, 1, 1, 10, 0);
        private boolean legacy;
        private AddressEntity address;
        private final List<Object[]> items = new ArrayList<>();

        private OrderRow(UserEntity buyer, String orderStatus) {
            this.buyer = buyer;
            this.orderStatus = orderStatus;
        }

        public OrderRow paymentStatus(String value) {
            this.paymentStatus = value;
            return this;
        }

        /**
         * Pesanan dibuat pada waktu WIB ini. Disimpan seperti {@code OrderService} menyimpannya: waktu lokal zona
         * JVM pada saat yang sama (sama persis bila JVM berjalan di Asia/Jakarta).
         */
        public OrderRow at(LocalDateTime wib) {
            this.createdAt = wib.atZone(WIB).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
            return this;
        }

        /** Nilai mentah kolom {@code created_at}, tanpa konversi zona. */
        public OrderRow storedAt(LocalDateTime raw) {
            this.createdAt = raw;
            return this;
        }

        public OrderRow address(AddressEntity value) {
            this.address = value;
            return this;
        }

        /** Baris versi lama: tanpa toko, checkoutId, maupun harga satuan ({@code price} = subtotal baris). */
        public OrderRow legacy() {
            this.legacy = true;
            return this;
        }

        public OrderRow item(ProductEntity product, int quantity) {
            items.add(new Object[] {product, quantity});
            return this;
        }

        public Long insert() {
            double total = 0;
            for (Object[] line : items) {
                total += ((ProductEntity) line[0]).getPrice() * (Integer) line[1];
            }
            ProductEntity first = (ProductEntity) items.get(0)[0];
            Long orderId = Fixtures.this.insert("INSERT INTO orders (user_user_id, total, subtotal, created_at,"
                    + " address_id, payment_method_id, payment_status, order_status, toko_id, checkout_id)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    buyer.getUserId(), total, legacy ? null : total, Timestamp.valueOf(createdAt),
                    (address != null ? address : Fixtures.this.address(buyer)).getAddressId(),
                    paymentMethod().getId(), paymentStatus, orderStatus,
                    legacy ? null : first.getToko().getIdToko(), legacy ? null : UUID.randomUUID().toString());
            for (Object[] line : items) {
                ProductEntity product = (ProductEntity) line[0];
                int quantity = (Integer) line[1];
                Fixtures.this.insert("INSERT INTO order_items (order_id, product_product_id, quantity, price,"
                        + " unit_price) VALUES (?, ?, ?, ?, ?)",
                        orderId, product.getProductId(), quantity, product.getPrice() * quantity,
                        legacy ? null : product.getPrice());
            }
            return orderId;
        }
    }

    public Long insert(String sql, Object... args) {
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

    public JdbcTemplate jdbc() {
        return jdbc;
    }

    public static RequestPostProcessor as(UserEntity user) {
        return authentication(new UsernamePasswordAuthenticationToken(user, null, user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name())).toList()));
    }

    public static String json(Object value) throws Exception {
        return JSON.writeValueAsString(value);
    }

    public static JsonNode read(ResultActions result) throws Exception {
        return JSON.readTree(result.andReturn().getResponse().getContentAsString());
    }
}
