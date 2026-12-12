# Perbaikan Menyeluruh NusaCart: Rencana Implementasi

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Memperbaiki seluruh 262 temuan audit sehingga NusaCart aman dan alur belanja berjalan dari keranjang sampai pesanan selesai, dengan pembayaran transfer manual yang dikonfirmasi seller.

**Architecture:** Backend Spring Boot tetap monolit. Kita tambahkan profil test H2, konfigurasi berbasis env, aturan keamanan per HTTP method, layanan OTP berbasis tabel, siklus pesanan per toko dengan state machine, dan error JSON yang seragam. Frontend React tetap dipakai: satu klien API dengan base URL dari env, helper UI bersama (toast, modal, konfirmasi, format Rupiah, label status), route guard, dan code-splitting. Halaman diperbaiki per area. Perubahan skema DB hanya aditif.

**Tech Stack:** Java 21, Spring Boot 3.3.10, Spring Security, JPA/Hibernate, MySQL (prod) / H2 mode MySQL (test), JUnit 5 + MockMvc + spring-security-test; React 18, Vite 6, Tailwind 4, Zustand 5, axios, react-hot-toast, Vitest + Testing Library (baru).

**Spec:** `docs/superpowers/specs/2026-12-12-perbaikan-menyeluruh-design.md`. Detail tiap temuan (bukti, dampak, saran) ada di `docs/analisis/lampiran-a-temuan.md`. ID temuan (SEC-xx, BE-xx, FE-xx, API-xx, UI-xxx, ENG-xx) di setiap tugas merujuk ke sana. Pelaksana **wajib** membaca entri lampiran untuk setiap ID di tugasnya.

## Global Constraints

- Framework tetap: Spring Boot 3.3.10 / Java 21; React 18 + Vite 6 + Tailwind 4 + Zustand 5. Tidak ada pergantian framework atau state library.
- Skema DB **hanya aditif**: tambah kolom nullable/ber-default atau tabel baru. Tipe kolom lama tidak diubah (uang tetap `Double`). `spring.jpa.hibernate.ddl-auto=update` tetap untuk profil default. Tidak ada Flyway.
- Tidak ada rahasia di repo. Nama env yang dipakai: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (wajib, ≥ 64 byte), `WHATSAPP_API_URL`, `WHATSAPP_API_USERNAME`, `WHATSAPP_API_PASSWORD`, `ADMIN_EMAILS` (dipisah koma), `CORS_ALLOWED_ORIGINS` (dipisah koma, default `http://localhost:5173`), `COOKIE_SECURE` (default `false`), `UPLOAD_DIR` (default `../backend/uploads`); frontend `VITE_API_BASE_URL` (default dev `http://localhost:6060`).
- Kompatibilitas data lama: nilai status lama di DB (`PAID`, `PENDING`, `FAILED`, `CANCELLED`, `PROCESSING`, `CONFIRMED`, `SHIPPED`, `DELIVERED`) harus tetap terbaca; pesanan lama dengan `toko`, `checkoutId`, `unitPrice`, `paymentDeadline` bernilai null tidak boleh menyebabkan error.
- Pembayaran: transfer manual, dikonfirmasi seller (opsi A). Pembeli **tidak pernah** bisa menyetel `PAID` sendiri.
- Teks UI dalam Bahasa Indonesia. Uang ditampilkan lewat `formatRupiah` (`Intl.NumberFormat('id-ID', {style:'currency', currency:'IDR', maximumFractionDigits:0})`). Pesan error backend untuk pengguna berbahasa Indonesia.
- Tidak menyentuh `docs/analisis/**`. Tidak menghapus file biner di `uploads/` atau `backend/uploads/` dari git.
- Dependensi baru yang diizinkan: backend `com.h2database:h2` (scope test); frontend dev `vitest`, `@testing-library/react`, `@testing-library/jest-dom`, `jsdom`, `globals` (sudah ada). Rate limiting ditulis sendiri (in-memory), tanpa library.
- Setiap tugas diakhiri dengan verifikasi hijau lalu commit dengan prefix `[Tahap N]`.
  - Backend: `cd backend && mvn -q -B test`.
  - Frontend: `cd Frontend/NusaCart && npm run lint && npm run build && npx vitest run`.
  - Pesan commit diakhiri baris `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` dan `Claude-Session: https://claude.ai/code/session_01BjwSMgbDSgVVzFpWjXxYM3`.

## Kontrak API bersama (sumber kebenaran untuk tugas backend & frontend)

**Format error** untuk semua 4xx/5xx dari `GlobalExceptionHandler` dan `JwtAuthenticationEntryPoint`:
`{"status":"error","message":"<pesan Indonesia>","code":"<KODE>","fieldErrors":{"<field>":"<pesan>"}}`.
`fieldErrors` hanya muncul untuk 400 validasi. Pemetaan kode:

| HTTP | Kode |
|---|---|
| 400 | `VALIDATION_ERROR`/`BAD_REQUEST` |
| 401 | `UNAUTHORIZED` |
| 403 | `FORBIDDEN` |
| 404 | `NOT_FOUND` |
| 409 | `CONFLICT` |
| 422 | `BUSINESS_RULE` |
| 429 | `TOO_MANY_REQUESTS` |
| 500 | `INTERNAL_ERROR` (pesan generik + `errorId`) |

**Exception domain** (paket `com.TryCatch.NusaCart.exception`): `NotFoundException`, `ForbiddenException`, `ConflictException`, `BusinessRuleException`, `TooManyRequestsException`. Semuanya `extends RuntimeException` dengan konstruktor `(String message)`.

**Auth**

| Endpoint | Body | Respons |
|---|---|---|
| `POST /api/auth/register` | — | `{message, status:"verification_sent", email, registrationToken}` |
| `POST /api/auth/verify-registration` | `{email, verificationCode}` (string 6 digit) | `{message}` |
| `POST /api/auth/resend-registration-otp` | `{email, registrationToken}` | `{message, maskedPhone}` |
| `POST /api/auth/update-phone-registration` | `{email, registrationToken, newPhoneNumber}` | `{message, maskedPhone}` |
| `POST /api/auth/update-email-registration` | `{oldEmail, newEmail, registrationToken}` | `{message, email}` |
| `POST /api/auth/get-registration-info` | `{email, registrationToken}` | `{email, name, maskedPhone}` |
| `POST /api/auth/forget_password` | `{email}` | selalu 200 `{message}` generik |
| `POST /api/auth/verify_reset_otp` | `{email, otp}` | `{resetToken}` |
| `POST /api/auth/reset_password` | `{resetToken, newPassword}` | `{message}` |

`POST /api/auth/confirm_forget_password` **dihapus**. Endpoint login/logout/refresh tidak berubah path-nya.

**Profil**

- `PUT /api/user/update_profile` hanya mengubah `name`.
- Email, nomor HP, dan password hanya bisa diubah lewat `POST /api/user/request-profile-otp` lalu `POST /api/user/verify-profile-otp`. `changeType` ∈ `PHONE|EMAIL|PASSWORD`.

**Pesanan (pembeli)**

- `POST /api/orders` dengan body `{addressId, paymentMethodId, promoCode?, items:[{productId, quantity}]}` → 201 `CheckoutResponseDTO {checkoutId, orderIds:[Long], grandTotal, paymentDeadline, paymentMethod, paymentInstructions:{bankName, accountNumber, accountName, amount}, orders:[OrderResponseDTO]}`.
- `GET /api/orders` → `List<OrderResponseDTO>`, terbaru dulu.
- `GET /api/orders/{id}` → `OrderResponseDTO`.
- `GET /api/orders/checkout/{checkoutId}` → `CheckoutResponseDTO` (bentuk sama dengan respons POST).
- `PUT /api/orders/checkout/{checkoutId}/mark-paid` → `CheckoutResponseDTO` (semua pesanan `UNPAID` di checkout itu → `paymentStatus=WAITING_CONFIRMATION`).
- `PUT /api/orders/{id}/cancel` dengan body `{reason?}`.
- `PUT /api/orders/{id}/complete`.

**Pesanan (seller)**

- `GET /api/seller/orders?status=&page=0&size=10` → `{content:[OrderResponseDTO], page, size, totalElements, totalPages}`.
- Aksi: `PUT /api/seller/orders/{id}/confirm-payment`, `.../process`, `.../ship` dengan body `{courier, trackingNumber}`, `.../deliver`, `.../cancel` dengan body `{reason}`.

**OrderResponseDTO**

`{id, checkoutId, createdAt, paymentDeadline, subtotal, discountAmount, total, address, paymentMethod, paymentStatus, orderStatus, storeId, storeName, buyerName, courier, trackingNumber, cancelReason, discount?, items:[{productId, productName, quantity, unitPrice, subtotal, price, storeId, storeName, imageUrl}]}`

`price` = `unitPrice`, dipertahankan sebagai alias untuk kompatibilitas.

**Status**

- `OrderStatus`: `PENDING_PAYMENT, PAID, PROCESSING, SHIPPED, DELIVERED, COMPLETED, CANCELLED`. Nilai lama `CONFIRMED` dibaca sebagai `PAID`.
- `PaymentStatus`: `UNPAID, WAITING_CONFIRMATION, PAID, REFUND_REQUIRED, CANCELLED`. Nilai lama `PENDING` → `UNPAID`, `FAILED` → `CANCELLED`.

Transisi yang sah (selain ini → 422):

| Dari | Ke | Oleh | Efek samping |
|---|---|---|---|
| `PENDING_PAYMENT` | `PAID` | seller (`confirm-payment`) | `paymentStatus=PAID`, `paidAt` |
| `PENDING_PAYMENT` | `CANCELLED` | pembeli (hanya jika `paymentStatus=UNPAID`), seller, job kedaluwarsa | stok & kuota promo dikembalikan; `paymentStatus=CANCELLED`, atau `REFUND_REQUIRED` bila pembeli sudah menandai bayar (Ruling R10) |
| `PAID` | `PROCESSING` | seller | — |
| `PAID` | `CANCELLED` | pembeli, seller | stok & promo dikembalikan; `paymentStatus=REFUND_REQUIRED` |
| `PROCESSING` | `SHIPPED` | seller (wajib `courier` + `trackingNumber`) | `shippedAt` |
| `PROCESSING` | `CANCELLED` | seller | stok & promo dikembalikan; `REFUND_REQUIRED` |
| `SHIPPED` | `DELIVERED` | seller | — |
| `SHIPPED`/`DELIVERED` | `COMPLETED` | pembeli (`complete`) | `completedAt` |

Setiap transisi menulis satu baris `TrackingEntity` otomatis. Tenggat bayar: `app.order.payment-deadline-hours=24`. Job kedaluwarsa hanya membatalkan pesanan `PENDING_PAYMENT` + `UNPAID` yang lewat tenggat.

**Tracking**

- `GET /api/tracking/{orderId}`: pembeli pemilik atau seller pemilik toko.
- `POST /api/tracking/{orderId}` dengan body `{status, description}`: hanya seller pemilik toko; `status` harus sama dengan status pesanan saat ini.

**Promo**

- Publik: `GET /api/discounts/{code}` (validasi) dan `GET /api/discounts` (hanya promo yang masih berlaku).
- `POST/PUT/DELETE /api/discounts/**` hanya `ADMIN`. Kode duplikat → 409. DELETE untuk promo yang sudah dipakai menonaktifkan promo, bukan menghapus.
- `POST /api/discounts/use/{code}` **dihapus**.
- Kolom baru nullable: `minPurchase` (Double), `perUserLimit` (Integer).

**Admin**

