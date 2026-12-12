# Analisis Menyeluruh NusaCart: Bug, Antarmuka & Pengembangan Fitur

**Tanggal:** 12 Desember 2026 · **Cakupan:** seluruh repositori pada commit `51235f2` (backend Spring Boot + frontend React)

Dokumen pendukung:

- [Lampiran A: 262 temuan terverifikasi](./lampiran-a-temuan.md), lengkap dengan bukti kode, dampak, dan saran perbaikan per temuan.
- [Lampiran B: inventaris fitur, roadmap, dan celah engineering](./lampiran-b-fitur-roadmap.md), berisi desain teknis tiap usulan fitur.

---

## Ringkasan eksekutif

Cakupan fitur NusaCart sudah luas: registrasi dengan OTP WhatsApp, profil dan alamat, toko dan produk multi-gambar, keranjang, wishlist, promo, ulasan, chat, serta dashboard analitik seller. Namun aplikasi **belum siap dipakai untuk transaksi sungguhan**. Ada tiga kelompok masalah besar:

1. **Keamanan.** Password root database produksi, kredensial gateway WhatsApp, dan secret JWT ikut ter-commit ke repositori. Selain itu ada beberapa celah yang memungkinkan **pengambilalihan akun siapa pun** (lewat lupa password), **belanja gratis** (promo bisa dibuat siapa saja tanpa login), dan **pembeli menandai pesanannya sendiri "LUNAS"**.
2. **Alur transaksi belum tersambung.** Halaman pembayaran hanya simulasi yang selalu "berhasil", sedangkan backend langsung menandai setiap pesanan `PAID`. Seller juga tidak punya cara memproses pesanan, sehingga status tidak pernah sampai `DELIVERED`. Akibatnya fitur ulasan, yang hanya terbuka untuk pesanan `DELIVERED`, praktis tidak bisa dipakai.
3. **Bug fungsional yang langsung terasa pengguna.** Contohnya: keranjang macet di spinner setelah "Tambah ke Keranjang", paginasi daftar produk selalu kembali ke halaman 1, tombol keranjang di halaman toko tidak berfungsi, alamat utama tidak pernah terdeteksi di checkout, dan modal di dashboard seller kehilangan isian saat diketik.

| Dimensi audit | Temuan terverifikasi | Kritis | Tinggi | Sedang | Rendah |
|---|---:|---:|---:|---:|---:|
| Keamanan backend (SEC) | 35 | 4 | 7 | 11 | 13 |
| Logika bisnis & data backend (BE) | 56 | 2 | 8 | 21 | 25 |
| Logika frontend & state (FE) | 47 | 3 | 5 | 15 | 24 |
| Kontrak API frontend ↔ backend (API) | 38 | 1 | 9 | 14 | 14 |
| Antarmuka, UX & aksesibilitas (UI) | 86 | 1 | 9 | 35 | 41 |
| **Total** | **262** | **11** | **38** | **96** | **117** |

Banyak temuan ditemukan oleh lebih dari satu auditor dari sudut pandang berbeda. Di bawah ini temuan tersebut digabung menjadi isu yang lebih sedikit, dengan rujukan ID ke Lampiran A.

### Kondisi build, lint, dan test (dijalankan langsung)

| Pemeriksaan | Hasil |
|---|---|
| `mvn compile` (backend) | ✅ Berhasil |
| `mvn test` (backend) | ❌ Gagal. Satu-satunya test (`contextLoads`) mencoba terhubung ke **database produksi** `db.nusacart.biz.id` dengan `ddl-auto=update`. Dari lingkungan audit, host itu tidak terjangkau, jadi tidak ada data yang tersentuh. Tetapi siapa pun yang menjalankan `./mvnw clean install` seperti instruksi README berpotensi **mengubah skema DB produksi**. |
| `vite build` (frontend) | ✅ Berhasil, tetapi menghasilkan **satu bundle JS 920 KB** (262 KB gzip) tanpa code-splitting, dan string `localhost:6060` tertanam 35 kali di bundle produksi. |
| `eslint .` (frontend) | ❌ **69 error, 14 warning**. Beberapa di antaranya bug nyata: key `getAll` ganda di `api.js`, identifier nyasar `git` di `ReviewSection.jsx:284`, pelanggaran *rules-of-hooks* karena nama komponen `kontak` dan `tentang` berhuruf kecil, serta key `clearError` ganda di `cartStore.js`. |

### Cara audit dilakukan

Enam auditor independen masing-masing membaca kode untuk satu dimensi: keamanan, logika backend, logika frontend, kontrak API, UI/UX, dan fitur/roadmap. Setiap temuan wajib menyertakan file, nomor baris, dan kutipan kode. Setelah itu verifikator adversarial membuka kode yang sama dan **berusaha membantah** setiap temuan. Dari 269 temuan, 262 terkonfirmasi, sebagian severity-nya disesuaikan, dan 7 dibantah lalu dikeluarkan dari rekomendasi (daftarnya ada di akhir Lampiran A). Hasil build, lint, dan test di atas dijalankan langsung.

