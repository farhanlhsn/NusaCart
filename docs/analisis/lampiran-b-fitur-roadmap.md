# Lampiran B — Inventaris Fitur, Roadmap & Celah Engineering

Bagian dari [laporan utama](./README.md). Isi lampiran ini berasal dari auditor fitur. Untuk fitur, prioritas **P0** berarti wajib ada sebelum peluncuran nyata, **P1** penting, dan **P2** nilai tambah. Effort: **S** (≤1 minggu), **M** (1–3 minggu), **L** (>3 minggu) untuk 1–2 developer.

## 1. Inventaris fitur saat ini

| Area | Kematangan | Ringkasan |
|---|---|---|
| Autentikasi, OTP WhatsApp & sesi | Lengkap | Alurnya berjalan dari awal sampai akhir: registrasi dengan OTP WhatsApp (verifikasi, kirim ulang, ganti nomor/email saat registrasi), login JWT di cookie httpOnly, refresh token (reaktif di interceptor 401 dan proaktif tiap 10 menit), logout, dan lupa password via OTP. Kelemahannya: OTP disimpan di ConcurrentHashMap sehingga hilang saat restart dan tidak bisa multi-instance; kode 4 digit dibuat dari java.util.Random; konfirmasi lupa password hanya menerima kode tanpa identitas user; cookie memakai Secure=false. |
| Profil pengguna | Lengkap | Lihat dan ubah profil, upload foto profil, serta OTP WhatsApp untuk mengganti nomor telepon atau password (EditProfile.jsx). |
| Alamat pengiriman | Lengkap | CRUD alamat lengkap dengan penanda alamat utama, dan pemilihan alamat di checkout. Wilayah hanya disimpan sebagai string bebas (tanpa kode wilayah atau koordinat), sehingga belum bisa dipakai untuk menghitung ongkir. |
| Registrasi seller & toko | Sebagian | Pengguna langsung naik jadi SELLER dan tokonya dibuat lewat /api/seller/register tanpa verifikasi atau moderasi. Halaman toko publik (TokoPage), edit toko, dan hapus toko sudah ada. Tidak ada endpoint POST /api/toko walaupun SecurityConfig menyebutnya. |
| Produk & kategori | Sebagian | CRUD produk multi-gambar dengan cek kepemilikan toko, CRUD kategori per toko, dan 12 kategori umum (enum). Belum ada varian, berat, maupun SKU, dan kategori toko datar (tanpa parent). Detail produk wajib login, sehingga tamu dilempar ke /login. |
| Pencarian & filter | Sebagian | Pencarian memakai LIKE pada nama produk (tanpa paginasi) ditambah filter paginasi (harga, kategori, stok, generalCategory) dan sort price/name/stock/createdAt. Belum ada autocomplete, sort terlaris/rating, maupun toleransi typo. Ada bug: key `getAll` terduplikasi di api.js, sehingga paginasi ProductsPage selalu mengambil page 0 size 12. |
| Keranjang | Lengkap | Tambah, ubah jumlah, dan hapus item; UI mengelompokkan item per toko. Stok dan status aktif produk tidak divalidasi saat item ditambahkan. |
| Wishlist | Lengkap | Lihat wishlist, tambah, dan hapus per produk; status wishlist muncul di detail produk. api.js masih memuat beberapa endpoint wishlist yang tidak ada di backend. |
| Checkout & pembuatan pesanan | Sebagian | Satu OrderEntity menampung item dari banyak toko. Ongkir hard-coded 0, paymentMethodId hard-coded 1, dan stok dikurangi tanpa penguncian maupun cek isActive. Respons hanya berisi pesan (tanpa orderId), sehingga halaman pembayaran tidak tahu pesanan mana yang dibayar. |
| Promo/diskon | Sebagian | Kode promo global berbasis persentase dengan kuota dan tanggal kedaluwarsa; divalidasi saat order dibuat dan bisa diterapkan di checkout; PromoListPage menampilkan semua kode. Belum ada voucher toko, minimum belanja, batas maksimal diskon, atau limit per user. CRUD promo terbuka untuk anonim dan tidak ada UI admin. |
| Pembayaran | Kerangka/simulasi | Belum ada pembayaran nyata. Backend menandai pesanan PAID saat dibuat, sementara frontend hanya mensimulasikan proses dengan setTimeout lalu selalu sukses. Nomor rekening statis, QRIS hanya placeholder, dan form kartu (cardNumber/CVV) menampung data kartu mentah di UI sendiri. PaymentEntity tidak punya repository, dan pembeli bisa mengubah status pembayarannya sendiri lewat PUT payment-status. |
| Ongkos kirim & kurir | Kerangka/simulasi | Tidak ada perhitungan ongkir maupun pilihan kurir, dan produk tidak punya atribut berat. |
| Riwayat pesanan pembeli | Sebagian | Pembeli bisa melihat daftar pesanan dengan badge status pembayaran/pesanan, modal tracking, dan ajakan memberi ulasan saat DELIVERED. Belum ada detail pesanan, paginasi, tombol batalkan, atau konfirmasi pesanan diterima. |
| Pelacakan pesanan | Kerangka/simulasi | Tracking berupa teks bebas yang diisi manual, tanpa kurir, resi, atau data kurir sungguhan. Endpoint tambah tracking tidak mengecek kepemilikan. Satu-satunya UI untuk menambah tracking ada di OrderManager yang hanya dipakai DemoPage (tidak terdaftar di router), sehingga tracking bagi user nyata selalu kosong. |
| Manajemen pesanan oleh seller | Tidak ada (tapi diklaim) | Seller tidak bisa melihat pesanan masuk maupun mengubah status pengiriman. Endpoint ubah status hanya mengizinkan pembeli pemilik order, dan sidebar SellerDashboard tidak punya menu Pesanan. |
| Ulasan & rating | Sebagian | Fitur buat, lihat, dan edit ulasan sudah ada. Backend tidak mengecek pembelian, duplikasi, atau pemilik saat edit, dan belum ada hapus, foto, maupun balasan seller. Di FE, ulasan dibatasi untuk pesanan DELIVERED, padahal status itu tidak bisa dicapai lewat alur normal. Token nyasar `git` di ReviewSection memicu ReferenceError setelah ulasan dikirim, dan rating dihitung di klien dengan mengambil semua ulasan untuk tiap kartu produk. |
| Chat pembeli–penjual | Sebagian | Kirim pesan dan riwayat chat lewat REST, termasuk lampiran productId/orderId. Daftar percakapan adalah mock yang dibangun dari 10 toko pertama dengan pesan terakhir palsu. Belum ada WebSocket maupun polling (pesan di-cache), timestamp hanya "HH:mm" tanpa tanggal, dan seller tidak bisa melihat percakapan dari pembeli. |
| Laporan chat & moderasi | Sebagian | Pengguna bisa mengirim laporan dan laporan tersimpan di DB, tetapi tidak ada kolom status, endpoint daftar, maupun peran ADMIN untuk meninjaunya. |
| Dashboard & analitik seller | Sebagian | Analitik (ringkasan, periode cepat, filter tanggal) dengan Chart.js sudah diproteksi @PreAuthorize SELLER. Query pendapatan memakai SUM(o.total) hasil JOIN items per toko, sehingga ikut menghitung item toko lain dan terduplikasi per item. Menu Customers hanya placeholder. |
| Notifikasi | Kerangka/simulasi | Belum ada notifikasi backend. NotificationSystem di Layout memakai state lokal yang tidak bisa diisi komponen lain; react-hot-toast dipanggil di TokoPage tetapi `<Toaster />` tidak pernah dipasang, sehingga toast tidak tampil; 36 tempat masih memakai alert(). WhatsApp hanya dipakai untuk OTP. |
| Kategori umum & halaman kategori | Lengkap | Daftar kategori umum dari enum dan halaman produk per kategori. |
| Halaman informasi & kontak | Sebagian | Halaman FAQ, Syarat & Ketentuan, Privasi, Tentang, dan Kontak sudah ada. Form kontak hanya disimulasikan dengan setTimeout dan alert, tidak dikirim ke mana pun. |

## 2. Klaim README yang belum didukung kode