- `UserRole.ADMIN` diberikan saat login kepada user yang emailnya ada di `ADMIN_EMAILS`, dan dicabut jika tidak ada.

**Produk**

- Semua `GET /api/products/**` publik.
- `POST/PUT/DELETE` hanya untuk `SELLER` pemilik produk.
- DELETE = soft delete (`isActive=false`).
- `ProductResponseDTO` menambah `ratingAvg` (Double, null jika belum ada ulasan) dan `ratingCount` (Long).
- `isWishlisted` terisi di listing untuk user yang login.
- `GET /api/products/my?search=&page=&size=` → produk milik seller yang login.

**Chat**

- `GET /api/chat/conversations` → `[{partnerId, partnerName, partnerAvatar, tokoId, tokoName, lastMessage, lastMessageAt}]` untuk user saat ini (sebagai pembeli maupun seller), terbaru dulu.
- Item riwayat chat menyertakan `createdAt` (ISO), urut naik.

**Alamat**: JSON memakai properti `isUtama` (baca & tulis).

---

## Review Focus

1. **Data lama di DB produksi:** pesanan berstatus lama (`PAID`+`PROCESSING`, `CONFIRMED`) dengan `toko`/`unitPrice`/`checkoutId` null harus tetap tampil di riwayat pembeli, analitik seller, dan daftar pesanan seller, tanpa 500. Dipaku oleh tes `legacyOrderRowsStillReadable` di Tugas 6.
2. **Cookie `access_token` kedaluwarsa/rusak saat tamu membuka produk:** GET publik tetap 200, bukan 401. Dipaku oleh tes `publicGetIgnoresInvalidToken` di Tugas 2.
3. **Dua checkout bersamaan untuk stok terakhir:** tepat satu berhasil dan stok tidak negatif. Dipaku oleh tes `concurrentCheckoutForLastUnitOnlyOneSucceeds` di Tugas 6.
4. **Promo `usageLimit=1` pada checkout multi-toko:** kuota hanya berkurang satu per checkout, dan kembali saat seluruh pesanan checkout itu dibatalkan. Dipaku oleh tes `promoUsageDecrementedOncePerCheckoutAndRestoredOnCancel` di Tugas 6.
5. **Seller toko A tidak bisa melihat atau mengubah pesanan toko B, dan pembeli tidak bisa memanggil endpoint seller:** dipaku oleh tes `sellerCannotActOnOtherStoreOrder` dan `buyerCannotCallSellerEndpoints` di Tugas 7.

---

## Struktur file (ringkas)

**Backend baru** (di `backend/src/main/java/com/TryCatch/NusaCart/`):

| Lokasi | File |
|---|---|
| `config/` | `AppProperties.java` (`@ConfigurationProperties("app")`), `DataSeeder.java` |
| `exception/` | 5 kelas exception domain |
| `security/` | `AdminRoleSynchronizer.java`, `RateLimiter.java`, `RateLimitFilter.java` |
| `service/otp/` | `OtpService.java`, `entity/OtpEntity.java`, `repository/OtpRepository.java` |
| `service/notification/` | `WhatsAppClient.java` (interface) + `HttpWhatsAppClient.java` |
| `enums/` | `OrderStatus.java`, `PaymentStatus.java` |
| `entity/converter/` | `OrderStatusConverter.java`, `PaymentStatusConverter.java` |
| `service/order/` | `OrderStateMachine.java`, `OrderExpiryJob.java` |
| `service/payment/` | `PaymentProvider.java` + `ManualTransferProvider.java` |
| `controller/` | `SellerOrderController.java` |
| `dto/` | `CheckoutResponseDTO.java`, `ConversationDTO.java`, `PageResponseDTO.java` |

Test baru di `backend/src/test/java/com/TryCatch/NusaCart/...` dan `backend/src/test/resources/application-test.properties`.

**Frontend baru** (di `Frontend/NusaCart/src/`):

| Lokasi | Isi |
|---|---|
| `config.js` | — |
| `utils/` | `format.js`, `orderStatus.js` |
| `lib/notify.js` | — |
| `components/ui/` | `Modal.jsx`, `ConfirmDialog.jsx`, `ConfirmProvider.jsx`, `Button.jsx`, `EmptyState.jsx` |
| `hooks/useConfirm.js` | — |
| `components/routing/RequireAuth.jsx` | — |
| `stores/resetUserScopedStores.js` | — |
| `features/seller/` | `SellerLayout.jsx`, `ProductsTab.jsx`, `ProductFormModal.jsx`, `CategoriesTab.jsx`, `AnalyticsTab.jsx`, `OrdersTab.jsx`, `StoreSettings.jsx` |
| `pages/admin/PromoAdminPage.jsx` | — |
| test | `*.test.js(x)` di samping file yang diuji; `src/test/setup.js` |

**Engineering:** `.github/workflows/ci.yml`, `docker-compose.yml`, `backend/Dockerfile`, `Frontend/NusaCart/Dockerfile`, `Frontend/NusaCart/nginx.conf`, `.env.example`, `Frontend/NusaCart/.env.example`.

---

# TAHAP 1: Keamanan & bug kritis

### Task 1: Konfigurasi berbasis env & infrastruktur test backend

**Temuan:** SEC-02, SEC-03, SEC-06, SEC-27, ENG-01, ENG-03, BE-56 (bagian dokumentasi), ENG-17 (sisi backend: show-sql/DEBUG).

**Files:**
- Modify: `backend/pom.xml` (tambah `com.h2database:h2` scope test)
- Modify: `backend/src/main/resources/application.properties` (semua rahasia → `${ENV:default-aman}`, `show-sql=false`, logging INFO)
- Create: `backend/src/main/resources/application-dev.properties` (show-sql, DEBUG; dipakai dengan `SPRING_PROFILES_ACTIVE=dev`)
- Create: `backend/src/test/resources/application-test.properties` (H2 `jdbc:h2:mem:nusacart;MODE=MySQL;DATABASE_TO_LOWER=TRUE`, `ddl-auto=create-drop`, `jwt.secret` uji 64+ byte, WA URL kosong)
- Modify: `config/JwtConfig.java` (secret dari `${jwt.secret}`; `@PostConstruct` gagal start jika kosong atau < 64 byte)
- Create: `config/AppProperties.java`
- Create: `service/notification/WhatsAppClient.java`, `HttpWhatsAppClient.java`. Pindahkan logika `UserService.sendWhatsappMessage` ke sini, dengan timeout 10 detik.
- Modify: `service/UserService.java` (pakai `WhatsAppClient`)
- Modify: `backend/src/test/java/.../NusaCartApplicationTests.java` (`@ActiveProfiles("test")`)
- Create: `.env.example` (root; semua env dari Global Constraints dengan nilai contoh non-rahasia)

**Interfaces:**
- Produces: `AppProperties` dengan getter `getAdmin().getEmails(): List<String>`, `getCors().getAllowedOrigins(): List<String>`, `getCookie().isSecure(): boolean`, `getUpload().getDir(): String`, `getOrder().getPaymentDeadlineHours(): int` (default 24).
- Produces: `interface WhatsAppClient { boolean send(String phoneE164, String message); }`. Mengembalikan `false` jika gagal dan tidak pernah me-log isi pesan. Tes memakai `@MockBean WhatsAppClient`.

- [ ] **Step 1: Tulis tes yang gagal.** `ConfigurationTest.contextLoadsWithTestProfile()` dengan `@SpringBootTest @ActiveProfiles("test")` memastikan context hidup dan `jwtConfig.secretKey().getEncoded().length >= 64`. Tambahkan `JwtConfigTest.rejectsShortSecret()`: `new JwtConfig("pendek")` lalu `validate()` melempar `IllegalStateException`.
- [ ] **Step 2:** `cd backend && mvn -q -B test`. Harapan: GAGAL (context mencoba MySQL / secret masih hard-coded).
- [ ] **Step 3: Implementasi** sesuai daftar file. `application.properties` tidak lagi berisi host DB produksi, password, atau IP WA. Default `DB_URL` = `jdbc:mysql://localhost:3306/nusacart`.
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS. Lalu cari di `backend/src` password DB lama, password gateway WhatsApp lama, secret JWT lama, dan IP/host produksi lama (nilainya diambil dari riwayat git atau pengelola rahasia, jangan ditulis di dokumen ini) → tidak boleh ada yang tersisa.
- [ ] **Step 5: Commit** `[Tahap 1] Pindahkan rahasia ke env dan tambah profil test H2`.

### Task 2: Aturan keamanan per method, peran ADMIN, dan format error seragam

**Temuan:** SEC-04 (aturan), SEC-05 (aturan), SEC-21, SEC-23, SEC-24, SEC-25, SEC-28, SEC-32, API-02, API-03 (aturan), API-05, API-28, API-24 (sisi backend), BE-33, BE-45 (hardening opsional), ENG-02, ENG-11, ENG-12, FEAT-06.

**Files:**
- Modify: `config/SecurityConfig.java`. Tulis ulang `authorizeHttpRequests`: GET publik untuk `/api/products/**`, `/api/toko/**`, `/api/categories/**`, `/api/general-categories/**`, `/api/reviews/**`, `/api/payment-methods/**`, `GET /api/discounts`, `GET /api/discounts/{code}`, `/uploads/**`. `/api/auth/**` publik kecuali logout. `/api/admin/**` dan tulis `/api/discounts/**` → `ADMIN`. `/api/seller/**` (kecuali `POST /api/seller/register` → `USER`) dan tulis produk/toko/kategori → `SELLER`. Swagger permit hanya jika `springdoc.api-docs.enabled=true`. Sisanya `authenticated()`. CORS dari `AppProperties`. Tambahkan komentar alasan CSRF dimatikan (cookie `SameSite=Lax` + CORS ketat).
- Modify: `NusaCartApplication.java` atau `SecurityConfig` (`@EnableMethodSecurity`)
- Modify: `enums/UserRole.java` (+`ADMIN`)
- Create: `security/AdminRoleSynchronizer.java`, dipanggil dari `AuthService.login`
- Modify: `security/JwtAuthenticationFilter.java`. Token tidak valid atau kedaluwarsa **tidak** memblokir request; konteks dibiarkan anonim, dan rule `authenticated()` yang menghasilkan 401. Tidak me-log nilai cookie.
- Modify: `security/JwtAuthenticationEntryPoint.java` (JSON lewat `ObjectMapper`, format error kontrak)
- Create: 5 exception domain; Modify: `exception/GlobalExceptionHandler.java` (pemetaan kontrak; `Exception` → 500 generik + `errorId` di log; `MethodArgumentNotValidException` → `fieldErrors`; aman untuk `ObjectError` non-field)
- Modify: `application.properties` (`springdoc.api-docs.enabled=${SWAGGER_ENABLED:false}`)

**Interfaces:**
- Produces: kontrak format error dan exception domain (lihat atas).
- Produces: `AdminRoleSynchronizer.sync(UserEntity user): void`, yang menambah/mencabut `ADMIN` berdasarkan `AppProperties.admin.emails` (bandingkan tanpa peka huruf besar/kecil).

- [ ] **Step 1: Tulis tes yang gagal** `SecurityMatrixTest` (`@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")`). Tes berbentuk tabel `@ParameterizedTest` `(method, path, role, expectedStatusClass)`, minimal:
  - `POST /api/discounts` anonim → 401; role USER → 403
  - `PUT /api/reviews/1` anonim → 401
  - `GET /api/products/1` anonim → bukan 401/403
  - `GET /api/products/search?query=a` anonim → bukan 401/403
  - `POST /api/products` anonim → 401; USER → 403
  - `PUT /api/toko/1` USER → 403
  - `GET /api/admin/anything` SELLER → 403

  Tambahkan juga:
  - `publicGetIgnoresInvalidToken`: `GET /api/products` dengan cookie `access_token=rusak` → 200.
  - `errorBodyHasContractShape`: 401 berisi `status="error"`, `code="UNAUTHORIZED"`.
  - `adminRoleGrantedFromConfig`: user dengan email di `app.admin.emails` mendapat `ADMIN` setelah `sync`.