---

## 1. Tindakan darurat (sebaiknya hari ini)

Langkah-langkah ini tidak memerlukan desain ulang dan menutup risiko terbesar:

1. **Rotasi semua rahasia yang bocor:** password root MySQL, password gateway WhatsApp, dan secret JWT. Batasi port 3306 dengan firewall agar hanya bisa diakses dari IP server aplikasi, lalu buat user DB khusus aplikasi (bukan `root`). Setelah dirotasi, pindahkan nilainya ke environment variable (`${DB_PASSWORD}`, `${JWT_SECRET}`, dst.) dan bersihkan riwayat git dengan `git filter-repo`. Membersihkan riwayat **tidak** menggantikan rotasi. *(SEC-02, SEC-03, SEC-06, ENG-01)*
2. **Tutup endpoint tulis yang terbuka di `SecurityConfig`.** Batasi `POST/PUT/DELETE /api/discounts/**` ke admin, serta `PUT /api/reviews/**` ke user login yang memiliki ulasan tersebut. Sekarang keduanya `permitAll()`. *(SEC-04, SEC-05, API-02, API-03)*
3. **Nonaktifkan sementara `POST /api/auth/confirm_forget_password`** sampai alurnya diperbaiki (lihat K2). *(SEC-01, FE-08, API-04)*
4. **Cabut akses pembeli ke `PUT /api/payments/.../payment-status` dan `.../order-status`.** *(SEC-11, BE-01)*
5. **Tolak `quantity <= 0`** di `OrderService.placeOrder` dan `CartService.addToCart`. *(BE-02, SEC-12, SEC-35)*
6. **Abaikan parameter `oldImageUrl`/`oldImageUrls` dari klien** pada endpoint upload gambar. Ambil URL lama dari DB milik user yang sedang login. *(API-01, SEC-07, FE-07)*
7. **Pisahkan profil test dari DB produksi.** Tambahkan `src/test/resources/application-test.properties` (H2 atau Testcontainers, `ddl-auto=create-drop`). Untuk sementara, jangan jalankan `mvn install`/`mvn test` dengan konfigurasi sekarang. *(ENG-03)*

---

## 2. Bug & celah keamanan prioritas

### 2.1 Kritis

| # | Masalah | Lokasi utama | Dampak | Arah perbaikan | ID terkait |
|---|---|---|---|---|---|
| K1 | Rahasia produksi ter-commit: password root DB (host publik, `useSSL=false`), kredensial WA gateway (HTTP plaintext), secret JWT di kode Java | `application.properties:3-5,18-20`, `config/JwtConfig.java:19` | Siapa pun yang punya akses repo bisa membaca/menghapus seluruh DB dan memalsukan token login untuk user mana pun | Rotasi, pindahkan ke env, wajibkan secret JWT ≥ 64 byte, aplikasi gagal start jika kosong | SEC-02, SEC-03, SEC-06 |
| K2 | **Ambil alih akun via lupa password.** Password baru dikirim di langkah 1. Konfirmasi hanya menerima kode 4 digit (`java.util.Random`) **tanpa email**, tanpa batas percobaan, dan kode dicocokkan ke *semua* reset yang tertunda | `UserService.java:297-345`, `AuthController.java:298-307`, `ForgetPasswordPage.jsx:151` | Penyerang meminta reset untuk email korban dengan password pilihannya, lalu mencoba ≤ 9.000 kode | Alur 3 langkah: OTP 6 digit `SecureRandom` → verifikasi dengan email + batas 5 percobaan → `resetToken` sekali pakai → set password, lalu cabut semua sesi. Tambah rate limit | SEC-01, SEC-13, SEC-14, FE-08, API-04 |
| K3 | **Promo bisa dikelola anonim.** `/api/discounts/**` di-`permitAll`, termasuk create/update/delete/`use` | `SecurityConfig.java:75`, `DiscountController` | Siapa pun bisa membuat promo 100%, lalu checkout gratis. Promo resmi juga bisa dihapus atau kuotanya dihabiskan. Membuat promo dengan kode yang sama diam-diam menimpa promo lama | Pisahkan GET publik dan tulis khusus ADMIN, hapus endpoint `/use/{code}`, kurangi kuota secara atomik saat order dibuat | SEC-04, API-02, BE-05, BE-12 |
| K4 | **Status bayar dikendalikan pembeli.** Pesanan dibuat langsung `PAID`. Pembeli bisa memanggil `PUT payment-status`/`order-status` sendiri, dan halaman pembayaran hanya `setTimeout` yang selalu sukses | `OrderService.java:48`, `PaymentService.java:47-103`, `PaymentPage.jsx:91` | Tidak ada uang yang benar-benar ditagih, dan status pesanan tidak bisa dipercaya | Status awal `PENDING_PAYMENT`; hanya webhook gateway yang boleh mengubah ke `PAID` (lihat FEAT-01) | SEC-11, BE-01, BE-03, FE-02, UI-001, API-09 |
| K5 | **Kuantitas negatif** diterima di order dan keranjang | `OrderService.java:54`, `CartService.java:86` | Stok bertambah dan total tagihan berkurang, bahkan bisa negatif | `@Min(1)` di DTO + `@Valid`, plus validasi di service | BE-02, SEC-12, SEC-35, BE-19 |
| K6 | **Penghapusan file sembarang (path traversal).** `oldImageUrl` dari klien dipakai langsung, misalnya `/uploads/../../...` | `ImageUploadService.java:136-148`, `ImageUpload.jsx:56` | User login bisa menghapus file apa pun yang bisa ditulis proses backend, termasuk gambar milik user lain | Ambil path lama dari DB; `normalize()` lalu pastikan `startsWith(baseDir)` | API-01, SEC-07, FE-07, API-20 |
| K7 | **Keranjang macet di spinner selamanya** setelah "Tambah ke Keranjang". `addProductToCart` menyetel `isLoading=true`, lalu `fetchCartItems` langsung keluar karena `isLoading` sudah true, sehingga flag tidak pernah direset | `stores/cartStore.js:113-123`, `:46-48` | Halaman keranjang tidak bisa dipakai setelah menambah produk (sampai reload) | Pakai flag terpisah (`isAdding`) atau reset `isLoading` sebelum memanggil `fetchCartItems` | FE-01 |