| Klaim | Kenyataan |
|---|---|
| Real-time Chat: Chat antara buyer dan seller (README.md:61; juga README.md:7 "sistem chat real-time") | Chat hanya REST request/response tanpa WebSocket, SSE, atau polling, dan pesan di-cache sehingga pesan baru tidak muncul. Daftar percakapan adalah mock dari daftar toko, dan seller tidak punya inbox percakapan pembeli. pom.xml tidak memuat spring-boot-starter-websocket. |
| WhatsApp Integration: Notifikasi OTP dan update order via WhatsApp (README.md:64) | WhatsApp hanya dipakai untuk OTP. OrderService, PaymentService, dan TrackingService tidak pernah mengirim pesan WhatsApp. |
| Order Processing: Kelola pesanan masuk, update status pengiriman (README.md:57) | Tidak ada endpoint daftar pesanan untuk seller. Endpoint ubah status hanya bisa dipakai pembeli pemilik order. UI ubah status/tracking (OrderManager) hanya ada di DemoPage yang tidak di-route. |
| Order Management: ... payment integration (README.md:51) dan Payment Status Tracking: Real-time update status pembayaran (README.md:68) | Tidak ada integrasi gateway. Order langsung PAID saat dibuat, dan halaman pembayaran hanya menunggu 2 detik lalu menampilkan sukses tanpa memanggil backend. |
| Multiple Payment Methods: Berbagai metode pembayaran (README.md:67) | Metode pembayaran hanya ditampilkan. Pilihan user di PaymentPage tidak pernah dikirim ke backend, order selalu memakai paymentMethodId 1, dan tidak ada seed data metode pembayaran. |
| Toast Notifications: Real-time feedback untuk user actions (README.md:77) | `<Toaster />` tidak pernah di-mount, sehingga semua `toast.*` di TokoPage tidak tampil. NotificationSystem di Layout tidak bisa dipicu dari luar, dan umpan balik umumnya masih memakai alert() (36 kemunculan). |
| Performance Optimized: Lazy loading dan code splitting (README.md:295) | Semua halaman di-import statis, tidak ada React.lazy/Suspense, dan hanya 3 dari 53 tag <img> yang memakai loading="lazy". |
| PWA Ready: Service worker dan manifest untuk Progressive Web App (README.md:296) | Tidak ada manifest, service worker, maupun plugin PWA. Folder public hanya berisi vite.svg. |
| XSS Protection: Input sanitization dan output encoding (README.md:288) | Tidak ada sanitasi input di backend (tidak ditemukan Jsoup/HtmlUtils/OWASP encoder). Pesan chat, ulasan, dan deskripsi disimpan apa adanya; perlindungan hanya berasal dari escaping bawaan React. |
| Loading States: Skeleton loading dan progress indicators (README.md:75) | Terpenuhi sebagian. Skeleton hanya ada di 4 tempat (HomePage, PromoListPage, CheckoutPage, AddressSelectionModal); halaman lain belum memakainya. |
| Responsive Design / Mobile First (README.md:73, README.md:293) | Terpenuhi sebagian. Navbar punya menu mobile, tetapi sidebar SellerDashboard disembunyikan di bawah breakpoint lg tanpa navigasi pengganti, sehingga seller di ponsel hanya bisa berpindah menu lewat tombol pintas di Beranda. |
| Category System: Kategori umum dan kategori toko dengan hierarki (README.md:48) | Tidak ada hierarki. GeneralCategory adalah enum datar, dan CategoryEntity tidak punya relasi parent; yang ada hanya relasi ke toko. |
| Inventory Management: Kelola stok produk real-time (README.md:58) | Stok hanya diubah lewat form produk dan dikurangi saat order tanpa penguncian (rawan oversell). Stok tidak dikembalikan saat pesanan dibatalkan, dan tidak ada pembaruan real-time. |
| Springdoc OpenAPI: API documentation (README.md:238) | Dependensinya ada, tetapi tanpa konfigurasi dan anotasi. Path /swagger-ui/** dan /v3/api-docs/** tidak di-permit, sehingga terblokir oleh `anyRequest().authenticated()`. |
| Input Validation: Comprehensive validation di backend dan frontend (README.md:286) | Banyak endpoint menerima body tanpa @Valid atau berupa Map<String,...> mentah (order, chat, tracking, payment, verifikasi OTP). |
| Error Handling: Comprehensive error handling dengan user-friendly messages (README.md:76) | Semua RuntimeException dipetakan ke 400, handler Exception generik dikomentari, dan `orElseThrow()` tanpa argumen menghasilkan pesan "No value present". Bentuk respons error juga berbeda-beda antar controller. |
| Struktur proyek di README (README.md:177-184, README.md:221): `security/ ... SecurityConfig.java`, `utils/ # Utility Classes`, `assets/images/` | SecurityConfig.java berada di config/, folder util/ hanya berisi .gitkeep, dan src/assets/images tidak ada. |

## 3. Usulan fitur (detail teknis)

### FEAT-01 · Integrasi payment gateway nyata (QRIS, Virtual Account, e-wallet) dengan webhook

- **Prioritas:** P0 · **Effort:** L · **Area:** Pembayaran
- **Alasan:** Saat ini setiap pesanan otomatis PAID tanpa ada uang yang diterima, dan pembeli bisa mengubah status pembayarannya sendiri. Marketplace tidak bisa diluncurkan tanpa pembayaran terverifikasi server-to-server.
- **Kondisi saat ini:** OrderService.placeOrder: `order.setPaymentStatus("PAID")` (OrderService.java:48). PaymentPage.jsx:89-94 hanya mensimulasikan setTimeout. PaymentEntity sudah ada tetapi yatim (tanpa repository). PaymentMethodEntity + PaymentMethodController (read-only) bisa langsung dipakai sebagai katalog kanal. PaymentController punya PUT payment-status yang bisa diakses pembeli.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/PaymentEntity.java, repository/PaymentRepository.java (baru), service/PaymentService.java, controller/PaymentController.java, service/OrderService.java, config/SecurityConfig.java}; Frontend/NusaCart/src/{pages/PaymentPage.jsx, pages/CheckoutPage.jsx, stores/paymentMethodStore.js}

**Usulan implementasi:** (1) Status awal order `PENDING_PAYMENT`. (2) Hidupkan PaymentEntity + PaymentRepository dengan kolom `provider, externalId, channel (QRIS/VA_xxx/EWALLET_xxx), vaNumber, qrString, deeplinkUrl, amount BigDecimal, status, expiresAt, paidAt, rawPayload`. (3) Buat abstraksi `interface PaymentGateway { ChargeResult charge(OrderEntity o, String channel); boolean verifySignature(HttpHeaders h, String body); }` dengan satu implementasi provider. (4) Endpoint: `POST /api/payments/orders/{orderId}/charge {paymentMethodId}` yang mengembalikan VA/QR/deeplink; `POST /api/payments/webhook/{provider}` (permitAll, verifikasi signature, idempoten per externalId); `GET /api/payments/orders/{orderId}`. Contoh: `@PostMapping("/webhook/{provider}") ResponseEntity<Void> cb(@PathVariable String provider, @RequestHeader HttpHeaders h, @RequestBody String body){ paymentService.handleCallback(provider,h,body); return ResponseEntity.ok().build(); }`. (5) Hapus akses pembeli ke PUT payment-status. (6) FE PaymentPage: render QR (lib qrcode) atau nomor VA dari respons, polling status tiap 5 detik, dan hapus input cardNumber/CVV (pakai hosted page/tokenisasi gateway).

### FEAT-02 · Siklus hidup pesanan per toko: pesanan masuk seller, state machine status, pembatalan & konfirmasi diterima

- **Prioritas:** P0 · **Effort:** L · **Area:** Pesanan / Seller
- **Alasan:** Seller tidak bisa melihat atau memproses pesanan, dan status tidak pernah bergerak ke SHIPPED/DELIVERED. Akibatnya ulasan (di FE dibatasi untuk DELIVERED), analitik selesai/batal, dan saldo seller tidak berfungsi. Order lintas toko dalam satu entitas juga membuat analitik salah hitung.
- **Kondisi saat ini:** OrderEntity tunggal untuk item lintas toko (OrderEntity.java:23-24). PaymentService.updateOrderStatus hanya untuk pembeli (PaymentService.java:73). OrderManager.jsx (UI status + tracking) hanya dipakai DemoPage yang tidak di-route. OrderRepository sudah punya `findOrdersByToko`/`findOrdersByTokoAndStatus` (OrderRepository.java:24, 30) yang bisa dipakai ulang.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/OrderEntity.java, enums/OrderStatus.java (baru), service/OrderService.java, service/PaymentService.java, controller/OrderController.java, controller/SellerOrderController.java (baru), repository/OrderRepository.java, service/SalesAnalyticsService.java}; Frontend/NusaCart/src/{pages/SellerDashboard.jsx, pages/OrderHistoryPage.jsx, stores/orderStore.js}

**Usulan implementasi:** (1) Checkout menghasilkan satu OrderEntity per toko: tambah `@ManyToOne TokoEntity toko`, `invoiceNumber`, `subtotal`, `shippingCost`, `discountAmount`, dan `checkoutId` bersama untuk satu pembayaran. (2) `enum OrderStatus { PENDING_PAYMENT, PAID, PROCESSING, SHIPPED, DELIVERED, COMPLETED, CANCELLED }` dengan tabel transisi `Map<OrderStatus, Set<OrderStatus>>` yang divalidasi di service. (3) Seller: `GET /api/seller/orders?status=&page=`, `PUT /api/seller/orders/{id}/accept`, `PUT /api/seller/orders/{id}/ship {courier, awb}`, `PUT /api/seller/orders/{id}/cancel {reason}` dengan cek `order.getToko().getSeller().getUserId().equals(current)`. (4) Pembeli: `PUT /api/orders/{id}/cancel` (sebelum diproses, stok dikembalikan), `PUT /api/orders/{id}/complete`, `GET /api/orders/{id}`. (5) POST /api/orders mengembalikan `checkoutId` dan daftar `orderId`. (6) FE: menu "Pesanan" dengan tab status di SellerDashboard; tombol Batalkan/Pesanan Diterima di OrderHistoryPage.

### FEAT-03 · Ongkos kirim, pilihan kurir, dan pelacakan resi otomatis

- **Prioritas:** P0 · **Effort:** L · **Area:** Pengiriman
- **Alasan:** Di pasar Indonesia ongkir adalah komponen biaya utama dan pembeli mengharapkan pilihan kurir serta resi yang bisa dilacak. Ongkir 0 yang di-hard-code membuat seller menanggung biaya kirim.
- **Kondisi saat ini:** CheckoutPage.jsx:38 `const shippingCost = 0; // Free shipping`. TrackingEntity hanya berisi `status`/`description` teks bebas. AddressEntity menyimpan kelurahan/kecamatan/kotaKabupaten/kodePos sebagai string, TokoEntity hanya punya `alamatToko`, dan ProductEntity tidak punya berat.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/ProductEntity.java, entity/TokoEntity.java, entity/AddressEntity.java, entity/TrackingEntity.java, service/TrackingService.java, service/ShippingService.java (baru), controller/ShippingController.java (baru)}; Frontend/NusaCart/src/{pages/CheckoutPage.jsx, pages/OrderHistoryPage.jsx, components/AddressModal.jsx, pages/SellerDashboard.jsx}

**Usulan implementasi:** Tambah `weightGram` di ProductEntity, `originAreaId` + kode pos terstruktur di TokoEntity, dan `areaId` di AddressEntity (diisi dari autocomplete wilayah). Buat `interface ShippingProvider { List<Rate> rates(String originArea, String destArea, int weightGram); TrackingResult track(String courier, String awb); }` dengan implementasi agregator ongkir generik. Endpoint `POST /api/shipping/rates {addressId, tokoId, items[]}`. Simpan `courierCode, serviceCode, shippingCost, etd, awb` di order per toko (FEAT-02). Job/webhook pelacakan menulis ke TrackingEntity (tambah `courier`, `awb`, `source`, `occurredAt`). FE: pilih kurir per toko di CheckoutPage, input resi di menu Pesanan seller, timeline resi di OrderHistoryPage.

### FEAT-04 · Auto-cancel pesanan belum dibayar & reservasi stok anti-oversell

- **Prioritas:** P0 · **Effort:** M · **Area:** Pesanan / Inventori
- **Alasan:** Setelah pembayaran nyata (FEAT-01) diterapkan, pesanan yang tidak dibayar akan mengunci stok selamanya. Pengurangan stok tanpa penguncian juga memungkinkan oversell saat flash sale atau traffic tinggi.
- **Kondisi saat ini:** OrderService.java:54-58 mengecek lalu mengurangi stok dalam dua langkah tanpa lock/@Version. PaymentService.java:52-54 membatalkan order tanpa mengembalikan stok atau kuota promo. Tidak ada @EnableScheduling/@Scheduled di backend. Countdown 10 menit di PaymentPage hanya berjalan di klien.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{NusaCartApplication.java, entity/OrderEntity.java, entity/ProductEntity.java, repository/ProductRepository.java, service/OrderService.java, service/CartService.java, service/OrderExpiryJob.java (baru)}; Frontend/NusaCart/src/pages/PaymentPage.jsx

**Usulan implementasi:** Tambah `paymentDeadline` di OrderEntity. Kurangi stok secara atomik: `@Modifying @Query("UPDATE ProductEntity p SET p.stock = p.stock - :q WHERE p.productId = :id AND p.stock >= :q") int reserve(@Param("id") Integer id, @Param("q") int q);` dan lempar exception jika hasilnya 0 (atau pakai `@Version` di ProductEntity). Pasang `@EnableScheduling` + `@Scheduled(fixedDelay = 60_000) void expireUnpaid()` yang membatalkan order PENDING_PAYMENT lewat deadline, mengembalikan stok dan `usageLimit` promo, lalu mengirim notifikasi. Validasi `isActive` produk di CartService.addToCart dan OrderService. Countdown FE membaca `paymentDeadline` dari server.

### FEAT-05 · Peran ADMIN & panel admin (verifikasi seller, moderasi laporan, promo platform, metode pembayaran, kategori, banner)

- **Prioritas:** P0 · **Effort:** L · **Area:** Admin / Moderasi
- **Alasan:** Marketplace butuh pengawasan: laporan chat saat ini tidak pernah ditinjau, siapa pun bisa membuat atau menghapus kode promo, metode pembayaran tidak bisa dikelola, dan seller aktif tanpa verifikasi.
- **Kondisi saat ini:** UserRole hanya `USER, SELLER` (UserRole.java:3-6). ReportChatEntity tanpa status. `/api/discounts/**` permitAll (SecurityConfig.java:75). PaymentMethodController hanya GET dan tidak ada seed, padahal checkout memakai id 1. Seller diaktifkan instan (AuthService.java:285-286).
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{enums/UserRole.java, config/SecurityConfig.java, entity/ReportChatEntity.java, entity/TokoEntity.java, entity/UserEntity.java, controller/admin/* (baru), service/DiscountService.java, service/PaymentMethodService.java}; Frontend/NusaCart/src/{pages/routes.jsx, pages/admin/* (baru)}

**Usulan implementasi:** Tambah `ADMIN` ke UserRole; `@EnableMethodSecurity` + `requestMatchers("/api/admin/**").hasRole("ADMIN")`. ReportChatEntity: tambah `status (OPEN/IN_REVIEW/RESOLVED/REJECTED)`, `chatId`, `handledBy`, `resolutionNote`, `createdAt LocalDateTime`. TokoEntity: `verificationStatus (PENDING/APPROVED/REJECTED)`; produk toko yang belum APPROVED tidak tampil publik. Endpoint: `GET/PUT /api/admin/reports`, `PUT /api/admin/users/{id}/suspend`, `PUT /api/admin/stores/{id}/verify`, CRUD `/api/admin/discounts`, `/api/admin/payment-methods`, `/api/admin/banners`. FE: route `/admin/*` dengan layout terpisah dan guard role (`if (!user?.roles?.includes('ADMIN')) return <Navigate to="/" />`).

### FEAT-06 · Detail produk bisa dibuka tamu (guest browsing)

- **Prioritas:** P0 · **Effort:** S · **Area:** Katalog
- **Alasan:** Pengunjung dari tautan bagikan atau mesin pencari langsung mendapat alert "Sesi Anda telah berakhir" lalu dilempar ke /login, sehingga konversi dan SEO hilang.
- **Kondisi saat ini:** SecurityConfig.java:73 mewajibkan login untuk `/api/products/{productId}`, padahal ProductService.getProductById sudah menangani user anonim lewat try/catch saat cek wishlist. Interceptor api.js:105-118 me-redirect ke /login ketika refresh gagal.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{config/SecurityConfig.java, service/ProductService.java, controller/WishlistController.java}; Frontend/NusaCart/src/{services/api.js, components/ProductDetail.jsx, stores/productStore.js}

**Usulan implementasi:** Pakai `requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()` dan batasi `POST/PUT/DELETE /api/products/**` ke `hasRole("SELLER")`. Pindahkan status wishlist ke `GET /api/wishlist/status/{productId}` yang hanya dipanggil jika login. Di interceptor, jangan redirect untuk request publik (contoh: `if (originalRequest.skipAuthRedirect) return Promise.reject(error);`).

### FEAT-07 · Pusat notifikasi in-app + notifikasi WhatsApp untuk update pesanan

- **Prioritas:** P1 · **Effort:** M · **Area:** Notifikasi
- **Alasan:** Pembeli dan seller perlu tahu kapan pesanan dibayar, dikirim, atau dibatalkan. WhatsApp adalah kanal yang paling efektif di Indonesia, dan integrasinya sudah tersedia di kode.
- **Kondisi saat ini:** UserService.sendWhatsappMessage (UserService.java:236) sudah berfungsi tetapi hanya untuk OTP. NotificationSystem di layout.jsx:8 berupa state lokal yang tidak bisa dipicu. `<Toaster />` belum dipasang. Ada 36 `alert()`.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/NotificationEntity.java (baru), service/NotificationService.java (baru), service/WhatsAppClient.java (baru, ekstrak dari service/UserService.java), service/OrderService.java, service/PaymentService.java, controller/NotificationController.java (baru)}; Frontend/NusaCart/src/{components/navbar.jsx, pages/layout.jsx, stores/notificationStore.js (baru)}

**Usulan implementasi:** `NotificationEntity(id, user, type, title, body, link, readAt, createdAt)`; `NotificationService.notify(UserEntity u, NotificationType t, Map<String,String> vars)` dipanggil dari setiap transisi status order/pembayaran dan pesan chat baru. Ekstrak pengiriman WA ke bean `WhatsAppClient` (RestTemplate dengan timeout) dan kirim `@Async` dengan template, misalnya "Pesanan {invoice} sudah dikirim via {kurir}, resi {awb}", disertai preferensi opt-in per user. Endpoint: `GET /api/notifications?unread=&page=`, `GET /api/notifications/unread-count`, `PUT /api/notifications/{id}/read`, `PUT /api/notifications/read-all`. FE: lonceng + badge di navbar.jsx, halaman /notifications, `<Toaster position="top-right" />` di layout.jsx, dan ganti alert() dengan toast.

### FEAT-08 · Chat real-time via WebSocket/STOMP dengan inbox nyata, read receipt, dan lampiran produk/pesanan

- **Prioritas:** P1 · **Effort:** L · **Area:** Chat
- **Alasan:** Chat adalah kanal negosiasi utama di marketplace Indonesia. Saat ini daftar percakapan adalah mock, pesan baru tidak muncul tanpa reload, dan seller tidak punya inbox.
- **Kondisi saat ini:** Ada endpoint REST `POST /api/chat/send` dan `GET /api/chat/history` (ChatController.java:22, 40). BuyerSellerChatEntity sudah punya `productId`/`orderId` dan FE punya AttachmentCard.jsx. Daftar percakapan masih mock (chatStore.js:34). Timestamp hanya "HH:mm" (ChatService.java:29).
- **Modul yang tersentuh:** backend/pom.xml; backend/src/main/java/com/TryCatch/NusaCart/{config/WebSocketConfig.java (baru), entity/ChatEntity.java, entity/BuyerSellerChatEntity.java, entity/ConversationEntity.java (baru), service/ChatService.java, controller/ChatController.java}; Frontend/NusaCart/src/{stores/chatStore.js, pages/ChatPage.jsx, components/ChatInput.jsx}

**Usulan implementasi:** Tambah `spring-boot-starter-websocket` dan `@EnableWebSocketMessageBroker` dengan endpoint `/ws` + HandshakeInterceptor yang memvalidasi cookie `access_token`. Kirim pesan lewat `/app/chat.send` dan dorong dengan `messagingTemplate.convertAndSendToUser(receiverId, "/queue/messages", dto)`. Entitas baru `ConversationEntity(id, buyer, toko, lastMessage, lastMessageAt, buyerUnread, sellerUnread)`. Ubah ChatEntity: `createdAt LocalDateTime`, `readAt`, `conversation`. Endpoint: `GET /api/chat/conversations` (buyer & seller), `GET /api/chat/conversations/{id}/messages?before=&size=`, `PUT /api/chat/conversations/{id}/read`. FE: `@stomp/stompjs`, hapus mock dan cache permanen, tampilkan centang dibaca dan badge unread di navbar.

### FEAT-09 · Varian produk (ukuran/warna) dengan stok & harga per varian

- **Prioritas:** P1 · **Effort:** L · **Area:** Katalog
- **Alasan:** Kategori besar seperti pakaian dan aksesoris (PAKAIAN, PERHIASAN_AKSESORIS di GeneralCategory) mustahil dijual tanpa varian. Tanpa varian, seller terpaksa membuat produk duplikat.
- **Kondisi saat ini:** ProductEntity hanya punya satu `price` dan `stock` (ProductEntity.java:44, 47). CartItemEntity/OrderItemEntity hanya merujuk produk, dan OrderItemEntity.price sudah menjadi snapshot harga yang bisa diperluas.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/ProductEntity.java, entity/ProductVariantEntity.java (baru), entity/CartItemEntity.java, entity/OrderItemEntity.java, service/ProductService.java, service/CartService.java, service/OrderService.java}; Frontend/NusaCart/src/{components/ProductDetail.jsx, pages/SellerDashboard.jsx, pages/CartPage.jsx, pages/OrderHistoryPage.jsx}

**Usulan implementasi:** Entitas baru `ProductOptionEntity(product, name)` dan `ProductVariantEntity(id, product, sku, optionLabel "Merah / XL", price BigDecimal, stock, imageUrl, isActive)`. Harga dan stok produk dihitung turunan (min price, sum stock). Tambah `variant` FK di CartItemEntity dan OrderItemEntity, plus snapshot `variantName`. Endpoint: `PUT /api/products/{id}/variants` (bulk upsert, cek pemilik). FE: selector varian di ProductDetail.jsx (disable jika stok 0, harga ikut berubah), matriks varian di modal produk SellerDashboard, label varian di CartPage/OrderHistoryPage.

### FEAT-10 · Ulasan terverifikasi pembelian dengan foto, balasan seller, dan rating terdenormalisasi

- **Prioritas:** P1 · **Effort:** M · **Area:** Ulasan
- **Alasan:** Ulasan saat ini bisa dibuat tanpa membeli dan diedit oleh siapa saja, sehingga tidak bisa dipercaya. Perhitungan rating di klien juga memicu N permintaan HTTP di setiap listing.
- **Kondisi saat ini:** ReviewService.createReviewByProduct (ReviewService.java:38-50) tidak mengecek pembelian atau duplikasi. updateReview (:54-55) tidak mengecek pemilik. Belum ada DELETE. ProductRating.jsx:23-26 mengambil semua ulasan per kartu, dan FE gating ada di OrderHistoryPage.jsx:41.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/ReviewEntity.java, entity/ProductEntity.java, service/ReviewService.java, controller/ReviewController.java, dto/ProductDTO.java}; Frontend/NusaCart/src/{components/ReviewSection.jsx, components/ReviewForm.jsx, components/ProductRating.jsx, stores/reviewStore.js}

**Usulan implementasi:** Tambah di ReviewEntity: `orderItem` (unique), `imageUrls`, `sellerReply`, `sellerRepliedAt`. Validasi `orderItem.getOrder().getUser() == current && status == COMPLETED`. Endpoint: `PUT /api/reviews/{id}` dengan cek pemilik, `DELETE /api/reviews/{id}`, `POST /api/reviews/{id}/reply` (seller pemilik produk), `GET /api/reviews/product/{id}?rating=&withPhoto=&page=`. Tambah kolom `ratingAvg`, `ratingCount`, `soldCount` di ProductEntity yang diperbarui saat ulasan dibuat atau order selesai, lalu masukkan ke ProductDTO dan hapus fetch per kartu. FE: upload foto via ImageUpload.jsx, filter "dengan foto", balasan seller di ReviewSection.jsx.

### FEAT-11 · Voucher toko, flash sale, dan promo gratis ongkir

- **Prioritas:** P1 · **Effort:** L · **Area:** Promo
- **Alasan:** Voucher toko, potongan nominal, gratis ongkir, dan flash sale adalah mekanisme akuisisi utama di marketplace Indonesia. Promo persentase global yang ada sekarang tidak cukup dan tidak bisa dikelola seller.
- **Kondisi saat ini:** DiscountEntity bersifat global dengan `promoCode` sebagai PK, hanya persentase (DiscountEntity.java:29), dan kuota global (:38). Diskon diterapkan ke seluruh total di OrderService.java:75-84. PromoListPage menampilkan semua kode.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/DiscountEntity.java, entity/VoucherUsageEntity.java (baru), entity/FlashSaleEntity.java (baru), service/DiscountService.java, service/OrderService.java, controller/DiscountController.java}; Frontend/NusaCart/src/{pages/CheckoutPage.jsx, pages/PromoListPage.jsx, pages/TokoPage.jsx, pages/HomePage.jsx}

**Usulan implementasi:** Evolusikan menjadi `VoucherEntity(id, code, type PERCENT|FIXED|FREE_SHIPPING, value, maxDiscount, minPurchase, toko (null = platform), quota, perUserLimit, validFrom, validUntil, isPublic)` + `VoucherUsageEntity(voucher, user, order)`. Diskon dihitung di server: satu voucher toko per sub-order dan satu voucher platform per checkout. Tambah `FlashSaleEntity(product/variant, salePrice, quota, startAt, endAt)`; harga efektif dikembalikan di ProductDTO. Endpoint: seller `/api/seller/vouchers` CRUD (cek pemilik), publik `GET /api/vouchers?tokoId=`, dan `POST /api/checkout/preview` yang menghitung subtotal/diskon/ongkir sebelum order. FE: klaim voucher di TokoPage, pemilih voucher di CheckoutPage, strip flash sale + countdown di HomePage.

### FEAT-12 · Retur, refund & komplain pesanan

- **Prioritas:** P1 · **Effort:** M · **Area:** Purna jual
- **Alasan:** Mekanisme komplain dan refund wajib ada untuk kepercayaan pembeli dan perlindungan konsumen. Tanpa ini, sengketa hanya bisa diselesaikan lewat chat.
- **Kondisi saat ini:** Hanya ada status CANCELLED (PaymentService.java:99-103). Chat sudah bisa melampirkan `orderId` (BuyerSellerChatEntity) sebagai saluran diskusi.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/ReturnRequestEntity.java (baru), service/ReturnService.java (baru), controller/ReturnController.java (baru), service/PaymentService.java}; Frontend/NusaCart/src/{pages/OrderHistoryPage.jsx, pages/SellerDashboard.jsx}

**Usulan implementasi:** `ReturnRequestEntity(id, orderItem, quantity, reason enum, description, evidenceUrls, status REQUESTED|SELLER_APPROVED|SELLER_REJECTED|ESCALATED|REFUNDED, refundAmount, createdAt)`. Jendela komplain misalnya 2x24 jam setelah DELIVERED, sebelum auto-COMPLETED. Endpoint: pembeli `POST /api/orders/{id}/returns`, seller `PUT /api/seller/returns/{id}`, admin `PUT /api/admin/returns/{id}/resolve`. Refund lewat API refund gateway (FEAT-01) atau dikreditkan ke saldo. FE: tombol "Ajukan Komplain" di OrderHistoryPage dan tab Komplain di SellerDashboard.

### FEAT-13 · Saldo seller (escrow), ledger, dan penarikan dana

- **Prioritas:** P1 · **Effort:** L · **Area:** Keuangan seller
- **Alasan:** Dana pembeli harus ditahan sampai pesanan selesai, lalu diteruskan ke seller dikurangi komisi. Model ini juga memperbaiki angka pendapatan yang sekarang salah hitung.
- **Kondisi saat ini:** Belum ada konsep saldo. Pendapatan analitik memakai `SUM(o.total)` hasil JOIN items per toko (OrderRepository.java:44), sehingga terduplikasi per item dan ikut menghitung item toko lain.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/SellerLedgerEntity.java (baru), entity/PayoutRequestEntity.java (baru), service/SalesAnalyticsService.java, repository/OrderRepository.java}; Frontend/NusaCart/src/pages/SellerDashboard.jsx

**Usulan implementasi:** `SellerLedgerEntity(id, toko, order, type CREDIT|FEE|PAYOUT|REFUND, amount BigDecimal, balanceAfter, createdAt)`; CREDIT dibuat saat order COMPLETED dikurangi FEE komisi. `PayoutRequestEntity(toko, bankCode, accountNumber, accountName, amount, status)` dengan persetujuan admin. Endpoint: `GET /api/seller/balance`, `GET /api/seller/ledger?page=`, `POST /api/seller/payouts`, `PUT /api/admin/payouts/{id}`. Ubah query analitik ke `SUM(oi.price)` per toko atau ke ledger.

### FEAT-14 · Pencarian lebih baik: autocomplete, sort terlaris/rating, facet, toleransi typo

- **Prioritas:** P1 · **Effort:** M · **Area:** Pencarian
- **Alasan:** Pencarian adalah pintu masuk utama transaksi. LIKE %q% tanpa paginasi tidak akan bertahan saat katalog membesar dan tidak memahami salah ketik atau sinonim lokal.
- **Kondisi saat ini:** ProductRepository.java:27 `findByProductNameContainingIgnoreCase` (tanpa paginasi, tidak mencari di deskripsi). Sort hanya price/name/stock/createdAt (ProductService.java:164-176). SearchPage memakai dua endpoint berbeda. Duplikat `getAll` di api.js:303/307 merusak paginasi.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{repository/ProductRepository.java, service/ProductService.java, controller/ProductController.java}; Frontend/NusaCart/src/{stores/searchStore.js, pages/SearchPage.jsx, components/navbar.jsx, services/api.js}

**Usulan implementasi:** Tahap 1 (MySQL): `ALTER TABLE products ADD FULLTEXT ft_prod(product_name, description) WITH PARSER ngram;` + query native `MATCH(...) AGAINST(:q IN BOOLEAN MODE)` dengan Pageable. Tambah `GET /api/products/suggest?q=` (8 nama produk + toko teratas) untuk autocomplete dengan debounce 250 ms di navbar. Tambah sortBy `sold` dan `rating` (kolom denormalisasi dari FEAT-10) dan facet di respons `{generalCategory: {ELEKTRONIK: 12,...}, priceBuckets: [...]}`. Satukan /search ke endpoint paginasi. Tahap 2: Meilisearch/OpenSearch (toleransi typo, sinonim "hp"/"handphone") yang disinkronkan via event perubahan produk.

### FEAT-15 · Ikuti toko (follow store)

- **Prioritas:** P2 · **Effort:** S · **Area:** Toko
- **Alasan:** Follow toko meningkatkan kunjungan berulang dan bisa menjadi target notifikasi voucher atau produk baru.
- **Kondisi saat ini:** TokoEntity dan TokoPage.jsx sudah ada; belum ada relasi user–toko selain seller.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/StoreFollowEntity.java (baru), service/TokoService.java, controller/TokoController.java, dto/TokoDTO.java}; Frontend/NusaCart/src/{pages/TokoPage.jsx, stores/tokoStore.js}

**Usulan implementasi:** `StoreFollowEntity(user, toko, createdAt)` dengan unique(user_id, toko_id). Endpoint `POST/DELETE /api/toko/{id}/follow` dan `GET /api/user/following`. Tambah `followerCount` dan `isFollowed` di TokoDTO, tombol Ikuti di TokoPage, dan broadcast notifikasi ke follower (FEAT-07).

### FEAT-16 · Terakhir dilihat & rekomendasi produk

- **Prioritas:** P2 · **Effort:** M · **Area:** Discovery
- **Alasan:** Rekomendasi dan riwayat lihat menaikkan konversi dan nilai keranjang dengan biaya implementasi yang rendah.
- **Kondisi saat ini:** ProductDTO sudah membawa `terjual` (ProductService.java:67-70), GeneralCategory tersedia, dan zustand `persist` sudah dipakai (cartStore.js, wishlistStore.js).
- **Modul yang tersentuh:** Frontend/NusaCart/src/{stores/recentlyViewedStore.js (baru), components/ProductDetail.jsx, pages/HomePage.jsx}; backend/src/main/java/com/TryCatch/NusaCart/{service/ProductService.java, controller/ProductController.java, repository/OrderRepository.java}

**Usulan implementasi:** FE: `recentlyViewedStore` (persist, maks 20 productId) yang diisi di ProductDetail. Untuk user login, sinkronkan via `POST /api/user/recently-viewed`. Endpoint `GET /api/products/{id}/related` (generalCategory/toko sama, urut terjual) dan `GET /api/recommendations` (co-purchase dari order_items: `SELECT oi2.product ... WHERE oi1.product = :id GROUP BY oi2.product ORDER BY COUNT(*) DESC`). Tambah section "Terakhir Dilihat" dan "Rekomendasi" di HomePage serta ProductDetail.

### FEAT-17 · PWA & dukungan offline

- **Prioritas:** P2 · **Effort:** S · **Area:** Platform web
- **Alasan:** Mayoritas pengguna Indonesia berbelanja dari ponsel dengan koneksi tidak stabil. PWA memberi ikon di layar utama, cache aset, dan membuka jalan ke web push.
- **Kondisi saat ini:** Frontend/NusaCart/public hanya berisi vite.svg; index.html tanpa manifest; vite.config.js hanya memakai react() dan tailwindcss().
- **Modul yang tersentuh:** Frontend/NusaCart/{vite.config.js, index.html, public/ (ikon & manifest), package.json}

**Usulan implementasi:** Pasang `vite-plugin-pwa`: `VitePWA({ registerType: 'autoUpdate', manifest: { name: 'NusaCart', short_name: 'NusaCart', lang: 'id', theme_color: '#ef4444', icons: [...] }, workbox: { runtimeCaching: [{ urlPattern: /\/uploads\//, handler: 'CacheFirst' }] } })`. Tambah halaman fallback offline dan prompt instal; tahap berikutnya Web Push untuk notifikasi pesanan.

### FEAT-18 · SEO: meta per halaman, JSON-LD produk, slug URL, sitemap

- **Prioritas:** P2 · **Effort:** M · **Area:** Platform web
- **Alasan:** Trafik organik dari mesin pencari penting untuk marketplace, tetapi SPA saat ini hanya punya satu title statis berbahasa Inggris.
- **Kondisi saat ini:** index.html:2 `<html lang="en">` dengan title statis "NusaCart", tanpa meta description/OG. URL produk `/product/:id` tanpa slug dan render sepenuhnya di klien. Bergantung pada FEAT-06 agar halaman produk bisa diakses publik.
- **Modul yang tersentuh:** Frontend/NusaCart/{index.html, src/main.jsx, src/components/ProductDetail.jsx, src/pages/TokoPage.jsx, src/pages/routes.jsx}; backend/src/main/java/com/TryCatch/NusaCart/controller/SitemapController.java (baru)

**Usulan implementasi:** Set `lang="id"`. Pakai `react-helmet-async` untuk title/description/OG per halaman (ProductDetail, TokoPage, CategoryPage) dan JSON-LD `Product` (name, image, offers.price + priceCurrency IDR, aggregateRating). URL `/product/:id/:slug`. Backend menyediakan `GET /sitemap.xml` dan `robots.txt`. Prerender halaman produk/toko (mis. prerender di build atau SSR) untuk crawler.

### FEAT-19 · Banner/kampanye beranda yang dikelola dari admin

- **Prioritas:** P2 · **Effort:** S · **Area:** Marketing
- **Alasan:** Banner kampanye (Harbolnas, Ramadan, dll.) perlu bisa diganti tanpa deploy ulang.
- **Kondisi saat ini:** HomePage.jsx:25 `const heroImages = [` berisi URL gambar eksternal yang hard-coded.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/BannerEntity.java (baru), controller/BannerController.java (baru)}; Frontend/NusaCart/src/pages/HomePage.jsx

**Usulan implementasi:** `BannerEntity(id, imageUrl, linkUrl, position HOME_HERO|HOME_STRIP, sortOrder, startAt, endAt, isActive)`. Endpoint publik `GET /api/banners?position=` (dengan cache) dan CRUD di `/api/admin/banners` (FEAT-05). HomePage menampilkan carousel dari API.

### FEAT-20 · Manajemen pelanggan untuk seller

- **Prioritas:** P2 · **Effort:** M · **Area:** Seller
- **Alasan:** Menu Customers sudah tampil di dashboard tetapi kosong. Data pelanggan membantu seller memberi voucher atau follow-up.
- **Kondisi saat ini:** SellerDashboard.jsx:1943 berisi placeholder "Fitur Manajemen Pelanggan akan segera hadir". OrderRepository sudah punya `countDistinctCustomersByToko` (OrderRepository.java:36).
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{repository/OrderRepository.java, service/SalesAnalyticsService.java, controller/SalesAnalyticsController.java}; Frontend/NusaCart/src/pages/SellerDashboard.jsx

**Usulan implementasi:** Endpoint `GET /api/seller/customers?page=&sort=` (agregasi per pembeli: jumlah order, total belanja, order terakhir) dan `GET /api/seller/customers/{userId}/orders`. Segmentasi sederhana: baru, berulang, tidak aktif 90 hari. Tambah tombol Chat dan Kirim Voucher (FEAT-11).

### FEAT-21 · Form kontak / tiket bantuan yang benar-benar terkirim

- **Prioritas:** P2 · **Effort:** S · **Area:** Dukungan pelanggan
- **Alasan:** Pengguna mengira pesannya terkirim padahal tidak diproses sama sekali.
- **Kondisi saat ini:** kontak.jsx:26-27 hanya menjalankan `setTimeout(() => { alert('Pesan Anda telah terkirim! ...`.
- **Modul yang tersentuh:** backend/src/main/java/com/TryCatch/NusaCart/{entity/SupportTicketEntity.java (baru), controller/SupportController.java (baru)}; Frontend/NusaCart/src/pages/kontak.jsx

**Usulan implementasi:** `SupportTicketEntity(id, user?, name, email, subject, message, status OPEN|ANSWERED|CLOSED, createdAt)`. Endpoint `POST /api/support/tickets` (permitAll + rate limit + captcha), daftar dan balasan tiket di panel admin (FEAT-05), serta email konfirmasi.

## 4. Celah engineering

### ENG-01 · Kredensial DB, WhatsApp gateway, dan JWT secret ter-commit ke repo

- **Prioritas:** P0
- **Kondisi saat ini:** application.properties ter-track git (sudah disentuh 11 commit) dan berisi host DB remote, password DB, URL + username + password WhatsApp gateway. JWT secret di-hard-code di kode Java. Siapa pun yang punya akses repo bisa membuka DB produksi dan memalsukan token.
- **Bukti:** backend/src/main/resources/application.properties:5 `spring.datasource.password=<nilai di-redaksi>`; application.properties:20 `whatsapp.api.password=<nilai di-redaksi>`; backend/src/main/java/com/TryCatch/NusaCart/config/JwtConfig.java:19 `private String hardcodedJwtSecretString = "[DIREDAKSI]";`

**Usulan:** (1) Segera rotasi password DB, kredensial WA, dan JWT secret. (2) Ganti nilainya dengan variabel lingkungan: `spring.datasource.url=${DB_URL}`, `spring.datasource.password=${DB_PASSWORD}`, `whatsapp.api.password=${WA_PASSWORD}`, `jwt.secret=${JWT_SECRET}`; di JwtConfig: `@Value("${jwt.secret}") private String secret;` (minimal 64 byte untuk HS512). (3) Commit `application-example.properties` dan tambahkan `application-local.properties` serta `.env` ke .gitignore. (4) Bersihkan riwayat dengan `git filter-repo` atau BFG lalu force-push terkoordinasi. (5) Pasang gitleaks di CI.

### ENG-02 · Matriks otorisasi longgar dan tidak pernah dites

- **Prioritas:** P0
- **Kondisi saat ini:** Promo bisa dibuat atau dihapus anonim, ulasan siapa pun bisa diedit, tracking bisa ditambahkan ke order siapa pun, dan pembeli bisa menandai ordernya sendiri PAID/DELIVERED. Aturan keamanan ditulis per path tanpa membedakan HTTP method.
- **Bukti:** backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:75 `.requestMatchers("/api/discounts/**").permitAll()`; SecurityConfig.java:76 `.requestMatchers("/api/reviews/**").permitAll()`; backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:55 `reviewRepository.findByReviewId(reviewId).orElseThrow();` (tanpa cek pemilik); backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:50-51 `if ("PAID".equals(paymentStatus)) { order.setOrderStatus("CONFIRMED");`

**Usulan:** Bedakan aturan per method: `requestMatchers(HttpMethod.GET, "/api/discounts/**").permitAll()` lalu `requestMatchers("/api/discounts/**").hasRole("ADMIN")`; terapkan hal serupa untuk /api/products/** dan /api/reviews/**. Aktifkan `@EnableMethodSecurity` + `@PreAuthorize`. Buat helper `OwnershipGuard.requireOrderOwner(order)` / `requireStoreOwner(toko)` untuk review, tracking, dan order. Hapus akses pembeli ke PUT payment-status/order-status. Tulis tes MockMvc berbentuk tabel (role x endpoint x status yang diharapkan) dengan spring-security-test yang sudah ada di pom.

### ENG-03 · Hampir tanpa tes, dan satu-satunya tes tersambung ke DB remote dengan ddl-auto=update

- **Prioritas:** P0
- **Kondisi saat ini:** Backend hanya punya contextLoads(). Karena tidak ada profil test, menjalankan `./mvnw clean install` sesuai README membuka koneksi ke DB remote dengan ddl-auto=update, sehingga skema produksi bisa berubah. Frontend tidak punya test runner sama sekali (script hanya dev/build/lint/preview).
- **Bukti:** backend/src/test/java/com/TryCatch/NusaCart/NusaCartApplicationTests.java:6-11 `@SpringBootTest class NusaCartApplicationTests { @Test void contextLoads() { }`; backend/src/main/resources/application.properties:7 `spring.jpa.hibernate.ddl-auto=update`; README.md:124 `./mvnw clean install`

**Usulan:** Buat `src/test/resources/application-test.properties` dengan Testcontainers (`spring.datasource.url=jdbc:tc:mysql:8.0:///nusacart`) atau H2 mode MySQL dan `ddl-auto=create-drop`, lalu pakai `@ActiveProfiles("test")`. Prioritas tes: OrderService (stok, promo, multi-toko), PaymentService/webhook, ReviewService (kepemilikan), dan matriks keamanan (ENG-02). Ukur coverage dengan JaCoCo, target awal 50% untuk service inti. FE: Vitest + @testing-library/react untuk cartStore/authStore/interceptor api.js, plus Playwright untuk alur register → checkout → bayar.

### ENG-04 · Tidak ada CI/CD, sehingga error lint lolos ke main dan menjadi bug runtime

- **Prioritas:** P0
- **Kondisi saat ini:** Tidak ada direktori .github, pipeline, atau branch protection. `npx eslint .` menghasilkan 69 error dan 14 warning di 29 file, termasuk bug nyata: duplikat key `getAll` yang merusak paginasi ProductsPage, token nyasar `git` yang memicu ReferenceError setelah ulasan dikirim, dan duplikat `clearError` di cartStore.
- **Bukti:** Frontend/NusaCart/src/services/api.js:303 `getAll: (page = 0, size = 12) =>` & :307 `getAll: (params = {}) => {`; Frontend/NusaCart/src/components/ReviewSection.jsx:284 `}git`; Frontend/NusaCart/src/stores/cartStore.js:282 (no-dupe-keys `clearError`)

**Usulan:** Buat `.github/workflows/ci.yml` dengan job backend (`actions/setup-java@v4` temurin 21, `./mvnw -B verify`) dan job frontend (`working-directory: Frontend/NusaCart`, `npm ci && npm run lint -- --max-warnings=0 && npm run build && npx vitest run`). Wajibkan check hijau + 1 review di branch main. Aktifkan Dependabot untuk Maven dan npm. Tambah job CD (build image → registry → deploy staging) setelah ENG-07.

### ENG-05 · Migrasi database tidak terkelola (ddl-auto=update, migrasi Flyway di-gitignore, skrip SQL manual)

- **Prioritas:** P1
- **Kondisi saat ini:** Skema berubah diam-diam mengikuti entity di DB bersama. Satu file migrasi Flyway justru di-ignore, dependensi Flyway tidak ada di pom, dan perbaikan data dilakukan lewat skrip SQL manual.
- **Bukti:** .gitignore:5 `backend/src/main/resources/db/migration/V2__add_general_category_to_products.sql`; backend/src/main/resources/application.properties:7 `spring.jpa.hibernate.ddl-auto=update`; backend/src/main/resources/update_is_verified.sql:5-7 `UPDATE users SET is_verified = false WHERE is_verified IS NULL;`

**Usulan:** Tambah `org.flywaydb:flyway-core` + `flyway-mysql`. Buat `V1__baseline.sql` dari `mysqldump --no-data` dan set `spring.flyway.baseline-on-migrate=true`. Hapus entri .gitignore lalu commit V2. Ubah update_is_verified.sql menjadi `V3__backfill_is_verified.sql` plus `ALTER TABLE users MODIFY is_verified BOOLEAN NOT NULL DEFAULT false`. Set `spring.jpa.hibernate.ddl-auto=validate` di semua profil, dan review migrasi di setiap PR.

### ENG-06 · Konfigurasi lingkungan hard-coded (URL API, CORS, cookie Secure)

- **Prioritas:** P1
- **Kondisi saat ini:** `http://localhost:6060` muncul 37 kali di 19 file frontend (termasuk prefix URL gambar) dan tidak ada satu pun `import.meta.env`. CORS hanya mengizinkan localhost:5173, dan cookie Secure=false di-hard-code, sehingga build produksi tidak bisa jalan tanpa mengubah kode. Frontend juga memakai dua klien HTTP (axios global + instance api).
- **Bukti:** Frontend/NusaCart/src/services/api.js:4 `baseURL: 'http://localhost:6060',`; Frontend/NusaCart/src/main.jsx:7 `axios.defaults.baseURL = "http://localhost:6060";`; backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:90 `configuration.setAllowedOrigins(Arrays.asList("http://localhost:5173"));`; backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:228 `accessCookie.setSecure(false);            // Set true untuk HTTPS production`

**Usulan:** Buat `.env.development`/`.env.production` dengan `VITE_API_BASE_URL`; tambah `src/config.js`: `export const API_BASE = import.meta.env.VITE_API_BASE_URL; export const assetUrl = p => !p ? '' : p.startsWith('http') ? p : `${API_BASE}${p}`;` lalu ganti semua literal. Hapus axios global di main.jsx. Backend: pisahkan `application-dev.properties` dan `application-prod.properties`; baca `app.cors.allowed-origins=${CORS_ORIGINS}` dan `app.cookie.secure` lewat `@ConfigurationProperties`; buat cookie dengan `ResponseCookie.from("access_token", t).httpOnly(true).secure(props.secure()).sameSite("Lax")`.

### ENG-07 · Tidak ada Docker/compose; lingkungan dev bergantung pada DB remote bersama

- **Prioritas:** P1
- **Kondisi saat ini:** Repo tidak berisi Dockerfile maupun docker-compose. Developer menjalankan aplikasi ke DB remote yang sama, dan deployment README hanya berupa `java -jar`.
- **Bukti:** README.md:272 `java -jar target/NusaCart-0.0.1-SNAPSHOT.jar`; backend/src/main/resources/application.properties:3 `spring.datasource.url=jdbc:mysql://db.nusacart.biz.id/nusacart?useSSL=false&serverTimezone=UTC`

**Usulan:** Backend: `backend/Dockerfile` multi-stage (`FROM maven:3.9-eclipse-temurin-21 AS build` → `RUN ./mvnw -B package -DskipTests` → `FROM eclipse-temurin:21-jre`, user non-root, HEALTHCHECK ke actuator). Frontend: `Frontend/NusaCart/Dockerfile` (node:22 build → nginx:alpine dengan `try_files $uri /index.html`). `docker-compose.yml` berisi `mysql:8` (volume), `backend`, `frontend`, `minio` (ENG-08), plus `.env.example`. Perbarui README dengan `docker compose up`.

### ENG-08 · Penyimpanan gambar di disk lokal: dua direktori, path relatif CWD, biner ter-commit

- **Prioritas:** P1
- **Kondisi saat ini:** Path upload relatif terhadap direktori kerja saat aplikasi dijalankan, sehingga ada dua folder upload: `uploads/` (14 file, ±800 KB) dan `backend/uploads/` (23 file + .DS_Store, ±7,5 MB). Keduanya ter-commit ke git. Hanya satu folder yang di-serve WebConfig, validasi file hanya berdasarkan header Content-Type, dan frontend menempelkan `http://localhost:6060` ke setiap path gambar.
- **Bukti:** backend/src/main/resources/application.properties:29 `app.upload.dir=../backend/uploads`; backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:22 `@Value("${app.upload.dir:./uploads}")`; ImageUploadService.java:67 `if (contentType == null || !contentType.startsWith("image/")) {`; backend/uploads/.DS_Store (ter-track git)

**Usulan:** Buat `interface StorageService { String put(InputStream in, String contentType, String folder); void delete(String key); String publicUrl(String key); }` dengan implementasi S3-compatible (MinIO lokal, object storage + CDN di produksi); LocalStorage hanya untuk dev. Simpan key di DB dan kembalikan URL absolut di DTO. Jalankan `git rm -r --cached uploads backend/uploads`, tambahkan keduanya ke .gitignore, dan migrasikan file lama ke bucket. Validasi magic bytes dengan ImageIO/Tika, batasi dimensi, konversi ke WebP, dan buat thumbnail.

### ENG-09 · State OTP in-memory dan OTP lemah

- **Prioritas:** P1
- **Kondisi saat ini:** Semua OTP (registrasi, lupa password, ubah profil) disimpan di ConcurrentHashMap. Akibatnya OTP hilang saat restart, aplikasi tidak bisa di-scale horizontal, dan tidak ada rate limit. Kode 4 digit dibuat dari java.util.Random, dan konfirmasi lupa password hanya menerima kode tanpa email/telepon.
- **Bukti:** backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:57 `private final Map<String, VerificationData> pendingPasswordChanges = new ConcurrentHashMap<>();`; UserService.java:298 `int verificationCode = random.nextInt(9000) + 1000;`; backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:299 `confirmForgetPassword(@RequestBody Map<String, Integer> request)`

**Usulan:** Simpan OTP di Redis atau tabel `OtpEntity(purpose, userId/email, codeHash, expiresAt, attempts)` dengan TTL 5 menit. Pakai `SecureRandom` 6 digit dan hash kode sebelum disimpan. Wajibkan identitas (email/telepon) di endpoint konfirmasi. Batasi 5 percobaan dan beri cooldown kirim ulang 60 detik (Bucket4j).

### ENG-10 · Tipe data uang, status, dan waktu tidak tepat

- **Prioritas:** P1
- **Kondisi saat ini:** Harga dan total memakai Double/double (rawan galat pembulatan). Status order/pembayaran berupa String bebas, dan waktu chat/laporan disimpan sebagai String "HH:mm" tanpa tanggal, sehingga riwayat tidak bisa diurutkan lintas hari.
- **Bukti:** backend/src/main/java/com/TryCatch/NusaCart/entity/ProductEntity.java:44 `private Double price;`; backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:39 `private String paymentStatus = "PAID"; // PENDING, PAID, FAILED, CANCELLED`; backend/src/main/java/com/TryCatch/NusaCart/entity/ChatEntity.java:27 `protected String timestamp;`

**Usulan:** Simpan rupiah sebagai `BigDecimal` (`@Column(precision = 15, scale = 2)`) atau `long`, dengan pembulatan eksplisit `setScale(0, RoundingMode.HALF_UP)`. Ubah status menjadi `enum PaymentStatus`/`OrderStatus` dengan `@Enumerated(EnumType.STRING)`. Pakai `LocalDateTime`/`Instant createdAt` untuk chat dan laporan. Konversi kolom dilakukan lewat migrasi Flyway (ENG-05).

### ENG-11 · Penanganan error dan format respons API tidak konsisten

- **Prioritas:** P1
- **Kondisi saat ini:** Semua RuntimeException menjadi 400, sedangkan handler 500 dimatikan. Ada 63 `throw new RuntimeException` dan 18 `catch (Exception e)` di controller. Bentuk respons berbeda-beda: string mentah, Map {status,message,data}, atau List mentah. Akibatnya frontend harus menebak bentuk respons, dan beberapa endpoint tidak memakai @Valid.
- **Bukti:** backend/src/main/java/com/TryCatch/NusaCart/exception/GlobalExceptionHandler.java:123 `@ExceptionHandler(RuntimeException.class)` & :134 `// @ExceptionHandler(Exception.class)`; backend/src/main/java/com/TryCatch/NusaCart/controller/ChatController.java:37 `return ResponseEntity.ok("Reported successfully");`; Frontend/NusaCart/src/stores/searchStore.js:21 `(productsResponse.data.content || productsResponse.data.products || productsResponse.data || [])`

**Usulan:** Standarkan error dengan RFC 7807 `ProblemDetail` (Spring 6) atau `record ApiResponse<T>(String status, String message, T data, String errorCode)`. Buat exception domain: `NotFoundException` (404), `BusinessRuleException` (422), `ForbiddenException` (403), plus handler `Exception` → 500 tanpa membocorkan pesan internal. Hapus try/catch di controller dan ganti `orElseThrow()` kosong dengan `orElseThrow(() -> new NotFoundException("Produk", id))`. Pasang `@Valid` + Bean Validation di semua DTO. Di frontend, cukup satu helper `unwrap(res)` dan `getErrorMessage(err)`.

### ENG-12 · Dokumentasi API: springdoc terpasang tetapi tidak dikonfigurasi dan terblokir security

- **Prioritas:** P1
- **Kondisi saat ini:** Ada dependensi springdoc 2.1.0, tetapi tidak ada konfigurasi atau anotasi, dan path swagger terkena `anyRequest().authenticated()`. Spring REST Docs + asciidoctor juga terkonfigurasi tanpa satu pun tes restdocs atau dokumen asciidoc. Banyak endpoint memakai `Map<String,String>` sehingga skema tidak tergenerasi.
- **Bukti:** backend/pom.xml:92-93 `<artifactId>springdoc-openapi-starter-webmvc-ui</artifactId> <version>2.1.0</version>`; backend/pom.xml:117 `<artifactId>asciidoctor-maven-plugin</artifactId>`; backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:79 `.anyRequest().authenticated()`

**Usulan:** Naikkan springdoc ke rilis yang selaras dengan Spring Boot 3.3 (2.6.x). Buat `OpenApiConfig` dengan `SecurityScheme` tipe APIKEY, `in=COOKIE`, `name=access_token`. Permit `/v3/api-docs/**` dan `/swagger-ui/**` hanya di profil dev (`springdoc.api-docs.enabled=false` di prod). Tambah `@Tag`/`@Operation` di controller, ganti body Map dengan DTO bertipe, dan hapus restdocs/asciidoctor jika tidak dipakai.

### ENG-13 · Struktur kode frontend: komponen 2.000 baris, kode mati, dan endpoint fiktif

- **Prioritas:** P1
- **Kondisi saat ini:** SellerDashboard.jsx (2.040 baris) mencampur dashboard, modal produk, modal toko, kategori, dan analitik dalam satu file. DemoPage (tidak di-route) mengimpor 5 komponen *Manager/Creator (±2.000 baris kode mati). ProductReviews.jsx, PromoCodeInput.jsx, dan stores/userStore.js tidak diimpor di mana pun. api.js memuat endpoint yang tidak ada di backend, dan CheckoutPage memanggil axios mentah alih-alih instance api.
- **Bukti:** Frontend/NusaCart/src/pages/DemoPage.jsx:2-6 `import ProductManager from '../components/ProductManager'; ... import ProductCreator from '../components/ProductCreator';`; Frontend/NusaCart/src/services/api.js:266 `getById: (userId) => api.get(`/api/auth/users/${userId}`),`; Frontend/NusaCart/src/pages/CheckoutPage.jsx:92 `const res = await axios.get(`/api/discounts/${kuponCode}`);`

**Usulan:** Pecah SellerDashboard menjadi `src/features/seller/{SellerLayout, ProductsTab, ProductFormModal, CategoriesTab, AnalyticsTab, StoreEditModal}.jsx` (di bawah 300 baris per file) dengan nested route `/seller/products`, `/seller/orders`, dan seterusnya. Hapus DemoPage, komponen *Manager, serta komponen/store yang tidak dipakai. Pecah api.js per domain (`src/api/products.js`, dst.) yang hanya memuat endpoint nyata. Adopsi TypeScript bertahap mulai dari services dan stores.

### ENG-14 · Tidak ada seed/fixture data, sehingga instalasi baru gagal checkout

- **Prioritas:** P1
- **Kondisi saat ini:** Backend tidak punya CommandLineRunner, data.sql, maupun migrasi seed, dan metode pembayaran tidak bisa dibuat lewat API. Karena checkout selalu mengirim paymentMethodId 1, DB baru langsung gagal dengan "Invalid or inactive payment method".
- **Bukti:** Frontend/NusaCart/src/pages/CheckoutPage.jsx:165 `paymentMethodId: 1, // Default payment method ID`; backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:41 `.filter(PaymentMethodEntity::getIsActive)`

**Usulan:** Tambah Flyway repeatable `R__seed_reference_data.sql` untuk payment_methods (dan, setelah FEAT-05, kategori/banner default), serta profil `demo` dengan data contoh (toko, produk, user uji) lewat `@Profile("demo") CommandLineRunner`. Hapus hard-code id 1 setelah FEAT-01.

### ENG-15 · Manajemen dependensi frontend berantakan (package.json ganda, self-dependency, paket tak terpakai)

- **Prioritas:** P2
- **Kondisi saat ini:** Ada package.json + package-lock.json kedua di Frontend/ (di luar app) yang menduplikasi tailwind, react-router-dom, dan react-icons. App bergantung pada dirinya sendiri (`"nusacart": "file:"`) dan memuat `zustand-persist` yang tidak dipakai (kode memakai `zustand/middleware`). Tool build ada di dependencies, `@types/react` ^19 dipasangkan dengan react ^18, dan dipakai tiga pustaka ikon.
- **Bukti:** Frontend/package.json:2-10 `"devDependencies": { "@tailwindcss/postcss": ...` `"react-router-dom": "^7.6.0"`; Frontend/NusaCart/package.json:20 `"nusacart": "file:",`; Frontend/NusaCart/package.json:30 `"zustand-persist": "^0.4.0"`

**Usulan:** Hapus Frontend/package.json dan Frontend/package-lock.json, atau jadikan root npm workspaces yang benar. Hapus `nusacart: file:` dan `zustand-persist`. Pindahkan tailwindcss, postcss, autoprefixer, dan @tailwindcss/* ke devDependencies, samakan @types/react ke 18, standarkan satu pustaka ikon (lucide-react), dan tambahkan `engines.node` + `.nvmrc`.

### ENG-16 · Linting/formatting tidak ditegakkan dan konvensi penamaan tidak konsisten

- **Prioritas:** P2
- **Kondisi saat ini:** Config ESLint ada, tetapi masih 69 error: 55 no-unused-vars, 5 rules-of-hooks karena nama komponen huruf kecil, dan 5 no-undef karena `process` dipakai di kode Vite. Tidak ada Prettier atau EditorConfig, dan backend tidak memakai Checkstyle/Spotless/SpotBugs.
- **Bukti:** Frontend/NusaCart/src/pages/kontak.jsx:4 `export default function kontak() {`; Frontend/NusaCart/src/components/ProductCard.jsx:11 `if (process.env.NODE_ENV === 'development') {`; Frontend/NusaCart/eslint.config.js:25 `'no-unused-vars': ['error', { varsIgnorePattern: '^[A-Z_]' }],`

**Usulan:** Perbaiki semua error: ganti nama komponen ke PascalCase (`export default function Kontak()`) dan ganti `process.env.NODE_ENV === 'development'` dengan `import.meta.env.DEV`. Tambahkan Prettier + eslint-config-prettier, serta husky + lint-staged (`eslint --fix`, `prettier --write` saat pre-commit). Di backend pasang `spotless-maven-plugin` (google-java-format) dan Checkstyle/SpotBugs pada fase verify, plus `.editorconfig`.

### ENG-17 · Logging berlebihan dan tidak ada monitoring

- **Prioritas:** P2
- **Kondisi saat ini:** Semua SQL dicetak, level DEBUG aktif untuk filter JWT dan AuthService, dan username API WhatsApp ikut di-log. Frontend punya 83 console.log, termasuk di setiap request. Tidak ada actuator, metrics, maupun error tracking.
- **Bukti:** backend/src/main/resources/application.properties:8 `spring.jpa.show-sql=true`; application.properties:22 `logging.level.com.TryCatch.NusaCart.security.JwtAuthenticationFilter=DEBUG`; backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:239 `log.debug("WhatsApp API Username: {}", whatsappApiUsername);`; Frontend/NusaCart/src/services/api.js:15 `console.log('[Request Interceptor] Using cookies for authentication');`

**Usulan:** Di profil prod: `spring.jpa.show-sql=false`, level INFO, logback JSON (logstash-logback-encoder), dan filter MDC `requestId`/`userId`. Tambah `spring-boot-starter-actuator` (health, metrics, prometheus) dengan Micrometer → Prometheus/Grafana, serta Sentry atau sejenisnya untuk BE dan FE. Hapus console saat build prod (`esbuild: { drop: ['console', 'debugger'] }` di vite.config.js). Jangan pernah me-log kredensial atau OTP, dan pasang uptime check + alert.

### ENG-18 · Performa: query N+1 dan tanpa code splitting

- **Prioritas:** P2
- **Kondisi saat ini:** Setiap produk di listing memicu satu query hitung terjual. Setiap kartu produk mengambil semua ulasannya untuk menghitung rating. Semua route digabung dalam satu bundle, dan hanya 3 dari 53 tag <img> yang memakai lazy loading.
- **Bukti:** backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:69 `Long soldQuantity = orderRepository.countSoldQuantityByProductId(product.getProductId());`; Frontend/NusaCart/src/components/ProductRating.jsx:26 `fetchReviewsByProduct(productId);`; Frontend/NusaCart/src/pages/routes.jsx:19 `import SellerDashboard from "./SellerDashboard";`

**Usulan:** Tambah kolom denormalisasi `soldCount`/`ratingAvg`/`ratingCount` (FEAT-10), atau satu query agregat `GROUP BY oi.product.productId` per halaman. Pakai `@EntityGraph` untuk toko/kategori. Pecah bundle per route dengan `const SellerDashboard = lazy(() => import('./SellerDashboard'))` + `<Suspense>`. Tambah `loading="lazy"` dan srcset thumbnail, serta cache HTTP untuk endpoint publik (kategori, banner).

### ENG-19 · Kebersihan commit dan repo

- **Prioritas:** P2
- **Kondisi saat ini:** 26 dari 235 commit memakai author placeholder "Your Name". Beberapa pesan commit identik terduplikasi (612116f = 2b45b0e; f14248b = 0683ac2), ada pesan informal seperti "benerin review bjir", dan ada siklus revert (b8710c5). File .DS_Store ter-commit, dan README frontend masih template Vite.
- **Bukti:** backend/uploads/.DS_Store (ter-track git); Frontend/NusaCart/README.md:1 `# React + Vite`; `git log`: 612116f dan 2b45b0e sama-sama `feat: Add OTP verification for profile changes - ...`

**Usulan:** Terapkan Conventional Commits + commitlint (hook husky commit-msg), wajibkan konfigurasi `git config user.name/user.email` yang benar, tambahkan template PR, CODEOWNERS, dan squash-merge per PR. Tambahkan `.DS_Store` ke .gitignore root, ganti Frontend/NusaCart/README.md dengan instruksi nyata, dan buat CHANGELOG + rilis bertag.