- [ ] **Step 2:** `mvn -q -B test -Dtest=SecurityMatrixTest`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi** sesuai daftar file. Ganti `throw new RuntimeException(...)` di controller dan service yang disentuh tugas ini dengan exception domain. Service lain dikerjakan di tugasnya masing-masing.
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 1] Aturan keamanan per method, peran ADMIN, format error seragam`.

### Task 3: OTP aman, lupa password 3 langkah, dan registrasi bertoken

**Temuan:** SEC-01, SEC-08, SEC-13, SEC-15, SEC-16, SEC-33 (bagian OTP), API-04, API-22, ENG-09.

**Files:**
- Create: `service/otp/OtpService.java`, `entity/OtpEntity.java` (tabel `otp_codes`: `id, purpose, subject, codeHash, expiresAt, attempts, consumedAt, createdAt, payload TEXT nullable`), `repository/OtpRepository.java`
- Modify: `service/UserService.java`. Hapus `pendingPasswordChanges`/`pendingRegistrations`/`pendingProfileChanges` berbasis `ConcurrentHashMap` dan `java.util.Random`. Semua OTP lewat `OtpService`.
- Modify: `controller/AuthController.java`, `dto/ForgetPasswordDTO.java` (hanya `email`). Create `dto/VerifyResetOtpDTO.java` `{email, otp}`, `dto/ResetPasswordDTO.java` `{resetToken, newPassword}` dengan aturan password yang sama seperti registrasi.
- Modify: `service/AuthService.java` (register mengembalikan `registrationToken`; pesan error tidak membedakan "email tidak ada" vs "password salah"; register dengan email terdaftar → 409 generik)

**Interfaces:**
- Produces: `OtpService`:
  - `String issue(OtpPurpose purpose, String subject, String payload)`: mengirim OTP 6 digit `SecureRandom` lewat WhatsApp, lalu mengembalikan kode hanya untuk tes lewat `OtpService.lastIssuedCodeForTest` (paket-privat, hanya dipakai profil test).
  - `Optional<String> verify(OtpPurpose purpose, String subject, String code)`: mengembalikan payload jika cocok. Melempar `TooManyRequestsException` setelah 5 percobaan salah.
  - `void assertResendAllowed(purpose, subject)`: cooldown 60 detik → `TooManyRequestsException`.
- Hash memakai SHA-256 + perbandingan `MessageDigest.isEqual`. TTL 5 menit.
- `enum OtpPurpose { REGISTRATION, PASSWORD_RESET, PROFILE_CHANGE, RESET_TOKEN, REGISTRATION_TOKEN }`. `RESET_TOKEN`/`REGISTRATION_TOKEN` menyimpan token acak 32 byte (Base64URL) sebagai hash; TTL masing-masing 10 dan 60 menit; sekali pakai untuk reset.
- Produces: `UserService.maskPhone(String phone): String` → `0812****789`.

- [ ] **Step 1: Tulis tes yang gagal** `PasswordResetFlowTest` (MockMvc, `@MockBean WhatsAppClient` mengembalikan true):
  - `forgetPasswordAlwaysGeneric`: email tidak dikenal → 200, pesan sama dengan email dikenal.
  - `resetRequiresEmailBoundOtp`: OTP milik user A + email user B → 400.
  - `sixthWrongAttemptIs429`: 5 OTP salah → 400, percobaan ke-6 → 429, lalu OTP benar pun ditolak.
  - `fullResetFlowChangesPassword`: forget → verify (benar) → `resetToken` → reset_password → login dengan password baru 200, password lama 401.
  - `resetTokenSingleUse`: `reset_password` kedua dengan token sama → 400.
  - `confirmForgetPasswordEndpointRemoved`: `POST /api/auth/confirm_forget_password` → 404.
- [ ] **Step 2: Tulis tes yang gagal** `RegistrationFlowTest`:
  - `registerReturnsRegistrationToken`
  - `updatePhoneWithoutTokenIs403`
  - `getRegistrationInfoMasksPhone`: `maskedPhone` cocok `^\d{4}\*{4}\d{3,4}$`, tidak ada field `phoneNumber`.
  - `resendRespectsCooldown`: resend kedua < 60 detik → 429.
- [ ] **Step 3:** `mvn -q -B test -Dtest='PasswordResetFlowTest,RegistrationFlowTest'`. Harapan: GAGAL.
- [ ] **Step 4: Implementasi.**
- [ ] **Step 5:** `mvn -q -B test`. Harapan: LULUS. Cek `grep -rn "new Random()" backend/src/main` → kosong.
- [ ] **Step 6: Commit** `[Tahap 1] OTP aman, reset password 3 langkah, registrasi bertoken`.

### Task 4: Sesi & token, perubahan profil lewat OTP, rate limit

**Temuan:** SEC-09, SEC-14, SEC-17, SEC-18, SEC-19, SEC-20, SEC-29, SEC-33 (refresh token), API-21, FE-43 (sisi backend).

**Files:**
- Modify: `entity/UserEntity.java` (+`tokenVersion` Integer, default 0, nullable di DB → perlakukan null sebagai 0)
- Modify: `security/JwtUtil.java`:
  - claim `tokenType` (`access`/`refresh`) dan `tv` (tokenVersion)
  - access token berlaku 15 menit, refresh token 7 hari, keduanya dari properti
  - `validateAccessToken` menolak `tokenType=refresh`
- Modify: `security/JwtAuthenticationFilter.java` (cek `tokenType=access` dan `tv == user.tokenVersion`; berhenti bergantung pada flag `isLogin` untuk validitas token)
- Modify: `controller/AuthController.java`:
  - Cookie dibuat lewat `ResponseCookie`: `httpOnly`, `secure` dari `AppProperties`, `SameSite=Lax`. Refresh cookie `path=/api/auth`.
  - Logout selalu menghapus kedua cookie dan, jika refresh token valid, mencabutnya, walaupun access token sudah kedaluwarsa.
- Modify: `entity/RefreshTokenEntity.java` + `repository/RefreshTokenRepository.java` (simpan hash SHA-256, bukan plaintext; rotasi saat refresh; token lama yang dipakai ulang → cabut semua refresh token milik user)
- Modify: `service/UserService.java`:
  - `updateUserProfile` hanya mengubah `name`.
  - Request/verify profile OTP mendukung `PHONE|EMAIL|PASSWORD`; DTO bersarang memakai `@Valid`.
  - Ganti password, reset password, dan ganti email menaikkan `tokenVersion` serta menghapus refresh token.
- Modify: `dto/UserUpdateDTO.java`, `dto/ProfileOTPRequestDTO.java`, `dto/ProfileOTPVerifyDTO.java`
- Create: `security/RateLimiter.java` (token bucket in-memory per kunci), `security/RateLimitFilter.java`. Batas per IP:
  - `POST /api/auth/login`: 10/menit
  - `register`, `forget_password`, `resend-registration-otp`, `request-profile-otp`: 5/menit
  - `verify_reset_otp`, `verify-registration`: 10/menit
  - Lewat batas → 429 dengan format kontrak.

**Interfaces:**
- Consumes: `OtpService` (Tugas 3), exception domain (Tugas 2).
- Produces: `JwtUtil.generateAccessToken(UserEntity)`, `generateRefreshToken(UserEntity)`, `parseAccessToken(String): Claims` (melempar jika bukan access token atau kedaluwarsa).

- [ ] **Step 1: Tulis tes yang gagal** `SessionSecurityTest`:
  - `refreshTokenRejectedAsAccessToken`: `GET /api/user/profile` dengan refresh token di cookie `access_token` → 401.
  - `passwordResetRevokesOldAccessToken`: token lama → 401 setelah reset.
  - `logoutClearsCookiesEvenWhenAccessExpired`: `Set-Cookie` berisi `access_token=;` `Max-Age=0`.
  - `cookiesAreHttpOnlyAndSameSiteLax`
  - `refreshTokenReuseRevokesAll`

  Tambahkan juga `ProfileUpdateTest.updateProfileIgnoresEmailAndPhone` (body berisi email/phone baru → nilai di DB tidak berubah) dan `RateLimitTest.loginEleventhRequestIs429`.
- [ ] **Step 2:** jalankan tes tersebut. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 1] Pencabutan sesi, cookie aman, perubahan profil via OTP, rate limit`.

### Task 5: Upload gambar aman

**Temuan:** SEC-07, SEC-26, SEC-34, API-01, API-19, API-20, API-37, BE-50, BE-51, FE-07 (sisi backend).

**Files:**
- Modify: `service/ImageUploadService.java`:
  - Hapus parameter `oldImageUrl`/`oldImageUrls` dari API publik service.
  - Validasi magic bytes lewat `ImageIO.read` (tolak jika null). Hanya JPEG/PNG/WebP/GIF; SVG ditolak.
  - Path dinormalisasi lalu wajib `startsWith(baseDir)`.
  - Tambahkan `deleteManagedFile(String url)` yang hanya menerima URL `/uploads/{profiles|stores|products}/{uuid}.{ext}` (regex).
- Modify: `controller/ImageUploadController.java`. Upload hanya mengembalikan URL; tidak menghapus file apa pun.
- Modify: `service/UserService.updateProfileImage`, `service/TokoService` (update toko), `service/ProductService` (update produk). File lama dihapus **setelah commit** lewat `TransactionSynchronization.afterCommit`, dan hanya jika file itu milik entitas yang sedang diubah.
  - URL gambar dari klien untuk toko/produk harus cocok regex `/uploads/...` milik server (SEC-34).
  - `existingImageUrls` pada update produk dihormati: gambar yang tidak dikirim dihapus, gambar baru ditambahkan (API-37, BE-51).
- Modify: `application.properties`: `max-file-size=5MB`, `max-request-size=30MB` (UI nanti menyebut "maks 5 gambar × 5 MB"); `app.upload.dir=${UPLOAD_DIR:../backend/uploads}`.

**Interfaces:**
- Produces: `ImageUploadService.store(MultipartFile file, ImageType type): String` (URL `/uploads/...`); `ImageUploadService.deleteManagedFile(String url): void`; `ImageUploadService.isManagedUrl(String url): boolean`.

- [ ] **Step 1: Tulis tes yang gagal** `ImageUploadServiceTest` (unit, `@TempDir`):
  - `rejectsTraversalUrl`: `deleteManagedFile("/uploads/../secret.txt")` tidak menghapus file di luar dir dan melempar `BadRequest`/`IllegalArgumentException`.
  - `rejectsSvgAndFakeContentType`: file teks dengan Content-Type `image/png` → ditolak.
  - `acceptsRealPng`

  Tambahkan juga `ImageUploadControllerTest.uploadDoesNotDeleteOldFiles` (parameter `oldImageUrl` diabaikan, file lama tetap ada).