### 2.2 Tinggi: keamanan & otorisasi

| # | Masalah | Lokasi | Arah perbaikan | ID |
|---|---|---|---|---|
| T1 | Ulasan bisa diedit siapa saja tanpa login, dibuat tanpa pernah membeli, dan bisa berkali-kali | `ReviewService.java:38-57` | Wajib login; cek pemilik saat edit; satu ulasan per `orderItem` yang `COMPLETED` | SEC-05, SEC-31, BE-13, API-03 |
| T2 | Akun yang belum terverifikasi bisa dibajak lewat endpoint registrasi publik: nomor/email diganti, lalu OTP dikirim ke penyerang. `get-registration-info` membocorkan nama dan nomor HP lengkap | `UserService.java:552, 713` | Ikat sesi registrasi ke token sementara, jangan kembalikan PII, masking nomor (`0812****789`) | SEC-08, SEC-15, API-22 |
| T3 | `SecurityConfig` salah urutan dan tidak membedakan HTTP method, sehingga aturan `hasRole("SELLER")` tidak pernah tercapai. `@PreAuthorize` juga tidak aktif karena tidak ada `@EnableMethodSecurity` | `SecurityConfig.java:55-80`, `SalesAnalyticsController.java:31` | Susun aturan per method (GET publik, tulis butuh role), aktifkan `@EnableMethodSecurity`, buat tes matriks role × endpoint | SEC-21, SEC-32, API-28 |
| T4 | Profil: email, nomor HP, dan password bisa diganti lewat `PUT /api/user/update_profile` **tanpa OTP**, sehingga alur OTP profil bisa dilewati | `UserService.java:143-160`, `EditProfile.jsx:72` | Field sensitif hanya bisa diubah lewat endpoint OTP; `update_profile` hanya untuk nama/foto | SEC-09, API-21, FE-43 |
| T5 | IDOR: tracking pesanan siapa pun bisa dibaca dan ditambah; item keranjang user lain bisa dihapus | `TrackingService.java:25-30`, `CartService.java:116` | Cek `order.getUser()`/`cart.getUser()` terhadap user login (atau seller pemilik toko untuk tracking) | SEC-10, API-23, SEC-22 |
| T6 | Sesi tidak dicabut setelah reset/ganti password. Refresh token diterima sebagai access token. JWT berlaku 10 jam sedangkan cookie hanya 15 menit. Cookie tanpa `Secure` | `JwtAuthenticationFilter.java:76`, `AuthController.java:228`, `UserService.java:356` | Cek klaim `tokenType`, simpan `tokenVersion` di user (naikkan saat password berubah), cookie `Secure` + `SameSite` | SEC-17, SEC-18, SEC-20 |

### 2.3 Tinggi: alur transaksi & integritas data

| # | Masalah | Lokasi | Arah perbaikan | ID |
|---|---|---|---|---|
| T7 | Seller **tidak bisa melihat atau memproses pesanan masuk** (tidak ada endpoint maupun menu). Pesanan tidak pernah mencapai `DELIVERED`, sehingga ulasan tidak pernah bisa dibuat | `PaymentService.java:73`, `SellerDashboard.jsx:178` | Menu "Pesanan" di dashboard seller + endpoint `/api/seller/orders` dengan state machine status (FEAT-02) | FE-13, API-13, BE-16 |
| T8 | Race condition stok (oversell) saat checkout bersamaan. Pembatalan tidak mengembalikan stok maupun kuota promo, dan transisi status tidak dibatasi | `OrderService.java:54-58`, `PaymentService.java:52` | `UPDATE ... SET stock = stock - :q WHERE stock >= :q` (atomik) atau `@Version`; kembalikan stok saat batal | BE-04, BE-07 |
| T9 | Analitik seller salah: JOIN `o.items` tanpa `DISTINCT` membuat revenue terhitung ganda, item toko lain di order multi-toko ikut terhitung, dan filter periode dari frontend tidak dikenali backend | `OrderRepository.java:26`, `SalesAnalyticsService.java:203`, `SellerDashboard.jsx:1984` | Hitung dari `SUM(oi.price * oi.quantity)` per toko; samakan nilai periode FE dan BE | BE-08, BE-09, API-07 |
| T10 | Hapus produk berupa *hard delete*: gagal karena FK untuk produk yang pernah dipesan, padahal file gambarnya sudah terhapus lebih dulu | `ProductService.java:458` | *Soft delete* (`isActive=false`/`deletedAt`); hapus file setelah transaksi commit | BE-11, BE-50 |
| T11 | Checkout tidak tersambung ke pembayaran: `placeOrder` tidak mengembalikan `orderId`, `paymentMethodId` di-hardcode `1`, dan tidak ada seed metode pembayaran (DB baru langsung gagal checkout) | `CheckoutPage.jsx:165`, `OrderService.java:101` | Kembalikan `orderId`/`checkoutId`, kirim metode bayar yang dipilih, tambahkan seed `payment_methods` | FE-31, BE-25, BE-57, API-09 |
| T12 | `OrderItem.price` menyimpan **subtotal baris**, tetapi frontend menampilkannya sebagai harga satuan, sehingga riwayat pesanan menampilkan harga yang salah | `OrderService.java:64`, `OrderHistoryPage.jsx:219` | Simpan `unitPrice` dan `subtotal` terpisah | BE-14, API-11 |

### 2.4 Tinggi: bug fungsional frontend

| # | Masalah | Lokasi | Arah perbaikan | ID |
|---|---|---|---|---|
| T13 | Paginasi "Semua Produk" selalu halaman 1 karena `productAPI.getAll` didefinisikan dua kali dan definisi kedua menimpa yang pertama | `services/api.js:303, 307` | Hapus salah satu, atau beri nama berbeda | FE-10, API-06 |
| T14 | Tombol keranjang di halaman toko memanggil `addToCart`, padahal fungsi itu tidak ada di store (yang ada `addProductToCart`). `<Toaster />` juga tidak pernah dipasang, jadi semua `toast()` tidak tampil | `TokoPage.jsx:27, 53` | Panggil `addProductToCart`; pasang `<Toaster />` di `layout.jsx` | FE-09, UI-002, UI-003 |
| T15 | Alamat utama tidak pernah terdeteksi: Jackson menserialisasi `isUtama` menjadi `utama`, sedangkan frontend membaca `isUtama` | `AddressDTO.java:41`, `CheckoutPage.jsx:65` | `@JsonProperty("isUtama")` di DTO | BE-15, API-08, FE-15, UI-007 |
| T16 | Tombol "Lanjut ke Pembayaran" bisa diklik berkali-kali, sehingga pesanan bisa terbuat ganda | `CheckoutPage.jsx:421` | `disabled={isSubmitting}` + idempotency key di backend | FE-03, UI-008 |
| T17 | Chat belum benar-benar berfungsi: daftar percakapan adalah data palsu dari 10 toko pertama, pesan di-cache tanpa polling atau WebSocket, dan seller tidak bisa melihat pesan dari pembeli | `stores/chatStore.js:34-35` | Endpoint daftar percakapan + WebSocket (FEAT-08) | FE-12, API-12 |
| T18 | Komponen didefinisikan **di dalam** fungsi render (ChatPage, modal SellerDashboard, Wishlist), sehingga di-remount setiap render. Akibatnya input kehilangan fokus dan isian, dan gambar berkedip. Saat ini kondisi itu ditambal dengan backup ke localStorage | `ChatPage.jsx:285, 339`, `SellerDashboard.jsx:426`, `WishlistPage.jsx:184` | Pindahkan komponen ke tingkat modul atau file sendiri dan oper data lewat props | UI-005, FE-16, UI-053, UI-054 |
| T19 | Detail produk dan pencarian **wajib login**, sehingga tamu dilempar ke `/login` (buruk untuk konversi dan SEO) | `SecurityConfig.java:73` | `GET /api/products/**` publik; status wishlist diambil terpisah hanya jika login | API-05, FEAT-06 |
| T20 | Identifier nyasar `git` setelah blok `catch` di `ReviewSection` memicu `ReferenceError` setiap kali ulasan berhasil dikirim | `ReviewSection.jsx:284` | Hapus token `git` | FE-38, UI-021 |

Temuan berseverity sedang dan rendah (213 temuan), misalnya kebocoran data user lain setelah logout (FE-04), refresh token interceptor yang bisa menggantung (FE-05), password yang tercetak di console (FE-06, UI-056), N+1 query (BE-28, BE-29, API-25), dan timestamp chat yang hanya `HH:mm` (BE-35), tercantum lengkap di [Lampiran A](./lampiran-a-temuan.md).