- [ ] **Step 2:** jalankan. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 1] Upload gambar aman tanpa path dari klien`.

---

# TAHAP 2: Alur transaksi & integritas data

### Task 6: Inti pesanan: status, checkout per toko, stok atomik, promo

**Temuan:** SEC-11, SEC-12, BE-01, BE-02, BE-03, BE-04, BE-06, BE-14, BE-18 (order), BE-21, BE-25, BE-31 (catatan: tipe tetap Double, pembulatan eksplisit ke rupiah bulat), BE-37, BE-46 (urutan riwayat), BE-48, BE-49, BE-57, API-09, API-11, FE-14 (sisi backend), ENG-10 (enum status), ENG-14.

**Files:**
- Create: `enums/OrderStatus.java`, `enums/PaymentStatus.java` (masing-masing punya `static X fromDb(String)` yang memetakan nilai lama), `entity/converter/OrderStatusConverter.java`, `PaymentStatusConverter.java` (`@Converter`; menulis `name()`, membaca lewat `fromDb`)
- Modify: `entity/OrderEntity.java`:
  - Status memakai enum + converter (kolom tetap String).
  - Kolom baru: `toko` (ManyToOne nullable), `checkoutId` (String 36), `paymentDeadline`, `subtotal`, `discountAmount`, `addressSnapshot` (TEXT), `paidAt`, `buyerMarkedPaidAt`, `shippedAt`, `completedAt`, `courier`, `trackingNumber`, `cancelReason`.
  - Ganti `@Data` dengan `@Getter @Setter` + `@ToString(exclude="items")` + `@EqualsAndHashCode(onlyExplicitlyIncluded=true)` pada `id` (BE-32 untuk entitas ini).
- Modify: `entity/OrderItemEntity.java` (+`unitPrice` Double nullable; Lombok seperti di atas)
- Modify: `repository/ProductRepository.java` (+`@Modifying @Query int decrementStock(Integer id, int qty)` dengan `WHERE stock >= :qty AND isActive = true`, `int incrementStock(Integer id, int qty)`)
- Modify: `repository/DiscountRepository.java` (+`int decrementUsage(String code)` dengan `WHERE usageLimit > 0 AND validUntil > now`, `int incrementUsage(String code)`)
- Modify: `repository/OrderRepository.java` (+`findByCheckoutIdAndUser`, `findByUserOrderByCreatedAtDesc`; satukan tipe ID ke `Long`, hapus overload `findById` yang ganjil)
- Create: `service/order/OrderStateMachine.java`, `service/payment/PaymentProvider.java`, `service/payment/ManualTransferProvider.java`
- Modify: `service/OrderService.java` (tulis ulang `placeOrder`; tambah `getOrder`, `getCheckout`, `markCheckoutPaid`, `cancelByBuyer`, `completeByBuyer`, `toResponseDTO`)
- Modify: `controller/OrderController.java` (endpoint kontrak; `@Valid`)
- Modify: `dto/OrderCreateDTO.java`, `dto/OrderItemDTO.java` (`@NotEmpty items`, `@NotNull @Min(1) quantity`, `@NotNull productId`), `dto/OrderResponseDTO.java`, `dto/OrderItemResponseDTO.java`; Create: `dto/CheckoutResponseDTO.java`
- Modify: `controller/PaymentController.java` + `service/PaymentService.java`: **hapus** endpoint `payment-status` dan `order-status` milik pembeli.
- Create: `config/DataSeeder.java` (`CommandLineRunner`, `@Profile("!test")`; jika `payment_methods` kosong, buat "Transfer Bank" tipe `BANK_TRANSFER` aktif)

**Interfaces:**
- Produces:
  - `OrderStateMachine.transition(OrderEntity order, OrderStatus to, Actor actor): void` dengan `enum Actor { BUYER, SELLER, SYSTEM }`. Melempar `BusinessRuleException` untuk transisi tidak sah, menjalankan efek samping status (tabel di kontrak), dan memanggil `OrderService.restoreInventory(order)` saat ke `CANCELLED`.
  - `OrderService.restoreInventory(OrderEntity order): void` mengembalikan stok tiap item. Kuota promo dikembalikan sekali per checkout ketika **semua** pesanan dalam checkout itu sudah `CANCELLED`.
  - `OrderService.toResponseDTO(OrderEntity order): OrderResponseDTO`, dipakai juga oleh Tugas 7 dan 10.
  - `PaymentProvider { String code(); PaymentInstructions instructionsFor(List<OrderEntity> orders); }`. `ManualTransferProvider` mengembalikan `{bankName, accountNumber, accountName, amount}` dari properti `app.payment.manual.*`, dengan default placeholder yang jelas tertulis "atur di env". Hasilnya diisi ke `CheckoutResponseDTO.paymentInstructions` pada POST, GET checkout, dan mark-paid.
- Aturan `placeOrder`:
  - Gabungkan `productId` duplikat.
  - Produk harus aktif, dan tokonya bukan milik pembeli sendiri.
  - Harga diambil dari DB, bukan dari klien.
  - Satu `OrderEntity` per toko dengan `checkoutId` UUID yang sama.
  - Promo divalidasi sekali: `isValid`, `minPurchase` terhadap subtotal seluruh checkout, dan `perUserLimit` (hitung checkout user yang memakai kode itu dan belum batal).
  - Diskon persen diterapkan ke setiap sub-pesanan. Total dibulatkan `Math.round` ke rupiah.
  - `decrementUsage` dipanggil sekali per checkout. Jika `decrementStock` mengembalikan 0 → `BusinessRuleException("Stok <nama> tidak mencukupi")` dan seluruh transaksi rollback.
  - Item keranjang untuk produk yang dipesan dihapus.
  - Status awal `PENDING_PAYMENT`/`UNPAID`.
  - `paymentDeadline = createdAt + 24 jam`.
  - `addressSnapshot` diisi string alamat lengkap.
- Pembacaan data lama: `unitPrice` null → `price / quantity`; `toko` null → ambil dari item pertama; `addressSnapshot` null → format dari `address`.

- [ ] **Step 1: Tulis tes yang gagal** `OrderServiceTest` (`@SpringBootTest @ActiveProfiles("test")`, fixture user/toko/produk dibuat lewat repository):
  - `rejectsNonPositiveQuantity` (0 dan -1 → 400 lewat MockMvc)
  - `pricesComeFromDatabase`
  - `splitsCheckoutPerStore`: 2 toko → 2 order dengan `checkoutId` sama dan `grandTotal` = jumlah total
  - `newOrderIsPendingPayment`
  - `insufficientStockRollsBackEverything`: item ke-2 kurang stok → stok item ke-1 tidak berubah, tidak ada order tersimpan
  - `inactiveProductRejected`
  - `concurrentCheckoutForLastUnitOnlyOneSucceeds`: 2 thread, stok 1 → tepat 1 sukses, stok akhir 0
  - `promoUsageDecrementedOncePerCheckoutAndRestoredOnCancel`
  - `promoMinPurchaseEnforced`
  - `buyerCancelRestoresStock`
  - `buyerCannotCancelProcessingOrder` (→ 422)
  - `markPaidSetsWaitingConfirmationNotPaid`
  - `completeOnlyFromShippedOrDelivered`
  - `legacyOrderRowsStillReadable`: sisipkan baris lewat `JdbcTemplate` dengan `order_status='PROCESSING'`, `payment_status='PAID'`, `toko_id` null, `unit_price` null, lalu `GET /api/orders` → 200 dan item `unitPrice` = price/qty
  - `paymentStatusEndpointsRemoved`: `PUT /api/payments/orders/1/payment-status` → 404
- [ ] **Step 2:** jalankan. Harapan: GAGAL.
- [ ] **Step 3: Implementasi** sesuai daftar file.
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 2] Siklus pesanan per toko, stok atomik, promo dan status aman`.

### Task 7: Pesanan seller, tracking, dan pembatalan otomatis

**Temuan:** BE-07, BE-16, BE-36, BE-55 (sebagian: kurir + resi dimodelkan; ongkir di luar cakupan), SEC-10, API-13, API-23, FE-13 (sisi backend), FEAT-02 (bagian yang dibutuhkan), FEAT-04.

**Files:**
- Create: `controller/SellerOrderController.java` (`/api/seller/orders`, `@PreAuthorize("hasRole('SELLER')")`)
- Modify: `service/OrderService.java` (tambah `listSellerOrders(OrderStatus status, Pageable p): PageResponseDTO<OrderResponseDTO>`, `sellerConfirmPayment`, `sellerProcess`, `sellerShip(Long id, String courier, String trackingNumber)`, `sellerDeliver`, `sellerCancel(Long id, String reason)`. Masing-masing memeriksa `order.toko.seller == currentUser`; untuk pesanan lama dengan `toko` null, kepemilikan diambil dari toko item pertama.)
- Create: `dto/PageResponseDTO.java` (`record PageResponseDTO<T>(List<T> content, int page, int size, long totalElements, int totalPages)` + `static of(Page<T>)`)
- Modify: `service/TrackingService.java`, `controller/TrackingController.java` (akses sesuai kontrak; `addTracking` dipanggil otomatis oleh `OrderStateMachine`)
- Create: `service/order/OrderExpiryJob.java` (`@Scheduled(fixedDelayString="${app.order.expiry-check-ms:60000}")`); tambahkan `@EnableScheduling`, dimatikan di profil test lewat properti `app.order.expiry-enabled=false`.

**Interfaces:**
- Consumes: `OrderStateMachine`, `OrderService.toResponseDTO`, `OrderService.restoreInventory` (Tugas 6).
- Produces: `OrderExpiryJob.expireOverdue(LocalDateTime now): int` (publik agar bisa diuji), mengembalikan jumlah pesanan yang dibatalkan.

- [ ] **Step 1: Tulis tes yang gagal** `SellerOrderFlowTest`:
  - `sellerSeesOnlyOwnStoreOrders`
  - `sellerCannotActOnOtherStoreOrder` (→ 403)
  - `buyerCannotCallSellerEndpoints` (role USER → 403)
  - `fullHappyPath`: confirm-payment → process → ship(courier, resi) → deliver → buyer complete; setiap langkah menambah 1 baris tracking
  - `shipRequiresCourierAndTrackingNumber` (→ 400)
  - `sellerCancelPaidOrderSetsRefundRequired`
  - `trackingReadableByBuyerOwnerOnly` (user lain → 403/404)
  - `expiryJobCancelsOnlyUnpaidOverdue`: order UNPAID lewat tenggat dibatalkan dan stok kembali; WAITING_CONFIRMATION lewat tenggat tidak disentuh
- [ ] **Step 2:** jalankan. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 2] Menu pesanan seller, tracking otomatis, batal otomatis pesanan tak dibayar`.

### Task 8: Promo khusus admin

**Temuan:** SEC-04 (service), BE-05, BE-12, BE-42, BE-43, API-02 (service), API-38.

**Files:**
- Modify: `entity/DiscountEntity.java` (+`minPurchase` Double nullable, `perUserLimit` Integer nullable, `active` Boolean default true)
- Modify: `service/DiscountService.java`:
  - Create melempar `ConflictException` jika kode sudah ada.
  - Delete: jika promo pernah dipakai order → `active=false`; jika belum → hapus.
  - `listPublicActive()` hanya mengembalikan promo `active && isValid()`, urut `validUntil` naik.
  - Hapus `usePromo`.
- Modify: `controller/DiscountController.java` (hapus `/use/{code}`; `@Valid`; respons DTO langsung, tidak lagi `data.data`; `@PreAuthorize("hasRole('ADMIN')")` untuk tulis)
- Modify: `dto/DiscountDTO.java` (+`minPurchase`, `perUserLimit`, `active`; bean validation: `discountPercentage` 1..100, `usageLimit` ≥ 0, `validUntil` wajib)
- Modify: `service/OrderService.java`. Validasi promo memakai `active` (koordinasikan; Tugas 6 sudah membaca `minPurchase`/`perUserLimit`).

**Interfaces:**
- Produces: respons `GET /api/discounts` → `List<DiscountDTO>`; `GET /api/discounts/{code}` → `DiscountDTO` (404 jika tidak ada).

- [ ] **Step 1: Tulis tes yang gagal** `DiscountAdminTest`:
  - `duplicateCodeIs409`
  - `deleteUsedPromoDeactivates`
  - `publicListHidesExpiredAndInactive`
  - `useEndpointRemoved` (→ 404)
  - `createResponseNotDoubleWrapped`: `$.promoCode` ada, `$.data.data` tidak ada
- [ ] **Step 2:** jalankan. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 2] Promo khusus admin, kode unik, nonaktif saat sudah dipakai`.