---

## 3. Saran antarmuka (UI/UX)

### 3.1 Masalah yang paling terlihat pengguna

- **Backdrop modal menjadi hitam pekat.** Tailwind v4 menghapus utilitas `bg-opacity-*`, sehingga `bg-black bg-opacity-50` sekarang hitam 100%. Hal ini juga menutupi preview gambar produk di dashboard seller. Ditemukan di **13 tempat**. Ganti dengan `bg-black/50`. *(UI-004, UI-016)*
- **Diskon palsu di semua kartu produk.** `ProductCard` menghitung `originalPrice = price * 1.35` sehingga setiap produk tampil dengan label "-26%" dan harga coret fiktif. Selain menyesatkan, praktik ini berisiko dari sisi perlindungan konsumen. Tampilkan harga coret hanya jika ada diskon nyata dari backend. *(UI-006)*
- **Klaim yang tidak sesuai kenyataan.** Beranda menyebut gratis ongkir di dua tempat dengan syarat berbeda (UI-048). FAQ menjanjikan fitur yang tidak ada (UI-049). Form kontak dan newsletter hanya pura-pura terkirim (UI-047). Halaman Tentang memakai foto stok untuk anggota tim (UI-081). Wishlist menampilkan produk palsu seharga Rp100.000 saat backend error (FE-28). Semua ini menurunkan kepercayaan, jadi sebaiknya dihapus atau disesuaikan.
- **Umpan balik yang kasar.** Ada **36 `alert()`** dan 8 `confirm()` native. `NotificationSystem` di layout tidak bisa dipicu dari komponen lain, dan `<Toaster />` belum dipasang. Satukan semuanya ke `react-hot-toast` (sudah terpasang) serta komponen `ConfirmDialog` sendiri. *(UI-050, FE-44, FE-45)*

### 3.2 Responsif & mobile

| Area | Masalah | Saran | ID |
|---|---|---|---|
| Dashboard seller | Sidebar disembunyikan di bawah 1024px tanpa navigasi pengganti | Bottom navigation atau drawer dengan tombol hamburger di mobile | UI-012 |
| Profil | Sidebar `w-80` tetap, konten terjepit di ponsel | Tab horizontal di mobile, sidebar di `lg:` | UI-013 |
| Navbar mobile | Tautan `href="#"` tidak mengarah ke mana pun; menu memakai `top: 88px` tetap sehingga menumpuk di tablet; label "Orders" berbahasa Inggris | Pakai `<NavLink>` ke route nyata dan posisikan relatif terhadap tinggi navbar | UI-011, UI-024, UI-072 |
| Chat | Menu lampiran `w-96` meluber; `h-screen` di dalam Layout mendorong input ke bawah lipatan layar | `w-[min(24rem,90vw)]`; tinggi `calc(100dvh - navbar)` | UI-031, UI-033 |
| Keranjang, toko, paginasi | Baris item padat, toolbar tidak wrap, paginasi meluber | `flex-wrap`, tata letak kartu bertumpuk di `sm`, paginasi ringkas (1 … 4 5 6 … 20) | UI-036, UI-037, UI-069 |
| Elemen sticky | Ringkasan keranjang dan anchor di Syarat/Privasi tertutup navbar fixed | `top-[var(--navbar-h)]` dan `scroll-margin-top` | UI-025, UI-076 |

### 3.3 Aksesibilitas

- Kartu produk berupa `<div onClick>`, sehingga tidak bisa dibuka lewat keyboard atau middle-click. Jadikan `<Link to=...>`. *(UI-014)*
- Tombol ikon di navbar (keranjang, wishlist, chat, profil) tidak punya `aria-label`. *(UI-015)*
- Semua modal tanpa `role="dialog"`, `aria-modal`, penutupan dengan Escape, maupun focus trap. Sebaiknya buat satu komponen `<Modal>` bersama, misalnya dengan Headless UI. *(UI-017)*
- Dari 99 `<label>`, hanya 13 yang punya `htmlFor`. Outline fokus juga dihapus tanpa pengganti (0 pemakaian `focus-visible`). *(UI-018, UI-019)*
- `<html lang="en">` padahal kontennya berbahasa Indonesia. Ganti ke `lang="id"` agar pembaca layar dan mesin pencari membacanya dengan benar. *(UI-020)*
- Rating bintang untuk tampilan dibuat dari 5 tombol. Accordion FAQ belum memakai `aria-expanded`. Kontras teks footer rendah. *(UI-073, UI-077, UI-078)*

### 3.4 Konsistensi visual & bahasa