### Task 9: Katalog: produk, keranjang, kategori, toko, wishlist

**Temuan:** BE-10, BE-11, BE-17, BE-18, BE-19, BE-20, BE-23, BE-24, BE-29, BE-30, BE-32 (Cart/CartItem/Wishlist), BE-38, BE-41, BE-46 (search), BE-47, BE-52, BE-54, SEC-22, SEC-30, SEC-35, API-14, API-15, API-16 (sisi backend: endpoint yang memang dipakai), API-18, API-25 (sisi backend), API-31, API-34 (sisi backend: general categories publik), API-36 (sisi backend: pagination toko/kategori tersedia), ENG-18 (bagian N+1).

**Files:**
- Modify: `service/ProductService.java` + `controller/ProductController.java`:
  - Multipart create/update memvalidasi DTO lewat `Validator` (harga > 0, stok ≥ 0, nama wajib).
  - Kategori harus milik toko seller.
  - Soft delete.
  - Listing/search publik hanya `isActive=true` dengan pagination.
  - `terjual` dan rating diambil dengan satu query agregat per halaman (`GROUP BY product`), bukan per produk.
  - Sort `name` diterima sebagai alias `productName`.
  - `isWishlisted` untuk listing user login (satu query `IN`).
  - Tambah `GET /api/products/my`.
- Modify: `repository/ProductRepository.java`, `repository/ReviewRepository.java` (+`List<Object[]> ratingStatsFor(Collection<Integer> productIds)`), `repository/OrderRepository.java` atau `OrderItem` query (+`soldCountFor(Collection<Integer> productIds)` yang menghitung `COMPLETED`, `DELIVERED`, `SHIPPED`, `PROCESSING`, `PAID`)
- Modify: `dto/ProductResponseDTO.java` (+`ratingAvg`, `ratingCount`)
- Modify: `service/CartService.java` + `controller/CartController.java`:
  - Quantity 1..stok; produk harus aktif.
  - Satu cart per user (`findOrCreate` dalam transaksi).
  - Item duplikat digabung.
  - Hapus/ubah item hanya untuk item milik cart user (selain itu 404).
  - Produk tanpa gambar tidak membuat crash.
  - Respons item menyertakan `storeId`, `storeName`, `storeLocation`, `stock`, `imageUrl` (frontend tidak perlu fetch toko per item).
- Modify: entitas `CartEntity`, `CartItemEntity`, `WishlistEntity` (Lombok aman, `@Builder.Default`)
- Modify: `service/WishlistService.java` + controller (duplikat dicek lewat query; status HTTP dari exception, bukan dari teks pesan)
- Modify: `service/TokoService.java` + controller (satu toko per seller → `ConflictException`; pagination di DB; respons memakai kunci `totalElements` yang sama dengan `PageResponseDTO`)
- Modify: `service/CategoryService.java` + controller (hapus kategori yang masih punya produk → 409 dengan pesan jelas; pagination)
- Modify: `controller/GeneralCategoryController.java` (GET publik)
- Delete: `entity/PaymentEntity.java` jika tidak dipakai (BE-47); atau biarkan bila Tugas 6 memakainya. Pelaksana memeriksa dulu.

**Interfaces:**
- Consumes: exception domain, `PageResponseDTO`.
- Produces: respons cart item `{cartItemId, productId, productName, price, quantity, stock, imageUrl, storeId, storeName, storeLocation, isActive}` (nama field yang sudah ada tetap dipertahankan; pelaksana mencatat bentuk akhirnya di Javadoc `CartResponseDTO`).

- [ ] **Step 1: Tulis tes yang gagal** `CatalogTest`:
  - `inactiveProductHiddenFromPublicListAndSearch`
  - `deleteProductIsSoftAndKeepsOrderHistory`: produk yang pernah dipesan → DELETE 200, `isActive=false`, order masih terbaca
  - `createProductRejectsNegativePrice` (multipart → 400)
  - `productCategoryMustBelongToSellerStore` (→ 403/422)
  - `listingIncludesRatingAndSoldWithoutNPlusOne`: data 3 produk, ratingAvg dan terjual benar
  - `sortByNameWorks`
  - `myProductsReturnsOnlyOwn`

  Tambahkan `CartTest`:
  - `addRejectsZeroAndOverStock`
  - `addSameProductTwiceMergesQuantity`
  - `cannotDeleteOtherUsersCartItem` (→ 404)
  - `cartWithImagelessProductLoads`

  Tambahkan `TokoCategoryTest`:
  - `secondStoreForSellerIs409`
  - `deleteCategoryWithProductsIs409`
  - `tokoListPaginatesInDb`
- [ ] **Step 2:** jalankan. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 2] Perbaikan katalog, keranjang, toko, kategori, wishlist`.

### Task 10: Ulasan, chat, alamat, analitik

**Temuan:** SEC-05 (service), SEC-31, BE-08, BE-09, BE-13, BE-15, BE-22, BE-26, BE-27, BE-28, BE-34, BE-35, BE-39, BE-40, BE-44, BE-53, API-03 (service), API-07 (backend), API-08, API-12 (backend), FE-22 (sisi backend: validasi penerima).

**Files:**
- Modify: `service/ReviewService.java` + `controller/ReviewController.java`:
  - Create/update wajib login.
  - Create hanya jika user punya pesanan `COMPLETED` yang berisi produk itu dan belum pernah mengulas produk itu (→ 422 / 409).
  - Update dan delete hanya oleh pemilik (→ 403).
  - Tambah `DELETE /api/reviews/{id}`.
  - `@Valid`. Respons ulasan menyertakan `userName`, `createdAt`, `rating`, `comment`, `isMine`.
- Modify: `service/ChatService.java`, `controller/ChatController.java`, `entity/ChatEntity.java`/`BuyerSellerChatEntity.java` (+`createdAt LocalDateTime` nullable; baris lama memakai fallback ke `HH:mm` lama di DTO):
  - Riwayat diurutkan naik.
  - `GET /api/chat/conversations` sesuai kontrak.
  - Penerima harus ada dan tidak sama dengan pengirim; isi 1..2000 karakter.
  - Respons report berupa JSON `{message}`.
- Modify: `dto/AddressDTO.java` (`@JsonProperty("isUtama")`), `service/AddressService.java` (`@Transactional` di semua operasi tulis; alamat pertama otomatis utama; hapus alamat utama → alamat lain dijadikan utama; alamat yang dipakai pesanan tetap bisa dihapus karena pesanan menyimpan snapshot, gunakan soft delete `deleted` Boolean bila FK menghalangi)
- Modify: `service/SalesAnalyticsService.java`, `repository/OrderRepository.java`, `controller/SalesAnalyticsController.java`:
  - Revenue = `SUM(oi.unitPrice*oi.quantity)` (fallback `oi.price` untuk baris lama) hanya untuk item toko seller, tanpa duplikasi.
  - Status yang dihitung sebagai penjualan: `PAID`..`COMPLETED`.
  - Ringkasan status mengikuti rentang tanggal dan menghitung per order, bukan per item.
  - growthRate dibandingkan dengan periode sebelumnya yang panjangnya sama (tanpa tumpang tindih).
  - Zona `Asia/Jakarta`.
  - Daftar `period` yang diterima didokumentasikan di Javadoc controller dan dikembalikan di respons `supportedPeriods`; nilai lain → 400.
  - Query agregat di DB, bukan memuat semua order ke memori.

**Interfaces:**
- Consumes: `OrderStatus`, `PageResponseDTO`, exception domain.
- Produces: `ConversationDTO` (kontrak), respons analitik dengan field yang sudah ada + `supportedPeriods: List<String>`.

- [ ] **Step 1: Tulis tes yang gagal** `ReviewTest`:
  - `cannotReviewWithoutCompletedOrder` (→ 422)
  - `secondReviewSameProductIs409`
  - `cannotEditOthersReview` (→ 403)
  - `anonymousCannotReview` (→ 401)

  Tambahkan `ChatTest`:
  - `conversationsListedForBuyerAndSeller`
  - `historySortedAscendingWithCreatedAt`
  - `cannotSendToSelf`

  Tambahkan `AddressTest`:
  - `jsonUsesIsUtama`: `$.isUtama` ada, `$.utama` tidak ada
  - `firstAddressBecomesPrimary`
  - `deletingPrimaryPromotesAnother`

  Tambahkan `AnalyticsTest`:
  - `revenueCountsOnlyOwnStoreItemsOnce`: order 2 item dari toko A + 1 item toko B → revenue toko A = jumlah 2 item
  - `statusSummaryRespectsDateRange`
  - `unknownPeriodIs400`
- [ ] **Step 2:** jalankan. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `mvn -q -B test`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 2] Ulasan terverifikasi, daftar percakapan chat, alamat, analitik akurat`.

---

# TAHAP 3: Frontend & UI/UX

> Setiap tugas frontend membaca bagian **Kontrak API bersama** di atas. Bentuk respons backend yang sebenarnya bisa dicek di controller/DTO hasil Tahap 2.

### Task 11: Fondasi frontend

**Temuan:** FE-04, FE-05, FE-17, FE-18, FE-19, FE-32, FE-33, FE-34, FE-37, FE-42, FE-44, FE-45, FE-46, FE-49 (bagian global), API-24 (sisi FE), API-27, API-32, UI-003, UI-019, UI-020, UI-026, UI-050, UI-070, UI-088, ENG-06 (sisi FE), ENG-15, ENG-16 (FE), ENG-17 (FE), ENG-18 (code-splitting & lazy image).

**Files:**
- Create:
  - `src/config.js` (`API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:6060'`; `assetUrl(path)`)
  - `.env.example`, `.env.development`
  - `src/utils/format.js`, `src/utils/orderStatus.js`, `src/lib/notify.js`
  - `src/components/ui/{Modal,ConfirmDialog,ConfirmProvider,Button,EmptyState}.jsx`, `src/hooks/useConfirm.js`
  - `src/components/routing/RequireAuth.jsx`, `src/stores/resetUserScopedStores.js`
  - `src/test/setup.js`
- Modify: `src/services/api.js`:
  - Satu instance dengan `baseURL: API_BASE_URL` dan `withCredentials`.
  - Interceptor refresh: satu promise refresh bersama; antrean ditolak jika refresh gagal; tidak ada redirect/alert untuk request yang ditandai `skipAuthRedirect` atau saat user memang belum login; tidak memakai `alert()` untuk 403 (pakai `notify.error`).
  - `unwrap(res)`, `getErrorMessage(err, fallback)`.
  - Hapus wrapper ke endpoint yang tidak ada dan key duplikat.
  - Sesuaikan semua wrapper dengan kontrak (auth baru, order, seller orders, chat conversations, discounts admin).