- **Belum ada design token.** Warna merek berbeda-beda antar halaman, dan font Inter/Poppins dirujuk tetapi tidak pernah dimuat. Definisikan token di `@theme` Tailwind v4 (`--color-brand-500`, radius, dan bayangan), lalu buat komponen dasar seperti `Button`, `Input`, `Card`, `Badge`, `Modal`, dan `EmptyState`. *(UI-057, UI-088)*
- **Format Rupiah tidak seragam** (`Rp1.000` / `Rp 1.000` / `Rp. 1.000`). Buat satu helper `formatRupiah = n => new Intl.NumberFormat('id-ID', {style:'currency', currency:'IDR', maximumFractionDigits:0}).format(n)`. *(UI-058)*
- **Bahasa campur.** Halaman pembayaran, footer, detail produk, dan label urutan (Ascending/Descending) masih berbahasa Inggris. Status pesanan juga tampil sebagai enum mentah (`PAID`, `SHIPPED`). Buat kamus label status berbahasa Indonesia. *(UI-039, UI-043, UI-044, UI-045)*

### 3.5 Navigasi & struktur halaman

- Tambahkan `<ScrollRestoration />` agar halaman baru selalu dibuka dari atas. *(UI-026)*
- `ErrorPage` selalu menampilkan "404" untuk semua jenis error dan tidak memakai navbar. Bedakan antara 404, error jaringan, dan error tak terduga. *(UI-027)*
- Navigasi di navbar, footer, dan login masih memakai `<a href>` atau `window.location`, sehingga setiap klik memuat ulang aplikasi. Ganti dengan `<Link>`/`useNavigate`. *(UI-071, FE-40)*
- Bersihkan route ganda (`/contact` dan `/kontak`), `DemoPage` beserta 5 komponen yang hanya dipakai di sana, serta menu profil "Keranjang Saya" yang justru merender EditProfile. *(UI-028, UI-075, UI-090, FE-36)*
- **Pecah `SellerDashboard.jsx` (2.040 baris)** menjadi `features/seller/{SellerLayout, ProductsTab, ProductFormModal, CategoriesTab, AnalyticsTab, OrdersTab, StoreSettings}` dengan nested route `/seller/*`, sehingga URL bisa di-bookmark dan tombol back berfungsi. *(ENG-13)*

### 3.6 Loading, gambar, dan performa yang terasa

- Pakai `React.lazy` per route. Dashboard seller dan Chart.js tidak perlu dimuat untuk pembeli. Bundle saat ini 920 KB. *(FE-42)*
- Hanya 3 dari 53 tag `<img>` yang memakai `loading="lazy"`. Tambahkan juga `aspect-ratio` dan placeholder untuk gambar yang gagal dimuat. Saat ini fallback-nya foto makanan dari Unsplash atau file yang tidak ada. *(UI-046, UI-060, UI-084)*
- Skeleton loading baru ada di 4 halaman. Tambahkan skeleton untuk daftar produk, detail produk, toko, riwayat pesanan, dan chat.
- Rating di setiap kartu produk dihitung dengan mengambil **semua ulasan** produk itu (N+1 request). Kirim `ratingAvg` dan `ratingCount` langsung dari backend. *(API-25, UI-074)*

---

## 4. Saran pengembangan fitur

Roadmap disusun untuk marketplace di Indonesia. Desain teknis lengkap (entitas, endpoint, dan titik UI) ada di [Lampiran B](./lampiran-b-fitur-roadmap.md).

### P0: wajib sebelum menerima transaksi sungguhan

| ID | Fitur | Effort | Inti usulan |
|---|---|---|---|
| FEAT-01 | **Payment gateway nyata** (QRIS, Virtual Account, e-wallet) + webhook | L | `PaymentEntity` yang sekarang tidak terpakai dihidupkan kembali. Status awal `PENDING_PAYMENT`, hanya webhook bertanda tangan yang mengubah status ke `PAID`, dan halaman bayar menampilkan QR/VA serta melakukan polling status. Data kartu mentah tidak boleh lagi dikumpulkan di form sendiri (FE-25). |
| FEAT-02 | **Siklus hidup pesanan per toko** | L | Satu sub-order per toko, `enum OrderStatus` dengan tabel transisi, menu "Pesanan" untuk seller (terima, kirim + resi, batalkan), serta tombol "Batalkan" dan "Pesanan Diterima" untuk pembeli. |
| FEAT-03 | **Ongkir, pilihan kurir & pelacakan resi** | L | Tambahkan berat produk, kode wilayah di alamat dan toko, abstraksi `ShippingProvider` (cek tarif dan lacak), serta pilihan kurir per toko di checkout. `TrackingEntity` diisi otomatis dari data kurir. |
| FEAT-04 | **Auto-cancel pesanan belum dibayar & reservasi stok** | M | `paymentDeadline`, `@Scheduled` untuk membatalkan pesanan lewat tenggat sekaligus mengembalikan stok dan kuota promo, plus pengurangan stok atomik. |
| FEAT-05 | **Peran ADMIN & panel admin** | L | Verifikasi seller, moderasi laporan chat (saat ini laporan tersimpan tetapi tidak ada yang meninjau), CRUD promo platform, metode pembayaran, kategori, dan banner. |
| FEAT-06 | **Tamu bisa melihat detail produk** | S | Cukup mengubah aturan di `SecurityConfig` dan interceptor. Dampaknya besar untuk konversi dan SEO. |

### P1: penting untuk pengalaman yang kompetitif

| ID | Fitur | Effort | Inti usulan |
|---|---|---|---|
| FEAT-07 | Pusat notifikasi in-app + **notifikasi WhatsApp untuk status pesanan** | M | Integrasi WA sudah ada untuk OTP, tinggal dipakai ulang. Tambahkan lonceng dengan badge di navbar. |
| FEAT-08 | **Chat real-time** via WebSocket/STOMP | L | `ConversationEntity`, inbox untuk pembeli dan seller, tanda sudah dibaca, badge pesan belum dibaca, serta timestamp lengkap. |
| FEAT-09 | Varian produk (ukuran/warna) dengan stok & harga per varian | L | `ProductVariantEntity` + selector varian di halaman detail produk. |
| FEAT-10 | Ulasan terverifikasi pembelian, dengan foto & balasan seller | M | Satu ulasan per item pesanan; kolom `ratingAvg`/`ratingCount`/`soldCount` didenormalisasi di produk. |
| FEAT-11 | Voucher toko, flash sale, promo gratis ongkir | L | `VoucherEntity` (persen/nominal/ongkir, minimal belanja, batas per user) + `POST /api/checkout/preview` untuk menghitung total di server. |
| FEAT-12 | Retur, refund & komplain | M | Jendela komplain sebelum pesanan otomatis selesai; alur seller → admin. |
| FEAT-13 | Saldo seller (escrow), ledger & penarikan dana | L | Dana dikreditkan ke seller saat pesanan `COMPLETED`, dipotong komisi. |
| FEAT-14 | Pencarian lebih baik | M | FULLTEXT ngram MySQL, autocomplete, urutan terlaris/rating, facet; tahap 2 memakai mesin pencari khusus. |

### P2: nilai tambah

FEAT-15 ikuti toko · FEAT-16 terakhir dilihat & rekomendasi · FEAT-17 PWA (manifest, service worker, prompt instal) · FEAT-18 SEO (meta per halaman, JSON-LD produk, slug URL, sitemap) · FEAT-19 banner beranda yang dikelola admin · FEAT-20 manajemen pelanggan untuk seller (menu ini masih placeholder) · FEAT-21 form kontak/tiket bantuan yang benar-benar terkirim.

---

## 5. Kesehatan engineering

| Prioritas | Celah | Usulan singkat | ID |
|---|---|---|---|
| P0 | Rahasia ter-commit | Rotasi, pindahkan ke env, `application-example.properties`, gitleaks di CI | ENG-01 |
| P0 | Matriks otorisasi longgar dan tidak pernah dites | Aturan per method, `@EnableMethodSecurity`, helper `OwnershipGuard`, tes MockMvc role × endpoint | ENG-02 |
| P0 | Hampir tanpa tes, dan satu-satunya tes menyentuh DB produksi | Profil test (Testcontainers/H2); unit test untuk Order/Payment/Review; Vitest + Playwright untuk alur checkout | ENG-03 |
| P0 | Tidak ada CI | GitHub Actions: `./mvnw verify` + `npm ci && npm run lint && npm run build`; wajib hijau sebelum merge | ENG-04 |
| P1 | Skema via `ddl-auto=update`, sementara file migrasi Flyway justru di-gitignore | Flyway baseline + `ddl-auto=validate` | ENG-05 |
| P1 | URL `http://localhost:6060` di-hardcode (37×), CORS dan cookie juga di-hardcode | `VITE_API_BASE_URL` + helper `assetUrl()`, profil `dev`/`prod` di backend | ENG-06, FE-18 |
| P1 | Tidak ada Docker; semua developer memakai DB remote yang sama | `docker-compose.yml` (mysql, backend, frontend, minio) | ENG-07 |
| P1 | Gambar disimpan di disk lokal, ada dua folder `uploads/`, biner ~8 MB ter-commit | Abstraksi `StorageService` (S3-compatible), keluarkan `uploads/` dari git, validasi magic bytes | ENG-08 |
| P1 | OTP disimpan di memori (hilang saat restart, tidak bisa multi-instance) | Simpan di tabel/Redis sebagai hash + TTL + batas percobaan | ENG-09 |
| P1 | Uang memakai `double`, status berupa String bebas, waktu chat hanya `"HH:mm"` | `BigDecimal`/`long`, enum status, `LocalDateTime` | ENG-10 |
| P1 | Format respons dan error tidak konsisten; `RuntimeException` selalu jadi 400 | `ProblemDetail` (RFC 7807) atau `ApiResponse<T>`; exception domain 404/403/422 | ENG-11 |
| P1 | Springdoc terpasang tetapi terblokir security dan tidak dikonfigurasi | `OpenApiConfig`, Swagger hanya di profil dev | ENG-12 |
| P1 | Komponen raksasa, kode mati, endpoint fiktif di `api.js` | Pecah per fitur, hapus DemoPage dan komponen `*Manager` yang tidak terpakai | ENG-13, FE-36 |
| P1 | Tidak ada seed data, sehingga instalasi baru gagal checkout | Seed `payment_methods` + profil `demo` | ENG-14 |
| P2 | `package.json` ganda, dependency ke diri sendiri (`"nusacart": "file:"`), `zustand-persist` tidak terpakai | Bersihkan; satu pustaka ikon saja | ENG-15, FE-37 |
| P2 | 69 error ESLint, tanpa Prettier | Perbaiki lalu pasang husky + lint-staged | ENG-16 |
| P2 | Logging berlebihan (172 `console.*` di FE, SQL + DEBUG di BE), tanpa monitoring | `esbuild.drop` untuk console di build prod, actuator + error tracking | ENG-17, FE-33 |