- Modify: semua file yang memuat `http://localhost:6060` → `assetUrl()`/`api`. Akhirnya `grep -rn "localhost:6060" src` harus kosong.
- Modify: `src/main.jsx` (hapus axios global), `src/pages/layout.jsx` (`<Toaster position="top-right" />`, `<ConfirmProvider>`, `<ScrollRestoration />`, hapus `NotificationSystem`), `src/components/NotificationSystem.jsx` (hapus)
- Modify: `src/stores/authStore.js`:
  - Persist hanya `{isAuthenticated, user: {userId, name, roles, profilePicture}}`.
  - `logout` memanggil `resetUserScopedStores()`.
  - Interval refresh/cek auth dimulai di `startSessionTimers()`/`stopSessionTimers()` yang dipanggil dari layout (bukan tingkat modul) dan dihentikan saat logout.
- Modify: `src/pages/routes.jsx`:
  - Semua halaman `lazy()` + `<Suspense>` dengan fallback spinner.
  - Route privat dibungkus `RequireAuth`; `/seller/*` dengan `roles={['SELLER']}`, `/admin/*` dengan `roles={['ADMIN']}`.
  - Hapus `/contact` duplikat, tambahkan `/tentang` → `/about`.
  - Hapus `DemoPage`.
- Modify: `index.html` (`lang="id"`, `<title>NusaCart: Belanja Produk Lokal Indonesia</title>`, meta description, `theme-color`)
- Modify: `src/index.css` (token Tailwind v4 di `@theme`: `--color-brand-50..900` dari merah merek yang sudah dominan, `--font-sans` memuat Inter dari Google Fonts via `<link>` di `index.html`; gaya global `:focus-visible` ring brand)
- Modify: `package.json`:
  - Hapus `"nusacart": "file:"` dan `zustand-persist`.
  - Pindahkan tailwind/postcss/autoprefixer/@tailwindcss/* ke devDependencies.
  - `@types/react`/`@types/react-dom` ^18.
  - Tambah devDeps vitest, @testing-library/react, @testing-library/jest-dom, jsdom.
  - Script `"test": "vitest run"`.
- Modify: `vite.config.js` (`test: {environment:'jsdom', setupFiles:'src/test/setup.js'}`, `esbuild: { drop: mode==='production' ? ['console','debugger'] : [] }`, `build.rollupOptions.output.manualChunks` untuk `chart.js`)
- Modify: `eslint.config.js` (globals browser + vitest untuk `*.test.*`; `no-unused-vars` dengan `varsIgnorePattern: '^[A-Z_]'`)
- Delete: `Frontend/package.json`, `Frontend/package-lock.json` (duplikat di luar app)

**Interfaces:**
- Produces:
  - `formatRupiah(n: number|null): string` (`null` → `'Rp0'`); `formatDate(iso: string, {withTime?: boolean}): string` (`id-ID`, `Asia/Jakarta`).
  - `ORDER_STATUS_LABEL: Record<OrderStatus,string>` dengan nilai:

    | Status | Label |
    |---|---|
    | `PENDING_PAYMENT` | 'Menunggu Pembayaran' |
    | `PAID` | 'Dibayar' |
    | `PROCESSING` | 'Diproses' |
    | `SHIPPED` | 'Dikirim' |
    | `DELIVERED` | 'Sampai Tujuan' |
    | `COMPLETED` | 'Selesai' |
    | `CANCELLED` | 'Dibatalkan' |

  - `PAYMENT_STATUS_LABEL` dengan nilai:

    | Status | Label |
    |---|---|
    | `UNPAID` | 'Belum Dibayar' |
    | `WAITING_CONFIRMATION` | 'Menunggu Konfirmasi Seller' |
    | `PAID` | 'Lunas' |
    | `REFUND_REQUIRED` | 'Perlu Pengembalian Dana' |
    | `CANCELLED` | 'Dibatalkan' |

  - `statusBadgeClass(status): string`.
  - `notify.success(msg)`, `notify.error(msg)`, `notify.info(msg)`.
  - `useConfirm(): (opts: {title, message, confirmText?, cancelText?, danger?}) => Promise<boolean>`.
  - `<Modal open onClose title size="sm|md|lg" initialFocusRef?>` dengan `role="dialog"`, `aria-modal`, `aria-labelledby`, tutup via Escape dan klik backdrop, focus trap, kembalikan fokus saat ditutup, backdrop `bg-black/50`.
  - `<RequireAuth roles?>` (belum login → `/login?redirect=<path>`; role salah → `/`).
  - `resetUserScopedStores(): void` (cart, wishlist, chat, order, seller, address, review stores → state awal + hapus kunci persist).
  - `api` (default export), `unwrap`, `getErrorMessage`.
  - Wrapper domain di `services/api.js` (nama ini dipakai tugas 12–17):
    - `authAPI.{login, register, verifyRegistration, resendRegistrationOTP, updatePhoneRegistration, updateEmailRegistration, getRegistrationInfo, logout, refresh, forgotPassword, verifyResetOtp, resetPassword}`
    - `userAPI.{getProfile, updateProfile, requestProfileOtp, verifyProfileOtp}`
    - `productAPI.{list(params), getById, search(params), my(params), create(formData), update(id, formData), delete}`
    - `generalCategoryAPI.getAll`, `categoryAPI`, `tokoAPI`
    - `cartAPI.{get, add, updateQuantity, remove}`
    - `orderAPI.{place, getAll, getById, getCheckout(checkoutId), markCheckoutPaid(checkoutId), cancel(id, reason), complete(id)}`
    - `sellerOrderAPI.{list(params), confirmPayment, process, ship(id, {courier, trackingNumber}), deliver, cancel(id, reason)}`
    - `paymentMethodAPI.getActive`, `trackingAPI.getByOrder`, `addressAPI`, `wishlistAPI.{getAll, addProduct, removeProduct}`
    - `discountAPI.{list, getByCode, create, update, remove}`
    - `reviewAPI.{getByProduct, create, update, delete}`
    - `chatAPI.{conversations, history, send, report}`
    - `analyticsAPI` (endpoint analitik yang ada)
    - `imageAPI` (tanpa `oldImageUrl`)

- [ ] **Step 1: Pasang devDeps**, lalu tulis tes yang gagal:
  - `src/utils/format.test.js`: `formatRupiah(15000)` → `'Rp15.000'` (normalisasi spasi non-breaking); `formatRupiah(null)` → `'Rp0'`
  - `src/utils/orderStatus.test.js`: semua 7 `OrderStatus` punya label
  - `src/services/api.test.js`: `getErrorMessage({response:{data:{message:'X'}}}, 'F')` → `'X'`; tanpa respons → `'F'`
  - `src/stores/resetUserScopedStores.test.js`: setelah reset, `useCartStore.getState().products` kosong
  - `src/components/ui/Modal.test.jsx`: Escape memanggil `onClose`; elemen punya `role="dialog"`
- [ ] **Step 2:** `npx vitest run`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi** sesuai daftar file.
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: semua LULUS; `grep -rn "localhost:6060" src` kosong. Hasil build harus terpecah per route, tanpa satu chunk > 500 KB selain vendor.
- [ ] **Step 5: Commit** `[Tahap 3] Fondasi frontend: config env, klien API tunggal, helper UI, guard, code-splitting`.

### Task 12: Halaman autentikasi & profil

**Temuan:** FE-06, FE-08, FE-40, FE-43 (FE), FE-49, UI-018, UI-023, UI-056, UI-061, UI-082, UI-089, UI-013, UI-028, UI-029, UI-016 (EditProfile), API-10, API-22 (FE).

**Files:**
- Modify: `pages/ForgetPasswordPage.jsx` (3 langkah: email → OTP 6 digit (`inputMode="numeric"`, `type="text"`, `maxLength=6`) → password baru + konfirmasi; memakai `resetToken`)
- Modify: `pages/UserRegisterPage.jsx`, `pages/VerifyRegistrationPage.jsx` (simpan `registrationToken` di `sessionStorage` dan kirim di resend/update phone/update email/info; tampilkan `maskedPhone`; hapus injeksi `<style>` tingkat modul dan pindahkan animasi ke `index.css` dengan nama unik; hapus langkah registrasi ke-2 yang tak tercapai)
- Modify: `pages/LoginPage.jsx` (`<Link>`/`navigate`; redirect ke `?redirect=`; error tetap tampil sampai input berubah; label `htmlFor`)
- Modify: `components/EditProfile.jsx`:
  - Hanya nama yang langsung tersimpan.
  - Email, nomor HP, dan password lewat modal OTP (`changeType` PHONE|EMAIL|PASSWORD).
  - Tombol Batal mengembalikan nilai awal.
  - Tidak ada `console.log` data sensitif.
  - Modal memakai `<Modal>`.
- Modify: `pages/profile.jsx` (layout responsif: tab horizontal di < `lg`, sidebar di `lg:`; menu "Keranjang Saya" → `/cart`, "Pesanan Saya" → `/orders`, "Wishlist" → `/wishlist`)
- Modify: `components/SellerRegistrationModal.jsx` (setelah daftar: panggil `authStore.refreshProfile()`, bukan `login()` dengan payload salah; `<Modal>`; responsif)
- Modify: `stores/registerStore.js`, `stores/authStore.js` (tambah `refreshProfile(): Promise<void>` yang memanggil `GET /api/user/profile`)

**Interfaces:**
- Consumes: `api`, `notify`, `Modal`, `useConfirm` (Tugas 11); endpoint auth/profil (kontrak).
- Produces: `authStore.refreshProfile()`.

- [ ] **Step 1: Tulis tes yang gagal** `ForgetPasswordPage.test.jsx` (mock `authAPI`): langkah 2 hanya muncul setelah `forgotPassword` sukses; submit langkah 2 memanggil `verifyResetOtp({email, otp})`; langkah 3 memanggil `resetPassword({resetToken, newPassword})`; tidak ada panggilan `confirmForgotPassword`.
- [ ] **Step 2:** `npx vitest run src/pages/ForgetPasswordPage.test.jsx`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: LULUS. Cek `grep -rn "console.log" src/components/EditProfile.jsx src/pages/UserRegisterPage.jsx` kosong.
- [ ] **Step 5: Commit** `[Tahap 3] Alur autentikasi baru dan profil responsif`.

### Task 13: Katalog: beranda, produk, pencarian, kategori, detail, toko, wishlist, ulasan

**Temuan:** FE-09, FE-10, FE-11, FE-23, FE-28, FE-30 (bagian TokoPage), FE-38, UI-002, UI-006, UI-010, UI-014, UI-022, UI-034, UI-035, UI-036, UI-041 (label), UI-042, UI-045, UI-046, UI-048, UI-054, UI-055, UI-059, UI-060, UI-069, UI-073, UI-074, UI-084, UI-085, UI-086, API-06, API-15, API-16, API-17, API-18, API-25, API-34, API-36.

**Files:**
- Modify: `components/ProductCard.jsx`:
  - Jadi `<Link to={`/product/${id}`}>`.
  - Tanpa harga coret fiktif.
  - Rating dari `ratingAvg`/`ratingCount`.
  - `loading="lazy"` + `aspect-square` + fallback gambar lokal netral (`src/assets/` placeholder SVG baru).
  - Ganti `process.env` dengan `import.meta.env.DEV` atau hapus.
- Delete: `components/ProductRating.jsx`, `components/ProductReviews.jsx` (tidak dipakai/N+1)
- Modify: `components/StarRating.jsx` (mode tampilan = satu elemen `role="img" aria-label="Rating 4,5 dari 5"`; mode input = radio group)
- Modify: `pages/ProductsPage.jsx` (paginasi benar dengan `productAPI.list(params)`; label urutan Indonesia; paginasi ringkas responsif; pesan error ramah + tombol Coba lagi)
- Modify: `pages/SearchPage.jsx` (hasil selalu dari query terbaru; reset filter saat query berubah; link "Kunjungi Toko" selalu terlihat)
- Modify: `pages/CategoryPage.jsx`, `pages/CategoriesListPage.jsx` (daftar kategori umum dari `GET /api/general-categories`, tidak di-hardcode; paginasi; Coba lagi)
- Modify: `components/ProductDetail.jsx` (bisa dibuka tamu; tombol keranjang/wishlist mengarahkan tamu ke login; `addProductToCart` dengan status loading + toast sukses/gagal yang jujur; teks Indonesia; fallback gambar lokal)
- Modify: `pages/TokoPage.jsx`:
  - `addProductToCart`.
  - `isWishlisted` dari listing.
  - "Chat Penjual" → `/chat?toko=<idToko>`.
  - Info kontak selalu tampil.
  - Toolbar `flex-wrap`.
  - Paginasi backend.
  - Fallback gambar lokal.
- Modify: `pages/HomePage.jsx` (hapus klaim gratis ongkir yang bertentangan; empty state → tombol "Lihat Semua Produk" ke `/products`; hero tanpa duplikat + `loading="lazy"` kecuali gambar pertama)
- Modify: `pages/WishlistPage.jsx`, `stores/wishlistStore.js`:
  - Komponen didefinisikan di luar render.
  - Hanya field yang ada di `ProductResponseDTO`.
  - Tanpa produk palsu saat error (tampilkan error + Coba lagi).
  - Toggle grid/list berfungsi.
  - Tombol "Tambah ke Keranjang" menggantikan "Checkout" yang mati.
- Delete: `components/WishlistManager.jsx` jika tidak diimpor
- Modify: `components/ReviewSection.jsx`, `components/ReviewForm.jsx`, `stores/reviewStore.js`:
  - Hapus token `git`.
  - Form ulasan hanya muncul untuk user dengan pesanan `COMPLETED` (cek via `GET /api/orders`, cari item produk ini).
  - Tampilkan pesan 409/422 dari backend.
  - Tombol hapus untuk ulasan sendiri (`isMine`).
- Modify: `stores/productStore.js`, `stores/searchStore.js`, `stores/categoryStore.js`, `stores/tokoStore.js` (pakai `api`; kunci `totalElements`)

**Interfaces:**
- Consumes: `productAPI.list(params)`, `productAPI.getById(id)`, `productAPI.search(params)`, `tokoAPI`, `generalCategoryAPI.getAll()`, `reviewAPI.{getByProduct,create,update,delete}`, `wishlistAPI.{getAll,addProduct,removeProduct}` (semua didefinisikan di Tugas 11); `formatRupiah`, `assetUrl`, `notify`.

- [ ] **Step 1: Tulis tes yang gagal:**
  - `components/ProductCard.test.jsx`: tidak ada teks `%` atau harga coret untuk produk tanpa diskon; root berupa link ke `/product/5`; menampilkan `formatRupiah(price)`.
  - `pages/ProductsPage.test.jsx` (mock `productAPI.list`): klik halaman 2 → `list` dipanggil dengan `page: 1`.
- [ ] **Step 2:** `npx vitest run`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: LULUS. Cek `grep -rn "unsplash" src` kosong.
- [ ] **Step 5: Commit** `[Tahap 3] Perbaikan halaman katalog, toko, wishlist, dan ulasan`.

### Task 14: Keranjang, checkout, pembayaran transfer manual, riwayat pesanan, alamat

**Temuan:** FE-01, FE-02, FE-03, FE-14, FE-15, FE-20, FE-24, FE-25, FE-26, FE-27, FE-31, FE-35, FE-39, FE-47, UI-001, UI-007, UI-008, UI-009, UI-025, UI-037, UI-038, UI-039, UI-040 (hardening ringan), UI-043, UI-058, UI-062 (AddressModal), UI-087, API-09 (FE), API-11 (FE), API-29, API-35.

**Files:**
- Modify: `stores/cartStore.js`:
  - `addProductToCart` memakai flag `isAdding` terpisah dan **selalu** mengembalikan `{ok: boolean, message}`.
  - `fetchCartItems` tidak bergantung pada `isLoading` milik aksi lain.
  - Update quantity di-debounce 400 ms per item, dibatasi 1..stok, dan respons basi diabaikan (`requestSeq`).
  - Tidak ada fetch toko per item (data dari respons cart).
  - Pilihan checkbox dipertahankan saat refresh.
  - Hapus `clearError` duplikat.
- Modify: `pages/CartPage.jsx` (layout kartu bertumpuk di mobile; tombol jumlah ber-`aria-label`; "Pilih Semua" sebagai `<label>`; item tercentang default; ringkasan sticky `top-[calc(var(--navbar-h)+1rem)]`)
- Modify: `pages/CheckoutPage.jsx`:
  - Alamat utama dari `isUtama`.
  - Pilihan metode bayar dari `paymentMethodAPI.getActive()` (default ke yang pertama).
  - Kirim `paymentMethodId` yang dipilih.
  - Total tampilan dari kalkulasi yang sama dengan server (subtotal per toko; diskon hanya ditampilkan sebagai perkiraan sampai server merespons).
  - Tombol `disabled` selama submit.
  - Setelah sukses, `navigate('/payment/' + checkoutId, {replace:true})` sekali saja.
  - Effect alamat tidak refetch per perubahan kuantitas.
  - Hapus fallback "Nama Toko, Jakarta".
- Modify: `pages/PaymentPage.jsx` (tulis ulang). Route `/payment/:checkoutId`. Halaman ini:
  - memuat `GET /api/orders/checkout/{checkoutId}` (`CheckoutResponseDTO`);
  - menampilkan instruksi transfer dari `paymentInstructions` dan ringkasan per toko dari `orders`;
  - menampilkan total, dan countdown dari `paymentDeadline` server;
  - menyediakan tombol "Saya Sudah Bayar" → `PUT .../mark-paid` lalu status "Menunggu konfirmasi seller";
  - menampilkan status kedaluwarsa/dibatalkan dengan CTA "Belanja Lagi";
  - **tanpa** form kartu kredit; semua teks Indonesia.
- Modify: `pages/OrderHistoryPage.jsx`:
  - Label status Indonesia.
  - `unitPrice`/`subtotal`.
  - Key stabil.
  - Tombol "Bayar" (→ `/payment/:checkoutId`) untuk `PENDING_PAYMENT`.
  - Tombol "Batalkan" (`useConfirm`) untuk `PENDING_PAYMENT`/`PAID`.
  - Tombol "Pesanan Diterima" untuk `SHIPPED`/`DELIVERED`.
  - Tombol "Beri Ulasan" untuk `COMPLETED`.
  - Timeline tracking terbaru di atas.
  - Kurir + resi.
  - Modal memakai `<Modal>`.
- Modify: `stores/orderStore.js`, `stores/paymentMethodStore.js`, `stores/trackingStore.js`, `stores/addressStore.js` (error dilempar/dikembalikan, tidak ditelan)
- Modify: `components/AddressModal.jsx`, `components/AddressSelectionModal.jsx`, `components/AddressList.jsx` (`<Modal>`; modal tetap terbuka saat gagal dan menampilkan pesan; `isUtama`; responsif)
- Modify: `components/PromoCodeInput.jsx` + `stores/discountStore.js` (dipakai di CheckoutPage untuk validasi `GET /api/discounts/{code}`), atau hapus bila CheckoutPage sudah punya input promo sendiri. Pelaksana memilih salah satu dan menghapus duplikatnya.
- Delete: `components/CartManager.jsx`, `components/OrderManager.jsx` (hanya dipakai DemoPage)

**Interfaces:**
- Consumes: `orderAPI.{place,getAll,getById,getCheckout,markCheckoutPaid,cancel,complete}`, `paymentMethodAPI.getActive`, `trackingAPI.getByOrder`, `addressAPI.*` (Tugas 11); `ORDER_STATUS_LABEL`, `PAYMENT_STATUS_LABEL`, `formatRupiah`, `formatDate`, `useConfirm`, `Modal`.
- Produces: route `/payment/:checkoutId` (didaftarkan di `routes.jsx` dengan `RequireAuth`).

- [ ] **Step 1: Tulis tes yang gagal:**
  - `stores/cartStore.test.js`: setelah `addProductToCart` sukses (mock API), `isLoading === false` dan `fetchCartItems` dipanggil (regresi K7). Saat API gagal, mengembalikan `{ok:false}`.
  - `pages/CheckoutPage.test.jsx`: klik ganda tombol submit → `orderAPI.place` dipanggil sekali; `paymentMethodId` yang dikirim sama dengan pilihan user.
  - `pages/PaymentPage.test.jsx`: tidak ada input bernama `cardNumber`/`cvv`; klik "Saya Sudah Bayar" memanggil `markCheckoutPaid(checkoutId)`.
- [ ] **Step 2:** `npx vitest run`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 3] Keranjang, checkout, pembayaran transfer manual, dan riwayat pesanan`.

### Task 15: Dashboard seller dipecah + menu Pesanan + halaman admin promo

**Temuan:** FE-13, FE-16, FE-29, FE-41, UI-004, UI-012, UI-030, UI-051, UI-052, UI-053, UI-063, UI-064, UI-065, API-07 (FE), API-14 (FE), API-20 (FE), API-30, API-33, API-37 (FE), API-26, FE-07 (FE), ENG-13.

**Files:**
- Create:
  - `features/seller/SellerLayout.jsx` (nested route `/seller/*`: `/seller` ringkasan, `/seller/orders`, `/seller/products`, `/seller/categories`, `/seller/analytics`, `/seller/store`; sidebar di `lg:` dan bottom navigation di mobile)
  - `features/seller/OrdersTab.jsx`:
    - Tab status, paginasi.
    - Aksi sesuai transisi: Konfirmasi Pembayaran, Proses, Kirim (modal input kurir + resi), Tandai Sampai, Batalkan (modal alasan).
    - Tampilkan nama pembeli, alamat snapshot, item.
  - `features/seller/ProductsTab.jsx` (pencarian via `productAPI.my` dengan debounce 300 ms; total produk dari `totalElements`)
  - `features/seller/ProductFormModal.jsx`:
    - Stok 0 diizinkan, pesan error yang benar.
    - Maks 5 gambar × 5 MB.
    - Kirim `existingImageUrls`.
    - Tanpa backup localStorage.
  - `features/seller/CategoriesTab.jsx` (jumlah produk per kategori dari satu request)
  - `features/seller/AnalyticsTab.jsx` (nilai `period` dari `supportedPeriods` backend; statistik diberi label jelas: "Pendapatan (pesanan lunas)")
  - `features/seller/StoreSettings.jsx` (validasi nomor telepon sama dengan `TokoUpdateDTO`)
- Delete: `pages/SellerDashboard.jsx` (seluruh isinya dipindah); bagian setengah jadi (menu Pelanggan) **dihapus** dari navigasi
- Modify: `components/ImageUpload.jsx` (tidak mengirim `oldImageUrl`; area unggah berupa `<button>`/`<label>` yang dapat difokus; teks status kontras; `bg-black/50`)
- Modify: `stores/sellerStore.js` (pakai `productAPI.my`, `sellerOrderAPI`)
- Create: `pages/admin/PromoAdminPage.jsx` (route `/admin/promos`, `RequireAuth roles={['ADMIN']}`: tabel promo + form buat/ubah + nonaktifkan dengan `useConfirm`; field sesuai `DiscountDTO`)
- Modify: `pages/routes.jsx` (nested route seller & admin)
- Modify: `components/navbar.jsx` (tautan "Admin Promo" hanya untuk role ADMIN)

**Interfaces:**
- Consumes: `sellerOrderAPI.{list,confirmPayment,process,ship,deliver,cancel}`, `productAPI.{my,create,update,delete}`, `categoryAPI`, `analyticsAPI`, `tokoAPI`, `discountAPI.{list,getByCode,create,update,remove}` (Tugas 11); `Modal`, `useConfirm`, `notify`, `ORDER_STATUS_LABEL`.

- [ ] **Step 1: Tulis tes yang gagal:**
  - `features/seller/OrdersTab.test.jsx` (mock API): order `PENDING_PAYMENT` + `WAITING_CONFIRMATION` menampilkan tombol "Konfirmasi Pembayaran"; order `PROCESSING` menampilkan "Kirim"; submit modal Kirim tanpa resi tidak memanggil API.
  - `features/seller/ProductFormModal.test.jsx`: stok `0` valid; mengetik di input nama tidak me-remount input (fokus tetap).
- [ ] **Step 2:** `npx vitest run`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: LULUS. Cek `wc -l src/features/seller/*.jsx`: tidak ada file > 400 baris.
- [ ] **Step 5: Commit** `[Tahap 3] Dashboard seller modular dengan menu Pesanan, halaman admin promo`.

### Task 16: Chat

**Temuan:** FE-12, FE-21 (catatan verifikator: state input hilang saat re-render), FE-22, FE-30, UI-005, UI-031, UI-032, UI-033, UI-067, UI-083, API-12 (FE).

**Files:**
- Modify: `stores/chatStore.js`:
  - Daftar percakapan dari `chatAPI.conversations()`, tanpa data palsu.
  - Riwayat tanpa cache permanen.
  - Polling 5 detik untuk percakapan aktif dan 20 detik untuk daftar, hanya saat halaman chat terbuka dan tab terlihat (`document.visibilityState`).
  - `startPolling()`/`stopPolling()`.
  - Kirim pesan menolak jika `receiverId` belum diketahui.
- Modify: `pages/ChatPage.jsx`:
  - `ChatArea`, `ConversationList`, `ChatHeader` dipindah ke tingkat modul (atau `components/chat/`).
  - Query `?toko=<id>` membuka/membuat percakapan dengan seller toko itu.
  - Tinggi `h-[calc(100dvh-var(--navbar-h))]`.
  - Tombol Info/Blokir placeholder dihapus.
  - Laporan memakai `ReportChat` + `<Modal>`.
  - Tampilan mobile: daftar ↔ percakapan dengan tombol kembali.
- Modify: `components/ChatInput.jsx` (menu lampiran `w-[min(24rem,90vw)]`; total pesanan dari `total`; gambar via `assetUrl`; tidak menimpa `productStore` global, pakai fetch lokal)
- Modify: `components/AttachmentCard.jsx` ("Lihat Detail" → link ke `/product/:id` atau `/orders?highlight=:id`), `components/ChatItem.jsx` (timestamp `formatDate(createdAt,{withTime:true})`), `components/ChatButton.jsx`, `components/ReportChat.jsx`

**Interfaces:**
- Consumes: `chatAPI.{conversations,history,send,report}` (Tugas 11), `ConversationDTO` (kontrak).

- [ ] **Step 1: Tulis tes yang gagal** `pages/ChatPage.test.jsx` (mock store/API):
  - Mengetik di input pesan lalu memicu re-render store (`useChatStore.setState`) tidak mengosongkan input.
  - `/chat?toko=7` memanggil pembukaan percakapan untuk toko 7.
  - Tidak ada teks "Pesan terakhir" palsu ketika `conversations()` mengembalikan array kosong (tampil EmptyState).
- [ ] **Step 2:** `npx vitest run`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: LULUS.
- [ ] **Step 5: Commit** `[Tahap 3] Chat dengan daftar percakapan nyata, polling, dan input stabil`.

### Task 17: Navigasi, halaman statis, aksesibilitas, konsistensi visual, pembersihan

**Temuan:** FE-36, FE-48 (hanya `lang`, sudah di Tugas 11; cek ulang), UI-011, UI-015, UI-016 (sisa), UI-017 (sisa modal yang belum dimigrasi), UI-021 (sudah di Tugas 13; cek ulang), UI-024, UI-027, UI-044, UI-047, UI-049, UI-057, UI-058 (sisa), UI-068, UI-071, UI-072, UI-075, UI-076, UI-077, UI-078, UI-079, UI-080, UI-081, UI-090.

**Files:**
- Modify: `components/navbar.jsx`, `components/navbar.css`:
  - Semua `<a href>` internal → `<NavLink>`.
  - Menu mobile ke route nyata.
  - Posisi menu `top: var(--navbar-h)` (variabel CSS diset dari tinggi navbar).
  - `aria-label` di semua tombol ikon.
  - Label Indonesia ("Pesanan").
  - Badge jumlah keranjang.
- Modify: `components/footer.jsx` (teks Indonesia; tautan nyata termasuk "Toko" → `/products`; kontak sama dengan halaman Kontak; kontras `text-gray-300` di latar gelap; ikon sosial ber-`aria-label`)
- Modify: `pages/kontak.jsx` → komponen `Kontak`. Form tidak berpura-pura mengirim: ganti dengan tombol `mailto:` dan WhatsApp yang membuka pesan terisi. Newsletter dihapus.
- Modify: `pages/tentang.jsx` → `Tentang`. Hapus foto stok untuk nama tim; pakai inisial avatar. Hapus klaim angka yang tidak terverifikasi.
- Modify: `pages/FAQ.jsx` (jawaban sesuai fitur nyata: transfer manual dikonfirmasi seller, tanpa klaim gratis ongkir/COD; accordion `aria-expanded`/`aria-controls`)
- Modify: `pages/Terms.jsx`, `pages/Privacy.jsx` (`scroll-mt-24` pada target anchor; isi pembayaran disesuaikan)
- Modify: `pages/ErrorPage.jsx` (bedakan 404 vs error lain lewat `useRouteError`/`isRouteErrorResponse`; tetap tampil di dalam layout dengan navbar)
- Modify: `pages/PromoListPage.jsx` (promo aktif saja, urut berakhir paling dekat; tombol salin kode)
- Sapu seluruh `src`:
  - Ganti sisa `bg-opacity-*`/`text-opacity-*` dengan sintaks `/50`.
  - Ganti sisa `alert(`/`window.confirm(` dengan `notify`/`useConfirm`.
  - Ganti format Rupiah manual dengan `formatRupiah`.
  - Ganti warna merek ad-hoc (`#E53935`, `red-500`/`red-600` campur) dengan token `brand`.
  - Pastikan setiap `<input>` punya label terhubung.
- Delete: `pages/DemoPage.jsx`, `components/ProductCreator.jsx`, `components/ProductManager.jsx`, `stores/userStore.js`, serta komponen lain yang tidak lagi diimpor (cek dengan grep import)

**Interfaces:**
- Consumes: semua helper Tugas 11.

- [ ] **Step 1: Tulis tes yang gagal** `src/test/codebaseHygiene.test.js`, yang membaca file sumber lewat `fs` + `import.meta.glob` (`?raw`). Asersi:
  - tidak ada `bg-opacity-`
  - tidak ada `alert(`
  - tidak ada `window.confirm(`
  - tidak ada `localhost:6060`
  - tidak ada `href="#"`
  - tidak ada `Rp.`

  Juga uji `components/navbar.test.jsx`: setiap tombol tanpa teks punya `aria-label`.
- [ ] **Step 2:** `npx vitest run`. Harapan: GAGAL.
- [ ] **Step 3: Implementasi.**
- [ ] **Step 4:** `npm run lint && npm run build && npx vitest run`. Harapan: LULUS, ESLint 0 error 0 warning (`npx eslint . --max-warnings=0`).
- [ ] **Step 5: Commit** `[Tahap 3] Navigasi, halaman statis jujur, aksesibilitas, konsistensi visual, hapus kode mati`.

---

# TAHAP 4: Engineering

### Task 18: CI, Docker Compose, dokumentasi

**Temuan:** ENG-04, ENG-07, ENG-12 (dokumentasi akses Swagger), ENG-19 (bagian repo: `.DS_Store`, README frontend), ENG-08 (sebagian: `UPLOAD_DIR` terdokumentasi; file lama **tidak** dihapus dari git), ENG-05 (tidak dikerjakan karena non-tujuan spec: butuh dump skema produksi; README menjelaskan kebijakan skema aditif dan langkah adopsi Flyway).

**Files:**
- Create: `.github/workflows/ci.yml`:
  - Job `backend`: `actions/setup-java@v4` temurin 21 + cache maven, `cd backend && mvn -B test`.
  - Job `frontend`: Node 22, `npm ci`, `npm run lint -- --max-warnings=0`, `npm run build`, `npx vitest run`.
- Create: `backend/Dockerfile` (multi-stage maven → `eclipse-temurin:21-jre`, user non-root), `Frontend/NusaCart/Dockerfile` (node 22 build dengan `ARG VITE_API_BASE_URL` → `nginx:alpine`), `Frontend/NusaCart/nginx.conf` (`try_files $uri /index.html`)
- Create: `docker-compose.yml` (`mysql:8` dengan volume, `backend` dengan env dari `.env`, `frontend`), dan pastikan `.env.example` root lengkap untuk compose
- Modify: `.gitignore` root (`.env`, `**/.DS_Store`, `Frontend/NusaCart/dist`), lalu `git rm --cached backend/uploads/.DS_Store`
- Modify: `README.md` root:
  - Bagian "Menjalankan secara lokal" (env, `docker compose up`, `SPRING_PROFILES_ACTIVE=dev`).
  - "Menjalankan test".
  - "Peran admin" (`ADMIN_EMAILS`).
  - "Alur pembayaran transfer manual".
  - Hapus klaim yang tidak didukung (PWA, real-time chat → "chat dengan pembaruan berkala"), mengacu ke `docs/analisis/` bagian 6.
  - Peringatan rotasi rahasia.
- Modify: `Frontend/NusaCart/README.md` (instruksi nyata, bukan template Vite)

- [ ] **Step 1: Validasi config.** `docker compose config` (jika docker tersedia; jika tidak, validasi YAML dengan `node -e "require('yaml')"`/`python -c "import yaml"`). `ci.yml` divalidasi dengan `npx --yes @action-validator/cli .github/workflows/ci.yml` bila tersedia, atau parse YAML.
- [ ] **Step 2:** jalankan perintah job CI secara lokal: `cd backend && mvn -B test` dan `cd Frontend/NusaCart && npm ci && npm run lint -- --max-warnings=0 && npm run build && npx vitest run`. Harapan: semua LULUS.
- [ ] **Step 3: Commit** `[Tahap 4] CI GitHub Actions, Docker Compose, dan dokumentasi setup`.

---

## Verifikasi akhir (setelah Tugas 18)

- [ ] Jalankan skrip cakupan temuan: setiap ID di `docs/analisis/lampiran-a-temuan.md` (kecuali 7 yang dibantah) harus disebut di salah satu pesan commit Tahap 1–4 atau dicatat sebagai "tidak dikerjakan + alasan" di `docs/superpowers/plans/2026-12-12-perbaikan-menyeluruh-catatan.md`.
- [ ] Backend `mvn -B test` dan frontend `npm run lint -- --max-warnings=0 && npm run build && npx vitest run` hijau pada HEAD.
- [ ] Smoke test UI dengan Playwright: dev server + API di-mock (`page.route('**/api/**')`) untuk `/`, `/products`, `/product/1` (tamu), `/cart`, `/checkout`, `/payment/abc`, `/seller/orders`, di lebar 1366 dan 390. Tidak ada error console dan tidak ada overflow horizontal (`document.documentElement.scrollWidth <= innerWidth`).
- [ ] Push ke `claude/happy-curie-9jcjtc`.