---

## 6. Klaim README yang belum didukung kode

README menjanjikan beberapa hal yang belum ada atau baru sebagian di kode. Sebaiknya README disesuaikan, atau fiturnya dimasukkan ke roadmap:

- **"Real-time Chat"**: saat ini hanya REST tanpa polling atau WebSocket.
- **"Notifikasi update order via WhatsApp"**: WhatsApp baru dipakai untuk OTP.
- **"Order Processing" untuk seller**: belum ada endpoint maupun UI.
- **"Payment integration", "Multiple Payment Methods"**: pembayaran masih simulasi dan metode bayar di-hardcode `1`.
- **"PWA Ready"**: belum ada manifest maupun service worker.
- **"Lazy loading dan code splitting"**: belum ada `React.lazy`.
- **"XSS Protection: input sanitization"**: belum ada sanitasi di backend.
- **"Kategori dengan hierarki"**: kategori masih datar.
- **"Toast Notifications"**: `<Toaster />` belum dipasang.

Daftar lengkap (17 klaim) ada di Lampiran B bagian 2.

---

## 7. Rencana kerja bertahap

| Tahap | Durasi indikatif | Isi |
|---|---|---|
| **Sprint 0: Darurat** | 1 minggu | Semua poin di Bagian 1, ditambah perbaikan cepat di Bagian 8. Profil test terpisah dan CI dasar (lint + build + compile). |
| **Sprint 1–2: Transaksi end-to-end** | 3–4 minggu | FEAT-02 (pesanan per toko + menu Pesanan seller), FEAT-04 (stok atomik + auto-cancel), FEAT-01 (payment gateway), FEAT-06 (tamu bisa melihat produk), ENG-05/06/07 (Flyway, konfigurasi env, Docker), ENG-11 (format error). |
| **Sprint 3: Pengiriman & admin** | 2–3 minggu | FEAT-03 (ongkir dan resi), FEAT-05 (panel admin + moderasi), FEAT-10 (ulasan terverifikasi). |
| **Sprint 4: Kualitas antarmuka** | 2 minggu | Design token + komponen dasar, pemecahan SellerDashboard, perbaikan responsif dan aksesibilitas (Bagian 3), notifikasi (FEAT-07), code-splitting. |
| **Sprint 5+: Pertumbuhan** | Berkelanjutan | FEAT-08 chat real-time, FEAT-09 varian, FEAT-11 voucher/flash sale, FEAT-14 pencarian, FEAT-12/13 komplain dan saldo seller, lalu P2. |

---

## 8. Perbaikan cepat (masing-masing ≤ 1 jam)

1. Hapus token `git` di `ReviewSection.jsx:284`. *(T20)*
2. Hapus definisi `getAll` yang ganda di `services/api.js:303/307`. *(T13)*
3. Hapus `clearError` yang ganda di `stores/cartStore.js:43/282`.
4. Pasang `<Toaster position="top-right" />` di `pages/layout.jsx`, dan ganti `addToCart` menjadi `addProductToCart` di `TokoPage.jsx`. *(T14)*
5. Perbaiki flag `isLoading` di `cartStore.addProductToCart`. *(K7)*
6. Tambahkan `@JsonProperty("isUtama")` di `AddressDTO`. *(T15)*
7. Ganti `bg-opacity-50` menjadi `bg-black/50` dan sejenisnya di 13 tempat. *(UI-004, UI-016)*
8. Hapus harga coret fiktif `price * 1.35` di `ProductCard.jsx:26`. *(UI-006)*
9. Tambahkan `disabled={isSubmitting}` pada tombol checkout dan pembayaran. *(T16)*
10. Ganti `<html lang="en">` menjadi `lang="id"` dan ganti `<title>`/meta description di `index.html`.
11. Ganti nama komponen `kontak`/`tentang` menjadi `Kontak`/`Tentang` (perbaikan *rules-of-hooks*), dan ganti `process.env.NODE_ENV` dengan `import.meta.env.DEV`.
12. Hapus `console.log` yang mencetak password di `EditProfile.jsx` dan `UserRegisterPage.jsx`. *(FE-06, UI-056)*
13. Tambahkan `<ScrollRestoration />` di layout. *(UI-026)*
14. Bersihkan `package.json`: hapus `"nusacart": "file:"` dan `zustand-persist`, lalu hapus `Frontend/package.json` yang ganda. *(FE-37)*
