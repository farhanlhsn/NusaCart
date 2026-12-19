# Lampiran A — Daftar Lengkap Temuan Terverifikasi

Dokumen ini dihasilkan dari audit otomatis multi-agen (lihat [laporan utama](./README.md)). Setiap temuan sudah diperiksa ulang oleh verifikator adversarial yang membuka kode terkait dan mencoba membantahnya. Severity yang tercantum adalah **severity akhir setelah verifikasi**; bila berubah dari penilaian awal, ditandai "(awal: …)". Temuan yang dibantah dipisahkan di bagian akhir.

Kredensial yang muncul di bukti kode telah **diredaksi**.


---

## SEC — Keamanan, autentikasi & otorisasi backend

35 temuan terverifikasi: 4 kritis, 7 tinggi, 11 sedang, 13 rendah.

| ID | Severity | Jenis | Judul | Lokasi |
|---|---|---|---|---|
| [SEC-01](#sec-01) | Kritis | security | Reset password bisa di-brute-force: OTP 4 digit dicocokkan ke SEMUA reset yang tertunda, tanpa email dan tanpa batas percobaan, sehingga akun bisa diambil alih | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:334` |
| [SEC-02](#sec-02) | Kritis | security | Secret JWT HS512 di-hardcode di source code dan ter-commit, sehingga token untuk user mana pun bisa dipalsukan | `backend/src/main/java/com/TryCatch/NusaCart/config/JwtConfig.java:19` |
| [SEC-03](#sec-03) | Kritis | security | Kredensial root database produksi ter-commit, dengan koneksi ke host publik tanpa TLS | `backend/src/main/resources/application.properties:5` |
| [SEC-04](#sec-04) | Kritis | security | Endpoint promo (create/update/delete/use/list) terbuka untuk anonim tanpa cek peran apa pun | `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:75` |
| [SEC-05](#sec-05) | Tinggi | security | Update review tanpa autentikasi dan tanpa cek pemilik, sehingga review siapa pun bisa diubah | `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:55` |
| [SEC-06](#sec-06) | Tinggi | security | Kredensial API WhatsApp ter-commit dan dikirim via HTTP plaintext ke IP publik, bersama isi OTP | `backend/src/main/resources/application.properties:20` |
| [SEC-07](#sec-07) | Tinggi | security | Path traversal dan IDOR pada penghapusan gambar: `oldImageUrl`/`oldImageUrls` dari klien bisa menghapus file apa pun | `backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:138` |
| [SEC-08](#sec-08) | Tinggi | security | Endpoint registrasi tanpa autentikasi bisa membajak akun pending atau belum terverifikasi (ganti nomor/email, OTP dikirim ke nomor penyerang) | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:713` |
| [SEC-11](#sec-11) | Tinggi | security | Pembeli bisa mengatur status pembayaran (PAID) dan status pesanan (SHIPPED/DELIVERED) sendiri; pesanan baru langsung berstatus PAID | `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:47` |
| [SEC-12](#sec-12) | Tinggi | security | Kuantitas pesanan tidak divalidasi: nilai negatif menambah stok dan membuat total negatif | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:54` |
| [SEC-13](#sec-13) | Tinggi | security | OTP lemah di semua alur: 4 digit, java.util.Random, tanpa batas percobaan dan tanpa lockout | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:432` |
| [SEC-09](#sec-09) | Sedang | security | PUT /api/user/update_profile mengubah email dan nomor HP tanpa OTP, sehingga alur OTP profil tidak ada gunanya | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:160` |
| [SEC-10](#sec-10) | Sedang | security | IDOR pada tracking: user mana pun bisa membaca dan menambah status pengiriman untuk pesanan siapa pun | `backend/src/main/java/com/TryCatch/NusaCart/service/TrackingService.java:25` |
| [SEC-14](#sec-14) | Sedang | security | Tidak ada rate limiting: WhatsApp bisa dipakai untuk spam ke nomor mana pun, dan login bisa di-brute-force | `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:107` |
| [SEC-15](#sec-15) | Sedang | security | Kebocoran PII tanpa autentikasi: get-registration-info dan resend OTP mengembalikan nama dan nomor HP lengkap berdasarkan email | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:552` |
| [SEC-17](#sec-17) | Sedang | security | Sesi tidak dicabut setelah reset atau ganti password; flag global `isLogin` menghidupkan lagi token lama; JWT berlaku 10 jam padahal cookie 15 menit | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:356` |
| [SEC-18](#sec-18) | Sedang | security | Refresh token diterima sebagai access token karena filter tidak memeriksa `tokenType` | `backend/src/main/java/com/TryCatch/NusaCart/security/JwtAuthenticationFilter.java:76` |
| [SEC-20](#sec-20) | Sedang | security | Cookie token tidak memakai flag Secure, dan refresh token terkirim ke semua path | `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:228` |
| [SEC-21](#sec-21) | Sedang | security | Aturan SecurityConfig salah urutan dan tidak membatasi metode HTTP, sehingga aturan SELLER tidak pernah tercapai dan semua operasi tulis terbuka di level filter | `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:55` |
| [SEC-22](#sec-22) | Sedang | security | IDOR pada penghapusan item keranjang: item keranjang user lain bisa dihapus | `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:116` |
| [SEC-23](#sec-23) | Sedang | security | POST /api/products memproses dan menyimpan gambar sebelum cek autentikasi, dan endpoint ini terbuka untuk anonim | `backend/src/main/java/com/TryCatch/NusaCart/controller/ProductController.java:199` |
| [SEC-31](#sec-31) | Sedang | security | Siapa pun bisa membuat review untuk produk mana pun tanpa pernah membeli dan tanpa batas jumlah; request anonim menimbulkan ClassCastException | `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:39` |
| [SEC-16](#sec-16) | Rendah | security | Enumerasi user lewat pesan error di register dan forget_password | `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:210` |
| [SEC-19](#sec-19) | Rendah | bug | Logout gagal membersihkan cookie dan tidak mencabut refresh token saat access token sudah kedaluwarsa | `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:183` |
| [SEC-24](#sec-24) | Rendah | security | Pesan exception internal dikembalikan ke klien | `backend/src/main/java/com/TryCatch/NusaCart/exception/GlobalExceptionHandler.java:128` |
| [SEC-25](#sec-25) | Rendah | bug | JSON error disusun dengan konkatenasi string (injeksi JSON), dan token tidak valid memblokir endpoint publik | `backend/src/main/java/com/TryCatch/NusaCart/security/JwtAuthenticationEntryPoint.java:25` |
| [SEC-26](#sec-26) | Rendah | security | Validasi upload bergantung pada Content-Type dan ekstensi dari klien | `backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:67` |
| [SEC-27](#sec-27) | Rendah | security | Logging DEBUG dan show-sql aktif di konfigurasi utama; nilai cookie dan PII masuk log | `backend/src/main/resources/application.properties:22` |
| [SEC-28](#sec-28) | Rendah | security | CSRF dinonaktifkan padahal autentikasi berbasis cookie, dan origin CORS di-hardcode ke localhost | `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:46` |
| [SEC-29](#sec-29) | Rendah | security | Kebijakan password bisa dilewati di verify-profile-otp karena DTO bersarang tidak divalidasi (tanpa @Valid) | `backend/src/main/java/com/TryCatch/NusaCart/dto/ProfileOTPVerifyDTO.java:16` |
| [SEC-30](#sec-30) | Rendah | security | Produk bisa dimasukkan ke kategori milik toko lain (kategori tidak divalidasi terhadap toko) | `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:331` |
| [SEC-32](#sec-32) | Rendah | tech-debt | @PreAuthorize tidak berlaku karena @EnableMethodSecurity tidak diaktifkan | `backend/src/main/java/com/TryCatch/NusaCart/controller/SalesAnalyticsController.java:31` |
| [SEC-33](#sec-33) | Rendah | security | Refresh token disimpan plaintext tanpa deteksi reuse; state OTP disimpan di memori tanpa pembersihan | `backend/src/main/java/com/TryCatch/NusaCart/security/JwtUtil.java:90` |
| [SEC-34](#sec-34) | Rendah | security | URL gambar arbitrer dari klien disimpan untuk toko dan produk (bisa URL eksternal atau path traversal) | `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:299` |
| [SEC-35](#sec-35) | Rendah | bug | Kuantitas keranjang tidak divalidasi (null, nol, atau negatif) | `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:86` |

### SEC-01

**Reset password bisa di-brute-force: OTP 4 digit dicocokkan ke SEMUA reset yang tertunda, tanpa email dan tanpa batas percobaan, sehingga akun bisa diambil alih**

- **Severity:** Kritis · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:334`
- **Verifikasi:** terkonfirmasi — UserService L297-302 and L334-335 match the quote. forgetPassword stores the attacker-chosen newPassword. confirm_forget_password (/api/auth/** permitAll, which the JWT filter skips) takes only the code, scans every pending entry, and keeps the entry after a failed guess. There is no attempt counter or rate limit, so about 9000 cheap guesses inside the 5-minute TTL take over the account.

**Bukti:**

```
L297-302: `Random random = new Random(); int verificationCode = random.nextInt(9000) + 1000; ... new VerificationData(request.getNewPassword(), verificationCode, userId);`
L334-335: `for (Map.Entry<String, VerificationData> entry : pendingPasswordChanges.entrySet()) { if (entry.getValue().getVerificationCode() == verificationCodeInput) {`
AuthController.java L302/L307: `Integer verificationCode = request.get("verificationCode"); ... userService.confirmForgetPassword(verificationCode);`
```

**Dampak:** Penyerang memanggil POST /api/auth/forget_password (permitAll) dengan email korban dan `newPassword` pilihannya sendiri. Password baru itu sudah disimpan di langkah 1. Setelah itu penyerang mengirim kode 1000-9999 ke POST /api/auth/confirm_forget_password. Endpoint ini hanya menerima kode (tanpa email/userId), tidak membatasi percobaan, dan tidak punya rate limit. Paling banyak 9000 request dalam 5 menit sudah cukup untuk mengganti password korban dengan password milik penyerang, lalu penyerang tinggal login. Karena pencarian dilakukan di semua entri, tebakan yang cocok juga bisa me-reset akun lain yang kebetulan sedang reset. Akibatnya semua akun bisa diambil alih.

**Saran perbaikan:** Rancang ulang alur reset dalam 3 langkah: (1) `POST /forget_password {email}` hanya mengirim OTP 6 digit dari `SecureRandom`, disimpan sebagai hash dengan TTL dan `attempts=0`. Responsnya selalu generik. (2) `POST /verify_reset_otp {email, otp}`: cari entri berdasarkan email, bandingkan dengan `MessageDigest.isEqual`, tambah `attempts`, dan hapus entri jika `attempts>=5`. Jika cocok, terbitkan `resetToken` acak 32 byte untuk sekali pakai dengan masa berlaku 10 menit. (3) `POST /reset_password {resetToken, newPassword}`, lalu cabut semua sesi (lihat SEC-17). Tambahkan rate limit per IP dan per email (Bucket4j). Contoh: `SecureRandom sr = new SecureRandom(); int otp = 100000 + sr.nextInt(900000);`

### SEC-02

**Secret JWT HS512 di-hardcode di source code dan ter-commit, sehingga token untuk user mana pun bisa dipalsukan**

- **Severity:** Kritis · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/JwtConfig.java:19`
- **Verifikasi:** terkonfirmasi — JwtConfig L19 hardcodes the HS512 key, and the file is tracked in git (remote is github.com/farhanlhsn/NusaCart). The filter only checks the signature, the userId claim and the isLogin flag, so anyone with the secret can mint a valid token for any user who is logged in.

**Bukti:**

```
`private String hardcodedJwtSecretString = "[DIREDAKSI]";`
JwtAuthenticationFilter.java L76-88: `jwtUtil.validateToken(token)` -> `getUserIdFromToken` -> hanya cek `user.isLogin()`
```

**Dampak:** Siapa pun yang punya akses ke repo atau riwayat git bisa menandatangani JWT dengan claim `userId` bebas. Filter hanya memeriksa tanda tangan dan `isLogin=true`, sehingga penyerang bisa menyamar sebagai pembeli atau seller mana pun yang sedang login. Secret-nya berupa kalimat berbahasa alami (entropi rendah) dan tidak bisa dirotasi tanpa build ulang.

**Saran perbaikan:** Ambil secret dari environment, lalu rotasi segera karena secret lama sudah bocor di riwayat git: `@Value("${jwt.secret}") String secret; ... return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));`. Buat secret dengan `openssl rand -base64 64` dan simpan di env `JWT_SECRET`. Aplikasi harus gagal start jika secret kosong atau < 64 byte. Setelah rotasi, set `is_login=false` untuk semua user dan hapus tabel `refresh_tokens`.

### SEC-03

**Kredensial root database produksi ter-commit, dengan koneksi ke host publik tanpa TLS**

- **Severity:** Kritis · **Jenis:** security · **Lokasi:** `backend/src/main/resources/application.properties:5`
- **Verifikasi:** terkonfirmasi — application.properties L3-5 holds root/[DIREDAKSI] for db.nusacart.biz.id with useSSL=false. The file is tracked in git with several commits touching it. Whether the DB port is reachable from the internet is a runtime question, but committed root credentials on a public hostname are critical.

**Bukti:**

```
L3: `spring.datasource.url=jdbc:mysql://db.nusacart.biz.id/nusacart?useSSL=false&serverTimezone=UTC`
L4: `spring.datasource.username=root`
L5: `spring.datasource.password=[DIREDAKSI]`
```

**Dampak:** Siapa pun yang punya akses ke repo bisa login sebagai root ke DB di host publik. Penyerang bisa membaca dan mengubah semua data: hash password, nomor HP, alamat, pesanan, promo, dan menghapus database. Dengan `useSSL=false`, kredensial dan data juga dikirim plaintext melalui internet.

**Saran perbaikan:** Segera ganti password root. Buat user DB khusus aplikasi dengan hak minimum (SELECT/INSERT/UPDATE/DELETE di schema `nusacart` saja). Pindahkan konfigurasi ke env: `spring.datasource.url=${DB_URL}`, `spring.datasource.username=${DB_USER}`, `spring.datasource.password=${DB_PASSWORD}`. Gunakan `useSSL=true&requireSSL=true&verifyServerCertificate=true`, batasi port 3306 lewat firewall hanya untuk IP server aplikasi, dan bersihkan riwayat git (git filter-repo). Rotasi tetap wajib meskipun riwayat sudah dibersihkan.

### SEC-04

**Endpoint promo (create/update/delete/use/list) terbuka untuk anonim tanpa cek peran apa pun**

- **Severity:** Kritis · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:75`
- **Verifikasi:** terkonfirmasi — SecurityConfig L75 permits /api/discounts/** for everyone, and the pattern also matches /api/discounts. DiscountController and DiscountService have no auth or role check on create, update, delete, use or list. JPA validation allows discountPercentage=100, and OrderService L73-87 applies that promo to orders that are already marked PAID, so checkout becomes free.

**Bukti:**

```
SecurityConfig L75: `.requestMatchers("/api/discounts/**").permitAll() // Promo endpoints accessible by all users`
DiscountController L29-30: `@PostMapping public Map<String, Object> createPromotion(@RequestBody DiscountDTO dto) {`
DiscountController L47/L62: `@DeleteMapping("/{promoCode}")` / `@PostMapping("/use/{promoCode}")` (DiscountService tanpa getCurrentUser/role check)
```

**Dampak:** Saya sudah memverifikasi dengan PathPatternParser bahwa pola `/api/discounts/**` juga cocok dengan `/api/discounts`. Akibatnya penyerang tanpa login bisa: membuat promo 100% dengan `usageLimit` besar lalu checkout gratis (OrderService L73-87 memakai promo ini), mengubah atau menghapus promo resmi, menghabiskan kuota promo lewat `/use/{promoCode}`, dan melihat daftar semua kode promo lewat GET `/api/discounts`.

**Saran perbaikan:** Pisahkan akses baca dan tulis: `.requestMatchers(HttpMethod.GET, "/api/discounts/{promoCode}").permitAll()` lalu `.requestMatchers("/api/discounts/**").hasRole("ADMIN")`. Tambahkan `ADMIN` ke `UserRole`, atau jadikan promo milik toko dan cek kepemilikan toko. Hapus endpoint `/use/{promoCode}`. Pengurangan kuota cukup dilakukan di `placeOrder` dalam transaksi dengan lock (`@Lock(PESSIMISTIC_WRITE)`). Jangan tampilkan semua kode promo ke publik.

### SEC-05

**Update review tanpa autentikasi dan tanpa cek pemilik, sehingga review siapa pun bisa diubah**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:55`
- **Verifikasi:** terkonfirmasi — ReviewService.updateReview (L54-58) loads the review by ID and edits it with no user or owner check, and /api/reviews/** is permitAll (L76). An anonymous PUT /api/reviews/{id} reaches it because the JWT filter passes requests without a token.

**Bukti:**

```
ReviewService L54-57: `public void updateReview(Integer reviewId, ReviewDTO dto) { ReviewEntity review = reviewRepository.findByReviewId(reviewId).orElseThrow(); review.editReview(dto.getComment(), dto.getRating());`
SecurityConfig L76: `.requestMatchers("/api/reviews/**").permitAll()`
```

**Dampak:** Request anonim `PUT /api/reviews/{reviewId}` bisa menimpa komentar dan rating review mana pun. ID review berurutan, jadi semuanya mudah dienumerasi. Akibatnya rating produk bisa dimanipulasi, ulasan bisa dipakai untuk fitnah ke toko, dan konten berbahaya bisa disisipkan atas nama user lain.

**Saran perbaikan:** Wajibkan login untuk mutasi: `.requestMatchers(HttpMethod.GET, "/api/reviews/**").permitAll()`, lalu `/api/reviews/**` -> `authenticated()`. Di service: `UserEntity me = userService.getCurrentUser(); if (!review.getUser().getUserId().equals(me.getUserId())) throw new AccessDeniedException("Bukan review Anda");`. Tambahkan juga `@Valid` pada `@RequestBody ReviewDTO`.

### SEC-06

**Kredensial API WhatsApp ter-commit dan dikirim via HTTP plaintext ke IP publik, bersama isi OTP**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/resources/application.properties:20`
- **Verifikasi:** terkonfirmasi — L18-20 commit the WhatsApp gateway admin credentials, and the URL is plain http:// to a public IP. sendWhatsappMessage (L270) sends Basic Auth and the OTP message body over that unencrypted link.

**Bukti:**

```
L18: `whatsapp.api.url=http://[IP-DIREDAKSI]:3000/send/message`
L19-20: `whatsapp.api.username=admin` / `whatsapp.api.password=[DIREDAKSI]`
UserService.java L270: `headers.setBasicAuth(whatsappApiUsername, whatsappApiPassword);`
```

**Dampak:** Siapa pun yang punya akses ke repo bisa mengirim pesan WhatsApp atas nama nomor NusaCart, misalnya untuk phishing atau OTP palsu. Basic Auth (base64) dan isi pesan berisi OTP reset password, registrasi, dan perubahan profil dikirim tanpa TLS. Siapa pun di jalur jaringan bisa menyadap OTP, sehingga akun bisa diambil alih (diperparah SEC-01).

**Saran perbaikan:** Ganti password gateway. Pindahkan ke env (`whatsapp.api.password=${WA_API_PASSWORD}`). Pasang TLS di depan gateway (reverse proxy Nginx/Caddy) dan pakai `https://...`, atau taruh gateway di jaringan privat/VPN. Batasi IP yang boleh memanggil gateway dan gunakan token API, bukan Basic Auth admin.

### SEC-07

**Path traversal dan IDOR pada penghapusan gambar: `oldImageUrl`/`oldImageUrls` dari klien bisa menghapus file apa pun**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:138`
- **Verifikasi:** terkonfirmasi — deleteOldImage (L137-141) calls Paths.get(baseUploadDir, relative) with no normalize or prefix check, then Files.delete. oldImageUrl and oldImageUrls are client parameters on /api/images/** (USER role is enough). The multiple-upload endpoint deletes before validating any file. Other users' images can also be deleted by their public URL. ProductService L395-415 and L456-459 delete URLs the seller supplied earlier.

**Bukti:**

```
ImageUploadService L137-141: `String relativePath = oldImageUrl.substring("/uploads/".length()); Path oldFilePath = Paths.get(baseUploadDir, relativePath); ... Files.delete(oldFilePath);`
ImageUploadController L39: `@RequestParam(value = "oldImageUrl", required = false) String oldImageUrl)`; L146: `imageUploadService.deleteImage(oldUrl);`
```

**Dampak:** User mana pun yang sudah login (role USER cukup, via /api/images/**) bisa mengirim `oldImageUrl=/uploads/../../<path>`. Path tidak dinormalisasi atau dicek prefix-nya, sehingga file apa pun yang bisa ditulis proses Java ikut terhapus (DoS). Selain itu URL gambar bersifat publik, jadi gambar profil, toko, dan produk milik user atau seller lain juga bisa dihapus. Jalur yang sama tersedia lewat `imageUrls` arbitrer di produk (ProductService L395-415, L456-459).

**Saran perbaikan:** Normalisasi path dan cek prefix: `Path base = Paths.get(baseUploadDir).toAbsolutePath().normalize(); Path target = base.resolve(relativePath).normalize(); if (!target.startsWith(base)) throw new IllegalArgumentException("Path tidak valid");`. Hapus parameter `oldImageUrl`/`oldImageUrls` dari API. Server harus mengambil gambar lama dari DB (profilePicture user, profilePictureToko, imageUrls produk milik user). Pilihan lain: catat upload di tabel `uploads(owner_id, path)` dan hanya izinkan pemilik yang menghapus.

### SEC-08

**Endpoint registrasi tanpa autentikasi bisa membajak akun pending atau belum terverifikasi (ganti nomor/email, OTP dikirim ke nomor penyerang)**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:713`
- **Verifikasi:** terkonfirmasi — updatePhoneRegistration (L601) and updateEmailRegistration (L702, L713) are anonymous and keyed only by email. The email path sends the OTP to the phoneNumber from the request body, not the stored number. verifyRegistrationOTP then saves the modified user as verified. This lets an attacker take over legacy unverified accounts (update_is_verified.sql shows such accounts exist) and claim any phone number.

**Bukti:**

```
L601: `user.setPhoneNumber(normalizedPhoneNumber);` (existing unverified user, hanya berdasar email)
L702: `user.setEmail(newEmail);`
L713: `ResponseEntity<String> whatsappResponse = sendWhatsappMessage(phoneNumber,` (phoneNumber diambil dari body request)
AuthController L127-134: hanya `request.get("email")` + `request.get("phoneNumber")`
```

**Dampak:** Penyerang cukup tahu email korban yang belum terverifikasi (atau baru mendaftar) untuk: (a) memanggil /api/auth/update-phone-registration dengan nomornya sendiri, menerima OTP, memverifikasi akun, lalu memakai forget_password yang OTP-nya kini terkirim ke nomor penyerang. Akun dengan email korban jatuh ke penyerang. (b) Memanggil /update-email-registration dengan `newEmail` milik penyerang dan `phoneNumber` miliknya. OTP dikirim ke nomor itu, bukan ke nomor terdaftar, sehingga email akun korban diganti dan korban kehilangan akun. Celah ini juga bisa dipakai untuk mengklaim nomor HP orang lain lebih dulu.

**Saran perbaikan:** Kembalikan `registrationToken` acak (32 byte, `SecureRandom`) dari `/register` dan wajibkan token itu di `verify-registration`, `resend`, `update-phone-registration`, `update-email-registration`, dan `get-registration-info`. Untuk user lama yang belum terverifikasi, minta password (login dulu) sebelum mengubah nomor atau email. Jangan pernah mengirim OTP ke `phoneNumber` dari request kecuali nomor itu menjadi nomor baru yang diverifikasi. Simpan OTP terpisah per (registrationToken, nomor).

### SEC-11

**Pembeli bisa mengatur status pembayaran (PAID) dan status pesanan (SHIPPED/DELIVERED) sendiri; pesanan baru langsung berstatus PAID**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:47`
- **Verifikasi:** terkonfirmasi — placeOrder sets PAID with no payment step (L48). PaymentService only lets the order's buyer change paymentStatus and orderStatus (filter on o.getUser(), L38-39 and L72-73), and the seller has no path. Seller revenue queries count paymentStatus='PAID'.

**Bukti:**

```
L38-39: `orderRepository.findById(orderId).filter(o -> o.getUser().getUserId().equals(currentUserId))`
L47: `order.setPaymentStatus(paymentStatus);`
L81: `order.setOrderStatus(orderStatus);`
OrderService.java L48: `order.setPaymentStatus("PAID");`
```

**Dampak:** Pemilik pesanan (pembeli) memegang kendali penuh atas status bayar dan pengiriman: menandai lunas tanpa membayar, atau menandai DELIVERED. Seller pemilik toko justru tidak bisa mengubah status. Revenue di analitik seller (`sumTotalRevenueByToko` menghitung `paymentStatus = 'PAID'`) dan data terjual bisa dimanipulasi.

**Saran perbaikan:** Di `placeOrder`, set `PENDING`. `paymentStatus` hanya boleh diubah lewat webhook payment gateway yang diverifikasi signaturenya, atau oleh admin. `orderStatus` diubah oleh seller pemilik toko item pesanan dengan state machine (PROCESSING -> CONFIRMED -> SHIPPED -> DELIVERED). Pembeli hanya boleh `CANCELLED` saat masih PENDING atau PROCESSING. Contoh: `if (!isSellerOf(order, me)) throw new AccessDeniedException(...)`.

### SEC-12

**Kuantitas pesanan tidak divalidasi: nilai negatif menambah stok dan membuat total negatif**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:54`
- **Verifikasi:** terkonfirmasi — OrderItemDTO has no constraints and the controller has no @Valid. With a negative quantity, stock < qty is false, so stock increases (L58) and the price goes negative (L64). isActive is not checked. Minor inaccuracy: quantity 0 does not error, and a null quantity or productId gives 400 through the RuntimeException handler, not 500.

**Bukti:**

```
L54: `if (product.getStock() < itemDto.getQuantity()) {`
L58: `product.setStock(product.getStock() - itemDto.getQuantity());`
L64: `item.setPrice(product.getPrice() * itemDto.getQuantity());`
OrderItemDTO: `private Integer quantity;` (tanpa constraint); OrderController L22: `placeOrder(@RequestBody OrderCreateDTO dto)` (tanpa @Valid)
```

**Dampak:** Dengan `quantity: -1000`, stok produk naik 1000 dan total pesanan menjadi negatif, dan langsung tercatat PAID (SEC-11). Data stok dan revenue seller jadi rusak. Kuantitas 0 atau null dan productId null menyebabkan error 500. Status `isActive` produk juga tidak dicek, sehingga produk nonaktif tetap bisa dibeli.

**Saran perbaikan:** Di DTO: `@NotNull @Min(1) @Max(999) private Integer quantity; @NotNull private Integer productId;`. Di `OrderCreateDTO`: `@NotEmpty private List<@Valid OrderItemDTO> items;`. Di controller: `placeOrder(@Valid @RequestBody ...)`. Di service, cek `Boolean.TRUE.equals(product.getIsActive())` dan kurangi stok secara atomik: `@Modifying @Query("UPDATE ProductEntity p SET p.stock = p.stock - :q WHERE p.productId = :id AND p.stock >= :q")`.

### SEC-13

**OTP lemah di semua alur: 4 digit, java.util.Random, tanpa batas percobaan dan tanpa lockout**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:432`
- **Verifikasi:** terkonfirmasi — Every OTP site uses new Random().nextInt(9000)+1000 (all cited lines checked). verifyRegistrationOTP (L432) and verifyProfileOTP (L932) throw on a mismatch without counting attempts or removing the entry, so the code can be brute-forced inside the 10-minute and 5-minute TTLs.

**Bukti:**

```
L372-373 (juga L474-475, L506-507, L597-598, L647-648, L698-699, L741-742, L860-861): `Random random = new Random(); int verificationCode = random.nextInt(9000) + 1000;`
L432-433: `if (verificationData.getVerificationCode() != verificationCodeInput) { throw new RuntimeException("Invalid verification code.");`
L932: `if (verificationData.getVerificationCode() != verificationCodeInput.intValue()) {`
```

**Dampak:** Hanya ada 9000 kemungkinan kode. Gagal verifikasi tidak menghitung percobaan dan tidak menghapus OTP, sehingga OTP registrasi (berlaku 10 menit) dan OTP profil (5 menit) bisa di-brute-force. Akibatnya orang bisa mendaftar dengan nomor HP orang lain tanpa memilikinya (lalu nomor itu terkunci karena unik), dan sesi yang dicuri bisa melewati OTP profil. `java.util.Random` juga bukan CSPRNG.

**Saran perbaikan:** Buat satu `OtpService`: `SecureRandom`, 6 digit, simpan `hash(otp)` + `expiresAt` + `attempts`, bandingkan dengan `MessageDigest.isEqual`. Jika `attempts >= 5`, hapus entri dan minta OTP baru dengan cooldown. Hapus OTP setelah berhasil dipakai. Tambahkan rate limit per IP/nomor (lihat SEC-14).

### SEC-09

**PUT /api/user/update_profile mengubah email dan nomor HP tanpa OTP, sehingga alur OTP profil tidak ada gunanya**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:160`
- **Verifikasi:** terkonfirmasi — updateUserProfile sets email (L141) and phone (L160) with no OTP or password, and the profile OTP is sent to the new number (L856/L874). Lowered to medium because exploitation needs an already-compromised session. The impact is turning that session into a persistent takeover.

**Bukti:**

```
L141: `user.setEmail(request.getEmail());`
L160: `user.setPhoneNumber(normalizedPhoneNumber);` (tanpa OTP)
UserController L40-44: `@PutMapping("/update_profile") ... userService.updateUserProfile(request);`
L874 (alur OTP): `sendWhatsappMessage(targetPhoneNumber, message);` -> OTP dikirim ke nomor BARU
```

**Dampak:** Penyerang yang punya sesi korban (cookie dicuri, XSS, atau perangkat bersama) bisa langsung mengganti nomor HP dan email, yaitu kanal pemulihan akun, tanpa OTP dan tanpa password. Setelah itu forget_password akan mengirim OTP ke penyerang dan pemilik asli terkunci permanen. Bahkan di alur OTP, kode dikirim ke nomor baru sehingga tidak membuktikan persetujuan pemilik nomor lama. Perubahan email juga tidak pernah diverifikasi.

**Saran perbaikan:** Batasi `update_profile` hanya untuk `name` dan hapus `email`/`phoneNumber`/`newPassword` dari `UserUpdateDTO`. Untuk ganti nomor HP: minta password saat ini, kirim OTP ke nomor lama dan nomor baru, lalu terapkan setelah keduanya valid. Untuk ganti email: kirim link verifikasi ke email baru dan notifikasi ke email lama. Cabut semua sesi lain setelah perubahan (SEC-17).

### SEC-10

**IDOR pada tracking: user mana pun bisa membaca dan menambah status pengiriman untuk pesanan siapa pun**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/TrackingService.java:25`
- **Verifikasi:** terkonfirmasi — TrackingService.addTracking and getTrackingByOrderId look up the order by ID with no buyer or seller check, and /api/tracking only requires authentication. Lowered to medium because the data is tracking status and description entries (integrity, low-sensitivity reads), not payment or PII.

**Bukti:**

```
L24-26: `public void addTracking(Integer orderId, String status, String description) { OrderEntity order = orderRepository.findById(orderId)`
L38-40: `public List<TrackingDTO> getTrackingByOrderId(Integer orderId) { OrderEntity order = orderRepository.findById(orderId)` (tidak ada cek pemilik/seller)
```

**Dampak:** User mana pun yang login bisa menambah entri status palsu (misalnya "DELIVERED") ke pesanan orang lain dan membaca riwayat tracking semua pesanan, cukup dengan menebak ID pesanan yang berurutan.

**Saran perbaikan:** Untuk `addTracking`, hanya seller pemilik toko dari item pesanan yang boleh: `boolean isSeller = order.getItems().stream().anyMatch(i -> i.getProduct().getToko().getSeller().getUserId().equals(me.getUserId())); if (!isSeller) throw new AccessDeniedException(...)`. Untuk `getTracking`, izinkan hanya pembeli (`order.getUser()`) atau seller terkait. Validasi juga `status` terhadap enum.

### SEC-14

**Tidak ada rate limiting: WhatsApp bisa dipakai untuk spam ke nomor mana pun, dan login bisa di-brute-force**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:107`
- **Verifikasi:** terkonfirmasi — The codebase has no rate limiter, captcha or lockout (grep found nothing). Anonymous resend, update-phone-registration and register each trigger a WhatsApp send, update-phone sends to an arbitrary unregistered number, and login has no lockout.

**Bukti:**

```
AuthController L107: `public ResponseEntity<Map<String, String>> resendRegistrationOTP(@RequestBody Map<String, String> request) {`
UserService L609: `sendWhatsappMessage(normalizedPhoneNumber,` (nomor baru dari request, tanpa auth)
UserService L874: `sendWhatsappMessage(targetPhoneNumber, message);`
AuthService L79-80: `if (!userOpt.isPresent() || !passwordEncoder.matches(...)) { throw new IllegalArgumentException("Email/Password salah");`
```

**Dampak:** Penyerang anonim bisa terus memanggil resend-registration-otp, update-phone-registration (ke nomor arbitrer yang belum terdaftar), dan register untuk mengirim pesan WA tanpa henti ke korban. Akibatnya korban terganggu, ada biaya, dan nomor WA NusaCart berisiko diblokir. Login juga tidak punya lockout atau penundaan, sehingga credential stuffing bisa dilakukan tanpa hambatan.

**Saran perbaikan:** Pasang rate limiter (Bucket4j + filter, atau Resilience4j) per IP dan per email/nomor. Contoh: 1 OTP per 60 detik dan 5 OTP per jam per nomor; login 5 gagal per 15 menit per akun lalu lockout bertahap. Tambahkan CAPTCHA di register, forget_password, dan resend. Sketsa: `Bucket b = buckets.computeIfAbsent(ip, k -> Bucket.builder().addLimit(Bandwidth.simple(5, Duration.ofMinutes(15))).build()); if (!b.tryConsume(1)) return 429;`

### SEC-15

**Kebocoran PII tanpa autentikasi: get-registration-info dan resend OTP mengembalikan nama dan nomor HP lengkap berdasarkan email**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:552`
- **Verifikasi:** terkonfirmasi — getRegistrationInfo (L551-554, L563-565) returns email, full phone number and name for any pending or unverified email, and resendRegistrationOTP returns the phone number (L493, L527). Both are anonymous /api/auth endpoints.

**Bukti:**

```
L551-554: `response.put("email", user.getEmail()); response.put("phoneNumber", user.getPhoneNumber()); response.put("name", user.getName()); response.put("status", "existing_unverified");`
L493: `response.put("phoneNumber", user.getPhoneNumber());`
```

**Dampak:** Siapa pun bisa POST email ke /api/auth/get-registration-info atau /resend-registration-otp dan mendapat nama serta nomor WhatsApp lengkap milik user yang belum terverifikasi atau sedang mendaftar. Data ini bisa dipakai untuk phishing atau social engineering, dan juga membedakan akun terverifikasi dari yang belum (pesan L545).

**Saran perbaikan:** Wajibkan `registrationToken` (SEC-08) untuk endpoint ini dan kembalikan nomor yang sudah dimasking: `phone.replaceAll("(\\d{4})\\d+(\\d{3})", "$1****$2")`. Jangan kembalikan nama. Gunakan pesan generik untuk akun yang sudah terverifikasi.

### SEC-17

**Sesi tidak dicabut setelah reset atau ganti password; flag global `isLogin` menghidupkan lagi token lama; JWT berlaku 10 jam padahal cookie 15 menit**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:356`
- **Verifikasi:** terkonfirmasi — confirmForgetPassword (L356) and the password changes at L177 and L975 do not delete refresh tokens or reset isLogin. jwt.expiration defaults to 36000000 ms (10 h) while the cookie maxAge is 15 min. Revocation is only the per-user isLogin flag, so access tokens issued earlier become valid again after the next login.

**Bukti:**

```
UserService L356-357: `user.setPassword(passwordEncoder.encode(verificationData.getNewPassword())); userRepository.save(user);` (tanpa hapus refresh token / setLogin(false))
JwtConfig L16: `@Value("${jwt.expiration:36000000}")`
AuthController L230: `accessCookie.setMaxAge(15 * 60);`
AuthService L108: `user.setLogin(true);`
```

**Dampak:** Setelah korban me-reset atau mengganti password (L177, L356, L975), access token (10 jam) dan refresh token (7 hari, terus dirotasi) yang dicuri penyerang tetap berlaku. Logout hanya mengubah `isLogin=false`. Begitu user login lagi, semua access token lama yang belum kedaluwarsa kembali valid karena tidak ada pencabutan per token. `expires_in` yang dikirim ke klien juga tidak sesuai dengan masa berlaku cookie.

**Saran perbaikan:** Tambahkan kolom `tokenVersion` (int) di `UserEntity`, sisipkan claim `ver` di `generateToken`/`generateRefreshToken`, dan bandingkan di filter: `if (!user.getTokenVersion().equals(claims.get("ver", Integer.class))) return;`. Naikkan `tokenVersion` dan panggil `refreshTokenRepository.deleteByUser(user)` saat logout, reset password, ganti password, atau ganti nomor/email. Set `jwt.expiration=900000` supaya sama dengan cookie.

### SEC-18

**Refresh token diterima sebagai access token karena filter tidak memeriksa `tokenType`**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/security/JwtAuthenticationFilter.java:76`
- **Verifikasi:** terkonfirmasi — The filter calls only validateToken and getUserIdFromToken. The refresh token carries the same userId claim and is signed with the same key, and nothing checks tokenType or the refresh_tokens table. A refresh token placed in the access_token cookie authenticates for 7 days while isLogin is true.

**Bukti:**

```
Filter L76: `if (StringUtils.hasText(token) && jwtUtil.validateToken(token)) {`
JwtUtil L74/L77: `.claim("userId", user.getUserId())` ... `.claim("tokenType", "refresh")` (kunci sama); JwtUtil L56 access token tanpa `tokenType`
```

**Dampak:** Refresh token (berlaku 7 hari dan ditandatangani dengan kunci yang sama) bisa ditaruh di cookie `access_token` dan diterima filter untuk semua API selama 7 hari. Ini tetap berlaku bahkan setelah token itu dirotasi atau dihapus dari tabel `refresh_tokens`, karena filter tidak mengecek DB. Jendela penyalahgunaan token yang dicuri jadi jauh lebih panjang.

**Saran perbaikan:** Tambahkan `.claim("tokenType", "access")` di `generateToken`. Di filter, parse claims sekali dan tolak jika `!"access".equals(claims.get("tokenType"))`. Lebih baik lagi: jadikan refresh token string acak opaque (32 byte) yang disimpan sebagai hash di DB, atau gunakan kunci terpisah.

### SEC-20

**Cookie token tidak memakai flag Secure, dan refresh token terkirim ke semua path**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:228`
- **Verifikasi:** terkonfirmasi — AuthController L228 and L237-238 set Secure=false on both cookies, and the refresh cookie path is '/'. Minor overstatement: the debug log records only the first 20 characters of the cookie, which for a JWT is the constant header.

**Bukti:**

```
L228: `accessCookie.setSecure(false);            // Set true untuk HTTPS production`
L237-238: `refreshCookie.setSecure(false);` / `refreshCookie.setPath("/");`
```

**Dampak:** Token bisa terkirim lewat HTTP biasa dan disadap (MITM atau Wi-Fi publik). Refresh token 7 hari ikut dikirim di setiap request, termasuk /uploads/** dan semua API, lalu tercatat di log debug (SEC-27). Paparannya jadi tidak perlu.

**Saran perbaikan:** Gunakan `ResponseCookie`: `ResponseCookie.from("refresh_token", rt).httpOnly(true).secure(cookieSecure).sameSite("Strict").path("/api/auth").maxAge(Duration.ofDays(7)).build()` lalu `response.addHeader(HttpHeaders.SET_COOKIE, c.toString())`. Ambil `cookieSecure` dari property `app.cookie.secure=true` (false hanya di profil dev). Aktifkan HSTS di produksi.

### SEC-21

**Aturan SecurityConfig salah urutan dan tidak membatasi metode HTTP, sehingga aturan SELLER tidak pernah tercapai dan semua operasi tulis terbuka di level filter**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:55`
- **Verifikasi:** terkonfirmasi — With first-match ordering, '/api/toko/{idToko}' (L55) matches my-stores and '/api/categories/{idCategory}' (L59) matches my-categories. The rules at L57, L62 and L66-70 therefore never apply. POST /api/products and PUT /api/products/{id}/json fall to the permitAll at L74. Toko, category and product services do check ownership, so medium is right.

**Bukti:**

```
L55: `.requestMatchers("/api/toko/{idToko}").permitAll()` (juga cocok dengan `/api/toko/my-stores`)
L68: `.requestMatchers("/api/toko/{idToko}").hasRole("SELLER") // PUT/DELETE to update/delete a store` (tak pernah tercapai)
L74: `.requestMatchers("/api/products/**").permitAll()` (juga POST `/api/products`, PUT `/api/products/{id}/json`)
L59/L62: `/api/categories/{idCategory}` permitAll sebelum `/api/categories/my-categories` hasRole
```

**Dampak:** Aturan dievaluasi berdasarkan kecocokan pertama, dan saya sudah memverifikasi dengan PathPatternParser bahwa `{idToko}` cocok dengan `my-stores` dan `/**` cocok dengan path dasarnya. Akibatnya aturan hasRole di L57, L62, dan L66-70 adalah dead code. Endpoint PUT/DELETE toko dan kategori, POST/PUT produk, serta semua endpoint discount dan review dapat dijangkau anonim. Satu-satunya perlindungan ada di service, dan itulah akar SEC-04, SEC-05, dan SEC-23.

**Saran perbaikan:** Gunakan matcher per metode HTTP dan taruh yang spesifik lebih dulu: `.requestMatchers(HttpMethod.GET, "/api/toko/**", "/api/categories/**", "/api/products/**", "/api/reviews/**", "/api/payment-methods/**").permitAll()`, `.requestMatchers("/api/toko/my-stores", "/api/categories/my-categories").hasRole("SELLER")`, `.requestMatchers(HttpMethod.POST, "/api/products", "/api/categories").hasRole("SELLER")`, `.requestMatchers(HttpMethod.PUT, "/api/products/**", "/api/toko/**", "/api/categories/**").hasRole("SELLER")`, ..., `.anyRequest().authenticated()`. Tambahkan juga `@EnableMethodSecurity`.

### SEC-22

**IDOR pada penghapusan item keranjang: item keranjang user lain bisa dihapus**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:116`
- **Verifikasi:** terkonfirmasi — removeCartItem (L115-117) calls deleteById(itemId) directly, while updateCartItemQuantity (L105-109) does verify ownership. /api/cart only requires authentication.

**Bukti:**

```
L115-117: `public void removeCartItem(Long itemId) { cartItemRepository.deleteById(itemId); }`
```

**Dampak:** User yang login bisa menghapus item di keranjang pengguna lain dengan menebak ID item yang berurutan. Method `updateCartItemQuantity` sudah mengecek pemilik (L106-109), tetapi method ini tidak.

**Saran perbaikan:** Samakan dengan update: `CartItemEntity item = cartItemRepository.findById(itemId).orElseThrow(...); if (!item.getCart().getUser().getUserId().equals(getCurrentUser().getUserId())) throw new AccessDeniedException("Unauthorized"); cartItemRepository.delete(item);`

### SEC-23

**POST /api/products memproses dan menyimpan gambar sebelum cek autentikasi, dan endpoint ini terbuka untuk anonim**

- **Severity:** Sedang · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/ProductController.java:199`
- **Verifikasi:** terkonfirmasi — POST /api/products falls to the permitAll at L74 because '/api/products/{productId}' does not match the base path. The controller decodes and writes every image (L198-217) before createProduct calls getCurrentUser (L224). Files are rolled back afterwards, but the CPU, memory and I/O cost is already spent, and the request is capped at 10MB.

**Bukti:**

```
SecurityConfig L74: `.requestMatchers("/api/products/**").permitAll()`
ProductController L198-199: `for (MultipartFile image : images) { Map<String, String> uploadResult = imageUploadService.uploadAndCompressImage(`
L224: `ProductDTO createdProduct = productService.createProduct(productCreateDTO);` (getCurrentUser baru dicek di sini)
```

**Dampak:** Penyerang anonim bisa memaksa server men-decode dan me-resize beberapa gambar per request (hingga 10MB, tanpa batas dimensi piksel karena Thumbnailator men-decode gambar penuh) dan menulis file ke disk sebelum ditolak. Ini membuka DoS CPU/memori dan disk I/O tanpa perlu login.

**Saran perbaikan:** Batasi `POST /api/products` hanya untuk role SELLER di SecurityConfig (SEC-21). Di controller, lakukan cek user dan kepemilikan toko (`productService.assertCanCreate(dto.getIdToko())`) SEBELUM upload. Di `ImageUploadService`, baca dimensi via `ImageReader` (`reader.getWidth(0)`/`getHeight(0)`) tanpa decode penuh dan tolak jika lebih dari 5000 px. Batasi jumlah file per request (maksimal 5) dan pasang rate limit.

### SEC-31

**Siapa pun bisa membuat review untuk produk mana pun tanpa pernah membeli dan tanpa batas jumlah; request anonim menimbulkan ClassCastException**

- **Severity:** Sedang (awal: Rendah) · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:39`
- **Verifikasi:** terkonfirmasi — ReviewService L33-51 is as quoted. It casts the principal and saves without checking for a purchase or an existing review; `existsByUserAndProduct` exists in ReviewRepository but is never called, and the controller has no @Valid. `/api/reviews/**` is permitAll, so an anonymous principal ("anonymousUser" String) causes a ClassCastException, which GlobalExceptionHandler.handleRuntimeException returns as 400 with the internal class name in `message`. Raised to medium because any logged-in account can post unlimited reviews, and the frontend averages them into the displayed product rating.

**Bukti:**

```
L35: `return (UserEntity) auth.getPrincipal();`
L38-40: `public void createReviewByProduct(Integer productId, ReviewDTO dto) { UserEntity user = getCurrentUser(); ProductEntity product = productRepository.findById(productId).orElseThrow();`
```

**Dampak:** Review palsu dan berulang bisa dibuat untuk menaikkan atau menjatuhkan rating. Request anonim (permitAll) menghasilkan ClassCastException dengan nama kelas internal yang bocor ke respons (SEC-24).

**Saran perbaikan:** Wajibkan autentikasi untuk POST review. Pastikan user punya pesanan DELIVERED berisi produk itu (`orderRepository.existsDeliveredByUserAndProduct(...)`) dan tambahkan unique constraint `(user_id, product_id)`. Ganti cast dengan `userService.getCurrentUser()` dan tambahkan `@Valid @RequestBody`.

### SEC-16

**Enumerasi user lewat pesan error di register dan forget_password**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:210`
- **Verifikasi:** terkonfirmasi — register says 'Email ... sudah terdaftar' (L210) and 'Nomor telepon ... sudah terdaftar' (L224). forget_password returns 'User not found' through e.getMessage() (AuthController L292). Login itself uses the generic 'Email/Password salah'.

**Bukti:**

```
AuthService L210: `throw new IllegalArgumentException("Email " + request.getEmail() + " sudah terdaftar");`
AuthService L224: `"Nomor telepon " + request.getPhoneNumber() + " sudah terdaftar"`
UserService L295: `.orElseThrow(() -> new RuntimeException("User not found"));` -> AuthController L292: `Map.of("status", "error", "message", e.getMessage())`
```

**Dampak:** Penyerang bisa mengecek apakah sebuah email atau nomor HP terdaftar di NusaCart. Daftar ini memudahkan serangan terarah, misalnya SEC-01 atau credential stuffing.

**Saran perbaikan:** Untuk forget_password, selalu kembalikan 200 dengan pesan `"Jika akun terdaftar, kode verifikasi telah dikirim"`. Untuk register, gunakan pesan generik atau kirim notifikasi ke pemilik email/nomor yang sudah terdaftar, dan kombinasikan dengan rate limit (SEC-14).

### SEC-19

**Logout gagal membersihkan cookie dan tidak mencabut refresh token saat access token sudah kedaluwarsa**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:183`
- **Verifikasi:** terkonfirmasi — The backend behaves as described: without an access cookie, logout() throws AuthenticationCredentialsNotFoundException (401) before clearTokenCookies runs. Lowered to low because the shipped frontend's axios interceptor (api.js) handles a 401 on /api/auth/logout by calling /refresh and retrying, which then clears the cookies and deletes the refresh token.

**Bukti:**

```
L183: `Map<String, String> logoutResponse = authService.logout();`
L186: `clearTokenCookies(response);`
AuthService L134-136: `if (authentication == null || ...) { throw new AuthenticationCredentialsNotFoundException("User sedang tidak login");`
```

**Dampak:** Cookie `access_token` habis setelah 15 menit. Setelah itu `/api/auth/logout` melempar 401 sebelum `clearTokenCookies` sempat dipanggil. Cookie `refresh_token` (7 hari) tetap ada di browser dan di DB, sehingga di komputer bersama sesi bisa diperbarui lagi lewat /api/auth/refresh oleh orang berikutnya.

**Saran perbaikan:** Buat logout idempoten dan tidak bergantung pada access token: `String rt = getTokenFromCookie(request, "refresh_token"); try { if (rt != null) refreshTokenRepository.findByToken(rt).ifPresent(t -> { t.getUser().setLogin(false); refreshTokenRepository.delete(t); }); } finally { clearTokenCookies(response); }`. Selalu kembalikan 200.

### SEC-24

**Pesan exception internal dikembalikan ke klien**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/exception/GlobalExceptionHandler.java:128`
- **Verifikasi:** terkonfirmasi — handleRuntimeException (L123-130) returns ex.getMessage() with status 400, and ProductController L245-247 and ImageUploadService L110 echo e.getMessage(). Lowered to low because this is information disclosure only, such as class names from a ClassCastException or constraint text.

**Bukti:**

```
L123-128: `@ExceptionHandler(RuntimeException.class) public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException ex) { ... response.put("message", ex.getMessage());`
ProductController L245-247: `"message", e.getMessage()`; ImageUploadService L110: `response.put("message", e.getMessage());`
```

**Dampak:** Semua RuntimeException, termasuk DataIntegrityViolationException (nama constraint/SQL), ClassCastException (nama kelas internal, misalnya saat anonim memanggil ReviewService/CartService), dan NoSuchElementException, dikembalikan apa adanya ke klien dengan status 400. Detail internal ini memudahkan reconnaissance, dan error server tersamarkan sebagai error klien.

**Saran perbaikan:** Buat `BusinessException extends RuntimeException` untuk pesan yang aman ditampilkan, dan tangani secara terpisah (400). Untuk `RuntimeException` lain: `log.error("[{}] {}", errorId, ex.getMessage(), ex); return 500 {"message":"Terjadi kesalahan pada server","errorId":errorId}`. Hapus `e.getMessage()` dari respons di controller dan service.

### SEC-25

**JSON error disusun dengan konkatenasi string (injeksi JSON), dan token tidak valid memblokir endpoint publik**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/security/JwtAuthenticationEntryPoint.java:25`
- **Verifikasi:** terkonfirmasi — The entry point (L25-27) builds JSON by string concatenation from the path, and the filter writes e.getMessage() then sets the content type. isPublicEndpoint only skips /api/auth, /error, /favicon.ico and /api/public, so a malformed or invalid token returns 401 even on /api/products and /uploads.

**Bukti:**

```
L25-27: `response.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"" + authException.getMessage() + "\",\"path\":\"" + request.getServletPath() + "\"}");`
JwtAuthenticationFilter L138-139: `response.getWriter().write(...e.getMessage()...); response.setContentType("application/json");` (content type di-set setelah write)
```

**Dampak:** Path yang mengandung tanda kutip merusak atau menyisipkan field JSON di respons. Selain itu filter mengembalikan 401 dan menghentikan chain untuk token apa pun yang rusak, bahkan di endpoint permitAll seperti /api/products atau /uploads/**. Akibatnya halaman publik gagal dimuat bagi user yang punya cookie usang.

**Saran perbaikan:** Serialisasi dengan `new ObjectMapper().writeValue(response.getWriter(), Map.of("error","Unauthorized","message","Autentikasi diperlukan"))` dan set content type sebelum menulis. Di filter, untuk token tidak valid cukup `SecurityContextHolder.clearContext()` lalu lanjutkan `filterChain.doFilter`, biarkan aturan otorisasi yang menentukan 401.

### SEC-26

**Validasi upload bergantung pada Content-Type dan ekstensi dari klien**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:67`
- **Verifikasi:** terkonfirmasi — Validation uses only the client Content-Type (L66-67), and the file extension is taken from the client filename (L155). The re-encode by Thumbnails.toFile is the only real barrier, and library exception messages are returned to the client. Low is appropriate.

**Bukti:**

```
L66-67: `String contentType = imageFile.getContentType(); if (contentType == null || !contentType.startsWith("image/")) {`
L155: `return fileName.substring(fileName.lastIndexOf("."));`
```

**Dampak:** Content-Type dan ekstensi sepenuhnya dikontrol klien. Saat ini risikonya tertahan karena Thumbnailator 0.4.20 me-re-encode gambar dan menolak ekstensi non-gambar. Saya sudah mengujinya: `.html`/`.svg`/`.jsp` menghasilkan `UnsupportedFormatException: No suitable ImageWriter found`. Jadi stored XSS lewat upload tidak terbukti, tetapi pertahanannya hanya bergantung pada perilaku library, dan pesan error library ikut bocor ke klien.

**Saran perbaikan:** Gunakan whitelist ekstensi `Set.of("jpg","jpeg","png","webp")` dengan pengecekan lowercase. Tentukan format dari hasil decode (`ImageIO.getImageReaders(iis).next().getFormatName()`), paksa `.outputFormat("jpg")`, dan biarkan server yang memberi ekstensi. Tambahkan header `X-Content-Type-Options: nosniff` untuk `/uploads/**`.

### SEC-27

**Logging DEBUG dan show-sql aktif di konfigurasi utama; nilai cookie dan PII masuk log**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/resources/application.properties:22`
- **Verifikasi:** terkonfirmasi — show-sql=true and DEBUG for JwtAuthenticationFilter and AuthService are confirmed (L8, L22-23). The filter logs the email on every authenticated request at INFO level. Overstated parts: the 20-character cookie prefix is just the JWT header, and UserService L264 logs only if someone enables DEBUG for it.

**Bukti:**

```
L8: `spring.jpa.show-sql=true`
L22-23: `logging.level.com.TryCatch.NusaCart.security.JwtAuthenticationFilter=DEBUG` / `logging.level.com.TryCatch.NusaCart.service.AuthService=DEBUG`
JwtAuthenticationFilter L64: `log.debug("Cookie: {} = {}", cookie.getName(), ... cookie.getValue().substring(0, 20) ...`
UserService L264: `log.debug("Request body: {}", requestBody);` (berisi OTP)
```

**Dampak:** Setiap request mencatat prefix nilai cookie, email, dan nomor HP (AuthService L203). Siapa pun yang menyalakan DEBUG untuk UserService akan membuat OTP dan isi pesan WA tercatat di log. SQL juga dicetak ke stdout. Akibatnya log menjadi sumber kebocoran data.

**Saran perbaikan:** Pindahkan ke `application-dev.properties`. Di produksi gunakan `logging.level.root=INFO` dan `spring.jpa.show-sql=false`. Hapus log nilai cookie dan request body WA, dan masking PII di log (`maskPhone(...)`).

### SEC-28

**CSRF dinonaktifkan padahal autentikasi berbasis cookie, dan origin CORS di-hardcode ke localhost**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:46`
- **Verifikasi:** terkonfirmasi — CSRF is disabled (L46) and the CORS origin is hardcoded to http://localhost:5173 with credentials (L90, L93). The cookies use SameSite=Strict, which mitigates most cross-site requests, so low is correct.

**Bukti:**

```
L46: `.csrf(csrf -> csrf.disable())`
L90: `configuration.setAllowedOrigins(Arrays.asList("http://localhost:5173")); // URL frontend Anda`
L93: `configuration.setAllowCredentials(true);`
```

**Dampak:** Perlindungan CSRF hanya bergantung pada atribut `SameSite=Strict` (AuthController L231/L240). Atribut ini tidak melindungi dari serangan dari subdomain di situs yang sama atau browser lama, dan endpoint multipart (upload, create product) bisa disubmit lewat form HTML. Origin CORS hanya untuk dev, sehingga deploy ke produksi menuntut perubahan kode dan berisiko diganti `*`.

**Saran perbaikan:** Aktifkan CSRF: `.csrf(c -> c.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()).csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))`, dengan frontend mengirim header `X-XSRF-TOKEN` (axios mendukung `xsrfCookieName`). Minimal, verifikasi header `Origin`. Ambil origin CORS dari property: `@Value("${app.cors.allowed-origins}") List<String> origins`.

### SEC-29

**Kebijakan password bisa dilewati di verify-profile-otp karena DTO bersarang tidak divalidasi (tanpa @Valid)**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/dto/ProfileOTPVerifyDTO.java:16`
- **Verifikasi:** terkonfirmasi — ProfileOTPVerifyDTO L15-16 has @NotNull without @Valid, so UserUpdateDTO constraints (@Size(min=8), @Email, @NotBlank) are not cascaded. verifyProfileOTP encodes newPassword at L975 after checking only the current password.

**Bukti:**

```
L15-16: `@NotNull(message = "Update data is required") private UserUpdateDTO updateData;`
UserService L975: `user.setPassword(passwordEncoder.encode(updateData.getNewPassword()));`
```

**Dampak:** Tanpa `@Valid` cascade, constraint `@Size(min = 8)` pada `newPassword` dan `@Email`/`@NotBlank` pada email di `UserUpdateDTO` tidak dijalankan. Password 1 karakter atau email tidak valid/null tetap diterima. Kebijakan password secara umum juga hanya mensyaratkan minimal 8 karakter, tanpa batas atas 72 byte (BCrypt memotong sisanya).

**Saran perbaikan:** Tambahkan `@Valid @NotNull private UserUpdateDTO updateData;`. Di semua DTO password gunakan `@Size(min = 8, max = 72)` dan aturan kompleksitas minimal (huruf + angka). Opsional: tolak password yang pernah bocor (k-anonymity HIBP).

### SEC-30

**Produk bisa dimasukkan ke kategori milik toko lain (kategori tidak divalidasi terhadap toko)**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:331`
- **Verifikasi:** terkonfirmasi — createProduct (L330-332) and updateProduct (L419-421) load the category by ID without checking category.getToko() against the product's toko, although CategoryEntity has a non-null toko relation.

**Bukti:**

```
L330-332: `if (productCreateDTO.getIdCategory() != null) { category = categoryRepository.findByIdCategory(productCreateDTO.getIdCategory())`
L419-421: `CategoryEntity category = categoryRepository.findByIdCategory(productUpdateDTO.getIdCategory()) ... existingProduct.setCategory(category);`
```

**Dampak:** Seller bisa memasukkan produknya ke kategori toko pesaing, sehingga produk itu muncul di listing kategori toko lain (GET /api/products/category/{id}). Ini membuka peluang spam atau sabotase etalase.

**Saran perbaikan:** Setelah mengambil kategori: `if (!category.getToko().getIdToko().equals(toko.getIdToko())) throw new AccessDeniedException("Kategori bukan milik toko ini");`. Terapkan di create dan update.

### SEC-32

**@PreAuthorize tidak berlaku karena @EnableMethodSecurity tidak diaktifkan**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/SalesAnalyticsController.java:31`
- **Verifikasi:** terkonfirmasi — There is no @EnableMethodSecurity or @EnableGlobalMethodSecurity anywhere (SecurityConfig only has @EnableWebSecurity, and NusaCartApplication has nothing either), so the @PreAuthorize at L31/61/84 does nothing. The impact is contained because SalesAnalyticsService only uses `getSellerToko(currentUser)`, so a non-seller just gets a 'no store' error. Low is the right severity.

**Bukti:**

```
L31: `@PreAuthorize("hasRole('SELLER')")` (juga L61, L84); tidak ada `@EnableMethodSecurity` di proyek (SecurityConfig hanya `@EnableWebSecurity`)
```

**Dampak:** Anotasi ini diabaikan dan memberi rasa aman palsu. Saat ini dampaknya tertahan karena service hanya mengambil toko milik user (`getSellerToko`), tetapi pola yang sama bisa disalin ke endpoint lain yang tidak punya pengecekan di service.

**Saran perbaikan:** Tambahkan `@EnableMethodSecurity` di `SecurityConfig` dan gunakan `@PreAuthorize` secara konsisten untuk operasi khusus SELLER atau ADMIN.

### SEC-33

**Refresh token disimpan plaintext tanpa deteksi reuse; state OTP disimpan di memori tanpa pembersihan**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/security/JwtUtil.java:90`
- **Verifikasi:** terkonfirmasi — JwtUtil L90 stores the raw JWT and looks it up with findByToken in plaintext. AuthService.refreshToken deletes the old token when rotating, but reusing a rotated token only returns false and does not revoke the user's other tokens. `deleteByExpiredAtBefore` is never called, and there is no @Scheduled/@EnableScheduling. The pendingRegistrations entries (holding a UserEntity with a BCrypt hash) have no cleanup apart from removal on access or send failure.

**Bukti:**

```
JwtUtil L90: `refreshTokenEntity.setToken(token);`
UserService L57-58: `private final Map<String, VerificationData> pendingPasswordChanges = new ConcurrentHashMap<>(); private final Map<String, RegistrationVerificationData> pendingRegistrations = new ConcurrentHashMap<>();`
RefreshTokenRepository L21: `void deleteByExpiredAtBefore(LocalDateTime date);` (tidak pernah dipanggil)
```

**Dampak:** Jika DB bocor, refresh token langsung bisa dipakai. Pemakaian ulang token yang sudah dirotasi tidak terdeteksi sehingga keluarga token tidak dicabut. Map OTP tidak pernah dibersihkan kecuali diakses, sehingga spam /register (setiap entri menyimpan UserEntity beserta hash BCrypt) membuat memori terus naik. State juga hilang saat restart dan tidak bekerja jika aplikasi berjalan lebih dari satu instance.

**Saran perbaikan:** Simpan `sha256(token)` dan cari berdasarkan hash. Jika token yang sudah dirotasi dipakai lagi, hapus semua token user tersebut. Pindahkan state OTP ke Redis dengan TTL atau ke tabel dengan `expires_at`, lalu tambahkan `@EnableScheduling` + `@Scheduled(fixedRate = 3600000) void cleanup(){ refreshTokenRepository.deleteByExpiredAtBefore(LocalDateTime.now()); }`.

### SEC-34

**URL gambar arbitrer dari klien disimpan untuk toko dan produk (bisa URL eksternal atau path traversal)**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:299`
- **Verifikasi:** terkonfirmasi — AuthService L299, TokoService L171/L229 and ProductController L295 store client-supplied URLs unvalidated. The frontend (TokoPage, SearchPage, CartPage) renders URLs starting with 'http' directly in <img>, so external tracking pixels work. Product URLs from existingImageUrls later reach ProductService.updateProduct (L406) and deleteProduct (L458) → deleteImage → Paths.get(baseUploadDir, relative) without normalization, a second path for traversal/IDOR. The store URL is not deleted server-side; it is only passed as the client-supplied oldImageUrl.

**Bukti:**

```
AuthService L299: `toko.setProfilePictureToko(request.getProfilePictureTokoURL());`
TokoService L228-229: `if (tokoUpdateDTO.getProfilePictureToko() != null) { toko.setProfilePictureToko(tokoUpdateDTO.getProfilePictureToko());`
ProductController L295-296: `allImageUrls.addAll(productUpdateDTO.getExistingImageUrls());`
```

**Dampak:** Seller bisa memasang URL eksternal, misalnya pixel pelacak untuk mencatat IP pengunjung atau konten tidak pantas, atau memakai URL gambar milik toko lain. String yang sama nantinya dikirim ke `deleteImage`, sehingga menjadi jalur kedua untuk path traversal dan IDOR (SEC-07).

**Saran perbaikan:** Terima hanya URL yang dihasilkan endpoint upload dan dimiliki user: `if (!url.matches("^/uploads/(products|stores|profiles)/[0-9a-f-]{36}\\.(jpg|jpeg|png|webp)$")) throw new IllegalArgumentException(...)`, ditambah cek kepemilikan di tabel upload.

### SEC-35

**Kuantitas keranjang tidak divalidasi (null, nol, atau negatif)**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:86`
- **Verifikasi:** terkonfirmasi — CartController L26 has no @Valid, CartCreateDTO has no constraints, and CartService.addToCart L86/L92 accepts negative or zero quantities with no stock or isActive check (updateCartItemQuantity does validate quantity >= 1, which shows the inconsistency). One small inaccuracy: a null quantity causes an NPE or DataIntegrityViolation, but GlobalExceptionHandler turns RuntimeException into 400, not 500. Checkout (OrderService L51-64) uses quantities sent by the client, so the link to SEC-12 holds.

**Bukti:**

```
L86: `existingItem.setQuantity(existingItem.getQuantity() + dto.getQuantity());`
L92: `newItem.setQuantity(dto.getQuantity());`
CartController L26: `public void addToCart(@RequestBody CartCreateDTO dto) {` (tanpa @Valid; CartCreateDTO tanpa constraint)
```

**Dampak:** Kuantitas negatif atau nol bisa masuk ke keranjang, lalu terbawa ke checkout dan memicu SEC-12. Nilai null menyebabkan NPE (500). Stok dan status aktif produk juga tidak dicek.

**Saran perbaikan:** Di `CartCreateDTO`: `@NotNull private Integer productId; @NotNull @Min(1) @Max(999) private Integer quantity;`. Tambahkan `@Valid` di controller, lalu cek `product.getIsActive()` dan `quantity <= product.getStock()` di service.

**Catatan auditor SEC:**

Cakupan: semua file di config/, security/, AuthController, UserController, ImageUploadController, SellerController, AuthService, UserService, ImageUploadService, UserEntity, RefreshTokenEntity, GlobalExceptionHandler, DTO User*/Profile*/ForgetPassword/ChangePassword, plus SEMUA controller (Address, Cart, Category, Chat, Discount, GeneralCategory, Order, Payment, PaymentMethod, Product, Review, SalesAnalytics, Seller, Toko, Tracking, User, Wishlist) beserta service terkait.

Verifikasi tambahan di scratchpad (/tmp/claude-0/s/811103142365/scratchpad/):
- Saya mengecek dengan Spring PathPatternParser 6.1.18 bahwa "/api/discounts/**" cocok dengan "/api/discounts", "/api/products/**" cocok dengan "/api/products", dan "/api/toko/{idToko}" cocok dengan "/api/toko/my-stores". Jadi aturan permitAll memang berlaku untuk POST dan untuk path "my-*" (dasar SEC-04/SEC-21/SEC-23).
- Saya mengecek bahwa Thumbnailator 0.4.20 menolak penulisan file .html/.svg/.jsp (UnsupportedFormatException). Karena itu stored XSS lewat upload tidak dilaporkan sebagai temuan tinggi (SEC-26).

Yang sudah dicek dan aman / bukan temuan:
- Mass assignment role/isVerified: tidak ditemukan. UserEntity tidak di-bind langsung dari request. Register mengatur USER dan isVerified=false di server, dan UserBasicDTO hanya dipakai untuk output.
- Tidak ada controller yang mengembalikan UserEntity, sehingga hash password tidak terserialisasi.
- Tidak ada native query atau JPQL hasil konkatenasi input user. @Query di ProductRepository memakai literal string dan named parameter. sortBy di-whitelist (ProductService.createPageableWithSort).
- Address (findByAddressIdAndUser), Wishlist, Chat (senderId dari principal), Category/Toko/Product update/delete (cek seller pemilik), Order placeOrder (cek pemilik alamat), dan getOrders sudah memeriksa kepemilikan dengan benar.
- Login memakai pesan generik "Email/Password salah". BCrypt cost 12. jjwt 0.11.5 dengan parserBuilder+key menolak alg=none.
- OTP tidak dikembalikan di respons HTTP. log.debug yang memuat OTP (UserService L264) tidak aktif karena level UserService masih INFO (lihat SEC-27).
- Swagger (springdoc 2.1.0) tidak ada di permitAll, jadi butuh login.

Prioritas perbaikan: rotasi semua secret (SEC-02/03/06), lalu perbaiki alur reset password dan OTP (SEC-01/08/13), tutup endpoint anonim berbahaya (SEC-04/05/21), lalu perbaiki path traversal (SEC-07) dan logika status order/pembayaran (SEC-10/11/12).

---

## BE — Logika bisnis, integritas data & performa backend

56 temuan terverifikasi: 2 kritis, 8 tinggi, 21 sedang, 25 rendah.

| ID | Severity | Jenis | Judul | Lokasi |
|---|---|---|---|---|
| [BE-01](#be-01) | Kritis | bug | Pembeli bisa mengubah sendiri status pembayaran menjadi PAID dan status order menjadi DELIVERED | `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:47` |
| [BE-02](#be-02) | Kritis | bug | Quantity negatif/nol di order tidak divalidasi: stok bertambah dan total tagihan berkurang | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:54` |
| [BE-03](#be-03) | Tinggi | bug | Order langsung berstatus PAID saat dibuat tanpa ada pembayaran | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:48` |
| [BE-04](#be-04) | Tinggi | bug | Race condition stok (oversell / lost update) saat checkout bersamaan | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:58` |
| [BE-05](#be-05) | Tinggi | bug | Endpoint /api/discounts/use/{code} mengurangi kuota promo tanpa order dan bisa dipanggil berulang | `backend/src/main/java/com/TryCatch/NusaCart/service/DiscountService.java:85` |
| [BE-07](#be-07) | Tinggi | bug | Pembatalan order tidak mengembalikan stok/kuota promo, dan transisi status tidak dibatasi | `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:52` |
| [BE-09](#be-09) | Tinggi | bug | Analitik seller menghitung item dan total milik toko lain pada order multi-toko | `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:203` |
| [BE-11](#be-11) | Tinggi | bug | Hapus produk berupa hard delete: gagal karena FK pada produk yang sudah dipesan, tetapi file gambar sudah terhapus | `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:458` |
| [BE-12](#be-12) | Tinggi | bug | Membuat promo dengan kode yang sudah ada diam-diam menimpa promo lama | `backend/src/main/java/com/TryCatch/NusaCart/service/DiscountService.java:34` |
| [BE-13](#be-13) | Tinggi | bug | Review tidak memverifikasi pembelian dan tidak mencegah review ganda | `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:38` |
| [BE-06](#be-06) | Sedang | bug | Aturan promo belum lengkap: tanpa batas per-user, minimal belanja, cakupan toko, dan pengurangan kuota tidak atomik | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:74` |
| [BE-08](#be-08) | Sedang | bug | Query analitik JOIN o.items tanpa DISTINCT sehingga order dan revenue terhitung ganda | `backend/src/main/java/com/TryCatch/NusaCart/repository/OrderRepository.java:26` |
| [BE-10](#be-10) | Sedang | bug | Validasi ProductCreateDTO/ProductUpdateDTO dilewati pada endpoint multipart (harga/stok negatif bisa tersimpan) | `backend/src/main/java/com/TryCatch/NusaCart/controller/ProductController.java:178` |
| [BE-14](#be-14) | Sedang | contract | OrderItem.price menyimpan subtotal baris, tetapi diekspos sebagai harga satuan sehingga harga di riwayat pesanan salah | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:64` |
| [BE-15](#be-15) | Sedang | contract | Field boolean `isUtama` diserialisasi Jackson sebagai `utama`, sehingga input `isUtama` dari frontend diabaikan | `backend/src/main/java/com/TryCatch/NusaCart/dto/AddressDTO.java:41` |
| [BE-16](#be-16) | Sedang | bug | Seller tidak bisa memproses order tokonya, dan order multi-toko hanya punya satu status | `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:73` |
| [BE-17](#be-17) | Sedang | bug | Aturan satu toko per seller tidak ditegakkan, padahal analitik hanya membaca toko pertama | `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:301` |
| [BE-18](#be-18) | Sedang | bug | Produk nonaktif (isActive=false) masih bisa dicari, dimasukkan ke keranjang, dan dipesan | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:52` |
| [BE-19](#be-19) | Sedang | bug | addToCart tidak memvalidasi quantity, stok, dan status produk | `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:86` |
| [BE-20](#be-20) | Sedang | bug | Cart dan cart item bisa terduplikasi (tanpa unique constraint dan tanpa transaksi), sehingga keranjang user bisa rusak | `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:73` |
| [BE-21](#be-21) | Sedang | bug | Order tidak menyimpan snapshot alamat dan diskon; data historis berubah saat alamat/promo diedit | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:115` |
| [BE-22](#be-22) | Sedang | bug | Hapus alamat tanpa transaksi; gagal FK bisa menyisakan dua alamat utama | `backend/src/main/java/com/TryCatch/NusaCart/service/AddressService.java:97` |
| [BE-23](#be-23) | Sedang | bug | Produk bisa diberi kategori milik toko lain | `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:331` |
| [BE-24](#be-24) | Sedang | bug | Hapus kategori/toko berupa hard delete tanpa menangani relasi (error FK dikembalikan sebagai SQL mentah) | `backend/src/main/java/com/TryCatch/NusaCart/service/CategoryService.java:253` |
| [BE-25](#be-25) | Sedang | contract | placeOrder tidak mengembalikan ID order yang dibuat | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:101` |
| [BE-26](#be-26) | Sedang | bug | Ringkasan status (pending/completed/cancelled) mengabaikan rentang tanggal dan menghitung per item | `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:70` |
| [BE-28](#be-28) | Sedang | performance | Endpoint analitik memuat seluruh order periode ke memori 4 kali dengan N+1 | `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:152` |
| [BE-29](#be-29) | Sedang | performance | N+1: query SUM 'terjual' dijalankan per produk di setiap listing, ditambah relasi EAGER | `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:69` |
| [BE-33](#be-33) | Sedang | contract | Penanganan error tidak konsisten: semua RuntimeException menjadi 400 dengan pesan internal, NotFound di Payment menjadi 500 | `backend/src/main/java/com/TryCatch/NusaCart/exception/GlobalExceptionHandler.java:123` |
| [BE-35](#be-35) | Sedang | bug | Timestamp chat dan report hanya 'HH:mm' tanpa tanggal, dan riwayat chat tidak diurutkan | `backend/src/main/java/com/TryCatch/NusaCart/service/ChatService.java:29` |
| [BE-36](#be-36) | Sedang | bug | Status tracking berupa teks bebas dan tidak disinkronkan dengan status order | `backend/src/main/java/com/TryCatch/NusaCart/service/TrackingService.java:30` |
| [BE-27](#be-27) | Rendah | bug | Perhitungan growthRate salah untuk periode 'today' atau 1 hari, dan batas periode tumpang tindih | `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:351` |
| [BE-30](#be-30) | Rendah | performance | Pagination dilakukan di memori (findAll lalu skip/limit) | `backend/src/main/java/com/TryCatch/NusaCart/service/TokoService.java:59` |
| [BE-31](#be-31) | Rendah | tech-debt | Nilai uang disimpan sebagai Double/double | `backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:26` |
| [BE-32](#be-32) | Rendah | tech-debt | Lombok @Data pada relasi JPA dua arah (Order↔OrderItem, Cart↔CartItem): risiko StackOverflowError | `backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:12` |
| [BE-34](#be-34) | Rendah | bug | Operasi multi-write tanpa @Transactional (alamat, cart, pemakaian promo) | `backend/src/main/java/com/TryCatch/NusaCart/service/AddressService.java:34` |
| [BE-37](#be-37) | Rendah | bug | Order kosong atau items null tidak ditolak, dan productId duplikat tidak digabung | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:51` |
| [BE-38](#be-38) | Rendah | bug | GET /api/cart crash (IndexOutOfBounds) bila ada produk tanpa gambar | `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:50` |
| [BE-39](#be-39) | Rendah | bug | Chat dan report tanpa validasi; respons report berupa string, bukan JSON | `backend/src/main/java/com/TryCatch/NusaCart/controller/ChatController.java:24` |
| [BE-40](#be-40) | Rendah | bug | Endpoint review tanpa @Valid, error tidak informatif, dan crash untuk request anonim | `backend/src/main/java/com/TryCatch/NusaCart/controller/ReviewController.java:28` |
| [BE-41](#be-41) | Rendah | tech-debt | Cek duplikat wishlist bergantung pada equals() @Data entity, dan status HTTP ditentukan dari teks pesan | `backend/src/main/java/com/TryCatch/NusaCart/service/WishlistService.java:111` |
| [BE-42](#be-42) | Rendah | contract | DiscountController tanpa @Valid, respons bersarang data.data, dan mengembalikan entity langsung | `backend/src/main/java/com/TryCatch/NusaCart/controller/DiscountController.java:30` |
| [BE-43](#be-43) | Rendah | bug | Hapus promo yang sudah dipakai order gagal karena FK | `backend/src/main/java/com/TryCatch/NusaCart/service/DiscountService.java:97` |
| [BE-44](#be-44) | Rendah | bug | Tanggal analitik dan order tanpa zona waktu eksplisit (WIB), dan parameter tanggal tidak divalidasi | `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:100` |
| [BE-46](#be-46) | Rendah | performance | Daftar tanpa batas: search, review, chat, dan riwayat order tanpa pagination/urutan, plus N+1 | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:109` |
| [BE-47](#be-47) | Rendah | tech-debt | Kode mati: PaymentEntity tidak pernah dipakai dan logika pembuatan toko terduplikasi | `backend/src/main/java/com/TryCatch/NusaCart/entity/PaymentEntity.java:13` |
| [BE-48](#be-48) | Rendah | tech-debt | Status order/pembayaran berupa String literal, bukan enum | `backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:39` |
| [BE-49](#be-49) | Rendah | tech-debt | Tipe ID order tidak konsisten (Long vs Integer) dan ada overload findById | `backend/src/main/java/com/TryCatch/NusaCart/repository/OrderRepository.java:20` |
| [BE-50](#be-50) | Rendah | bug | Update produk menghapus file gambar lama sebelum transaksi commit | `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:406` |
| [BE-51](#be-51) | Rendah | bug | Update produk tanpa gambar baru mengabaikan existingImageUrls (gambar tidak bisa dihapus saja) | `backend/src/main/java/com/TryCatch/NusaCart/controller/ProductController.java:327` |
| [BE-52](#be-52) | Rendah | tech-debt | @Builder tanpa @Builder.Default membuat initializer field diabaikan | `backend/src/main/java/com/TryCatch/NusaCart/entity/WishlistEntity.java:44` |
| [BE-53](#be-53) | Rendah | bug | Alamat pertama tidak otomatis menjadi alamat utama saat dibuat | `backend/src/main/java/com/TryCatch/NusaCart/service/AddressService.java:37` |
| [BE-54](#be-54) | Rendah | ux | [Fitur] Produk belum menyertakan agregat rating (rata-rata & jumlah ulasan) | `backend/src/main/java/com/TryCatch/NusaCart/dto/ProductDTO.java:35` |
| [BE-55](#be-55) | Rendah | ux | [Fitur] Ongkos kirim, kurir, dan resi belum dimodelkan di order | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:71` |
| [BE-56](#be-56) | Rendah | tech-debt | Keunikan hanya dicek di aplikasi tanpa constraint DB, dan skema dikelola ddl-auto=update | `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:280` |
| [BE-57](#be-57) | Rendah | bug | Tidak ada seed metode pembayaran, padahal checkout mewajibkan paymentMethodId aktif | `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:39` |

### BE-01

**Pembeli bisa mengubah sendiri status pembayaran menjadi PAID dan status order menjadi DELIVERED**

- **Severity:** Kritis · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:47`
- **Verifikasi:** terkonfirmasi — PaymentService.java:38-54 and :72-81 only check that the caller owns the order, then accept any valid status. /api/payments/** is open to the USER role, so a buyer can set PAID, CANCELLED or DELIVERED on their own order. Today every order is already PAID at creation (BE-03), so the payment part is less exploitable right now, but the design flaw is real.

**Bukti:**

```
.filter(o -> o.getUser().getUserId().equals(currentUserId)) ... order.setPaymentStatus(paymentStatus); if ("PAID".equals(paymentStatus)) { order.setOrderStatus("CONFIRMED"); ... (line 81) order.setOrderStatus(orderStatus);
```

**Dampak:** Endpoint PUT /api/payments/orders/{id}/payment-status dan /order-status hanya memeriksa bahwa pemanggil adalah PEMBELI pemilik order, lalu menerima status apa pun dari body. Pembeli bisa menandai order lunas tanpa membayar, atau langsung DELIVERED tanpa dikirim. Status pembayaran seharusnya ditentukan oleh payment gateway/admin, bukan oleh klien.

**Saran perbaikan:** Pisahkan wewenang per aktor dan per transisi. Pembeli hanya boleh membatalkan order yang masih PENDING. PAID hanya boleh di-set oleh webhook payment gateway (dengan verifikasi signature) atau admin. SHIPPED di-set oleh seller pemilik toko, DELIVERED dari konfirmasi pembeli atau kurir. Contoh: `if (actor == BUYER && !(target == CANCELLED && order.getPaymentStatus()==PENDING)) throw new AccessDeniedException("...");` lalu buat endpoint terpisah `POST /api/payments/webhook` yang memverifikasi signature sebelum memanggil `markPaid(orderId, gatewayRef, amount)` dan mencocokkan `amount == order.getTotal()`.

### BE-02

**Quantity negatif/nol di order tidak divalidasi: stok bertambah dan total tagihan berkurang**

- **Severity:** Kritis · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:54`
- **Verifikasi:** terkonfirmasi — OrderController.placeOrder has no @Valid and OrderItemDTO has no constraints. With qty=-5 the check `stock < -5` is false, stock grows by 5 and price*qty is negative, which lowers the total. qty=0 gives a free line, and qty=null causes an NPE during unboxing (returned as 400 by the RuntimeException handler).

**Bukti:**

```
if (product.getStock() < itemDto.getQuantity()) { ... product.setStock(product.getStock() - itemDto.getQuantity()); ... item.setPrice(product.getPrice() * itemDto.getQuantity());  // OrderItemDTO: private Integer quantity;  // OrderController:22 placeOrder(@RequestBody OrderCreateDTO dto)
```

**Dampak:** Dengan quantity = -5, cek `stok < -5` bernilai false sehingga lolos. Stok produk malah bertambah 5, dan harga baris menjadi negatif sehingga mengurangi total. Pembeli bisa menyisipkan item bernilai negatif untuk memotong tagihan item lain. Quantity 0 membuat baris gratis, dan quantity null menyebabkan NPE. Tidak ada @Valid di controller, dan OrderItemDTO tidak punya constraint sama sekali.

**Saran perbaikan:** Tambahkan validasi di DTO dan controller, plus guard di service. Contoh: `public class OrderItemDTO { @NotNull Integer productId; @NotNull @Min(1) @Max(999) Integer quantity; }`, `@NotEmpty @Valid List<OrderItemDTO> items; @NotNull Integer addressId; @NotNull Integer paymentMethodId;`, lalu `placeOrder(@Valid @RequestBody OrderCreateDTO dto)`. Di service tetap cek `if (qty == null || qty < 1) throw new IllegalArgumentException("Quantity tidak valid");`. Hapus field `address` yang ber-@NotBlank tapi tidak dipakai.

### BE-03

**Order langsung berstatus PAID saat dibuat tanpa ada pembayaran**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:48`
- **Verifikasi:** terkonfirmasi — OrderService.java:48 sets paymentStatus="PAID" and the OrderEntity default is also "PAID". There is no PENDING or expiry flow, and countSoldQuantityByProductId and the revenue queries filter on PAID.

**Bukti:**

```
order.setPaymentStatus("PAID");  // OrderEntity:39 private String paymentStatus = "PAID"; // PENDING, PAID, FAILED, CANCELLED
```

**Dampak:** Setiap checkout tercatat lunas. Metrik revenue di analitik dan angka 'terjual' (countSoldQuantityByProductId memfilter paymentStatus='PAID') ikut menghitung order yang tidak pernah dibayar. Tidak ada status PENDING, batas waktu bayar, atau pelepasan stok untuk order yang tidak dibayar, sehingga langkah pembayaran di frontend tidak berarti apa-apa.

**Saran perbaikan:** Buat order dengan `paymentStatus = PENDING` dan `expiresAt = now + 15 menit`, dengan default entity juga PENDING. Status hanya berubah ke PAID lewat callback gateway (lihat BE-01). Tambahkan job `@Scheduled(fixedDelay = 60000)` yang mencari order PENDING yang kedaluwarsa, mengubahnya menjadi CANCELLED/EXPIRED, lalu mengembalikan stok dan kuota promo.

### BE-04

**Race condition stok (oversell / lost update) saat checkout bersamaan**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:58`
- **Verifikasi:** terkonfirmasi — placeOrder reads with findById (no lock), checks the stock, then writes an absolute value. ProductEntity has no @Version and there is no conditional UPDATE, so two concurrent transactions can both pass the check and one decrement is lost.

**Bukti:**

```
ProductEntity product = productRepository.findById(itemDto.getProductId()).orElseThrow(); if (product.getStock() < itemDto.getQuantity()) {...} product.setStock(product.getStock() - itemDto.getQuantity());
```

**Dampak:** Stok dibaca, dicek, lalu ditulis sebagai nilai absolut tanpa lock dan tanpa @Version di ProductEntity. Dua transaksi bersamaan untuk stok terakhir sama-sama lolos cek dan menulis stok yang sama, sehingga satu pengurangan hilang dan barang terjual melebihi stok.

**Saran perbaikan:** Gunakan update atomik bersyarat: `@Modifying @Query("UPDATE ProductEntity p SET p.stock = p.stock - :qty WHERE p.productId = :id AND p.stock >= :qty AND p.isActive = true") int decrementStock(@Param("id") Integer id, @Param("qty") int qty);`, lalu `if (productRepository.decrementStock(id, qty) == 0) throw new IllegalStateException("Stok tidak cukup");`. Alternatifnya `@Lock(LockModeType.PESSIMISTIC_WRITE)` pada findById, atau tambahkan `@Version private Long version;` di ProductEntity dengan retry.

### BE-05

**Endpoint /api/discounts/use/{code} mengurangi kuota promo tanpa order dan bisa dipanggil berulang**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/DiscountService.java:85`
- **Verifikasi:** terkonfirmasi — DiscountService.usePromotion (line 85) decrements usageLimit without creating an order, and SecurityConfig permits /api/discounts/** to anonymous users. The frontend does not call /use, so double-decrement is only hypothetical. Worse: POST, PUT and DELETE /api/discounts are also open to anonymous users.

**Bukti:**

```
promo.setUsageLimit(promo.getUsageLimit() - 1); repo.save(promo); response.put("message", "Promo code is valid");  // DiscountController:62 @PostMapping("/use/{promoCode}")  // SecurityConfig: .requestMatchers("/api/discounts/**").permitAll()
```

**Dampak:** Endpoint yang seharusnya hanya 'cek kode' justru mengurangi kuota tanpa membuat order. Siapa pun, bahkan tanpa login, bisa memanggilnya berulang sampai kuota promo habis. Jika frontend memakainya sebelum checkout, kuota terpotong dua kali karena placeOrder juga mengurangi kuota di OrderService.java:84.

**Saran perbaikan:** Ubah menjadi validasi read-only tanpa side effect, misalnya `GET /api/discounts/{code}/validate?subtotal=...` yang mengembalikan `{valid, discountAmount}`. Pengurangan kuota hanya dilakukan di `placeOrder` dalam transaksi yang sama dengan pembuatan order. Hapus `usePromotion` atau batasi untuk admin/internal.

### BE-07

**Pembatalan order tidak mengembalikan stok/kuota promo, dan transisi status tidak dibatasi**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:52`
- **Verifikasi:** terkonfirmasi — PaymentService never restores stock or promo quota on CANCELLED/FAILED and has no transition map (any valid status can be set from any state). Cancelling through /order-status leaves paymentStatus=PAID, so the order still counts in revenue and in countSoldQuantityByProductId.

**Bukti:**

```
} else if ("FAILED".equals(paymentStatus) || "CANCELLED".equals(paymentStatus)) { order.setOrderStatus("CANCELLED"); } ... (line 81) order.setOrderStatus(orderStatus);
```

**Dampak:** Stok yang sudah dikurangi saat placeOrder hilang permanen ketika order dibatalkan, dan kuota promo juga tidak dikembalikan. Transisi ilegal diterima, misalnya CANCELLED→PAID→CONFIRMED atau DELIVERED→PROCESSING. Order yang di-CANCEL lewat /order-status tetap ber-paymentStatus PAID, sehingga tetap terhitung sebagai revenue dan 'terjual' (OrderRepository.java:57).

**Saran perbaikan:** Buat state machine berbasis enum, misalnya `Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(PENDING, Set.of(PAID, CANCELLED), PAID, Set.of(PROCESSING, CANCELLED), PROCESSING, Set.of(SHIPPED), SHIPPED, Set.of(DELIVERED));` dan tolak transisi di luar peta dengan 409/422. Di method `cancel(order)` dalam @Transactional: `order.getItems().forEach(i -> productRepository.incrementStock(i.getProduct().getProductId(), i.getQuantity()));`, kembalikan kuota promo, dan set paymentStatus menjadi REFUNDED/CANCELLED.

### BE-09

**Analitik seller menghitung item dan total milik toko lain pada order multi-toko**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:203`
- **Verifikasi:** terkonfirmasi — o.getItems() loads every item in the order (a non-fetch join does not filter the collection). buildTopProducts, buildCategorySales, daily, monthly and totalProductsSold therefore include other stores' products, and revenue uses o.getTotal() for the whole order (SalesAnalyticsService.java:157,185,203,266).

**Bukti:**

```
Map<ProductEntity, List<OrderItemEntity>> productSales = orders.stream().filter(o -> "PAID".equals(o.getPaymentStatus())).flatMap(o -> o.getItems().stream())...  // line 157: paidOrders.stream().mapToDouble(OrderEntity::getTotal).sum();
```

**Dampak:** buildTopProducts, buildCategorySales, totalProductsSold, dailySales, dan monthlySales memakai semua item order, termasuk produk toko lain. Revenue memakai `o.getTotal()`, yaitu total seluruh order setelah diskon global. Akibatnya 'Top Products' seller A bisa menampilkan produk toko B, dan revenue A ikut mencakup penjualan B.

**Saran perbaikan:** Filter item per toko sebelum agregasi: `.flatMap(o -> o.getItems().stream()).filter(i -> i.getProduct().getToko().getIdToko().equals(toko.getIdToko()))`. Revenue dihitung sebagai `sum(i.getPrice())` untuk item toko tersebut (dikurangi alokasi diskon proporsional jika diskon berlaku global). Lebih baik lagi, pindahkan agregasi ke SQL dengan `GROUP BY` (lihat BE-28).

### BE-11

**Hapus produk berupa hard delete: gagal karena FK pada produk yang sudah dipesan, tetapi file gambar sudah terhapus**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:458`
- **Verifikasi:** terkonfirmasi — deleteProduct deletes the files (line 458) before repository.delete. The FKs from order_items, cart_items, review and wishlist_products have no cascade, so the DELETE fails at commit. The controller turns that into a 400 with the SQL message, but the images are already gone.

**Bukti:**

```
for (String imageUrl : existingProduct.getImageUrls()) { imageUploadService.deleteImage(imageUrl); } ... productRepository.delete(existingProduct);
```

**Dampak:** Produk yang direferensikan order_items, cart_items, wishlist_products, atau review akan gagal dihapus dengan DataIntegrityViolationException (diteruskan sebagai 400 berisi pesan SQL). Masalahnya, file gambar dihapus sebelum delete DB, dan operasi file tidak ikut rollback, sehingga produk tetap ada dengan gambar rusak. Jika delete berhasil, riwayat pesanan pembeli kehilangan data produknya.

**Saran perbaikan:** Ganti dengan soft delete: `existingProduct.setIsActive(false); existingProduct.setDeletedAt(now());`, hapus cart item terkait, dan sembunyikan dari listing. Jika file tetap perlu dihapus, lakukan setelah commit: `TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){ public void afterCommit(){ urls.forEach(imageUploadService::deleteImage);} });`.

### BE-12

**Membuat promo dengan kode yang sudah ada diam-diam menimpa promo lama**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/DiscountService.java:34`
- **Verifikasi:** terkonfirmasi — promoCode is an assigned String @Id with no @Version, so SimpleJpaRepository.save sees isNew=false and calls merge. That overwrites the existing promo, and existsByPromoCode is never used. The endpoint is also permitAll, so anyone can do this without logging in.

**Bukti:**

```
DiscountEntity promo = DiscountEntity.builder().promoCode(dto.getPromoCode()) ... .usageLimit(dto.getUsageLimit()).build(); repo.save(promo);
```

**Dampak:** promoCode adalah @Id yang di-assign manual, sehingga `save()` melakukan merge, bukan insert. POST /api/discounts dengan kode yang sudah ada mereset persentase, kuota (termasuk kuota yang sudah habis), dan masa berlaku. Data diskon yang ditampilkan di order lama ikut berubah. `existsByPromoCode` sudah tersedia tetapi tidak dipakai.

**Saran perbaikan:** `String code = dto.getPromoCode().trim().toUpperCase(); if (repo.existsByPromoCode(code)) throw new ConflictException("Kode promo sudah ada");` dan petakan ke 409. Bisa juga implement `Persistable<String>` dengan `isNew()` atau gunakan `entityManager.persist()`.

### BE-13

**Review tidak memverifikasi pembelian dan tidak mencegah review ganda**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:38`
- **Verifikasi:** terkonfirmasi — createReviewByProduct has no purchase check and no existsByUserAndProduct check, and there is no unique constraint on review. Also, updateReview (PUT /api/reviews/{id}, permitAll) has no ownership check at all, so anyone, even anonymous, can edit any review.

**Bukti:**

```
public void createReviewByProduct(Integer productId, ReviewDTO dto) { UserEntity user = getCurrentUser(); ProductEntity product = productRepository.findById(productId).orElseThrow(); ReviewEntity review = ReviewEntity.builder()... reviewRepository.save(review);
```

**Dampak:** User mana pun yang login, termasuk yang belum pernah membeli atau seller pada produknya sendiri, bisa memberi review berkali-kali sehingga rating mudah dimanipulasi. `existsByUserAndProduct` (ReviewRepository:26) tidak dipakai, dan tidak ada unique constraint (user_id, product_id).

**Saran perbaikan:** Sebelum menyimpan: `if (!orderRepository.existsByUserAndItemsProductAndOrderStatus(user, product, "DELIVERED")) throw new BusinessException("Hanya pembeli yang pesanannya sudah diterima yang dapat mengulas"); if (reviewRepository.existsByUserAndProduct(user, product)) throw new ConflictException(...); if (product.getToko().getSeller().getUserId().equals(user.getUserId())) throw ...;`. Tambahkan `@Table(name="review", uniqueConstraints=@UniqueConstraint(columnNames={"user_id","product_id"}))`, atau idealnya kaitkan review ke order_item_id.

### BE-06

**Aturan promo belum lengkap: tanpa batas per-user, minimal belanja, cakupan toko, dan pengurangan kuota tidak atomik**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:74`
- **Verifikasi:** terkonfirmasi — DiscountEntity only has percentage, validUntil and usageLimit. There is no per-user limit, minimum purchase, cap or store scope. The quota is decremented with a lock-free read-modify-write (OrderService.java:84). Part of this is a feature gap, so medium is more fitting than high.

**Bukti:**

```
DiscountEntity discount = discountRepository.findByPromoCode(dto.getPromoCode()).filter(DiscountEntity::isValid)... double discountAmount = total * (discount.getDiscountPercentage() / 100.0); ... discount.setUsageLimit(discount.getUsageLimit() - 1);
```

**Dampak:** Satu user bisa memakai kode yang sama berulang kali sampai kuota global habis. Tidak ada minimal belanja, batas maksimal potongan, tanggal mulai, atau cakupan toko, sehingga diskon memotong seluruh order multi-toko dan tidak jelas toko mana yang menanggungnya. Kuota dikurangi dengan read-modify-write tanpa lock, jadi checkout bersamaan bisa melampaui usageLimit.

**Saran perbaikan:** Tambahkan kolom di DiscountEntity: `validFrom`, `minPurchase`, `maxDiscountAmount`, `perUserLimit`, `@ManyToOne TokoEntity toko` (null berarti promo platform). Buat tabel `discount_usage(user_id, promo_code, order_id)` dan cek `usageRepo.countByUserAndPromoCode(user, code) < perUserLimit`. Kurangi kuota secara atomik: `@Modifying @Query("UPDATE DiscountEntity d SET d.usageLimit = d.usageLimit - 1 WHERE d.promoCode = :c AND d.usageLimit > 0 AND d.validUntil > CURRENT_TIMESTAMP") int consume(String c);` lalu periksa hasilnya bernilai 1.

### BE-08

**Query analitik JOIN o.items tanpa DISTINCT sehingga order dan revenue terhitung ganda**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/repository/OrderRepository.java:26`
- **Verifikasi:** terkonfirmasi — Partly true. Hibernate 6.5.3 removes duplicate root entities in `SELECT o ... JOIN o.items` (the collection join sets UniqueSemantic.ALLOW, then EntityResult.addUnique), so the order list, totalOrders, distribution and avg in buildSummary are not inflated. The SQL aggregates do overcount per item row: SUM(o.total) in getSummary (totalRevenue/averageOrderValue) and in growth, and COUNT(o) in countOrdersByTokoAndStatus.

**Bukti:**

```
@Query("SELECT o FROM OrderEntity o JOIN o.items oi JOIN oi.product p WHERE p.toko = :toko AND o.createdAt BETWEEN :startDate AND :endDate")  // juga line 44: SELECT SUM(o.total) ... JOIN o.items oi ...; line 53: SELECT COUNT(o) ...
```

**Dampak:** Order yang berisi N item dari toko yang sama muncul N kali di list. Akibatnya totalOrders, distribusi status, dan averageOrderValue menggelembung, dan SUM(o.total) menjumlahkan total order yang sama N kali. Angka dashboard seller menjadi salah.

**Saran perbaikan:** Gunakan `SELECT DISTINCT o ...` atau `WHERE EXISTS (SELECT 1 FROM OrderItemEntity oi WHERE oi.order = o AND oi.product.toko = :toko)`, dan `COUNT(DISTINCT o)`. Untuk revenue per toko, jumlahkan baris item milik toko itu, bukan total order: `SELECT COALESCE(SUM(oi.price),0) FROM OrderItemEntity oi WHERE oi.product.toko = :toko AND oi.order.paymentStatus = 'PAID' AND oi.order.orderStatus <> 'CANCELLED' AND oi.order.createdAt BETWEEN :s AND :e`.

### BE-10

**Validasi ProductCreateDTO/ProductUpdateDTO dilewati pada endpoint multipart (harga/stok negatif bisa tersimpan)**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/ProductController.java:178`
- **Verifikasi:** terkonfirmasi — @Valid on a String @RequestParam does nothing, and the DTO is parsed manually with ObjectMapper and never validated. ProductService only checks ownership and ProductEntity has no bean-validation constraints, so negative price or stock and an empty name are saved. Only the store owner can do this to their own products, so medium.

**Bukti:**

```
@Valid @RequestParam("productData") String productDataJson, ... ProductCreateDTO productCreateDTO = objectMapper.readValue(productDataJson, ProductCreateDTO.class);  // line 264: ProductUpdateDTO productUpdateDTO = objectMapper.readValue(productDataJson, ProductUpdateDTO.class);
```

**Dampak:** @Valid pada String tidak memvalidasi apa pun, dan DTO di-parse manual sehingga @NotBlank, @NotNull, dan @Min(0) tidak pernah dijalankan. Akibatnya produk bisa dibuat atau diubah dengan harga negatif atau 0, stok negatif, atau nama kosong. Jika generalCategory atau price null, yang terjadi error SQL mentah dengan status 400.

**Saran perbaikan:** Gunakan part JSON yang tervalidasi: `@PostMapping(consumes = MULTIPART_FORM_DATA_VALUE) createProduct(@Valid @RequestPart("productData") ProductCreateDTO dto, @RequestPart("images") MultipartFile[] images)`, dengan frontend mengirim Blob ber-type application/json. Alternatifnya inject `jakarta.validation.Validator` lalu `var v = validator.validate(dto); if (!v.isEmpty()) throw new ConstraintViolationException(v);`. Ganti `@Min(0)` untuk harga menjadi `@DecimalMin(value="0", inclusive=false)`.

### BE-14

**OrderItem.price menyimpan subtotal baris, tetapi diekspos sebagai harga satuan sehingga harga di riwayat pesanan salah**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:64`
- **Verifikasi:** terkonfirmasi — OrderService.java:64 stores price*qty and getOrders exposes it as `price`. OrderHistoryPage.jsx:216/219 shows `qty x price` and `qty*price`, so the amounts are wrong whenever qty>1. It is a display and audit bug with no security impact, so medium.

**Bukti:**

```
item.setPrice(product.getPrice() * itemDto.getQuantity());  // getOrders: itemDto.setPrice(item.getPrice());
```

**Dampak:** Frontend OrderHistoryPage.jsx:216/219 menampilkan `{item.quantity} x {formatPrice(item.price)}` dan subtotal `item.quantity * item.price`. Produk Rp100.000 x2 tampil sebagai '2 x Rp200.000 = Rp400.000'. Harga satuan pada saat beli juga tidak tersimpan untuk audit.

**Saran perbaikan:** Pisahkan field di OrderItemEntity: `BigDecimal unitPrice` (snapshot harga saat beli) dan `BigDecimal subtotal = unitPrice * qty`. Ekspos keduanya di OrderItemResponseDTO (`unitPrice`, `subtotal`) dan sesuaikan frontend. Untuk data lama, migrasikan `unit_price = price / quantity`.

### BE-15

**Field boolean `isUtama` diserialisasi Jackson sebagai `utama`, sehingga input `isUtama` dari frontend diabaikan**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/dto/AddressDTO.java:41`
- **Verifikasi:** terkonfirmasi — `private boolean isUtama` with Lombok produces isUtama()/setUtama(), so Jackson uses the property name `utama`. The `isUtama` sent by AddressModal/AddressSelectionModal is ignored, and CheckoutPage.jsx:65 reads addr.isUtama (undefined). Side effect: editing the main address sets utama=false because a main address "already exists".

**Bukti:**

```
private boolean isUtama;  // Lombok @Data -> isUtama() / setUtama()
```

**Dampak:** Lombok membuat getter `isUtama()` dan setter `setUtama()`, sehingga nama properti JSON menjadi `utama`. Frontend mengirim `isUtama` (AddressModal.jsx:18, AddressSelectionModal.jsx:58) yang diabaikan diam-diam, jadi centang 'Jadikan alamat utama' saat tambah/ubah alamat tidak pernah berlaku. CheckoutPage.jsx:65 membaca `addr.isUtama` yang selalu undefined, sehingga alamat default selalu addresses[0], sementara AddressList.jsx memakai `address.utama`. Pola yang sama ada di UserBasicDTO.isVerified.

**Saran perbaikan:** Kunci nama properti: `@JsonProperty("isUtama") private boolean isUtama;` (juga di UserBasicDTO.isVerified), atau rename field menjadi `utama` dan seragamkan semua komponen frontend. Tambahkan test serialisasi DTO (`@JsonTest`).

### BE-16

**Seller tidak bisa memproses order tokonya, dan order multi-toko hanya punya satu status**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/PaymentService.java:73`
- **Verifikasi:** terkonfirmasi — PaymentService only lets the buying user through, there is no seller order endpoint, and OrderEntity has one orderStatus for orders spanning several stores. Small correction: OrderManager.jsx is a demo component (DemoPage) that lists the user's own orders, but the conclusion that there is no seller fulfilment flow still holds.

**Bukti:**

```
.filter(o -> o.getUser().getUserId().equals(currentUserId)) .orElseThrow(() -> new EntityNotFoundException("Order not found or access denied"));  // OrderEntity:41 private String orderStatus = "PROCESSING";
```

**Dampak:** Hanya pembeli yang lolos filter. Seller yang memanggil endpoint yang sama (OrderManager.jsx) selalu mendapat 'Order not found or access denied', jadi tidak ada alur fulfilment dari sisi seller. Satu OrderEntity bisa berisi item dari beberapa toko tetapi hanya punya satu orderStatus dan satu tracking, sehingga kondisi 'toko A sudah kirim, toko B belum' tidak bisa direpresentasikan.

**Saran perbaikan:** Saat checkout, pecah order per toko: tambahkan `@ManyToOne TokoEntity toko` di OrderEntity dan sebuah parent `CheckoutEntity`/`orderGroupId` untuk pembayaran gabungan. Buat endpoint seller `PUT /api/seller/orders/{id}/status` yang memvalidasi `order.getToko().getSeller().getUserId().equals(current.getUserId())` dan transisi yang diizinkan (lihat BE-07).

### BE-17

**Aturan satu toko per seller tidak ditegakkan, padahal analitik hanya membaca toko pertama**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:301`
- **Verifikasi:** terkonfirmasi — registerSeller (and TokoService.createToko via POST /api/toko) only checks that the store name and email are unique, not whether the user already owns a store. TokoEntity.seller is a @ManyToOne without unique, and SalesAnalyticsService.getSellerToko takes tokos.get(0) with no ordering.

**Bukti:**

```
if (tokoRepository.existsByNamaToko(request.getNamaToko())) {...} ... TokoEntity savedToko = tokoRepository.save(toko);  // SalesAnalyticsService:96 return tokos.get(0); // Assuming one seller has one store
```

**Dampak:** registerSeller hanya mengecek nama dan email toko, tidak mengecek apakah user sudah punya toko. Seller bisa membuat banyak toko, sementara analitik hanya mengambil `tokos.get(0)` tanpa urutan yang dijamin. Penjualan toko lain tidak pernah muncul, atau toko yang tampil bisa berganti-ganti.

**Saran perbaikan:** Tambahkan `if (!tokoRepository.findBySeller(user).isEmpty()) throw new ConflictException("Anda sudah memiliki toko");` dan constraint DB `@JoinColumn(name="id_seller", nullable=false, unique=true)` (atau @OneToOne). Jika multi-toko memang diinginkan, terima parameter `tokoId` di analitik dan validasi kepemilikannya.

### BE-18

**Produk nonaktif (isActive=false) masih bisa dicari, dimasukkan ke keranjang, dan dipesan**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:52`
- **Verifikasi:** terkonfirmasi — placeOrder (findById) and addToCart (findByProductId) never check isActive. /search, /category/{id} and /seller/{id} use findByProductNameContainingIgnoreCase, findByCategory and findBySellerUserId, none of which filter on isActive.

**Bukti:**

```
ProductEntity product = productRepository.findById(itemDto.getProductId()).orElseThrow();  // ProductService:282 productRepository.findByProductNameContainingIgnoreCase(productName)  // CartService:69 productRepository.findByProductId(dto.getProductId())
```

**Dampak:** placeOrder dan addToCart tidak memeriksa `isActive`. Endpoint publik /search, /category/{id}, dan /seller/{id} memakai query tanpa filter isActive. Produk yang di-unpublish seller tetap tampil dan bisa dibeli.

**Saran perbaikan:** Gunakan `productRepository.findByProductIdAndIsActiveTrue(id).orElseThrow(() -> new BusinessException("Produk tidak tersedia"))` di cart dan order. Ganti query listing publik dengan varian `...AndIsActiveTrue` atau `findProductsWithFilters(..., activeOnly=true, pageable)`. Untuk dashboard seller, buat endpoint terpisah yang menampilkan produk nonaktif.

### BE-19

**addToCart tidak memvalidasi quantity, stok, dan status produk**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:86`
- **Verifikasi:** terkonfirmasi — CartCreateDTO has no constraints and CartController has no @Valid. addToCart adds dto.getQuantity() as-is (null causes an NPE, and values <=0 or above stock are accepted). updateCartItemQuantity checks <1 but not stock. Also noted: removeCartItem has no ownership check (IDOR).

**Bukti:**

```
existingItem.setQuantity(existingItem.getQuantity() + dto.getQuantity()); ... newItem.setQuantity(dto.getQuantity());  // CartCreateDTO: private Integer quantity; (tanpa constraint)
```

**Dampak:** quantity null menyebabkan NPE (400 dengan pesan Java). Nilai ≤0 diterima dan bisa membuat qty item yang sudah ada menjadi nol atau negatif. Jumlah melebihi stok juga diterima, sehingga user baru melihat error saat checkout. updateCartItemQuantity (line 97-112) juga tidak memeriksa stok.

**Saran perbaikan:** Gunakan `public class CartCreateDTO { @NotNull Integer productId; @NotNull @Min(1) Integer quantity; }` dan `addToCart(@Valid @RequestBody ...)`. Di service: `int newQty = (existing != null ? existing.getQuantity() : 0) + dto.getQuantity(); if (!product.getIsActive() || newQty > product.getStock()) throw new BusinessException("Stok tidak mencukupi");`.

### BE-20

**Cart dan cart item bisa terduplikasi (tanpa unique constraint dan tanpa transaksi), sehingga keranjang user bisa rusak**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:73`
- **Verifikasi:** terkonfirmasi — CartEntity.user is a @ManyToOne without unique, CartService has no @Transactional, and findOrCreate is not atomic. A duplicate cart makes Optional findByUser throw IncorrectResultSizeDataAccessException. cart_items has no unique (cart_id, product_id). This needs concurrent requests, but the damage is permanent.

**Bukti:**

```
CartEntity cart = cartRepository.findByUser(user).orElseGet(() -> { CartEntity newCart = new CartEntity(); newCart.setUser(user); return cartRepository.save(newCart); });  // CartEntity:20 @ManyToOne(optional = false)
```

**Dampak:** Dua add-to-cart bersamaan (misalnya double click) untuk user yang belum punya cart bisa membuat dua baris carts. Setelah itu `Optional<CartEntity> findByUser` selalu melempar IncorrectResultSizeDataAccessException, sehingga keranjang user rusak permanen. cart_items juga tidak punya unique (cart_id, product_id).

**Saran perbaikan:** Ganti relasi menjadi `@OneToOne @JoinColumn(name="user_id", unique=true)` di CartEntity dan tambahkan `@Table(uniqueConstraints=@UniqueConstraint(columnNames={"cart_id","product_id"}))` di CartItemEntity. Anotasi service dengan `@Transactional`, lalu tangkap DataIntegrityViolationException dan baca ulang cart (retry).

### BE-21

**Order tidak menyimpan snapshot alamat dan diskon; data historis berubah saat alamat/promo diedit**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:115`
- **Verifikasi:** terkonfirmasi — getOrders builds the address from the live AddressEntity and the discount from the live DiscountEntity (including the current usageLimit and valid). There are no snapshot columns, so editing an address or overwriting a promo changes past orders.

**Bukti:**

```
AddressEntity addr = order.getAddress(); dto.setAddress(String.format(... addr.getJalan() ...)); ... .discountPercentage(order.getDiscount().getDiscountPercentage()) .usageLimit(order.getDiscount().getUsageLimit()) .valid(order.getDiscount().isValid())
```

**Dampak:** Order merujuk AddressEntity dan DiscountEntity yang masih hidup. Mengedit alamat (AddressService.updateAddress) mengubah alamat kirim di semua order lama, dan menimpa promo (BE-12) mengubah persentase diskon order lama. Nominal diskon dan subtotal tidak disimpan sehingga tidak bisa diaudit, dan respons order ikut menampilkan sisa kuota promo saat ini.

**Saran perbaikan:** Tambahkan kolom snapshot di OrderEntity: `recipientName`, `shippingPhone`, `shippingAddressText`, `subtotal`, `discountCode`, `discountPercentage`, `discountAmount`, dan isi saat placeOrder. DTO order membaca dari snapshot, bukan dari relasi. Relasi ke address/discount boleh tetap ada sebagai referensi opsional (nullable).

### BE-22

**Hapus alamat tanpa transaksi; gagal FK bisa menyisakan dua alamat utama**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AddressService.java:97`
- **Verifikasi:** terkonfirmasi — deleteAddress has no @Transactional (neither on the class nor the method), so each repository call commits separately. newMain is saved as main, then delete fails on the FK from orders.address_id (nullable=false), which leaves two main addresses, and the SQL error is returned as a 400.

**Bukti:**

```
newMain.setUtama(true); addressRepository.save(newMain); } } addressRepository.delete(address);
```

**Dampak:** Method tidak @Transactional. newMain disimpan sebagai alamat utama lebih dulu. Jika delete gagal karena alamat sudah dipakai order (orders.address_id NOT NULL), user memiliki dua alamat utama dan menerima error SQL mentah (400). Alamat yang pernah dipakai order tidak akan pernah bisa dihapus.

**Saran perbaikan:** Anotasi `@Transactional` pada method. Terapkan soft delete untuk alamat (`@Column boolean deleted`, filter `findByUserAndDeletedFalse`) karena order mereferensikannya, atau andalkan snapshot dari BE-21 lalu set FK order menjadi nullable.

### BE-23

**Produk bisa diberi kategori milik toko lain**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:331`
- **Verifikasi:** terkonfirmasi — CategoryEntity has id_toko, but createProduct and updateProduct (lines 331/419) only call findByIdCategory with no ownership check. A seller can put their products into a competitor store's category, and they will show up on /api/products/category/{id}.

**Bukti:**

```
category = categoryRepository.findByIdCategory(productCreateDTO.getIdCategory()).orElseThrow(...);  // line 419 sama pada updateProduct
```

**Dampak:** CategoryEntity terikat ke toko (id_toko), tetapi createProduct/updateProduct tidak memeriksa bahwa kategori tersebut milik toko produk. Akibatnya produk tampil di halaman kategori toko lain dan analitik kategori menjadi tercampur.

**Saran perbaikan:** `if (!category.getToko().getIdToko().equals(toko.getIdToko())) throw new IllegalArgumentException("Kategori bukan milik toko ini");`, atau gunakan query `findByIdCategoryAndToko(id, toko)`.

### BE-24

**Hapus kategori/toko berupa hard delete tanpa menangani relasi (error FK dikembalikan sebagai SQL mentah)**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/CategoryService.java:253`
- **Verifikasi:** terkonfirmasi — CategoryService:253 and TokoService:254 hard delete with no cascade or relation handling, while products.id_category and products/categories.id_toko are FKs. The resulting DataIntegrityViolationException goes to the RuntimeException handler as a 400 with the SQL message, and the SELLER role is not removed.

**Bukti:**

```
categoryRepository.delete(category);  // TokoService:254 tokoRepository.delete(toko);
```

**Dampak:** Kategori yang dipakai produk (products.id_category) dan toko yang punya produk, kategori, atau riwayat order gagal dihapus dengan DataIntegrityViolationException, dan GlobalExceptionHandler meneruskannya sebagai 400 berisi pesan SQL. Tidak ada strategi yang jelas (set null, blokir dengan pesan, atau soft delete), dan seller yang tokonya terhapus tetap memegang role SELLER.

**Saran perbaikan:** Untuk kategori: `@Modifying @Query("UPDATE ProductEntity p SET p.category = null WHERE p.category = :c")` sebelum delete, atau tolak dengan 409 'Kategori masih dipakai N produk'. Untuk toko: soft delete (`isActive=false`), nonaktifkan semua produknya, dan tolak jika masih ada order aktif.

### BE-25

**placeOrder tidak mengembalikan ID order yang dibuat**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:101`
- **Verifikasi:** terkonfirmasi — placeOrder returns only {message} with HTTP 200. CheckoutPage.jsx:185 uses result.orderId || result.id, which is always undefined, so the payment page cannot reference the order that was just created.

**Bukti:**

```
Map<String, String> response = new HashMap<>(); response.put("message", "Order placed successfully"); return response;
```

**Dampak:** CheckoutPage.jsx mengambil `result.orderId || result.id`, yang selalu undefined. Halaman pembayaran tidak bisa merujuk order yang baru dibuat untuk update status pembayaran atau tracking. Endpoint juga mengembalikan 200, bukan 201.

**Saran perbaikan:** Kembalikan DTO order: `OrderResponseDTO created = toDTO(orderRepository.save(order)); return ResponseEntity.created(URI.create("/api/orders/" + created.getId())).body(created);`, minimal berisi `id`, `total`, `paymentStatus`, dan `expiresAt`.

### BE-26

**Ringkasan status (pending/completed/cancelled) mengabaikan rentang tanggal dan menghitung per item**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:70`
- **Verifikasi:** terkonfirmasi — countOrdersByTokoAndStatus takes no date range, and COUNT(o) with JOIN o.items counts per item row (an SQL aggregate, so Hibernate does not de-duplicate it). CONFIRMED and SHIPPED are not summarised, and countDistinctCustomersByTokoAndDateRange has no payment or status filter.

**Bukti:**

```
Long pendingOrders = orderRepository.countOrdersByTokoAndStatus(toko, "PROCESSING"); Long completedOrders = ...(toko, "DELIVERED"); Long cancelledOrders = ...(toko, "CANCELLED");
```

**Dampak:** Metrik lain dihitung per periode, tetapi tiga angka ini dihitung sepanjang masa. Query `COUNT(o)` dengan JOIN item (OrderRepository:53) menghitung per baris item. Status CONFIRMED dan SHIPPED tidak masuk ringkasan mana pun. totalCustomers juga menghitung order yang belum dibayar atau batal.

**Saran perbaikan:** Buat satu query beragregasi: `SELECT o.orderStatus, COUNT(DISTINCT o) FROM OrderEntity o JOIN o.items oi WHERE oi.product.toko = :toko AND o.createdAt BETWEEN :s AND :e GROUP BY o.orderStatus` lalu petakan ke DTO. Untuk customer, filter order yang PAID dan tidak CANCELLED.

### BE-28

**Endpoint analitik memuat seluruh order periode ke memori 4 kali dengan N+1**

- **Severity:** Sedang · **Jenis:** performance · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:152`
- **Verifikasi:** terkonfirmasi — getFullAnalytics calls findOrdersByTokoAndDateRange 4 times (via getFilteredOrders:134, buildSummary:152, 284, 294) plus 2 SUM queries for growth. Lazy items and imageUrls are loaded per order through OSIV (N+1), though the first-level cache stops repeat lazy loads within the same request.

**Bukti:**

```
List<OrderEntity> orders = orderRepository.findOrdersByTokoAndDateRange(toko, start, end);  // dipanggil di line 32, 152, 284, 294 dalam satu request getFullAnalytics
```

**Dampak:** Satu GET /api/seller/analytics menjalankan query daftar order yang sama 4 kali, ditambah lazy-load items, product, toko, category, dan imageUrls per order (N+1), ditambah query SUM untuk growth. Untuk period=year dengan ribuan order, respons lambat dan boros memori.

**Saran perbaikan:** Ambil data sekali lalu pakai ulang (`List<OrderEntity> orders = ...; buildSummary(orders)`), dan gunakan `JOIN FETCH o.items i JOIN FETCH i.product`. Lebih baik pindahkan agregasi ke SQL dengan projection, misalnya `SELECT FUNCTION('DATE', o.createdAt), COUNT(DISTINCT o), SUM(oi.price), SUM(oi.quantity) FROM OrderItemEntity oi JOIN oi.order o WHERE oi.product.toko = :t ... GROUP BY FUNCTION('DATE', o.createdAt)`.

### BE-29

**N+1: query SUM 'terjual' dijalankan per produk di setiap listing, ditambah relasi EAGER**

- **Severity:** Sedang · **Jenis:** performance · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:69`
- **Verifikasi:** terkonfirmasi — createProductDTOWithSoldQuantity (line 69) runs one SUM query per product in every listing. The ProductEntity toko/category relations are @ManyToOne with default EAGER loading. The sold count also includes orders cancelled through /order-status because their paymentStatus stays PAID.

**Bukti:**

```
Long soldQuantity = orderRepository.countSoldQuantityByProductId(product.getProductId());  // ProductEntity:49/57 @ManyToOne (default EAGER) toko, category
```

**Dampak:** Setiap produk di listing memicu satu query agregat, ditambah pemuatan EAGER toko→seller→roles dan category. Halaman berisi 100 produk menjalankan ratusan query. Angka 'terjual' juga ikut menghitung order CANCELLED (lihat BE-07).

**Saran perbaikan:** Batch query: `@Query("SELECT oi.product.productId, SUM(oi.quantity) FROM OrderItemEntity oi WHERE oi.product.productId IN :ids AND oi.order.paymentStatus='PAID' AND oi.order.orderStatus <> 'CANCELLED' GROUP BY oi.product.productId") List<Object[]> sumSoldByIds(List<Integer> ids);` lalu simpan ke Map. Alternatifnya, simpan kolom denormalisasi `soldCount` yang di-update saat order lunas. Set `@ManyToOne(fetch = FetchType.LAZY)` dan gunakan `@EntityGraph(attributePaths={"toko","category"})` pada query listing.

### BE-33

**Penanganan error tidak konsisten: semua RuntimeException menjadi 400 dengan pesan internal, NotFound di Payment menjadi 500**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/exception/GlobalExceptionHandler.java:123`
- **Verifikasi:** terkonfirmasi — Handler RuntimeException (line 123-131) mengembalikan 400 beserta ex.getMessage(). orElseThrow() tanpa argumen ada di OrderService:52 dan ReviewService:29/40/55. PaymentController:65-70 menangkap Exception sehingga EntityNotFoundException dari PaymentService:40/74 menjadi 500. ProductController:367 menangkap RuntimeException sehingga AccessDeniedException (Spring) dari ProductService menjadi 400.

**Bukti:**

```
@ExceptionHandler(RuntimeException.class) ... response.put("message", ex.getMessage()); ... return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
```

**Dampak:** NPE, NoSuchElementException ('No value present' dari `.orElseThrow()` tanpa argumen di OrderService:52 dan ReviewService:29/40/55), DataIntegrityViolationException (berisi teks SQL dan nama constraint), dan ClassCastException semuanya dikembalikan sebagai 400. Klien tidak bisa membedakan kesalahan input dari bug server, dan detail DB bocor. Sebaliknya, PaymentController:65-70 menangkap Exception sehingga EntityNotFoundException menjadi 500. ProductController:367 mengubah AccessDeniedException menjadi 400, bukan 403.

**Saran perbaikan:** Definisikan exception domain: `NotFoundException`→404, `ConflictException`→409, `BusinessRuleException`→422. Tambahkan `@ExceptionHandler(DataIntegrityViolationException.class)` yang mengembalikan 409 dengan pesan generik, dan `@ExceptionHandler(Exception.class)` yang mengembalikan 500 'Terjadi kesalahan pada server' (detail cukup di log). Hapus blok try/catch(Exception) di controller agar semua error lewat handler global.

### BE-35

**Timestamp chat dan report hanya 'HH:mm' tanpa tanggal, dan riwayat chat tidak diurutkan**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ChatService.java:29`
- **Verifikasi:** terkonfirmasi — ChatService:29 dan :46 menyimpan LocalTime 'HH:mm' tanpa tanggal ke kolom String. findBySenderIdAndReceiverIdOrSenderIdAndReceiverId tidak punya OrderBy dan tidak ada pagination.

**Bukti:**

```
entity.setTimestamp(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));  // ChatEntity:27 protected String timestamp;  // repo: findBySenderIdAndReceiverIdOrSenderIdAndReceiverId(...) tanpa OrderBy
```

**Dampak:** Pesan dari hari yang berbeda tidak bisa dibedakan atau diurutkan. getChatsBetween tidak memakai ORDER BY, sehingga urutan pesan bergantung pada DB. Laporan chat (line 46) juga tidak punya tanggal sehingga sulit ditindaklanjuti. Belum ada pagination untuk percakapan panjang.

**Saran perbaikan:** Ganti dengan `@CreationTimestamp @Column(name="created_at", nullable=false) protected LocalDateTime createdAt;` dan biarkan frontend memformat jam. Gunakan query eksplisit: `@Query("SELECT c FROM BuyerSellerChatEntity c WHERE (c.senderId=:a AND c.receiverId=:b) OR (c.senderId=:b AND c.receiverId=:a) ORDER BY c.createdAt ASC") Page<BuyerSellerChatEntity> findConversation(Integer a, Integer b, Pageable p);`.

### BE-36

**Status tracking berupa teks bebas dan tidak disinkronkan dengan status order**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/TrackingService.java:30`
- **Verifikasi:** terkonfirmasi — TrackingController mengambil status mentah dari Map, dan TrackingService langsung membangun TrackingEntity tanpa validasi maupun sinkronisasi orderStatus. Status null baru gagal karena nullable=false, dan tidak ada field kurir atau resi.

**Bukti:**

```
TrackingEntity tracking = TrackingEntity.builder().order(order).status(status).description(description)...  // TrackingController: String status = request.get("status");
```

**Dampak:** Status apa pun diterima, termasuk null yang baru gagal di DB karena nullable=false. Tracking bisa berisi 'DELIVERED' sementara order masih 'PROCESSING'. Tracking juga bisa ditambahkan ke order yang CANCELLED atau belum dibayar, dan tidak ada data kurir atau nomor resi.

**Saran perbaikan:** Buat enum `TrackingStatus { PACKED, PICKED_UP, IN_TRANSIT, DELIVERED }` dan DTO tervalidasi `@NotNull TrackingStatus status; @Size(max=255) String description; String courier; String awb;`. Dalam satu transaksi: validasi state order (harus PAID atau PROCESSING), lalu panggil `order.setOrderStatus(map(status))` via state machine BE-07.

### BE-27

**Perhitungan growthRate salah untuk periode 'today' atau 1 hari, dan batas periode tumpang tindih**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:351`
- **Verifikasi:** terkonfirmasi — For 'today' or a one-day custom range (<24h), Duration.toDays()=0, so prevStart==prevEnd and growth is about 0%. toDays() rounds down for custom ranges, BETWEEN includes the boundary on both sides, and previous=0 returns 0. This is a metric bug only, so low.

**Bukti:**

```
long periodDays = java.time.Duration.between(start, end).toDays(); LocalDateTime prevStart = start.minusDays(periodDays); LocalDateTime prevEnd = start; ... if (previousRevenue == null || previousRevenue == 0.0) return 0.0;
```

**Dampak:** Untuk 'today' atau rentang custom satu hari (00:00–23:59:59), toDays() bernilai 0, sehingga periode pembanding kosong dan growth selalu 0%. Pembulatan ke bawah juga memotong periode lain. `prevEnd = start` dengan BETWEEN inklusif menghitung order di batas periode dua kali. Jika periode sebelumnya bernilai 0, hasilnya 0%, padahal penjualan naik.

**Saran perbaikan:** `Duration len = Duration.between(start, end); LocalDateTime prevStart = start.minus(len); LocalDateTime prevEnd = start.minusNanos(1);`. Kembalikan `null` (ditampilkan 'N/A' di frontend) saat previous = 0. Hapus try/catch yang menelan semua error.

### BE-30

**Pagination dilakukan di memori (findAll lalu skip/limit)**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** performance · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/TokoService.java:59`
- **Verifikasi:** terkonfirmasi — TokoService:59 (findAll then skip/limit), ProductService:239/88 and CategoryService:58/115/307 paginate in memory. The main product listing (getPaginatedProductsWithFilters) already pages in the DB, so the impact is limited to secondary endpoints: low.

**Bukti:**

```
List<TokoEntity> stores = tokoRepository.findAll().stream().skip(page * size).limit(size)...  // ProductService:239 productRepository.findByToko(toko) ... .skip(page * size); CategoryService:58/115/307 pola sama
```

**Dampak:** Setiap request satu halaman memuat seluruh tabel toko, produk toko, atau kategori, beserta relasi EAGER-nya (mis. seller per toko). Performa memburuk linear seiring jumlah data.

**Saran perbaikan:** Gunakan Pageable dari Spring Data: `Page<TokoEntity> p = tokoRepository.findAll(PageRequest.of(page, size, Sort.by("createdAt").descending()));`, `Page<ProductEntity> findByToko(TokoEntity t, Pageable p);`, `Page<TokoEntity> findByNamaTokoContainingIgnoreCase(String n, Pageable p);`, lalu kembalikan `p.getContent()`, `p.getTotalElements()`, dan `p.getTotalPages()`.

### BE-31

**Nilai uang disimpan sebagai Double/double**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:26`
- **Verifikasi:** terkonfirmasi — Benar: OrderEntity:26, OrderItemEntity price, ProductEntity:44, DiscountEntity:29 dan PaymentEntity:23 memakai Double/double, dan OrderService:81 menghitung diskon dengan floating point. Contoh di temuan keliru (33333*0.1 = 3333.3 persis), tetapi pecahan seperti 149999 dengan diskon 33% = 100499.32999999999 memang muncul. Rupiah bulat tetap tepat di double dan belum ada verifikasi nominal pembayaran, jadi dampaknya kecil; severity diturunkan ke low.

**Bukti:**

```
private Double total;  // OrderItemEntity:25 private Double price; ProductEntity:44 private Double price; DiscountEntity:29 private double discountPercentage; PaymentEntity:23 private Double amount;
```

**Dampak:** Aritmetika floating point menghasilkan pecahan dan selisih pembulatan (mis. diskon 10% dari Rp33.333 = 3333.3000000000002). Total order dan SUM revenue bisa tidak cocok dengan nominal yang dibayar, dan perbandingan nominal saat verifikasi pembayaran menjadi tidak andal.

**Saran perbaikan:** Gunakan `@Column(precision = 15, scale = 2) private BigDecimal total;` (atau `Long` dalam rupiah). Hitung dengan `price.multiply(BigDecimal.valueOf(qty))` dan `total.multiply(pct).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)`. Migrasikan kolom DB ke DECIMAL(15,2).

### BE-32

**Lombok @Data pada relasi JPA dua arah (Order↔OrderItem, Cart↔CartItem): risiko StackOverflowError**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:12`
- **Verifikasi:** terkonfirmasi — @Data ada di OrderEntity/OrderItemEntity dan CartEntity/CartItemEntity yang saling mereferensikan, sehingga equals/hashCode/toString hasil generate akan berekursi. Tidak ada log, HashSet, atau respons yang memakai entity ini (semua dipetakan ke DTO), jadi masalahnya masih laten; severity low.

**Bukti:**

```
@Data ... @OneToMany(mappedBy = "order", cascade = CascadeType.ALL) private List<OrderItemEntity> items;  // OrderItemEntity:9 @Data, :18 private OrderEntity order;  // CartEntity:12/24 & CartItemEntity:9/19 pola sama
```

**Dampak:** equals/hashCode/toString hasil generate saling memanggil (order→items→order). Begitu entity di-log, dimasukkan ke HashSet, atau diserialisasi langsung oleh Jackson, terjadi StackOverflowError atau rekursi JSON tak hingga. equals berbasis semua field yang mutable juga merusak semantik Set/Map entity. Saat ini masih laten karena entity dipetakan ke DTO sebelum dikembalikan.

**Saran perbaikan:** Ganti @Data dengan `@Getter @Setter` di semua entity. Tambahkan `@ToString.Exclude @EqualsAndHashCode.Exclude` pada back-reference (`order`, `cart`) dan koleksi (`items`), atau implement equals/hashCode berbasis ID: `@EqualsAndHashCode(onlyExplicitlyIncluded = true)` dengan `@EqualsAndHashCode.Include` pada `id`.

### BE-34

**Operasi multi-write tanpa @Transactional (alamat, cart, pemakaian promo)**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AddressService.java:34`
- **Verifikasi:** terkonfirmasi — AddressService.createAddress dan deleteAddress, seluruh CartService, dan DiscountService.usePromotion tidak memakai @Transactional, sehingga setiap save berjalan di transaksi terpisah. Kegagalan setelah reset alamat utama jarang terjadi (DTO sudah @Valid) dan datanya bisa dipulihkan, jadi severity diturunkan ke low.

**Bukti:**

```
public AddressDTO createAddress(AddressDTO dto) { ... if (dto.isUtama()) { resetAllAlamatUtama(user); } ... AddressEntity saved = addressRepository.save(address);  // CartService (class tanpa @Transactional), DiscountService.usePromotion:78-91
```

**Dampak:** Setiap save berjalan di transaksi terpisah. Jika save alamat baru gagal setelah semua alamat di-reset, user tidak punya alamat utama. Read-modify-write kuota promo dan pembuatan cart lalu item juga tidak atomik, sehingga kegagalan di tengah jalan meninggalkan data setengah jadi.

**Saran perbaikan:** Anotasi kelas service dengan `@org.springframework.transaction.annotation.Transactional`, dan `@Transactional(readOnly = true)` untuk method query. Seragamkan import ke anotasi Spring, bukan jakarta.transaction, agar opsi readOnly/propagation tersedia.

### BE-37

**Order kosong atau items null tidak ditolak, dan productId duplikat tidak digabung**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:51`
- **Verifikasi:** terkonfirmasi — OrderController tidak memakai @Valid dan OrderCreateDTO.items tidak punya constraint. items null membuat dto.getItems().stream() NPE (menjadi 400 lewat handler), items [] menyimpan order total 0 berstatus PAID/PROCESSING, dan productId duplikat menjadi dua baris. Stok tetap konsisten karena instance produknya sama, jadi dampaknya kecil; severity low.

**Bukti:**

```
List<OrderItemEntity> items = dto.getItems().stream().map(itemDto -> { ...  // line 71: double total = items.stream().mapToDouble(OrderItemEntity::getPrice).sum();
```

**Dampak:** items null menyebabkan NPE dengan pesan Java (400). items [] menghasilkan order ber-total 0 tanpa item yang tersimpan dengan status PAID/PROCESSING. productId yang sama dikirim dua kali tersimpan sebagai dua baris.

**Saran perbaikan:** Tambahkan `@NotEmpty` pada items (lihat BE-02), lalu gabungkan dulu: `Map<Integer,Integer> qtyByProduct = dto.getItems().stream().collect(Collectors.groupingBy(OrderItemDTO::getProductId, LinkedHashMap::new, Collectors.summingInt(OrderItemDTO::getQuantity)));`.

### BE-38

**GET /api/cart crash (IndexOutOfBounds) bila ada produk tanpa gambar**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/CartService.java:50`
- **Verifikasi:** terkonfirmasi — CartService:50 memanggil getImageUrls().get(0) tanpa cek. PUT /api/products/{id}/json menerima imageUrls [] karena ProductUpdateDTO tidak punya constraint dan updateProduct langsung menyetelnya. Akibatnya GET /api/cart melempar IndexOutOfBounds untuk semua user yang menyimpan produk itu. split(',') pada alamatToko juga rapuh.

**Bukti:**

```
dto.setImageUrl(item.getProduct().getImageUrls().get(0));
```

**Dampak:** Produk yang imageUrls-nya kosong, misalnya karena di-update lewat PUT /api/products/{id}/json dengan `imageUrls: []`, membuat seluruh keranjang setiap user yang menyimpan produk itu gagal dimuat. Parsing kota di line 59-60 dengan split(',') juga rapuh.

**Saran perbaikan:** `List<String> imgs = item.getProduct().getImageUrls(); dto.setImageUrl(imgs == null || imgs.isEmpty() ? null : imgs.get(0));`. Simpan kota toko sebagai field terstruktur (`kotaToko`) daripada mem-parsing alamat.

### BE-39

**Chat dan report tanpa validasi; respons report berupa string, bukan JSON**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/ChatController.java:24`
- **Verifikasi:** terkonfirmasi — ChatController:24/33 tidak memakai @Valid sehingga constraint di DTO diabaikan, dan receiverId tidak dicek ada atau tidak sama dengan pengirim. Kolom message memakai VARCHAR(255) default, dan /report mengembalikan string polos 'Reported successfully'.

**Bukti:**

```
@RequestBody BuyerSellerChatDTO dto,  ... (line 33) reportChat(@RequestBody ReportChatDTO dto, ...) ... return ResponseEntity.ok("Reported successfully");
```

**Dampak:** Tanpa @Valid, pesan kosong atau null tersimpan. receiverId yang tidak ada atau sama dengan diri sendiri diterima. Pesan lebih dari 255 karakter gagal di DB dengan error SQL karena kolom `message` memakai VARCHAR default. Report bisa dikirim berulang atau untuk user yang tidak ada.

**Saran perbaikan:** Gunakan `@Valid @RequestBody`, `@Size(max=2000)` di DTO dan `@Column(length=2000)` di ChatEntity. Cek `userRepository.existsById(receiverId) && !receiverId.equals(senderId)`. Untuk report, cegah duplikat per (reporter, reported) dalam 24 jam dan kembalikan `Map.of("status","success","message",...)`.

### BE-40

**Endpoint review tanpa @Valid, error tidak informatif, dan crash untuk request anonim**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/ReviewController.java:28`
- **Verifikasi:** terkonfirmasi — ReviewController:28 tidak memakai @Valid. /api/reviews/** di-permitAll sehingga POST anonim membuat (UserEntity) 'anonymousUser' gagal dengan ClassCastException (menjadi 400). Rating 0 baru ditolak oleh bean validation di ReviewEntity, ReviewDTO mewajibkan userId, dan belum ada endpoint DELETE.

**Bukti:**

```
public void createReviewByProduct(@PathVariable Integer productId, @RequestBody ReviewDTO dto) {  // ReviewService:35 return (UserEntity) auth.getPrincipal();
```

**Dampak:** Rating di luar 1–5 atau 0 (default int) baru ditolak Hibernate Validator saat flush, dengan pesan ConstraintViolation mentah. Produk yang tidak ada menghasilkan 'No value present'. Karena /api/reviews/** di-permitAll, POST anonim menghasilkan ClassCastException ('anonymousUser' → UserEntity). ReviewDTO mewajibkan userId yang tidak dipakai, dan belum ada endpoint hapus review.

**Saran perbaikan:** Buat `ReviewCreateDTO { @NotNull @Min(1) @Max(5) Integer rating; @NotBlank @Size(max=1000) String comment; }` dan pakai `@Valid` di controller. Gunakan `userService.getCurrentUser()` serta `orElseThrow(() -> new EntityNotFoundException("Produk tidak ditemukan"))`, dan tambahkan `DELETE /api/reviews/{id}` untuk pemilik review.

### BE-41

**Cek duplikat wishlist bergantung pada equals() @Data entity, dan status HTTP ditentukan dari teks pesan**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/WishlistService.java:111`
- **Verifikasi:** terkonfirmasi — WishlistService:111/129/149 memakai List.contains dengan equals hasil @Data, yang benar hanya karena instance-nya sama di persistence context (OSIV aktif secara default). WishlistController:50 menentukan status lewat message.contains, dan join table tidak punya unique constraint.

**Bukti:**

```
if (wishlist.getProducts().contains(product)) { throw new RuntimeException("Produk sudah ada di wishlist"); }  // WishlistController:50 if (message.contains("tidak ditemukan")) {
```

**Dampak:** `contains` memakai equals() hasil Lombok yang membandingkan semua field ProductEntity, termasuk koleksi imageUrls. Hasilnya benar hanya karena instance kebetulan sama di persistence context (OSIV), dan akan gagal jika entity detached. wishlist_products tidak punya unique constraint. Pemetaan status 404/409 lewat pencocokan teks rusak jika pesan diubah. Setiap GET produk juga memuat seluruh wishlist (isProductInUserWishlist).

**Saran perbaikan:** Cek berdasarkan ID: `wishlist.getProducts().stream().anyMatch(p -> p.getProductId().equals(productId))`, atau query `existsByUserIdAndProductsProductId(user, productId)`. Ubah tipe ke `Set<ProductEntity>` dengan unique (wishlist_id, product_id). Lempar exception bertipe (NotFound/Conflict) agar ditangani handler global.

### BE-42

**DiscountController tanpa @Valid, respons bersarang data.data, dan mengembalikan entity langsung**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/DiscountController.java:30`
- **Verifikasi:** terkonfirmasi — DiscountController:30 tidak memakai @Valid dan DiscountDTO tidak punya constraint. Service mengembalikan Map {message, data: DiscountEntity} yang dibungkus lagi oleh controller (data.data), dan respons create berstatus 200. Tanggal lampau tidak divalidasi sama sekali.

**Bukti:**

```
public Map<String, Object> createPromotion(@RequestBody DiscountDTO dto) { ... response.put("data", DPService.createPromotion(dto));  // DiscountService:46 response.put("data", promo);
```

**Dampak:** DiscountDTO tidak punya constraint: validUntil di masa lalu, persen di luar 0–100, dan usageLimit negatif baru ditolak saat flush (atau tidak ditolak sama sekali untuk tanggal lampau). Bentuk respons menjadi `{data:{message,data:DiscountEntity}}` yang membingungkan, dan endpoint create mengembalikan 200, bukan 201.

**Saran perbaikan:** `@NotBlank @Pattern(regexp="[A-Z0-9_-]{3,50}") promoCode; @DecimalMin("0.01") @DecimalMax("100") discountPercentage; @NotNull @Future validUntil; @Min(1) usageLimit;` dengan `@Valid` di controller. Service mengembalikan DiscountDTO, controller membungkus sekali lalu `ResponseEntity.status(201)`.

### BE-43

**Hapus promo yang sudah dipakai order gagal karena FK**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/DiscountService.java:97`
- **Verifikasi:** terkonfirmasi — OrderEntity.discount adalah @ManyToOne ke DiscountEntity (PK promo_code), sehingga repo.delete di DiscountService:97 untuk promo yang sudah dipakai melanggar FK. DataIntegrityViolationException lalu dikembalikan sebagai 400 berisi pesan SQL lewat handler RuntimeException.

**Bukti:**

```
repo.delete(promo);
```

**Dampak:** OrderEntity.discount mereferensikan promo_code. Promo yang pernah dipakai tidak bisa dihapus dan pengguna menerima error SQL mentah.

**Saran perbaikan:** Tambahkan flag `active` atau `deletedAt` di DiscountEntity dan gunakan `promo.setActive(false)`. `isValid()` juga perlu memeriksa `active`. Snapshot diskon di order (BE-21) membuat referensi FK tidak lagi wajib.

### BE-44

**Tanggal analitik dan order tanpa zona waktu eksplisit (WIB), dan parameter tanggal tidak divalidasi**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/SalesAnalyticsService.java:100`
- **Verifikasi:** terkonfirmasi — parseDateRange (line 100) dan OrderService:45 memakai LocalDateTime.now() tanpa ZoneId, dan URL JDBC berisi serverTimezone=UTC. LocalDateTime.parse(startDate+'T00:00:00') tanpa validasi format, dan tidak ada pengecekan start > end.

**Bukti:**

```
LocalDateTime end = LocalDateTime.now(); ... start = LocalDateTime.parse(startDate + "T00:00:00");  // application.properties:3 ...&serverTimezone=UTC
```

**Dampak:** 'today', pengelompokan harian/bulanan, dan createdAt order (OrderService:45 `LocalDateTime.now()`) bergantung pada zona default JVM. Jika server berjalan di UTC, order pukul 01:00 WIB tercatat di hari sebelumnya. startDate yang salah format melempar DateTimeParseException (400 dengan pesan Java), dan start > end tidak ditolak.

**Saran perbaikan:** `private static final ZoneId WIB = ZoneId.of("Asia/Jakarta"); LocalDateTime.now(WIB)` (atau simpan sebagai `Instant` dan konversi ke WIB saat agregasi), dan set `spring.jpa.properties.hibernate.jdbc.time_zone=UTC` secara konsisten. Parse dengan `LocalDate.parse(...)` di dalam try-catch yang mengembalikan IllegalArgumentException berpesan jelas, dan validasi `!start.isAfter(end)`.

### BE-46

**Daftar tanpa batas: search, review, chat, dan riwayat order tanpa pagination/urutan, plus N+1**

- **Severity:** Rendah · **Jenis:** performance · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:109`
- **Verifikasi:** terkonfirmasi — OrderService.getOrders memakai findByUser tanpa urutan, lalu memuat items, product, toko, dan imageUrls per order (N+1). /search, /category/{id}, /seller/{id}, /active, review per produk, dan riwayat chat mengembalikan List penuh tanpa Pageable. createProductDTOWithSoldQuantity juga menjalankan query per produk.

**Bukti:**

```
return orderRepository.findByUser(user).stream().map(order -> { ... order.getItems().stream().map(item -> { ... item.getProduct().getToko().getIdToko() ...  // ProductService:282 searchProductsByName; ReviewService:30 findByProduct; ChatService:55
```

**Dampak:** Riwayat order tidak diurutkan terbaru dan memuat items, product, toko, dan imageUrls per order (N+1). /api/products/search, /category/{id}, /seller/{id}, review per produk, dan riwayat chat mengembalikan seluruh data sekaligus.

**Saran perbaikan:** Gunakan `@EntityGraph(attributePaths = {"items", "items.product", "items.product.toko", "address", "paymentMethod"}) Page<OrderEntity> findByUserOrderByCreatedAtDesc(UserEntity u, Pageable p);`. Tambahkan parameter Pageable ke semua endpoint list publik (ukuran maksimal 100).

### BE-47

**Kode mati: PaymentEntity tidak pernah dipakai dan logika pembuatan toko terduplikasi**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/entity/PaymentEntity.java:13`
- **Verifikasi:** terkonfirmasi — PaymentEntity tidak punya repository dan tidak direferensikan di mana pun. TokoService.createToko, ProductService.getAllProducts, dan getPaginatedProducts tidak punya pemanggil (TokoController tidak punya POST), sementara AuthService.registerSeller menduplikasi logika pembuatan toko.

**Bukti:**

```
public class PaymentEntity { ... private Double amount; ... private String status; // e.g., "PENDING", "COMPLETED", "FAILED"
```

**Dampak:** PaymentEntity tidak punya repository maupun pemakaian, sehingga tabel `payments` dibuat oleh ddl-auto tetapi tidak pernah diisi dan tidak ada jejak transaksi pembayaran. TokoService.createToko (line 143), ProductService.getAllProducts dan getPaginatedProducts (line 75/84) tidak dipanggil di mana pun, dan aturan pembuatan toko berbeda dengan AuthService.registerSeller.

**Saran perbaikan:** Manfaatkan PaymentEntity sebagai catatan pembayaran (`@OneToOne order`, `BigDecimal amount`, `method`, `gatewayRef`, `status`, `paidAt`) yang ditulis oleh webhook (BE-01/BE-03). Hapus method yang tidak dipakai, atau satukan pembuatan toko di satu service.

### BE-48

**Status order/pembayaran berupa String literal, bukan enum**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/entity/OrderEntity.java:39`
- **Verifikasi:** terkonfirmasi — OrderEntity:39/42 memakai String literal dengan komentar yang tidak menyebut CONFIRMED, padahal PaymentService:51 menyetel 'CONFIRMED'. Literal 'PAID' juga tersebar di JPQL OrderRepository.

**Bukti:**

```
private String paymentStatus = "PAID"; // PENDING, PAID, FAILED, CANCELLED ... private String orderStatus = "PROCESSING"; // PROCESSING, SHIPPED, DELIVERED, CANCELLED
```

**Dampak:** Literal tersebar di PaymentService, SalesAnalyticsService, dan JPQL ('PAID'). Typo tidak terdeteksi saat kompilasi, dan komentar tidak menyebut CONFIRMED padahal status itu dipakai di PaymentService:51.

**Saran perbaikan:** `public enum OrderStatus { PENDING_PAYMENT, PAID, PROCESSING, SHIPPED, DELIVERED, CANCELLED }` dan `@Enumerated(EnumType.STRING) private OrderStatus orderStatus;`. Query JPQL memakai parameter enum.

### BE-49

**Tipe ID order tidak konsisten (Long vs Integer) dan ada overload findById**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/repository/OrderRepository.java:20`
- **Verifikasi:** terkonfirmasi — OrderRepository extends JpaRepository<OrderEntity, Long> tetapi mendeklarasikan Optional<OrderEntity> findById(Integer), yang dipakai TrackingService dengan @PathVariable Integer. PaymentService memakai versi Long, dan BuyerSellerChatEntity.orderId bertipe Integer.

**Bukti:**

```
Optional<OrderEntity> findById(Integer orderId);  // JpaRepository<OrderEntity, Long>; TrackingController: @PathVariable Integer orderId; BuyerSellerChatEntity: private Integer orderId;
```

**Dampak:** Ada dua `findById` (Long bawaan dan Integer derived) yang mudah tertukar, dan tipe ID di API/entity lain tidak konsisten dengan PK Long.

**Saran perbaikan:** Hapus overload, gunakan `Long` di TrackingController, TrackingService, dan BuyerSellerChatEntity.orderId, serta jadikan orderId di chat sebagai `@ManyToOne` opsional.

### BE-50

**Update produk menghapus file gambar lama sebelum transaksi commit**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ProductService.java:406`
- **Verifikasi:** terkonfirmasi — ProductService.updateProduct (@Transactional) menghapus file lama di line ~406, lalu masih bisa melempar exception, misalnya EntityNotFoundException untuk idCategory yang tidak ada. DB di-rollback ke URL lama padahal filenya sudah terhapus.

**Bukti:**

```
imageUploadService.deleteImage(oldImageUrl); log.info("Deleted unused image: {}", oldImageUrl);
```

**Dampak:** Jika transaksi gagal setelah penghapusan (mis. flush gagal), DB di-rollback ke URL lama, tetapi file sudah terhapus sehingga gambar rusak.

**Saran perbaikan:** Kumpulkan URL yang akan dihapus lalu jalankan di `TransactionSynchronization.afterCommit()` atau lewat `@TransactionalEventListener(phase = AFTER_COMMIT)`.

### BE-51

**Update produk tanpa gambar baru mengabaikan existingImageUrls (gambar tidak bisa dihapus saja)**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/ProductController.java:327`
- **Verifikasi:** terkonfirmasi — Di ProductController, existingImageUrls hanya digabung pada cabang images != null. Cabang tanpa gambar baru (line ~327) langsung memanggil updateProduct, dan imageUrls bernilai null sehingga gambar tidak berubah. Frontend saat ini juga tidak mengirim existingImageUrls.

**Bukti:**

```
// No new images, just update product data ProductDTO updatedProduct = productService.updateProduct(productId, productUpdateDTO);
```

**Dampak:** existingImageUrls hanya digabung jika ada file baru. Seller yang hanya ingin menghapus sebagian gambar tanpa upload baru tidak melihat perubahan apa pun kecuali klien juga mengirim imageUrls.

**Saran perbaikan:** `if (dto.getImageUrls() == null && dto.getExistingImageUrls() != null) dto.setImageUrls(dto.getExistingImageUrls());` dan tolak jika hasil akhirnya kosong (minimal 1 gambar).

### BE-52

**@Builder tanpa @Builder.Default membuat initializer field diabaikan**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/entity/WishlistEntity.java:44`
- **Verifikasi:** terkonfirmasi — WishlistEntity:44, PaymentMethodEntity (isActive = true), dan ProductCreateDTO memakai @Builder dengan initializer tanpa @Builder.Default, jadi builder menghasilkan null. Builder ketiga kelas ini belum pernah dipakai di kode, sehingga masalahnya laten.

**Bukti:**

```
private List<ProductEntity> products = new ArrayList<>();  // juga PaymentMethodEntity:31 private Boolean isActive = true; ProductCreateDTO:46 private Boolean isActive = true;
```

**Dampak:** Objek yang dibuat lewat builder mendapat null, bukan nilai default. Misalnya `WishlistEntity.builder().build().addToWishlist(p)` menghasilkan NPE, dan PaymentMethodEntity yang dibuat lewat builder melanggar `is_active NOT NULL`.

**Saran perbaikan:** Tambahkan `@Builder.Default` pada field-field tersebut.

### BE-53

**Alamat pertama tidak otomatis menjadi alamat utama saat dibuat**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AddressService.java:37`
- **Verifikasi:** terkonfirmasi — createAddress hanya mereset jika dto.isUtama() dan tidak punya logika noMainExists seperti updateAddress. Field boolean isUtama di-serialisasi Jackson sebagai 'utama', sehingga 'isUtama' yang dikirim frontend diabaikan dan alamat pertama tidak pernah menjadi utama.

**Bukti:**

```
if (dto.isUtama()) { resetAllAlamatUtama(user); } AddressEntity address = toEntity(dto);
```

**Dampak:** updateAddress punya logika `noMainExists`, tetapi createAddress tidak. User baru bisa tidak punya alamat utama, dan ini diperparah BE-15 karena isUtama dari frontend selalu false.

**Saran perbaikan:** `boolean makeMain = dto.isUtama() || addressRepository.findByUser(user).isEmpty(); if (makeMain) resetAllAlamatUtama(user); address.setUtama(makeMain);`.

### BE-54

**[Fitur] Produk belum menyertakan agregat rating (rata-rata & jumlah ulasan)**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/dto/ProductDTO.java:35`
- **Verifikasi:** terkonfirmasi — ProductDTO hanya punya terjual (line 35) tanpa averageRating/reviewCount, dan tidak ada query agregat rating di repository atau service. Saran ini masuk akal.

**Bukti:**

```
private Long terjual;
```

**Dampak:** Kartu produk dan halaman detail tidak bisa menampilkan bintang rata-rata tanpa memuat semua review per produk (tambahan N request), dan listing tidak bisa diurutkan atau difilter berdasarkan rating.

**Saran perbaikan:** Tambahkan `Double averageRating; Long reviewCount;` di ProductDTO. Isi lewat batch query `SELECT r.product.productId, AVG(r.rating), COUNT(r) FROM ReviewEntity r WHERE r.product.productId IN :ids GROUP BY r.product.productId`, atau lewat kolom denormalisasi di ProductEntity yang di-update saat review dibuat/diubah. Tambahkan `sortBy=rating` di createPageableWithSort.

### BE-55

**[Fitur] Ongkos kirim, kurir, dan resi belum dimodelkan di order**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:71`
- **Verifikasi:** terkonfirmasi — OrderService:71 menghitung total hanya dari harga item, OrderEntity tidak punya field ongkir, kurir, atau resi, dan CheckoutPage.jsx:38 meng-hardcode shippingCost = 0.

**Bukti:**

```
double total = items.stream().mapToDouble(OrderItemEntity::getPrice).sum();
```

**Dampak:** Total order hanya berisi harga barang dikurangi diskon. Frontend meng-hardcode `shippingCost = 0`, dan tidak ada field kurir, layanan, atau nomor resi, sehingga tracking tidak bisa dikaitkan ke ekspedisi.

**Saran perbaikan:** Tambahkan di order per toko (lihat BE-16): `BigDecimal shippingCost; String courier; String courierService; String awb;`. Hitung ongkir di server berdasarkan kota toko dan kota alamat (mis. integrasi RajaOngkir/Biteship), lalu `total = subtotal - discount + shippingCost`.

### BE-56

**Keunikan hanya dicek di aplikasi tanpa constraint DB, dan skema dikelola ddl-auto=update**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/AuthService.java:280`
- **Verifikasi:** terkonfirmasi — AuthService (~line 279) dan TokoService memakai pola existsByNamaToko/EmailToko lalu insert, sementara TokoEntity tidak punya unique constraint, begitu juga review dan cart_items. application.properties:7 memakai ddl-auto=update.

**Bukti:**

```
if (tokoRepository.existsByNamaToko(request.getNamaToko())) {  // application.properties:7 spring.jpa.hibernate.ddl-auto=update
```

**Dampak:** Pola check-then-insert tanpa unique constraint di DB (nama/email toko, review per user-produk, cart_items per cart-produk) rawan duplikat saat request bersamaan. ddl-auto=update tidak pernah menghapus atau mengubah constraint dan kolom, sehingga skema produksi melenceng dari kode.

**Saran perbaikan:** Tambahkan `@Table(uniqueConstraints = {...})` atau `@Column(unique = true)`, tangani DataIntegrityViolationException sebagai 409, gunakan Flyway/Liquibase untuk migrasi, dan set `ddl-auto=validate` di produksi.

### BE-57

**Tidak ada seed metode pembayaran, padahal checkout mewajibkan paymentMethodId aktif**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/OrderService.java:39`
- **Verifikasi:** terkonfirmasi — resources hanya berisi application.properties, static, dan update_is_verified.sql, tanpa CommandLineRunner atau data.sql, dan PaymentMethodController hanya punya GET. CheckoutPage meng-hardcode paymentMethodId: 1, sedangkan PaymentPage hanya mensimulasikan pembayaran tanpa memanggil backend. DB produksi yang sudah ada mungkin sudah berisi data.

**Bukti:**

```
PaymentMethodEntity paymentMethod = paymentMethodRepository.findById(dto.getPaymentMethodId()).filter(PaymentMethodEntity::getIsActive).orElseThrow(() -> new IllegalArgumentException("Invalid or inactive payment method"));
```

**Dampak:** backend/src/main/resources hanya berisi application.properties, static, dan update_is_verified.sql, tanpa data.sql atau CommandLineRunner. Di DB baru, payment_methods kosong sehingga semua checkout gagal; frontend meng-hardcode `paymentMethodId: 1`. Metode yang dipilih di PaymentPage juga tidak pernah dikirim ke backend karena tidak ada endpoint untuk mengubahnya.

**Saran perbaikan:** Seed lewat migrasi Flyway (`V2__seed_payment_methods.sql`). Pilih metode pembayaran di checkout sebelum order dibuat, atau sediakan `PUT /api/orders/{id}/payment-method` yang hanya boleh dipakai saat status PENDING.

**Catatan auditor BE:**

Lingkup: logika bisnis backend, integritas data, dan performa. Semua file controller, service, entity, repository, dto, enums, dan GlobalExceptionHandler sudah dibaca; frontend hanya dirujuk untuk memastikan kontrak API (CheckoutPage.jsx, OrderHistoryPage.jsx, AddressModal/AddressList, OrderManager.jsx). Tidak ada file repo yang diubah.

Prioritas perbaikan:
1. Alur pembayaran dan status (BE-01, BE-03, BE-07, BE-16).
2. Validasi dan atomisitas order/stok/promo (BE-02, BE-04, BE-05, BE-06, BE-37).
3. Kebenaran analitik seller (BE-08, BE-09, BE-26, BE-27).
4. Validasi produk dan strategi delete (BE-10, BE-11, BE-24).

Catatan lintas modul:
- open-in-view tidak diset, sehingga default true menjadi sandaran lazy loading di luar transaksi.
- Banyak service memakai `jakarta.transaction.Transactional` dan sisanya tanpa transaksi.
- Relasi `@ManyToOne` default EAGER memperparah N+1.

Diserahkan ke auditor keamanan (sengaja tidak dilaporkan di sini):
- CartService.removeCartItem (line 116) menghapus item tanpa cek kepemilikan.
- ReviewService.updateReview (line 54-57) mengubah review tanpa cek pemilik.
- TrackingService.addTracking/getTrackingByOrderId (line 24, 38) tanpa cek kepemilikan order.
- `/api/discounts/**`, `/api/reviews/**`, dan `/api/products/**` (termasuk POST/PUT/DELETE) di-permitAll di SecurityConfig, sehingga create/update/delete promo terbuka untuk siapa pun.
- ChatController.getChatHistory bisa membaca percakapan dengan user mana pun.
- Kredensial DB dan WhatsApp tertulis plaintext di application.properties.

---

## FE — Logika frontend, state & keamanan sisi klien

47 temuan terverifikasi: 3 kritis, 5 tinggi, 15 sedang, 24 rendah.

| ID | Severity | Jenis | Judul | Lokasi |
|---|---|---|---|---|
| [FE-01](#fe-01) | Kritis | bug | Keranjang macet di spinner tanpa akhir setelah 'Tambah ke Keranjang' (isLoading tidak pernah di-reset) | `Frontend/NusaCart/src/stores/cartStore.js:123` |
| [FE-02](#fe-02) | Kritis | bug | Pembayaran hanya simulasi dan selalu 'berhasil', backend tidak pernah dipanggil | `Frontend/NusaCart/src/pages/PaymentPage.jsx:91` |
| [FE-08](#fe-08) | Kritis | security | Alur lupa password: password baru dikirim sebelum verifikasi, dan konfirmasi OTP tidak terikat ke email | `Frontend/NusaCart/src/pages/ForgetPasswordPage.jsx:151` |
| [FE-03](#fe-03) | Tinggi | bug | Tombol 'Lanjut ke Pembayaran' tidak dicegah double-submit sehingga pesanan bisa ganda | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:422` |
| [FE-07](#fe-07) | Tinggi | security | Path file lama yang dihapus ditentukan klien lewat `oldImageUrl` (memungkinkan penghapusan file sembarang) | `Frontend/NusaCart/src/components/ImageUpload.jsx:56` |
| [FE-10](#fe-10) | Tinggi | bug | Paginasi 'Semua Produk' rusak karena key `getAll` duplikat di productAPI | `Frontend/NusaCart/src/services/api.js:307` |
| [FE-12](#fe-12) | Tinggi | bug | Chat tidak real: daftar percakapan palsu dari 10 toko pertama, pesan di-cache permanen tanpa polling | `Frontend/NusaCart/src/stores/chatStore.js:35` |
| [FE-13](#fe-13) | Tinggi | ux | Tidak ada UI bagi penjual untuk mengelola pesanan (status, resi/tracking) | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:178` |
| [FE-04](#fe-04) | Sedang | security | Data user sebelumnya bocor setelah logout atau ganti akun (cart, wishlist, chat, order tidak dibersihkan) | `Frontend/NusaCart/src/stores/authStore.js:89` |
| [FE-05](#fe-05) | Sedang | bug | Interceptor refresh token: request antre bisa menggantung selamanya, ada race multi-tab, dan user anonim mendapat alert 'sesi berakhir' | `Frontend/NusaCart/src/services/api.js:150` |
| [FE-06](#fe-06) | Sedang | security | Password plaintext dicetak ke console browser | `Frontend/NusaCart/src/components/EditProfile.jsx:115` |
| [FE-09](#fe-09) | Sedang | bug | 'Tambah ke Keranjang' di halaman toko selalu gagal (`addToCart` tidak ada di store) dan toast tidak pernah muncul | `Frontend/NusaCart/src/pages/TokoPage.jsx:53` |
| [FE-11](#fe-11) | Sedang | bug | Gagal tambah ke keranjang tetap dilaporkan 'berhasil', dan tombol tidak pernah disable | `Frontend/NusaCart/src/components/ProductDetail.jsx:99` |
| [FE-14](#fe-14) | Sedang | bug | Total yang ditampilkan untuk dibayar dihitung di klien dan menimpa total dari server | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:188` |
| [FE-15](#fe-15) | Sedang | contract | Field alamat utama salah nama (`isUtama` vs JSON `utama`), alamat utama tidak pernah terdeteksi | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:65` |
| [FE-16](#fe-16) | Sedang | bug | Komponen modal didefinisikan di dalam SellerDashboard sehingga remount tiap render dan input form hilang | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:426` |
| [FE-18](#fe-18) | Sedang | tech-debt | Base URL API dan gambar di-hardcode `http://localhost:6060` (37 tempat), tanpa env var, proxy, atau HTTPS | `Frontend/NusaCart/src/services/api.js:4` |
| [FE-20](#fe-20) | Sedang | bug | addressStore menelan error sehingga modal alamat menutup seolah sukses walaupun gagal | `Frontend/NusaCart/src/stores/addressStore.js:41` |
| [FE-23](#fe-23) | Sedang | bug | Hasil pencarian baru tidak tampil setelah filter pernah diterapkan | `Frontend/NusaCart/src/pages/SearchPage.jsx:190` |
| [FE-29](#fe-29) | Sedang | bug | Pencarian di dashboard penjual memakai pencarian produk global (produk toko lain ikut tampil) | `Frontend/NusaCart/src/stores/sellerStore.js:46` |
| [FE-30](#fe-30) | Sedang | ux | Tombol 'Chat Penjual' di TokoPage tidak membuka percakapan toko tersebut | `Frontend/NusaCart/src/pages/TokoPage.jsx:157` |
| [FE-31](#fe-31) | Sedang | contract | `paymentMethodId` di-hardcode 1, sehingga metode bayar yang dipilih user tidak pernah tersimpan | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:165` |
| [FE-43](#fe-43) | Sedang | security | Perubahan email (identitas login) disimpan langsung tanpa OTP atau password | `Frontend/NusaCart/src/components/EditProfile.jsx:72` |
| [FE-17](#fe-17) | Rendah | security | Tidak ada route guard terpusat: halaman privat dirender dulu, sebagian tidak dijaga, dan role diambil dari localStorage | `Frontend/NusaCart/src/pages/routes.jsx:77` |
| [FE-19](#fe-19) | Rendah | tech-debt | Lapisan API ganda (axios global, fetch mentah, dan instance `api`) yang melewati interceptor, plus kode promo tidak di-encode | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:92` |
| [FE-22](#fe-22) | Rendah | bug | Pesan chat bisa terkirim ke user yang salah ketika info toko gagal dimuat | `Frontend/NusaCart/src/stores/chatStore.js:226` |
| [FE-24](#fe-24) | Rendah | bug | Status 'expired' di halaman pembayaran tidak punya UI, pembayaran tetap bisa disubmit, dan pesanan tidak bisa dibayar ulang | `Frontend/NusaCart/src/pages/PaymentPage.jsx:50` |
| [FE-25](#fe-25) | Rendah | security | Nomor kartu, tanggal kedaluwarsa, dan CVV dikumpulkan di form React biasa | `Frontend/NusaCart/src/pages/PaymentPage.jsx:182` |
| [FE-26](#fe-26) | Rendah | bug | Effect di CheckoutPage memicu navigasi ganda setelah order dibuat dan refetch alamat tiap perubahan kuantitas | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:54` |
| [FE-27](#fe-27) | Rendah | bug | Update kuantitas keranjang rawan race (tanpa debounce, tanpa batas stok, PUT bisa tiba tidak berurutan) | `Frontend/NusaCart/src/stores/cartStore.js:168` |
| [FE-28](#fe-28) | Rendah | bug | Wishlist menyimpan produk palsu (harga Rp100.000) ke localStorage saat backend error, dan produk itu tidak bisa dihapus | `Frontend/NusaCart/src/stores/wishlistStore.js:162` |
| [FE-32](#fe-32) | Rendah | security | Profil user lengkap (email, nomor HP, role) dipersist di localStorage | `Frontend/NusaCart/src/stores/authStore.js:191` |
| [FE-33](#fe-33) | Rendah | security | Logging berlebihan di produksi (172 console.*), termasuk alamat, payload order, dan setiap request | `Frontend/NusaCart/src/services/api.js:15` |
| [FE-34](#fe-34) | Rendah | performance | setInterval tingkat modul (refresh 10 menit dan cek auth 5 menit) tidak pernah dibersihkan dan berjalan di setiap tab | `Frontend/NusaCart/src/stores/authStore.js:202` |
| [FE-35](#fe-35) | Rendah | performance | fetchCartItems melakukan N+1 fetch toko dan me-reset pilihan checkbox setiap refresh | `Frontend/NusaCart/src/stores/cartStore.js:88` |
| [FE-36](#fe-36) | Rendah | tech-debt | Banyak kode mati atau rusak: userStore, discountStore/PromoCodeInput, DemoPage beserta 5 komponennya, tokoStore.createStore, productAPI.create | `Frontend/NusaCart/src/stores/tokoStore.js:117` |
| [FE-37](#fe-37) | Rendah | tech-debt | Keanehan package.json: dependency diri sendiri, paket tidak terpakai, dan versi types tidak cocok | `Frontend/NusaCart/package.json:20` |
| [FE-38](#fe-38) | Rendah | bug | Identifier liar `git` di callback ReviewSection memicu ReferenceError | `Frontend/NusaCart/src/components/ReviewSection.jsx:284` |
| [FE-39](#fe-39) | Rendah | ui | Timeline tracking menyorot entri paling lama sebagai status terkini | `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:415` |
| [FE-40](#fe-40) | Rendah | bug | setTimeout navigasi di LoginPage tidak dibersihkan, plus navigasi memakai `<a href>` dan `window.location` (full reload) | `Frontend/NusaCart/src/pages/LoginPage.jsx:85` |
| [FE-41](#fe-41) | Rendah | bug | Detail SellerDashboard: 'Total Produk' hanya menghitung satu halaman, request hitung produk per kategori duplikat, dan validasi stok 0 | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:280` |
| [FE-42](#fe-42) | Rendah | performance | Tanpa code-splitting: semua halaman, termasuk SellerDashboard dan chart.js, dimuat di bundle awal (~920 KB) | `Frontend/NusaCart/src/pages/routes.jsx:19` |
| [FE-44](#fe-44) | Rendah | ux | Interceptor memunculkan alert() blocking untuk setiap 403 | `Frontend/NusaCart/src/services/api.js:133` |
| [FE-45](#fe-45) | Rendah | tech-debt | NotificationSystem tidak bisa dipakai karena state hook lokal di Layout dan tidak ada context | `Frontend/NusaCart/src/pages/layout.jsx:8` |
| [FE-46](#fe-46) | Rendah | tech-debt | ESLint gagal (83 masalah) dan konfigurasi minim | `Frontend/NusaCart/eslint.config.js:23` |
| [FE-47](#fe-47) | Rendah | tech-debt | Key list memakai index atau field yang tidak ada | `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:188` |
| [FE-49](#fe-49) | Rendah | tech-debt | Tag <style> yang sama diinjeksi berulang di level modul pada tiga halaman auth | `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:28` |

### FE-01

**Keranjang macet di spinner tanpa akhir setelah 'Tambah ke Keranjang' (isLoading tidak pernah di-reset)**

- **Severity:** Kritis · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/cartStore.js:123`
- **Verifikasi:** terkonfirmasi — cartStore.js:114 sets isLoading=true, then fetchCartItems returns early at :48 because isLoading is true. Nothing on the success path sets it back to false, and isLoading is not persisted (partialize only keeps products/checkoutItems). Navbar/footer use SPA navigate('/cart'), so CartPage shows the spinner forever and its mount fetch also no-ops until a full reload.

**Bukti:**

```
cartStore.js:114 `set({ isLoading: true, error: null });`
cartStore.js:123 `await get().fetchCartItems();`
cartStore.js:48 `if (currentState.isLoading) return; // Prevent concurrent calls`
CartPage.jsx:64 `if (isLoading) {` (render spinner)
```

**Dampak:** `addProductToCart` mengeset `isLoading=true` lalu memanggil `fetchCartItems`, yang langsung return karena `isLoading` sudah true. Tidak ada jalur yang mengembalikan `isLoading` ke false. Akibatnya, dalam sesi SPA yang sama, setelah menambah produk dari ProductDetail/WishlistPage, halaman /cart hanya menampilkan 'Memuat keranjang...' dan `fetchCartItems()` saat mount juga tidak jalan. User tidak bisa checkout sampai reload penuh. Alur pembelian utama jadi rusak.

**Saran perbaikan:** Pisahkan flag loading per aksi, atau panggil fetch internal yang tidak memeriksa guard. Contoh:
```js
addProductToCart: async (productId, quantity = 1) => {
  set({ isAdding: true, error: null });
  try {
    await cartAPI.add({ productId, quantity });
    await get().fetchCartItems({ force: true });
  } catch (e) { set({ error: msg(e) }); throw e; }
  finally { set({ isAdding: false }); }
},
fetchCartItems: async ({ force = false } = {}) => {
  if (get().isLoading && !force) return;
  set({ isLoading: true });
  try { ... } finally { set({ isLoading: false }); }
}
```

### FE-02

**Pembayaran hanya simulasi dan selalu 'berhasil', backend tidak pernah dipanggil**

- **Severity:** Kritis · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:91`
- **Verifikasi:** terkonfirmasi — PaymentPage.jsx:91-94 only does setTimeout and then 'success'. No paymentAPI call exists outside the unrouted OrderManager. Correction: the order does not stay PENDING. OrderService.placeOrder already sets paymentStatus="PAID" and orderStatus="PROCESSING" at creation, so every order is marked paid with no payment, which is worse.

**Bukti:**

```
// Simulate payment processing for now
await new Promise(resolve => setTimeout(resolve, 2000));
// For demo purposes, always succeed
setPaymentStep('success');
```

**Dampak:** User melihat 'Pembayaran Berhasil' padahal tidak ada transaksi, dan status pesanan di backend tetap PENDING (`paymentAPI.updatePaymentStatus` tidak dipanggil dari halaman mana pun yang bisa diakses). Pembeli mengira sudah bayar, penjual tidak menerima uang. Data pesanan dan keuangan jadi tidak konsisten.

**Saran perbaikan:** Integrasikan payment gateway (mis. Midtrans/Xendit Snap). Backend membuat transaksi dan mengembalikan token/redirect URL, frontend hanya membuka halaman gateway, dan status PAID hanya diset oleh webhook backend. Contoh:
```js
const { data } = await api.post(`/api/payments/orders/${orderId}/charge`, { paymentMethodId });
window.snap.pay(data.snapToken, { onSuccess: () => navigate('/orders'), onError: () => setPaymentStep('failed') });
```
Selama gateway belum ada, jangan tampilkan 'berhasil'; tampilkan status 'Menunggu Pembayaran'.

### FE-08

**Alur lupa password: password baru dikirim sebelum verifikasi, dan konfirmasi OTP tidak terikat ke email**

- **Severity:** Kritis (awal: Tinggi) · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/pages/ForgetPasswordPage.jsx:151`
- **Verifikasi:** terkonfirmasi — forget_password stores the attacker-chosen newPassword. confirm_forget_password takes only the code, and UserService.confirmForgetPassword matches it against every pending entry. The code is a 4-digit Random (9000 values) valid for 5 minutes, with no attempt limit or rate limit. That allows unauthenticated account takeover by brute force, so critical.

**Bukti:**

```
ForgetPasswordPage.jsx:109-112 `api.post("/api/auth/forget_password", { email: formData.email, newPassword: formData.newPassword })`
ForgetPasswordPage.jsx:151-153 `api.post("/api/auth/confirm_forget_password", { verificationCode: parseInt(formData.verificationCode) })`
UserService.java:334-335 `for (Map.Entry<String, VerificationData> entry : pendingPasswordChanges.entrySet()) { if (entry.getValue().getVerificationCode() == verificationCodeInput) {`
```

**Dampak:** Penyerang bisa memulai reset untuk email korban dengan password pilihannya sendiri. Langkah konfirmasi hanya mengirim kode 4 digit (1000-9999) tanpa email, dan backend mencocokkannya ke semua reset yang tertunda. Brute-force maksimal 9000 percobaan cukup untuk menerapkan password penyerang ke akun korban (account takeover). Bisa juga mengenai akun lain yang kebetulan punya kode sama.

**Saran perbaikan:** Ubah kontraknya: langkah 1 hanya `{ email }` untuk mengirim OTP. Langkah 2 `{ email, verificationCode, newPassword }`. Backend mencari OTP berdasarkan email, membatasi jumlah percobaan (mis. 5x lalu kunci), dan memakai OTP 6 digit dari `SecureRandom`. Frontend:
```js
await authAPI.confirmForgotPassword({ email: formData.email, verificationCode: formData.verificationCode, newPassword: formData.newPassword });
```

### FE-03

**Tombol 'Lanjut ke Pembayaran' tidak dicegah double-submit sehingga pesanan bisa ganda**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:422`
- **Verifikasi:** terkonfirmasi — The button at CheckoutPage.jsx:421-426 has no disabled/submitting state and handleCreateOrder has no re-entry guard. OrderService.placeOrder has no idempotency. Each extra POST creates another order already marked PAID, deducts stock again and uses up promo usageLimit again, and there is no cancel flow.

**Bukti:**

```
<button
    onClick={handleCreateOrder}
    className="w-full mt-6 bg-red-600 text-white py-3 rounded-lg font-semibold hover:bg-red-700 transition-colors"
>
```

**Dampak:** `handleCreateOrder` menjalankan validasi promo (request jaringan) lalu `createOrder`. Selama itu tombol tetap aktif. Double-click atau koneksi lambat akan mengirim beberapa POST /api/orders, sehingga terbentuk pesanan duplikat dan stok terpotong ganda.

**Saran perbaikan:** Tambahkan state `submitting`, lalu disable tombol dan guard di handler:
```js
const [submitting, setSubmitting] = useState(false);
const handleCreateOrder = async () => {
  if (submitting) return;
  setSubmitting(true);
  try { ... } finally { setSubmitting(false); }
};
<button disabled={submitting} ...>{submitting ? 'Memproses...' : 'Lanjut ke Pembayaran'}</button>
```
Idealnya kirim juga header `Idempotency-Key` (UUID per checkout) dan backend menolak duplikat.

### FE-07

**Path file lama yang dihapus ditentukan klien lewat `oldImageUrl` (memungkinkan penghapusan file sembarang)**

- **Severity:** Tinggi · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/components/ImageUpload.jsx:56`
- **Verifikasi:** terkonfirmasi — ImageUpload sends a client-controlled oldImageUrl. ImageUploadService.deleteOldImage does Paths.get(baseUploadDir, substring) with no normalize/startsWith check and no ownership check, then Files.delete. Any USER/SELLER can delete other users' uploads, or files outside the upload dir via '/uploads/../..'. This is a backend bug; the frontend contract enables it.

**Bukti:**

```
ImageUpload.jsx:56 `formData.append('oldImageUrl', currentImageUrl);`
ImageUploadService.java:137-141 `String relativePath = oldImageUrl.substring("/uploads/".length()); Path oldFilePath = Paths.get(baseUploadDir, relativePath); ... Files.delete(oldFilePath);`
```

**Dampak:** Frontend mengirim path file yang akan dihapus, dan backend langsung menghapusnya tanpa normalisasi atau cek kepemilikan. User yang login bisa mengirim `oldImageUrl=/uploads/products/<file-milik-toko-lain>.jpg` atau `/uploads/../...` untuk menghapus gambar orang lain atau file di luar folder upload (path traversal).

**Saran perbaikan:** Jangan kirim `oldImageUrl` dari klien. Backend harus mengambil URL lama dari entitas milik user yang sedang login (user.profilePicture, toko.profilePictureToko), lalu memvalidasinya:
```java
Path p = base.resolve(rel).normalize();
if (!p.startsWith(base)) throw new SecurityException();
```
Di frontend, hapus baris `formData.append('oldImageUrl', ...)`.

### FE-10

**Paginasi 'Semua Produk' rusak karena key `getAll` duplikat di productAPI**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/services/api.js:307`
- **Verifikasi:** terkonfirmasi — api.js has two getAll keys and the second (params object) wins. productStore.fetchProducts calls getAll(validPage, validSize), so params.page/size are undefined and every request is page=0&size=12. ProductsPage without filters always shows page 1, and `data.currentPage || validPage` hides that because the backend returns 0.

**Bukti:**

```
api.js:303 `getAll: (page = 0, size = 12) => api.get(\`/api/products?page=${page}&size=${size}\`),`
api.js:307 `getAll: (params = {}) => {`
productStore.js:38 `const response = await productAPI.getAll(validPage, validSize);`
productStore.js:46 `currentPage: data.currentPage || validPage,`
```

**Dampak:** Definisi kedua menimpa yang pertama (ESLint no-dupe-keys). `fetchProducts(page, size)` mengirim angka sebagai `params`, sehingga `params.page` undefined dan request selalu `page=0&size=12`. Di ProductsPage (tanpa filter), pindah ke halaman 2, 3, dan seterusnya selalu menampilkan produk halaman 1. Backend mengembalikan `currentPage: 0` (falsy), sehingga UI menampilkan nomor halaman yang diminta padahal isinya halaman 1. HomePage `fetchProducts(0, 4)` juga mengambil 12 item.

**Saran perbaikan:** Hapus definisi pertama dan panggil dengan objek:
```js
// productStore.fetchProducts
const response = await productAPI.getAll({ page: validPage, size: validSize });
...
currentPage: data.currentPage ?? validPage,
```
Gunakan `??` (bukan `||`) di semua mapping paginasi (productStore, categoryStore, tokoStore).

### FE-12

**Chat tidak real: daftar percakapan palsu dari 10 toko pertama, pesan di-cache permanen tanpa polling**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/chatStore.js:35`
- **Verifikasi:** terkonfirmasi — fetchConversations builds mock conversations from tokoAPI.getAll(0,10) with fake lastMessage text. fetchMessages returns the cache when it is non-empty and nothing polls. ChatController has only /send, /report and /history, so a seller has no way to list the buyers who messaged them.

**Bukti:**

```
chatStore.js:34 `// For now, use toko API to get stores and create mock conversations`
chatStore.js:35 `const response = await tokoAPI.getAll(0, 10);`
chatStore.js:121-123 `// Return cached messages if available` `if (messages[conversationId] && messages[conversationId].length > 0) { return messages[conversationId]; }`
```

**Dampak:** Daftar chat bukan lawan bicara sebenarnya, melainkan 10 toko pertama dengan 'lastMessage' palsu ('Promo menarik hari ini!'). Penjual tidak bisa melihat pembeli yang mengirim pesan, sehingga tidak bisa membalas. `fetchMessages` hanya mengambil riwayat sekali, dan tidak ada polling atau WebSocket, sehingga balasan baru tidak pernah muncul tanpa reload penuh. Fitur chat pembeli-penjual tidak berfungsi.

**Saran perbaikan:** Tambahkan endpoint backend `GET /api/chat/conversations` (distinct lawan bicara + pesan terakhir + unread). Ganti mock dengan endpoint itu. Untuk pesan baru, pakai WebSocket/STOMP (Spring) atau polling sementara:
```js
useEffect(() => {
  if (!currentConversation?.id) return;
  const t = setInterval(() => fetchMessages(currentConversation.id, { force: true }), 5000);
  return () => clearInterval(t);
}, [currentConversation?.id]);
```

### FE-13

**Tidak ada UI bagi penjual untuk mengelola pesanan (status, resi/tracking)**

- **Severity:** Tinggi · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:178`
- **Verifikasi:** terkonfirmasi — SellerDashboard sidebarItems has no orders menu. updateOrderStatus/trackingAPI.add are used only in OrderManager, which is rendered only by DemoPage, and DemoPage is not in routes.jsx. The backend also has no seller-orders endpoint, so sellers cannot move orders to SHIPPED/DELIVERED and the review UI gated on DELIVERED never appears.

**Bukti:**

```
SellerDashboard.jsx:178-186 sidebarItems: `beranda, produk, kategori, chat, customers, analisis, help` (tanpa menu pesanan)
DemoPage.jsx:15 `{ id: 'orders', label: 'Order Management', component: OrderManager },` (DemoPage tidak terdaftar di routes.jsx)
```

**Dampak:** Pemanggilan `paymentAPI.updateOrderStatus` dan `trackingAPI.add` hanya ada di `OrderManager`, yang dipakai di DemoPage yang tidak punya route. Penjual tidak bisa mengonfirmasi, mengirim, atau menginput tracking. Pesanan terhenti di status awal, modal 'Lacak Pesanan' pembeli selalu kosong, dan tombol review (yang butuh DELIVERED) tidak pernah tersedia.

**Saran perbaikan:** Tambahkan menu 'Pesanan' di SellerDashboard yang memanggil endpoint khusus penjual (mis. `GET /api/seller/orders`). Sediakan aksi ubah status (CONFIRMED, SHIPPED, DELIVERED) dan form tracking dengan state React (bukan `document.getElementById` seperti di OrderManager.jsx:313). Backend wajib memverifikasi bahwa item pesanan milik toko penjual.

### FE-04

**Data user sebelumnya bocor setelah logout atau ganti akun (cart, wishlist, chat, order tidak dibersihkan)**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/stores/authStore.js:89`
- **Verifikasi:** terkonfirmasi — logout() only clears auth state and removes 'userLoginStatus'. cart-storage and wishlist-storage stay in localStorage, and chatStore (messages, currentConversation) is never cleared. profile.jsx logs out with SPA navigate('/login'), so user B logging in on the same tab gets A's cached chat from fetchMessages and A's persisted checkoutItems. This needs a shared device, so medium rather than high.

**Bukti:**

```
authStore.js:89 `localStorage.removeItem('userLoginStatus');`
cartStore.js:285 `name: 'cart-storage',`
wishlistStore.js:265 `name: 'wishlist-storage',`
chatStore.js:121 `// Return cached messages if available`
```

**Dampak:** `logout()` hanya menghapus `userLoginStatus`. `cart-storage` (produk, harga, checkoutItems) dan `wishlist-storage` tetap ada di localStorage. Store in-memory (chatStore.messages, orderStore, sellerStore, trackingStore) juga tidak di-reset, padahal logout di profile.jsx memakai navigasi SPA tanpa reload. Kalau user B login di perangkat atau tab yang sama, ia bisa melihat riwayat chat A (fetchMessages mengembalikan cache), checkoutItems A di /checkout, dan wishlist A. Ini kebocoran privasi.

**Saran perbaikan:** Buat fungsi `resetAllStores()` dan panggil saat logout, saat refresh gagal, dan saat userId berubah:
```js
export const resetAllStores = () => {
  useCartStore.getState().clearCart();
  useWishlistStore.getState().clearWishlist();
  useChatStore.getState().clearChatData();
  useOrderStore.getState().resetStore();
  useTrackingStore.getState().resetStore();
  useReviewStore.getState().resetStore();
  ['cart-storage','wishlist-storage'].forEach(k => localStorage.removeItem(k));
};
```
Atau beri namespace persist per user (`name: \`cart-${userId}\``). Jangan simpan data cart di localStorage, karena sumber kebenarannya server.

### FE-05

**Interceptor refresh token: request antre bisa menggantung selamanya, ada race multi-tab, dan user anonim mendapat alert 'sesi berakhir'**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/services/api.js:150`
- **Verifikasi:** terkonfirmasi — proactiveTokenRefresh sets isRefreshing=true but never calls processQueue, so a 401 queued during it never settles. AuthService.refreshToken deletes the old refresh token, so concurrent refreshes from two tabs can fail. An anonymous GET /api/cart returns 401 (anyRequest().authenticated), triggers a refresh that is bound to fail, and shows the 'session' alert and redirect. The hang window is narrow, so medium.

**Bukti:**

```
api.js:68 `if (isRefreshing) {` ... `failedQueue.push({ resolve, reject });`
api.js:150 `isRefreshing = true;` (di proactiveTokenRefresh, tanpa processQueue)
api.js:113 `alert('Sesi Anda telah berakhir. Silakan login kembali.');`
api.js:120 `window.location.href = '/login';`
```

**Dampak:** (1) `proactiveTokenRefresh` mengeset `isRefreshing=true` tetapi tidak pernah memanggil `processQueue`. Setiap request yang kena 401 selama refresh proaktif dimasukkan ke `failedQueue` dan promise-nya tidak pernah resolve/reject, sehingga spinner menggantung. (2) Tiap tab punya `isRefreshing` sendiri, sementara backend merotasi dan menghapus refresh token lama (AuthService.refreshToken). Dua tab yang refresh bersamaan bisa membuat salah satunya gagal dan user dipaksa logout. (3) User yang belum login lalu membuka /cart (backend 401) memicu refresh yang pasti gagal, kemudian muncul alert 'Terjadi masalah dengan autentikasi' dan redirect paksa. (4) `/api/auth/logout` tidak dikecualikan dari logika refresh.

**Saran perbaikan:** Gunakan satu promise refresh bersama untuk interceptor dan refresh proaktif:
```js
let refreshPromise = null;
const refresh = () => (refreshPromise ??= axios.post(`${API}/api/auth/refresh`, {}, { withCredentials: true })
  .finally(() => { refreshPromise = null; }));
// interceptor
if (isAuthError && !cfg._retry && !isAuthEndpoint(cfg.url)) {
  cfg._retry = true;
  await refresh();
  return api(cfg);
}
```
Lewati refresh jika `useAuthStore.getState().isLoggedIn === false`. Sinkronkan antar tab dengan `BroadcastChannel`/`navigator.locks`. Ganti `alert` dengan toast lalu `router.navigate('/login')`.

### FE-06

**Password plaintext dicetak ke console browser**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/components/EditProfile.jsx:115`
- **Verifikasi:** terkonfirmasi — EditProfile.jsx:115 logs the full formData (currentPassword/newPassword/confirmPassword) during the password OTP flow. UserRegisterPage.jsx:88 logs the register payload including the password. The exposure is limited to the local console, so medium.

**Bukti:**

```
EditProfile.jsx:115 `console.log('Form data:', formData);` (berisi currentPassword, newPassword, confirmPassword)
UserRegisterPage.jsx:88 `console.log("Sending data to server:", formData);` (berisi password)
```

**Dampak:** Password lama dan baru ikut tercetak di DevTools console. Data ini bisa terekam oleh tool monitoring/session-replay, ekstensi browser, atau orang lain di perangkat bersama. Ini melanggar praktik dasar penanganan kredensial.

**Saran perbaikan:** Hapus kedua log tersebut. Tambahkan aturan lint dan strip console di build produksi:
```js
// eslint.config.js
rules: { 'no-console': ['error', { allow: ['error'] }] }
// vite.config.js
esbuild: { drop: mode === 'production' ? ['console', 'debugger'] : [] }
```

### FE-09

**'Tambah ke Keranjang' di halaman toko selalu gagal (`addToCart` tidak ada di store) dan toast tidak pernah muncul**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:53`
- **Verifikasi:** terkonfirmasi — cartStore has no addToCart, so TokoPage.jsx:120 throws a TypeError that is caught and passed to toast.error. No <Toaster/> is mounted anywhere (grep), so the failure is silent. ProductCard ignores onAddToCart/onToggleWishlist, so the default grid mode has no working cart button. Users can still add from ProductDetail, so medium.

**Bukti:**

```
TokoPage.jsx:53 `const { addToCart } = useCartStore();`
TokoPage.jsx:120 `await addToCart(product.productId, 1);`
TokoPage.jsx:27 `import { toast } from 'react-hot-toast';` (tidak ada <Toaster/> di seluruh app)
ProductCard.jsx:6 `const ProductCard = ({ product, disabled = false, onAddToCart, onToggleWishlist }) => {` (prop tidak pernah dipakai)
```

**Dampak:** cartStore hanya punya `addProductToCart`, sehingga `addToCart` bernilai `undefined` dan pemanggilannya melempar TypeError. Error itu ditangkap lalu `toast.error(...)` dipanggil, tetapi `<Toaster/>` tidak pernah di-mount, jadi user tidak melihat apa-apa. Di mode grid, `ProductCard` mengabaikan `onAddToCart`/`onToggleWishlist`. Akibatnya fitur keranjang dan wishlist di TokoPage tidak berfungsi dan gagal tanpa pesan.

**Saran perbaikan:** ```js
const addProductToCart = useCartStore(s => s.addProductToCart);
await addProductToCart(product.productId, 1);
```
Mount `<Toaster position="top-right" />` sekali di `Layout`, lalu ganti semua `alert()` dengan toast. Di `ProductCard`, panggil `onAddToCart?.(product)` pada tombol yang relevan, atau hapus prop yang tidak dipakai.

### FE-11

**Gagal tambah ke keranjang tetap dilaporkan 'berhasil', dan tombol tidak pernah disable**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/ProductDetail.jsx:99`
- **Verifikasi:** terkonfirmasi — addProductToCart catches and never rethrows, so ProductDetail always shows the success alert. The store has no 'loading' field, so cartLoading is undefined and the button is never disabled. CartService.addToCart increments quantity, so repeated clicks add more. Note that the backend has no stock check on add, so the 'stok habis' example does not occur; errors are product-not-found, 500 or network.

**Bukti:**

```
cartStore.js:124-128 `} catch (error) { console.error('Error adding to cart:', error); set({ error: ..., isLoading: false }); }` (tidak throw)
ProductDetail.jsx:27 `const { addProductToCart, loading: cartLoading } = useCartStore();`
ProductDetail.jsx:99-100 `await addProductToCart(currentProduct.productId, quantity);` `alert('Product added to cart successfully!');`
```

**Dampak:** `addProductToCart` menelan error (stok habis, 401, 500), sehingga ProductDetail selalu menampilkan alert sukses. Store tidak punya field `loading` (namanya `isLoading`), jadi `cartLoading` selalu undefined dan tombol 'Tambah ke Keranjang' tidak pernah disable. Klik berulang mengirim POST /api/cart berkali-kali.

**Saran perbaikan:** Lempar ulang error di store dan gunakan selector yang benar:
```js
} catch (error) { set({ error: msg(error) }); throw error; }
// ProductDetail
const addProductToCart = useCartStore(s => s.addProductToCart);
const isAdding = useCartStore(s => s.isAdding);
```

### FE-14

**Total yang ditampilkan untuk dibayar dihitung di klien dan menimpa total dari server**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:188`
- **Verifikasi:** terkonfirmasi — Correction: nothing from the server is overwritten. POST /api/orders returns only {message: 'Order placed successfully'} (OrderController returns Map<String,String>), so there is no server total or id, and orderId ends up undefined. The core point holds: PaymentPage shows a total computed on the client (float discount, possibly stale prices) as the amount to pay.

**Bukti:**

```
CheckoutPage.jsx:107 `const discount = subtotal * (promo.discountPercentage / 100);`
CheckoutPage.jsx:184-188 `...result,` `orderId: result.orderId || result.id,` `subtotal,` `shippingCost,` `total,`
PaymentPage.jsx:248 `Jumlah: Rp {(orderData?.total || order?.total || 0).toLocaleString('id-ID')}`
```

**Dampak:** `result.total` dari backend (OrderResponseDTO.total) ditimpa oleh `total` hasil hitungan klien, yang memakai harga dari `cart-storage` yang bisa sudah basi dan diskon float. Instruksi transfer bank menampilkan nominal yang bisa berbeda dari tagihan sebenarnya, dan diskon bisa tampil dengan pecahan rupiah (mis. 'Rp 12.345,67').

**Saran perbaikan:** Jadikan server satu-satunya sumber nilai uang:
```js
navigate(`/payment/${result.id}`, { state: { orderData: result } });
// PaymentPage: tampilkan result.total, result.discount; atau GET /api/orders/{id}
```
Untuk pratinjau di checkout, minta backend menghitung (`POST /api/orders/preview`) atau minimal `Math.round()` dan beri label 'estimasi'.

### FE-15

**Field alamat utama salah nama (`isUtama` vs JSON `utama`), alamat utama tidak pernah terdeteksi**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:65`
- **Verifikasi:** terkonfirmasi — AddressDTO has `private boolean isUtama` with Lombok @Data, which generates isUtama()/setUtama(), so Jackson uses the property name 'utama'. AddressList correctly reads .utama, but CheckoutPage and AddressSelectionModal read .isUtama, which is always undefined. The modals send isUtama, which Jackson ignores, so 'jadikan utama' on create has no effect.

**Bukti:**

```
CheckoutPage.jsx:65 `const primaryAddress = addresses.find(addr => addr.isUtama) || addresses[0];`
AddressList.jsx:75 `{address.utama && (`
AddressDTO.java:41 `private boolean isUtama;` (Lombok @Data → getter isUtama() → JSON "utama")
```

**Dampak:** Jackson menserialisasi field ini sebagai `utama`, sehingga `addr.isUtama` selalu undefined. Checkout selalu memilih `addresses[0]` (bukan alamat utama), badge 'Alamat Utama' di Checkout dan AddressSelectionModal tidak pernah tampil, dan checkbox 'Jadikan alamat utama' (dikirim sebagai `isUtama`) diabaikan backend.

**Saran perbaikan:** Seragamkan kontraknya. Di backend tambahkan `@JsonProperty("isUtama") private boolean isUtama;`, atau di frontend gunakan `utama` secara konsisten:
```js
const primary = addresses.find(a => a.utama ?? a.isUtama) || addresses[0];
```
Tambahkan tipe/DTO bersama (JSDoc/TypeScript) agar ketidakcocokan seperti ini terdeteksi.

### FE-16

**Komponen modal didefinisikan di dalam SellerDashboard sehingga remount tiap render dan input form hilang**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:426`
- **Verifikasi:** terkonfirmasi — PreviewImage, ProductModal, StoreModal, CategoryModal and CategoryManagementModal are declared inside SellerDashboard (lines 298-1348), so every parent render creates a new component type and remounts the modal, losing its state. The effect depends on the `user` object, which checkAuthStatus replaces every 5 minutes. The productFormBackup localStorage workaround confirms the problem.

**Bukti:**

```
SellerDashboard.jsx:298 `const PreviewImage = React.memo(({ file, index, onRemove }) => {`
SellerDashboard.jsx:426 `const ProductModal = React.memo(({ show, onClose, onSave, product, tokoId, onCategoryAdded, newCategoryId }) => {`
SellerDashboard.jsx:445 `const backup = localStorage.getItem('productFormBackup');`
SellerDashboard.jsx:111 `}, [isLoggedIn, user, currentPage, searchTerm, fetchStoreAndProducts]);`
```

**Dampak:** Setiap render SellerDashboard membuat tipe komponen baru, sehingga React meng-unmount dan me-mount ulang ProductModal, StoreModal, CategoryModal, dan PreviewImage. State form, gambar terpilih, dan fokus hilang, dan `React.memo` tidak berguna. Pemicunya bisa interval `checkAuthStatus` tiap 5 menit, yang mengganti objek `user` dan memicu effect refetch. Penjual yang sedang mengisi produk bisa kehilangan input. Workaround backup ke localStorage menandakan masalah ini.

**Saran perbaikan:** Pindahkan setiap modal ke file sendiri di `components/seller/` dan kirim data lewat props atau store. Ganti dependency effect ke `user?.userId`:
```js
// components/seller/ProductModal.jsx
export default function ProductModal({ show, product, categories, onSave, onClose }) { ... }
// SellerDashboard
useEffect(() => { ... }, [isLoggedIn, user?.userId, currentPage, searchTerm]);
```
Setelah itu, hapus mekanisme `productFormBackup`.

### FE-18

**Base URL API dan gambar di-hardcode `http://localhost:6060` (37 tempat), tanpa env var, proxy, atau HTTPS**

- **Severity:** Sedang · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/services/api.js:4`
- **Verifikasi:** terkonfirmasi — grep finds 37 occurrences of localhost:6060 across 19 files. main.jsx and api.js hard-code the base URL, there is no import.meta.env usage, and vite.config.js has no proxy.

**Bukti:**

```
api.js:4 `baseURL: 'http://localhost:6060',`
api.js:88 `axios.post('http://localhost:6060/api/auth/refresh', ...`
main.jsx:7 `axios.defaults.baseURL = "http://localhost:6060";`
cartStore.js:60 `await fetch(\`http://localhost:6060/api/toko/${storeId}\`);`
navbar.jsx:32 `? \`http://localhost:6060${user.profilePicture}\``
```

**Dampak:** Build produksi tetap memanggil localhost, sehingga app tidak bisa di-deploy tanpa mengubah 37 baris di 19 file. Jika frontend dilayani lewat HTTPS, terjadi mixed content (request diblokir). Cookie `SameSite=Strict` dari backend tidak terkirim kalau frontend dan API berbeda situs. Beberapa URL gambar (SellerDashboard.jsx:1417, navbar.jsx:32) juga tidak memeriksa URL absolut.

**Saran perbaikan:** Gunakan env dan helper tunggal:
```js
// .env.development: VITE_API_URL=http://localhost:6060
export const API_URL = import.meta.env.VITE_API_URL ?? '';
export const assetUrl = (p) => !p ? null : /^https?:\/\//.test(p) ? p : `${API_URL}${p}`;
```
Di dev, pakai proxy agar same-origin:
```js
server: { proxy: { '/api': 'http://localhost:6060', '/uploads': 'http://localhost:6060' } }
```

### FE-20

**addressStore menelan error sehingga modal alamat menutup seolah sukses walaupun gagal**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/addressStore.js:41`
- **Verifikasi:** terkonfirmasi — addAddress/updateAddress/deleteAddress/setMainAddress in addressStore only set error and never throw. AddressModal.jsx:31-37 therefore always runs onSuccess/onClose, so on a backend validation failure the modal closes and the input is lost.

**Bukti:**

```
addressStore.js:40-41 `} catch (err) {` `set({ error: err.response?.data?.message || 'Gagal menambah alamat.' });` (tanpa throw)
AddressModal.jsx:34-37 `await addAddress({ ...formData, userId: user.userId });` `if (onSuccess) onSuccess();` `onClose();`
```

**Dampak:** add, update, delete, dan setMain alamat tidak pernah melempar error. Blok `catch` di AddressModal dan AddressSelectionModal tidak pernah jalan, sehingga form ditutup dan di-reset walaupun validasi backend gagal (mis. kode pos kosong). Input user hilang dan pesan error tidak terlihat.

**Saran perbaikan:** Lempar ulang error setelah set state:
```js
} catch (err) {
  const msg = err.response?.data?.message || 'Gagal menambah alamat.';
  set({ error: msg });
  throw new Error(msg);
}
```
Hapus juga `userId` dari payload, karena AddressDTO tidak punya field tersebut.

### FE-23

**Hasil pencarian baru tidak tampil setelah filter pernah diterapkan**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/SearchPage.jsx:190`
- **Verifikasi:** terkonfirmasi — isFiltering is reset only in handleClearFilters. The searchName effect refetches results but leaves isFiltering true, so displayResults keeps showing the old filteredResults. searchStore has no abort or request-id guard against out-of-order responses.

**Bukti:**

```
SearchPage.jsx:63-67 `if (!isFiltering) { setFilteredResults(results); }`
SearchPage.jsx:190 `const displayResults = isFiltering ? filteredResults : results;`
```

**Dampak:** Setelah 'Terapkan Filter', `isFiltering` tetap true. Jika user mencari kata baru dari navbar, `results` berubah tetapi yang ditampilkan masih `filteredResults` lama, dan filter lama tidak di-reset. Selain itu, jika `name` kosong, hasil lama tetap tampil, dan response yang datang tidak berurutan dari searchStore bisa menimpa hasil query terbaru.

**Saran perbaikan:** Reset filter saat query berubah dan abaikan response lama:
```js
useEffect(() => {
  setIsFiltering(false);
  setFilters(f => ({ ...initialFilters, productName: searchName }));
  if (searchName) fetchSearchResults(searchName);
}, [searchName]);
// searchStore: simpan requestId/AbortController dan abaikan response usang
```

### FE-29

**Pencarian di dashboard penjual memakai pencarian produk global (produk toko lain ikut tampil)**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/sellerStore.js:46`
- **Verifikasi:** terkonfirmasi — sellerStore.js:45-47 switches to /api/products/search, and ProductService.searchProductsByName uses findByProductNameContainingIgnoreCase across all stores, with no toko filter and no pagination. Products from other stores appear in 'Produk Saya' with Edit/Delete buttons.

**Bukti:**

```
if (searchTerm) {
  prodUrl = `/api/products/search?name=${encodeURIComponent(searchTerm)}`;
}
```

**Dampak:** Saat penjual mengetik di kolom cari, daftar 'Produk Saya' berisi produk seluruh marketplace lengkap dengan tombol Edit dan Hapus. Ini membingungkan dan berisiko (bergantung pada backend untuk menolak). Paginasi juga hilang karena endpoint search tidak berpaginasi.

**Saran perbaikan:** Gunakan filter berbasis toko:
```js
const prodRes = await productAPI.getAll({ tokoId: toko.idToko, productName: searchTerm || undefined, page: page - 1, size: itemsPerPage, activeOnly: false });
```

### FE-30

**Tombol 'Chat Penjual' di TokoPage tidak membuka percakapan toko tersebut**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:157`
- **Verifikasi:** terkonfirmasi — TokoPage navigates to /chat?storeId=..., but ChatPage imports only useNavigate and never reads search params, so no conversation opens. Via ChatButton, fetchConversations (lastFetchTime null) overwrites the conversations list with the first 10 stores, so a newly started conversation can disappear from the sidebar.

**Bukti:**

```
TokoPage.jsx:157 `navigate(\`/chat?storeId=${currentStore.idToko}&storeName=${encodeURIComponent(currentStore.namaToko)}\`);`
ChatPage.jsx:2 `import { useNavigate } from "react-router-dom";` (query string tidak pernah dibaca)
chatStore.js:28 cache dilewati saat `lastFetchTime` null, lalu `conversations` diganti mock
```

**Dampak:** ChatPage tidak membaca `storeId`/`storeName`, sehingga user mendarat di daftar chat tanpa toko yang dimaksud. Lewat ChatButton, percakapan yang dibuat `startConversation` bisa hilang dari daftar karena `fetchConversations` menimpa list dengan 10 toko pertama.

**Saran perbaikan:** Baca query di ChatPage dan mulai percakapan:
```js
const [sp] = useSearchParams();
useEffect(() => {
  const id = Number(sp.get('storeId'));
  if (id) startConversation(id, sp.get('storeName')).then(setCurrentConversation);
}, [sp]);
```
Di `fetchConversations`, merge dengan percakapan yang sudah ada, jangan menimpa.

### FE-31

**`paymentMethodId` di-hardcode 1, sehingga metode bayar yang dipilih user tidak pernah tersimpan**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:165`
- **Verifikasi:** terkonfirmasi — CheckoutPage.jsx:165 hardcodes `paymentMethodId: 1`. PaymentPage only keeps the selection in local state and fakes success with a setTimeout. The backend (OrderService:39-47) stores that ID and has no endpoint to update it, so OrderHistory always shows method #1. The claim about wrong seller analytics is overstated: the analytics code never reads paymentMethod.

**Bukti:**

```
CheckoutPage.jsx:165 `paymentMethodId: 1, // Default payment method ID - will be selected properly in payment page`
PaymentPage.jsx:75-77 `const handlePaymentMethodSelect = (methodId) => { setSelectedPaymentMethod(methodId); ...` (tidak dikirim ke backend)
```

**Dampak:** Semua pesanan tercatat dengan metode pembayaran ID 1, sementara pilihan di PaymentPage hanya disimpan di state lokal. OrderHistory ('Pembayaran: {order.paymentMethod.name}') dan analitik penjual menampilkan metode yang salah.

**Saran perbaikan:** Pilih metode pembayaran di checkout sebelum order dibuat, atau tambahkan endpoint `PUT /api/orders/{id}/payment-method` yang dipanggil saat user memilih di PaymentPage. Validasi bahwa ID termasuk metode aktif.

### FE-43

**Perubahan email (identitas login) disimpan langsung tanpa OTP atau password**

- **Severity:** Sedang (awal: Rendah) · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/components/EditProfile.jsx:72`
- **Verifikasi:** terkonfirmasi — The EditProfile OTP gate covers only phone and password changes, and an email change goes through updateProfileDirect. Backend UserService.updateUserProfile sets the new email with only a uniqueness check, and login uses email. A hijacked session can therefore change the email and then use forgot-password to take over the account. Raised to medium; the backend also does not enforce OTP for phone changes.

**Bukti:**

```
EditProfile.jsx:72 `const isPhoneChanged = formData.phoneNumber !== user?.phoneNumber;` (tidak ada cek perubahan email)
EditProfile.jsx:209 `const response = await api.put('/api/user/update_profile', updateData);`
```

**Dampak:** Nomor HP dan password butuh OTP, tetapi email (yang dipakai untuk login dan reset password) bisa diganti tanpa verifikasi. Sesi yang dibajak atau perangkat yang ditinggal terbuka cukup untuk mengambil alih akun secara permanen.

**Saran perbaikan:** Masukkan perubahan email ke alur OTP (`changeType: 'email'`) atau minta `currentPassword`, dan kirim notifikasi ke email lama. Backend juga harus menolak perubahan email di `update_profile`.

### FE-17

**Tidak ada route guard terpusat: halaman privat dirender dulu, sebagian tidak dijaga, dan role diambil dari localStorage**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/pages/routes.jsx:77`
- **Verifikasi:** terkonfirmasi — There is no central guard and the per-page guards are useEffect-based and inconsistent. Correction: only /cart has no guard at all. /wishlist redirects in a useEffect and /chat renders a 'Please Login' screen. The backend still enforces auth, so this is mainly UX/tech-debt; low.

**Bukti:**

```
routes.jsx:77-78 `path: "/cart",` `element: <CartPage />,` (tanpa guard)
routes.jsx:105-106 `path: "/seller",` `element: <SellerDashboard />,`
SellerDashboard.jsx:92-107 cek `isLoggedIn`/role di dalam useEffect lalu `alert(...)` + `navigate('/profile')`
```

**Dampak:** /cart, /chat, dan /wishlist tidak dijaga. User anonim di /cart memicu 401, lalu alert 'masalah autentikasi' (lihat FE-05). Halaman yang dijaga (checkout, payment, profile, seller) memakai `useEffect`, sehingga UI privat sempat dirender sebelum redirect. Logika guard tersebar dan tidak konsisten (`!isLoggedIn`, `!user`, `user === null`). Role SELLER dibaca dari `user.role` di localStorage yang bisa diubah user (hanya memengaruhi UI, tetapi menyesatkan).

**Saran perbaikan:** Buat komponen guard dan bungkus route privat:
```jsx
function RequireAuth({ role, children }) {
  const { isLoggedIn, user } = useAuthStore();
  const loc = useLocation();
  if (!isLoggedIn) return <Navigate to="/login" replace state={{ from: loc }} />;
  if (role && !user?.role?.includes(role)) return <Navigate to="/profile" replace />;
  return children;
}
{ path: '/seller', element: <RequireAuth role="SELLER"><SellerDashboard/></RequireAuth> }
```
Atau gunakan `loader` React Router yang memanggil `/api/user/profile` untuk memvalidasi sesi.

### FE-19

**Lapisan API ganda (axios global, fetch mentah, dan instance `api`) yang melewati interceptor, plus kode promo tidak di-encode**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:92`
- **Verifikasi:** terkonfirmasi — There are multiple HTTP layers (global axios in Checkout/Register/Verify, raw fetch in SearchPage/cartStore). kuponCode is not encoded, discountStore/PromoCodeInput are unused, and authAPI.verifyRegistration is unused. However, the example impact is wrong: /api/discounts/** is permitAll, and the access_token cookie (maxAge 15 min) expires long before the JWT (10 h), so promo re-validation does not fail with an expired token.

**Bukti:**

```
CheckoutPage.jsx:92 `const res = await axios.get(\`/api/discounts/${kuponCode}\`);`
UserRegisterPage.jsx:89 `const response = await axios.post("/api/auth/register", formData);`
VerifyRegistrationPage.jsx:165 `const response = await axios.post("/api/auth/verify-registration", {`
SearchPage.jsx:107 `const response = await fetch(\`http://localhost:6060/api/products?${queryParams}\`, {`
```

**Dampak:** Request lewat `axios` global atau `fetch` tidak melalui refresh interceptor. Contohnya, validasi ulang promo di checkout dengan access token kedaluwarsa akan gagal ('Gagal memvalidasi kode promo') alih-alih me-refresh token. `kuponCode` dimasukkan ke path tanpa `encodeURIComponent` (input `../orders` mengubah endpoint). Logika promo terduplikasi: discountStore/PromoCodeInput ada tetapi tidak dipakai. Endpoint `authAPI.verifyRegistration` sudah ada tetapi tidak dipakai.

**Saran perbaikan:** Pakai satu klien (`api`) dan modul `*API` untuk semua request. Ganti `axios.get(...)` dengan `discountAPI.getByCode(kuponCode)` (sudah `encodeURIComponent`), `axios.post('/api/auth/register')` dengan `authAPI.register`, dan `fetch` di SearchPage dengan `productAPI.getAll(params)`. Hapus konfigurasi `axios.defaults` di main.jsx setelah migrasi.

### FE-22

**Pesan chat bisa terkirim ke user yang salah ketika info toko gagal dimuat**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/chatStore.js:226`
- **Verifikasi:** terkonfirmasi — chatStore.js:226 falls back to conversationId (an idToko) as receiverId when fetchStoreInfo returns null. TokoDTO does contain idSeller, so the fallback only happens when the store fetch fails (404/500, or the mock fallback storeId 1/2). Reachable but narrow, so low.

**Bukti:**

```
const sellerId = storeInfo?.idSeller || storeInfo?.seller?.userId || storeInfo?.sellerId || conversationId;
```

**Dampak:** `conversationId` adalah ID toko (`idToko`), bukan userId. Jika `fetchStoreInfo` gagal (mengembalikan null), pesan dikirim dengan `receiverId = idToko`, yaitu ke user yang userId-nya kebetulan sama dengan ID toko. Isi chat bisa bocor ke orang lain. Fallback mock (`storeId: 1`, `storeId: 2`) memperbesar risikonya.

**Saran perbaikan:** Jangan fallback ke ID toko. Batalkan pengiriman jika sellerId tidak diketahui:
```js
const sellerId = storeInfo?.idSeller;
if (!sellerId) throw new Error('Penjual tidak ditemukan, coba lagi.');
```
Terapkan hal yang sama di `fetchMessages` (baris 131) dan `ChatPage.handleOpenReport` (baris 76).

### FE-24

**Status 'expired' di halaman pembayaran tidak punya UI, pembayaran tetap bisa disubmit, dan pesanan tidak bisa dibayar ulang**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:50`
- **Verifikasi:** terkonfirmasi — 'expired' has no render branch, so it falls into the 'Detail Pembayaran' branch with the submit button enabled, and countdown stays 0 after switching method, so it never expires again. Corrections: refresh does not redirect, because React Router keeps location.state in history.state across reloads. Orders are created as PAID, not PENDING, so the 're-pay PENDING' point does not apply. Low, since payment is simulated anyway.

**Bukti:**

```
PaymentPage.jsx:50 `setPaymentStep('expired');`
PaymentPage.jsx:46 `if (paymentStep === 'details' && countdown > 0) {`
PaymentPage.jsx:8 `const { orderId } = useParams();` (tidak dipakai untuk memuat order)
PaymentPage.jsx:39-41 `if (!orderData) { navigate('/cart'); }`
```

**Dampak:** Saat timer habis, `paymentStep` menjadi 'expired' dan jatuh ke cabang render 'Detail Pembayaran', sehingga tombol 'Selesaikan Pembayaran' tetap aktif. 'Ganti Metode' lalu memilih lagi tidak me-reset countdown (tetap 0 dan tidak expired lagi). Karena order hanya diambil dari `location.state`, refresh halaman mengarahkan ke /cart. OrderHistory juga tidak punya tombol 'Bayar', sehingga pesanan PENDING tidak bisa dibayar lagi.

**Saran perbaikan:** Tambahkan render untuk `expired`, reset countdown saat memilih metode, dan muat order dari server berdasarkan `orderId`:
```js
if (paymentStep === 'expired') return <Expired onRetry={() => { setCountdown(600); setPaymentStep('select'); }} />;
useEffect(() => { if (!orderData && orderId) api.get(`/api/orders/${orderId}`).then(r => setOrder(r.data)); }, [orderId]);
```
Navigasikan dari checkout ke `/payment/${result.id}`, dan tambahkan tombol 'Bayar Sekarang' di OrderHistory untuk status PENDING.

### FE-25

**Nomor kartu, tanggal kedaluwarsa, dan CVV dikumpulkan di form React biasa**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:182`
- **Verifikasi:** terkonfirmasi — Card number, expiry and CVV are held in React state (PaymentPage.jsx:180-216) but are never sent, persisted or console-logged (the claim that they reach the console is wrong). The real issue is a misleading fake form, so low.

**Bukti:**

```
PaymentPage.jsx:182-183 `value={paymentDetails.cardNumber}` `onChange={(e) => setPaymentDetails(prev => ({ ...prev, cardNumber: e.target.value }))}`
PaymentPage.jsx:211 `value={paymentDetails.cvv}`
```

**Dampak:** Data kartu mentah tersimpan di state aplikasi, ikut terbawa ke console log, React DevTools, dan session-replay, dan masuk cakupan PCI-DSS. Selain itu, data tersebut tidak pernah dipakai, sehingga form ini menyesatkan user.

**Saran perbaikan:** Hapus input kartu. Gunakan hosted fields atau Snap dari gateway (tokenisasi di iframe gateway), sehingga frontend hanya menerima token. Jika form tetap ditampilkan sementara, beri label 'demo', `autoComplete="off"`, dan jangan simpan CVV di state.

### FE-26

**Effect di CheckoutPage memicu navigasi ganda setelah order dibuat dan refetch alamat tiap perubahan kuantitas**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:54`
- **Verifikasi:** terkonfirmasi — The effect depends on the checkoutItems array, so every updateCheckoutQuantity click refetches addresses. createOrder clears checkoutItems before handleCreateOrder navigates, so the effect fires navigate('/cart') and an extra history entry is likely. The last navigate ('/payment') wins in practice, so ending up on /cart is unlikely.

**Bukti:**

```
CheckoutPage.jsx:48-50 `if (checkoutItems.length === 0) { navigate('/cart'); return; }`
CheckoutPage.jsx:53-54 `fetchAddresses();` `}, [checkoutItems, isLoggedIn, navigate, fetchAddresses]);`
cartStore.js:262 `set({ checkoutItems: [], isLoading: false });`
```

**Dampak:** `createOrder` mengosongkan `checkoutItems` sebelum `handleCreateOrder` memanggil `navigate('/payment')`. Re-render dari store memicu effect `navigate('/cart')` lebih dulu, sehingga terjadi navigasi ganda (/cart lalu /payment) dan entri history tambahan, dan tergantung timing bisa berakhir di /cart. Effect juga jalan lagi setiap tombol +/- kuantitas (array baru), sehingga GET /api/address terkirim per klik.

**Saran perbaikan:** Pisahkan effect dan jangan bergantung pada isi array:
```js
useEffect(() => { if (!isLoggedIn) navigate('/login'); else fetchAddresses(); }, [isLoggedIn]);
const placedRef = useRef(false);
useEffect(() => { if (!placedRef.current && checkoutItems.length === 0) navigate('/cart'); }, [checkoutItems.length]);
// di handleCreateOrder: placedRef.current = true sebelum createOrder
```
Atau kosongkan `checkoutItems` setelah navigasi ke halaman pembayaran.

### FE-27

**Update kuantitas keranjang rawan race (tanpa debounce, tanpa batas stok, PUT bisa tiba tidak berurutan)**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/cartStore.js:168`
- **Verifikasi:** terkonfirmasi — Each click sends an absolute-quantity PUT with no debounce. CartResponseDTO has no stock field and CartService.updateCartItemQuantity does no stock check. The impact is limited: the order uses the local checkoutItems qty and the backend re-validates stock at order time.

**Bukti:**

```
cartStore.js:212 `const newQuantity = Math.max(1, currentProduct.qty + delta);`
cartStore.js:168 `await cartAPI.updateQuantity(cartItemId, newQuantity);`
CartPage.jsx:251 `onClick={() => updateQuantity(product.id, 1)}`
```

**Dampak:** Setiap klik '+' langsung mengirim PUT dengan nilai absolut. Klik cepat menghasilkan beberapa request paralel yang bisa diproses server tidak berurutan, sehingga nilai akhir di server bisa lebih kecil dari yang tampil. Tidak ada batas `stock`, jadi user bisa menaikkan kuantitas melebihi stok dan baru gagal saat order. Saat error, revert memanggil `fetchCartItems` yang bisa no-op (lihat FE-01), sehingga UI tidak sinkron.

**Saran perbaikan:** Debounce per item dan kirim hanya nilai terakhir, serta batasi dengan stok:
```js
const timers = {};
updateQuantity: (id, delta) => {
  const p = get().products.find(x => x.id === id);
  const q = Math.min(p.stock ?? Infinity, Math.max(1, p.qty + delta));
  set(s => ({ products: s.products.map(x => x.id === id ? { ...x, qty: q } : x) }));
  clearTimeout(timers[id]);
  timers[id] = setTimeout(() => cartAPI.updateQuantity(id, q).catch(() => get().fetchCartItems({ force: true })), 400);
}
```
Sertakan `stock` di CartItem DTO.

### FE-28

**Wishlist menyimpan produk palsu (harga Rp100.000) ke localStorage saat backend error, dan produk itu tidak bisa dihapus**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/wishlistStore.js:162`
- **Verifikasi:** terkonfirmasi — addToWishlist inserts a mock product (price 100000) on 404/500/network errors, and wishlist-storage is persisted. 'Menetap/tidak bisa dihapus' is overstated: the next fetchWishlist (WishlistPage/ProductDetail mount) replaces wishlistItems with server data, and 'move to cart' uses the real productId and server price.

**Bukti:**

```
wishlistStore.js:153 `if (error.response?.status === 404 || error.response?.status === 500 || !error.response) {`
wishlistStore.js:161-162 `productName: \`Product ${productId}\`,` `price: 100000,`
wishlistStore.js:207 `if (!wishlist || !wishlist.wishlistId) {`
```

**Dampak:** Saat error 500 atau jaringan putus, item mock dengan nama dan harga palsu dimasukkan ke wishlist yang di-persist. User melihat data salah dan bisa memindahkannya ke keranjang. Karena `wishlistId` fallback bernilai null, `removeFromWishlist` selalu gagal dengan 'Wishlist not found', sehingga item palsu menetap. Status 500 juga diubah menjadi wishlist kosong tanpa pesan error.

**Saran perbaikan:** Hapus fallback mock. Tampilkan error dan pertahankan state sebelumnya:
```js
} catch (error) {
  set({ loading: false, error: msg(error) });
  throw error;
}
```
Jangan persist wishlist (ambil dari server saat login). Hapus `removeFromWishlist` guard `wishlistId` karena endpoint memakai productId.

### FE-32

**Profil user lengkap (email, nomor HP, role) dipersist di localStorage**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/stores/authStore.js:191`
- **Verifikasi:** terkonfirmasi — zustand `persist` uses localStorage by default, and `partialize` stores the full `user` (UserBasicDTO with email, phone and role). The data is cleared only on logout or a failed refresh, not when the cookie expires. Real role checks happen on the backend, so the impact stays low.

**Bukti:**

```
partialize: (state) => ({
  isLoggedIn: state.isLoggedIn,
  user: state.user,
```

**Dampak:** PII (email, phoneNumber, role, profilePicture) tersimpan permanen di localStorage. Data ini bisa dibaca script apa pun jika ada XSS atau ekstensi berbahaya, dan tetap ada setelah sesi cookie kedaluwarsa. Role yang bisa diedit user juga dipakai untuk gating UI.

**Saran perbaikan:** Persist hanya flag minimal (`isLoggedIn`, `userId`), lalu muat profil dari `/api/user/profile` saat app start (bootstrap di root loader). Alternatifnya, gunakan `sessionStorage` (`storage: createJSONStorage(() => sessionStorage)`).

### FE-33

**Logging berlebihan di produksi (172 console.*), termasuk alamat, payload order, dan setiap request**

- **Severity:** Rendah · **Jenis:** security · **Lokasi:** `Frontend/NusaCart/src/services/api.js:15`
- **Verifikasi:** terkonfirmasi — There are exactly 172 console.* calls in src. The request interceptor logs on every request (api.js:14). CheckoutPage logs the address (lines 59 and 157), cartStore.js:257 logs the order payload, and vite.config.js has no `drop` or logger setup.

**Bukti:**

```
api.js:15 `console.log('[Request Interceptor] Using cookies for authentication');`
CheckoutPage.jsx:59 `console.log('Selected address:', selectedAddress);`
cartStore.js:257 `console.log('CartStore sending order payload:', orderPayload);`
```

**Dampak:** Data pribadi (alamat, nomor HP penerima, isi pesanan) muncul di console, ditambah noise di setiap request yang menyulitkan debugging dan sedikit menurunkan performa.

**Saran perbaikan:** Buat util `logger` yang no-op di produksi (`if (import.meta.env.DEV) console.log(...)`), tambahkan aturan ESLint `no-console`, dan gunakan `esbuild.drop: ['console']` saat build.

### FE-34

**setInterval tingkat modul (refresh 10 menit dan cek auth 5 menit) tidak pernah dibersihkan dan berjalan di setiap tab**

- **Severity:** Rendah · **Jenis:** performance · **Lokasi:** `Frontend/NusaCart/src/stores/authStore.js:202`
- **Verifikasi:** terkonfirmasi — There are module-level setIntervals at authStore.js:202 (5 min) and api.js:176 (10 min) with no cleanup and no tab coordination. checkAuthStatus always sets a new `user` object. That re-runs SellerDashboard's effect (deps include `user`, refetching store and products) and PaymentPage's effect.

**Bukti:**

```
authStore.js:202 `setInterval(async () => {`
api.js:176 `setInterval(() => {`
```

**Dampak:** Saat HMR di dev, interval terduplikasi. Setiap tab menjalankan refresh dan getProfile sendiri, sehingga beban server dan risiko race rotasi refresh token bertambah (lihat FE-05). `checkAuthStatus` mengganti objek `user` tiap 5 menit dan memicu effect yang bergantung pada `user` (SellerDashboard, PaymentPage).

**Saran perbaikan:** Jalankan timer di satu tempat (mis. `useEffect` di root `App`) dengan cleanup, hanya di tab yang `document.visibilityState === 'visible'`, dan koordinasikan dengan `BroadcastChannel`. Hindari `set({ user })` bila datanya tidak berubah (bandingkan dulu).

### FE-35

**fetchCartItems melakukan N+1 fetch toko dan me-reset pilihan checkbox setiap refresh**

- **Severity:** Rendah · **Jenis:** performance · **Lokasi:** `Frontend/NusaCart/src/stores/cartStore.js:88`
- **Verifikasi:** terkonfirmasi — fetchCartItems makes one fetch per unique store just for the profile picture (cartStore.js:60). It hard-sets `checked: false` (line 88) and is called again after qty updates, removals, order placement and every CartPage mount, so selections are lost. The N+1 is per store, not per item.

**Bukti:**

```
cartStore.js:60 `const storeResponse = await fetch(\`http://localhost:6060/api/toko/${storeId}\`);`
cartStore.js:88 `checked: false,`
```

**Dampak:** Setiap buka keranjang memicu satu request per toko hanya untuk foto profil. Semua centang item hilang setiap kali cart di-fetch ulang (kembali dari checkout, error update qty, setelah order).

**Saran perbaikan:** Sertakan `storeProfilePicture` di CartItem DTO backend. Pertahankan status centang:
```js
const prevChecked = new Map(get().products.map(p => [p.id, p.checked]));
checked: prevChecked.get(item.id) ?? false,
```

### FE-36

**Banyak kode mati atau rusak: userStore, discountStore/PromoCodeInput, DemoPage beserta 5 komponennya, tokoStore.createStore, productAPI.create**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/stores/tokoStore.js:117`
- **Verifikasi:** terkonfirmasi — tokoAPI has no `create` (api.js:391 note), so createStore would throw a TypeError. productAPI.create reads fields off the FormData from ProductCreator, which sends an empty productData and no images. userStore, PromoCodeInput/discountStore and DemoPage are never imported or routed. Correction: Vite does not bundle unimported modules (no DemoPage strings in dist), so the bundle-size claim only applies to the dead functions inside imported files.

**Bukti:**

```
tokoStore.js:117 `const response = await tokoAPI.create(storeData);` (api.js:391 `// Note: POST endpoint tidak tersedia di backend`)
api.js:339-340 `formData.append('productData', JSON.stringify({` `productName: data.productName,` (ProductCreator.jsx:173 mengirim FormData: `productAPI.create(formData)`)
userStore.js:4 `const useUserStore = create(` (tidak di-import di mana pun)
```

**Dampak:** `tokoAPI.create` tidak ada, sehingga `createStore` akan TypeError. `productAPI.create(formData)` membaca properti dari objek FormData, sehingga produk terkirim dengan field kosong dan tanpa gambar. userStore, discountStore, PromoCodeInput, searchStore.setDummy, dan DemoPage (CartManager, OrderManager, ProductManager, ProductCreator, WishlistManager) tidak terjangkau dari route. Semua ini menambah bundle dan membingungkan developer.

**Saran perbaikan:** Hapus file dan fungsi yang tidak terpakai, atau perbaiki sebelum dipakai: `productAPI.create` menerima `FormData` apa adanya (`data instanceof FormData ? data : build(data)`). Hapus `createStore` dari tokoStore. Pertimbangkan `eslint-plugin-import`/`knip` untuk mendeteksi export mati.

### FE-37

**Keanehan package.json: dependency diri sendiri, paket tidak terpakai, dan versi types tidak cocok**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/package.json:20`
- **Verifikasi:** terkonfirmasi — package.json has `"nusacart": "file:"`, and node_modules/nusacart is a symlink to `..` (the project root). zustand-persist is never imported. React ^18 is paired with @types/react ^19. Three icon libraries are used. Tailwind v4 runs through both @tailwindcss/vite and postcss.config.js. The v3-style tailwind.config.js has no `@config` reference, so it is ignored.

**Bukti:**

```
package.json:20 `"nusacart": "file:",`
package.json:30 `"zustand-persist": "^0.4.0"`
package.json:22 `"react": "^18.0.0",` vs package.json:34 `"@types/react": "^19.0.10",`
```

**Dampak:** `"nusacart": "file:"` membuat symlink `node_modules/nusacart` yang menunjuk ke proyek itu sendiri (loop rekursif untuk tool yang menelusuri node_modules). `zustand-persist` tidak dipakai (persist memakai `zustand/middleware`). @types/react 19 dengan React 18 memberi tipe yang salah. Ada tiga library ikon (@heroicons, lucide-react, react-icons). Tailwind dipasang lewat plugin Vite dan PostCSS sekaligus, ditambah `tailwind.config.js` gaya v3 yang diabaikan v4.

**Saran perbaikan:** `npm rm nusacart zustand-persist react-icons` (setelah migrasi ikon ke satu library). Samakan `@types/react@^18`/`@types/react-dom@^18` atau upgrade React ke 19. Pilih satu integrasi Tailwind (`@tailwindcss/vite`) dan hapus `postcss.config.js`/`tailwind.config.js` bila tidak dibutuhkan.

### FE-38

**Identifier liar `git` di callback ReviewSection memicu ReferenceError**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/ReviewSection.jsx:284`
- **Verifikasi:** terkonfirmasi — ReviewSection.jsx:284 reads `}git` after the catch block. With automatic semicolon insertion this becomes the statement `git;`, so the async onSuccess always throws a ReferenceError. ReviewForm does not await onSuccess, so this surfaces as an unhandled rejection; eslint reports it as no-undef.

**Bukti:**

```
}git 
                   }}
```

**Dampak:** Setiap kali review berhasil dikirim, callback `onSuccess` melempar `ReferenceError: git is not defined` setelah try/catch, sehingga muncul unhandled promise rejection di console dan error monitoring. Ini tanda sisa ketikan terminal yang ikut ter-commit.

**Saran perbaikan:** Hapus teks `git` di baris 284, lalu jalankan `npm run lint` di CI (rule `no-undef` sudah mendeteksinya).

### FE-39

**Timeline tracking menyorot entri paling lama sebagai status terkini**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:415`
- **Verifikasi:** terkonfirmasi — getTrackingTimeline sorts by updatedAt ascending (trackingStore.js:87-88), yet OrderHistoryPage.jsx:415/422 gives index 0, the oldest entry, the active blue style and bold text.

**Bukti:**

```
OrderHistoryPage.jsx:415 `index === 0 ? 'bg-sky-600 text-white' : 'bg-slate-300 text-slate-700'`
trackingStore.js:87-88 `return [...tracking].sort((a, b) =>` `new Date(a.updatedAt) - new Date(b.updatedAt)`
```

**Dampak:** Timeline diurutkan naik (terlama di atas), tetapi gaya 'aktif' diberikan ke index 0. Status awal tampak sebagai status terbaru.

**Saran perbaikan:** Urutkan menurun untuk tampilan atau sorot index terakhir: `const isLatest = index === trackingItems.length - 1;`.

### FE-40

**setTimeout navigasi di LoginPage tidak dibersihkan, plus navigasi memakai `<a href>` dan `window.location` (full reload)**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/LoginPage.jsx:85`
- **Verifikasi:** terkonfirmasi — After a successful login, the isLoggedIn effect navigates to /home right away and an uncleared 1.5 s timer calls navigate('/home') again. React Router 7's useNavigateStable never resets activeRef on unmount, so the late call still runs. The `<a href>` links in LoginPage, navbar and footer and the `window.location.href='/'` in CartPage, ProductsPage and kontak cause full page reloads.

**Bukti:**

```
LoginPage.jsx:85-87 `setTimeout(() => {` `navigate("/home");` `}, 1500);`
LoginPage.jsx:186 `<a href="/forgot" className="text-[#FFCE86] text-xs md:text-sm">Lupa password?</a>`
CartPage.jsx:98 `window.location.href = '/';`
```

**Dampak:** Setelah login, effect `isLoggedIn` sudah langsung navigate ke /home. Timer 1,5 detik lalu memanggil `navigate` lagi, sehingga user yang sudah berpindah halaman dalam jeda itu ditarik kembali ke /home. Link `<a href>` di LoginPage, navbar, dan footer, serta `window.location.href` di CartPage/ProductsPage, me-reload seluruh app, sehingga state in-memory hilang dan navigasi lebih lambat.

**Saran perbaikan:** Gunakan satu jalur navigasi (`navigate('/home', { replace: true })` langsung setelah login) atau simpan timer di ref dan bersihkan saat unmount. Ganti `<a href>` dengan `<Link to>` dan `window.location.href = '/'` dengan `navigate('/')`.

### FE-41

**Detail SellerDashboard: 'Total Produk' hanya menghitung satu halaman, request hitung produk per kategori duplikat, dan validasi stok 0**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:280`
- **Verifikasi:** terkonfirmasi — 'Total Produk' shows products.length from a page of size 8 (sellerStore itemsPerPage=8). fetchCategoryProductCounts sends the same /api/products/seller/{id} request once per category. The stock part is only partly right: `!form.stock` rejects numeric 0, but the input shows '' for 0 and is `required`, so the browser blocks submit first. Typing "0" passes because the string "0" is truthy, so editing a product with stock 0 requires re-typing it.

**Bukti:**

```
SellerDashboard.jsx:1505 `<p className="text-3xl font-bold text-gray-800">{products.length}</p>`
SellerDashboard.jsx:280 `const productsResponse = await api.get(\`/api/products/seller/${user.userId}\`);` (di dalam `categories.map`)
SellerDashboard.jsx:551 `if (!form.stock || form.stock < 0) {`
```

**Dampak:** 'Total Produk' maksimal 8 (ukuran halaman). Untuk N kategori dikirim N request identik ke endpoint yang sama. Produk baru dengan stok 0 (nilai default) ditolak dengan pesan keliru 'Stok produk tidak boleh negatif'.

**Saran perbaikan:** Gunakan `totalItems` dari response paginasi untuk statistik. Ambil produk seller sekali lalu kelompokkan per kategori (`countBy(products, 'idCategory')`), atau minta backend mengembalikan `productCount`. Validasi stok dengan `Number(form.stock) < 0 || form.stock === ''`.

### FE-42

**Tanpa code-splitting: semua halaman, termasuk SellerDashboard dan chart.js, dimuat di bundle awal (~920 KB)**

- **Severity:** Rendah · **Jenis:** performance · **Lokasi:** `Frontend/NusaCart/src/pages/routes.jsx:19`
- **Verifikasi:** terkonfirmasi — routes.jsx imports every page statically, with no React.lazy, `lazy` or Suspense anywhere. SellerDashboard (2040 lines) is the only importer of chart.js, and the single built chunk dist/assets/index-IYw_XHhz.js is 919,823 bytes.

**Bukti:**

```
routes.jsx:19 `import SellerDashboard from "./SellerDashboard";` (semua halaman di-import statis; dist/assets/index-IYw_XHhz.js 919823 byte)
```

**Dampak:** Pembeli ikut mengunduh dashboard penjual (2040 baris) dan Chart.js, sehingga first load lambat, terutama di jaringan seluler.

**Saran perbaikan:** Gunakan lazy route:
```js
{ path: '/seller', lazy: () => import('./SellerDashboard').then(m => ({ Component: m.default })) }
```
Atau `React.lazy` + `<Suspense>`, dan pertimbangkan `build.rollupOptions.output.manualChunks` untuk vendor.

### FE-44

**Interceptor memunculkan alert() blocking untuk setiap 403**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/services/api.js:133`
- **Verifikasi:** terkonfirmasi — The response interceptor (api.js ~131-136) calls a blocking alert() on every 403 before rejecting. Parallel 403s produce several modals, and callers that also alert produce duplicate messages.

**Bukti:**

```
if (error.response?.status === 403) {
  console.warn('[Response Interceptor] Access forbidden (403)');
  if (typeof window !== 'undefined') {
    alert('Anda tidak memiliki akses untuk melakukan tindakan ini.');
```

**Dampak:** Beberapa request paralel yang 403 menghasilkan rentetan dialog modal. Komponen juga sering menampilkan alert sendiri, sehingga pesan muncul ganda.

**Saran perbaikan:** Hapus alert global. Teruskan error ke pemanggil atau tampilkan satu toast dengan dedupe (`toast.error(msg, { id: 'forbidden' })`).

### FE-45

**NotificationSystem tidak bisa dipakai karena state hook lokal di Layout dan tidak ada context**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/layout.jsx:8`
- **Verifikasi:** terkonfirmasi — useNotifications() is local useState inside Layout and is not exposed through context or a store, so no page can call addNotification and the system never shows anything. The 100 ms show timer in NotificationItem is not cleared. Also, TokoPage calls react-hot-toast's `toast` but no `<Toaster/>` is mounted anywhere, so those toasts never render either.

**Bukti:**

```
layout.jsx:8 `const { notifications, removeNotification } = useNotifications();`
NotificationSystem.jsx:25 `setTimeout(() => setIsVisible(true), 100);` (tidak di-clear)
```

**Dampak:** `addNotification` tidak pernah diekspos ke halaman lain, sehingga sistem notifikasi tidak pernah tampil dan app bergantung pada `alert()`. Ada juga timer yang tidak dibersihkan saat unmount.

**Saran perbaikan:** Pindahkan state ke zustand atau React Context (`useNotificationStore`), atau ganti sepenuhnya dengan `react-hot-toast` (sudah terpasang) dengan `<Toaster/>` di Layout.

### FE-46

**ESLint gagal (83 masalah) dan konfigurasi minim**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/eslint.config.js:23`
- **Verifikasi:** terkonfirmasi — Running `npx eslint src` gives exactly 83 problems: no-unused-vars 55, exhaustive-deps 12, no-undef 5, rules-of-hooks 5 (kontak and tentang are lowercase components), and no-dupe-keys 2 (api.js:307 getAll, cartStore.js:282 clearError). The config has only the react-hooks and react-refresh plugins plus ecmaVersion 2020.

**Bukti:**

```
eslint.config.js:11 `ecmaVersion: 2020,`
kontak.jsx:4 `export default function kontak() {` (rules-of-hooks error)
hasil `npx eslint src`: no-unused-vars 55, exhaustive-deps 12, no-undef 5, rules-of-hooks 5, no-dupe-keys 2
```

**Dampak:** Bug nyata seperti key duplikat `getAll` dan `clearError`, `git` undefined, dan deps effect yang hilang lolos karena lint tidak dijalankan atau ditegakkan. Tidak ada plugin `eslint-plugin-react` (jsx-key, no-unstable-nested-components).

**Saran perbaikan:** Perbaiki error lalu jalankan `npm run lint` di CI/pre-commit (husky + lint-staged). Tambahkan `eslint-plugin-react` dengan rule `react/no-unstable-nested-components`, `react/jsx-key`, dan `no-console`. Ganti nama komponen `kontak`/`tentang` menjadi PascalCase.

### FE-47

**Key list memakai index atau field yang tidak ada**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:188`
- **Verifikasi:** terkonfirmasi — There are 19 `key={index}` (24 index-style keys in total). ProductManager.jsx uses `key={product.idProduct}`, a field ProductDTO does not have (it uses productId), so every key is undefined. Real impact is small: ProductManager is DemoPage-only dead code, and the OrderHistory items lists are static.

**Bukti:**

```
OrderHistoryPage.jsx:188 `<div key={index} className="flex items-start space-x-4">`
ProductManager.jsx:290 `<div key={product.idProduct} ...>` (ProductDTO memakai `productId`)
```

**Dampak:** Ada 24 tempat yang memakai `key={index}`. `product.idProduct` selalu undefined sehingga semua key sama, yang memicu warning React dan reconciliation keliru saat list berubah atau diurutkan.

**Saran perbaikan:** Gunakan ID stabil: `key={`${order.id}-${item.productId}`}` dan `key={product.productId}`.

### FE-49

**Tag <style> yang sama diinjeksi berulang di level modul pada tiga halaman auth**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:28`
- **Verifikasi:** terkonfirmasi — UserRegisterPage, VerifyRegistrationPage and ForgetPasswordPage each inject the same `@keyframes slideDown` style tag when the module is imported. It is worse than described: navbar.css also defines `slideDown` with translateY, so the later-injected translate(-50%,...) version overrides it globally and changes the mobile-menu animation.

**Bukti:**

```
if (typeof document !== 'undefined') {
  const styleSheet = document.createElement("style");
  ...
  document.head.appendChild(styleSheet);
```

**Dampak:** Keyframes `slideDown` yang sama ditambahkan tiga kali (UserRegisterPage, VerifyRegistrationPage, ForgetPasswordPage), dan bertambah setiap HMR. Ini side effect saat import dan sulit dirawat.

**Saran perbaikan:** Pindahkan animasi ke `index.css` (`@keyframes slideDown {...}` + `.animate-slide-down`) atau ke `@theme` Tailwind v4, lalu hapus injeksi manual.

**Catatan auditor FE:**

Analisis read-only untuk dimensi logika frontend, state management, dan keamanan sisi klien (Frontend/NusaCart). Semua klaim diverifikasi langsung dari kode. Beberapa temuan lintas batas (FE-07, FE-08, FE-15) juga dicek ke backend: ImageUploadService.deleteOldImage, UserService.confirmForgetPassword, AddressDTO dengan Lombok `boolean isUtama` yang diserialisasi sebagai `utama` (dikonfirmasi oleh AddressList.jsx yang memakai `address.utama`), serta respons paginasi ProductService (`currentPage: page`). ESLint dijalankan read-only (output di /tmp/claude-0/s/811103142365/scratchpad/eslint.json): 83 masalah, termasuk no-dupe-keys di api.js:307 dan cartStore.js:282. Peringatan no-undef untuk `process.env.NODE_ENV` di ProductCard.jsx sengaja tidak dilaporkan karena Vite mengganti ekspresi tersebut secara statis. Prioritas perbaikan: FE-01 (keranjang macet), FE-02/FE-03 (pembayaran palsu dan order ganda), FE-04 (kebocoran data antar user), FE-05 (interceptor), FE-06 sampai FE-08 (keamanan kredensial dan file). Untuk FE-26, hasil akhir race navigasi bergantung pada timing microtask React dan React Router, sehingga dampaknya digambarkan sebagai navigasi ganda yang plausibel.

---

## API — Kontrak API frontend ↔ backend

38 temuan terverifikasi: 1 kritis, 9 tinggi, 14 sedang, 14 rendah.

| ID | Severity | Jenis | Judul | Lokasi |
|---|---|---|---|---|
| [API-01](#api-01) | Kritis | bug | Parameter `oldImageUrl` dari klien bisa menghapus file apa pun di server (path traversal) | `backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:136` |
| [API-02](#api-02) | Tinggi | contract | Endpoint tulis promo (POST/PUT/DELETE/use) terbuka tanpa login | `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:75` |
| [API-03](#api-03) | Tinggi | contract | PUT /api/reviews/{reviewId} terbuka tanpa login dan tanpa cek pemilik ulasan | `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:54` |
| [API-04](#api-04) | Tinggi | bug | Konfirmasi lupa password hanya memakai kode 4 digit tanpa email, rawan brute force | `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:298` |
| [API-05](#api-05) | Tinggi | contract | Detail produk dan pencarian produk wajib login, tamu dilempar ke /login | `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:73` |
| [API-06](#api-06) | Tinggi | bug | `productAPI.getAll` didefinisikan dua kali, pagination /products selalu halaman 0 | `Frontend/NusaCart/src/services/api.js:307` |
| [API-08](#api-08) | Tinggi | contract | Field `isUtama` diserialisasi Jackson sebagai `utama`; checkout dan modal alamat membaca `isUtama` | `backend/src/main/java/com/TryCatch/NusaCart/dto/AddressDTO.java:41` |
| [API-09](#api-09) | Tinggi | contract | Alur checkout-pembayaran tidak terhubung: tidak ada orderId, metode bayar di-hardcode, order langsung PAID | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:165` |
| [API-12](#api-12) | Tinggi | contract | Chat tidak punya endpoint daftar percakapan; frontend memakai daftar toko palsu dan seller tidak bisa melihat pesan masuk | `Frontend/NusaCart/src/stores/chatStore.js:34` |
| [API-13](#api-13) | Tinggi | contract | Ulasan dan tracking tidak bisa terjadi: belum ada endpoint maupun UI seller untuk memproses order sampai DELIVERED | `Frontend/NusaCart/src/components/ReviewSection.jsx:48` |
| [API-07](#api-07) | Sedang | contract | Nilai periode analitik seller tidak dikenali backend, filter periode tidak berfungsi | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1984` |
| [API-10](#api-10) | Sedang | bug | Setelah daftar seller, modal memanggil `login()` dengan payload salah, user bisa ter-logout | `Frontend/NusaCart/src/components/SellerRegistrationModal.jsx:47` |
| [API-11](#api-11) | Sedang | contract | `price` pada item order adalah subtotal baris, frontend memperlakukannya sebagai harga satuan | `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:219` |
| [API-14](#api-14) | Sedang | bug | Pencarian produk di dashboard seller memakai pencarian global, produk toko lain ikut tampil | `Frontend/NusaCart/src/stores/sellerStore.js:46` |
| [API-16](#api-16) | Sedang | contract | wishlistAPI memanggil endpoint yang tidak ada dan menampilkan produk palsu sebagai fallback | `Frontend/NusaCart/src/stores/wishlistStore.js:117` |
| [API-18](#api-18) | Sedang | contract | `isWishlisted` hanya diisi di GET /api/products/{id}; tombol hati di TokoPage selalu 'tambah' | `Frontend/NusaCart/src/pages/TokoPage.jsx:136` |
| [API-19](#api-19) | Sedang | contract | Batas multipart 10MB total bertentangan dengan UI '5 gambar x 10MB' | `backend/src/main/resources/application.properties:31` |
| [API-20](#api-20) | Sedang | bug | Upload foto toko langsung menghapus foto lama sebelum form toko disimpan | `Frontend/NusaCart/src/components/ImageUpload.jsx:56` |
| [API-21](#api-21) | Sedang | contract | PUT /api/user/update_profile mengizinkan ganti nomor HP dan password tanpa OTP | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:143` |
| [API-22](#api-22) | Sedang | contract | POST /api/auth/get-registration-info (publik) membocorkan nama dan nomor HP user yang belum terverifikasi | `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:552` |
| [API-23](#api-23) | Sedang | bug | Endpoint tracking tidak memeriksa kepemilikan order (IDOR) | `backend/src/main/java/com/TryCatch/NusaCart/service/TrackingService.java:25` |
| [API-24](#api-24) | Sedang | contract | Format respons error dan sukses tidak konsisten antar controller, frontend terpaksa parsing ad-hoc | `Frontend/NusaCart/src/services/api.js:56` |
| [API-25](#api-25) | Sedang | contract | Rating dihitung di klien: setiap ProductCard memuat seluruh ulasan (N+1 request) | `Frontend/NusaCart/src/components/ProductRating.jsx:21` |
| [API-36](#api-36) | Sedang | contract | Halaman toko dan kategori tidak memakai pagination backend (dipotong 20 produk / 10 kategori) | `Frontend/NusaCart/src/pages/TokoPage.jsx:67` |
| [API-15](#api-15) | Rendah | contract | Opsi sort 'productName' tidak dikenali backend, sort nama tidak berfungsi | `Frontend/NusaCart/src/pages/ProductsPage.jsx:41` |
| [API-17](#api-17) | Rendah | contract | WishlistPage membaca field yang tidak ada di ProductResponseDTO (category, rating, reviewCount, originalPrice) | `Frontend/NusaCart/src/pages/WishlistPage.jsx:56` |
| [API-26](#api-26) | Rendah | bug | productAPI.create/update dan ProductCreator tidak cocok dengan kontrak POST /api/products | `Frontend/NusaCart/src/services/api.js:339` |
| [API-27](#api-27) | Rendah | contract | Base URL di-hardcode dan sebagian request melewati instance `api` | `Frontend/NusaCart/src/stores/cartStore.js:60` |
| [API-28](#api-28) | Rendah | contract | Urutan matcher SecurityConfig membuat aturan role tidak berlaku, dan @PreAuthorize tidak aktif | `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:55` |
| [API-29](#api-29) | Rendah | bug | Error simpan alamat ditelan store, modal tertutup seolah berhasil | `Frontend/NusaCart/src/components/AddressModal.jsx:34` |
| [API-30](#api-30) | Rendah | contract | Validasi nomor telepon toko berbeda antara frontend dan TokoUpdateDTO | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1042` |
| [API-31](#api-31) | Rendah | contract | Kunci pagination `totalElements` dibaca, padahal backend mengirim `totalItems` | `Frontend/NusaCart/src/stores/tokoStore.js:36` |
| [API-32](#api-32) | Rendah | contract | Wrapper API ke endpoint yang tidak ada (users/{id}, tokoAPI.create, upload avatar) | `Frontend/NusaCart/src/services/api.js:266` |
| [API-33](#api-33) | Rendah | contract | Hitung produk per kategori memicu N request identik | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:280` |
| [API-34](#api-34) | Rendah | contract | Daftar kategori umum di-hardcode di 5 tempat, endpoint /api/general-categories wajib login | `Frontend/NusaCart/src/pages/CategoriesListPage.jsx:5` |
| [API-35](#api-35) | Rendah | contract | Nilai `type` metode pembayaran (UPPERCASE) tidak cocok dengan switch ikon di frontend (lowercase) | `Frontend/NusaCart/src/pages/PaymentPage.jsx:110` |
| [API-37](#api-37) | Rendah | contract | `existingImageUrls` di ProductUpdateDTO tidak pernah dikirim; edit foto selalu mengganti semua gambar | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:589` |
| [API-38](#api-38) | Rendah | contract | Respons POST/PUT /api/discounts terbungkus dua kali (`data.data`) | `backend/src/main/java/com/TryCatch/NusaCart/controller/DiscountController.java:33` |

### API-01

**Parameter `oldImageUrl` dari klien bisa menghapus file apa pun di server (path traversal)**

- **Severity:** Kritis · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ImageUploadService.java:136`
- **Verifikasi:** terkonfirmasi — ImageUploadService.deleteOldImage (136-142) hanya cek prefix '/uploads/' lalu Paths.get(baseUploadDir, relativePath) tanpa normalize/startsWith, lalu Files.delete. oldImageUrl/oldImageUrls datang langsung dari @RequestParam di semua endpoint /api/images/** (hasAnyRole USER/SELLER). Tidak ada cek kepemilikan, dan nilai di body multipart tidak diperiksa oleh StrictHttpFirewall, jadi '../' dan file milik user lain bisa dihapus.

**Bukti:**

```
if (oldImageUrl.startsWith("/uploads/")) {
    String relativePath = oldImageUrl.substring("/uploads/".length());
    Path oldFilePath = Paths.get(baseUploadDir, relativePath);
    ...Files.delete(oldFilePath);  // ImageUploadController.java:39 @RequestParam(value = "oldImageUrl", required = false) ; ImageUpload.jsx:56 formData.append('oldImageUrl', currentImageUrl);
```

**Dampak:** Setiap user yang login (role USER/SELLER) bisa memanggil POST /api/images/upload/profile|product|store|upload dengan oldImageUrl seperti `/uploads/../src/main/resources/application.properties` atau URL gambar milik toko lain, lalu file itu langsung terhapus. Path tidak dinormalisasi dan kepemilikan tidak dicek. Endpoint /upload/product/multiple (oldImageUrls) juga terdampak.

**Saran perbaikan:** Jangan percayai URL lama yang dikirim klien. Hapus param oldImageUrl dari kontrak API, lalu ambil gambar lama dari DB (user.getProfilePicture(), toko.getProfilePictureToko()). Kalau tetap dipakai, normalisasi path dan pastikan masih di dalam folder upload:
Path base = Paths.get(baseUploadDir).toAbsolutePath().normalize();
Path p = base.resolve(relativePath).normalize();
if (!p.startsWith(base)) throw new IllegalArgumentException("Path tidak valid");
Cek juga bahwa URL tersebut memang milik entitas user yang sedang login.

### API-02

**Endpoint tulis promo (POST/PUT/DELETE/use) terbuka tanpa login**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:75`
- **Verifikasi:** terkonfirmasi — SecurityConfig:75 '/api/discounts/**'.permitAll() tanpa batasan method (juga cocok untuk '/api/discounts'). DiscountController punya POST, PUT, DELETE, dan POST /use/{code}, dan DiscountService tidak memeriksa auth atau role sama sekali. Anonim bisa membuat, mengubah, menghapus promo, dan menghabiskan usageLimit.

**Bukti:**

```
.requestMatchers("/api/discounts/**").permitAll() // Promo endpoints accessible by all users
// DiscountController: @PostMapping, @PutMapping("/{promoCode}"), @DeleteMapping("/{promoCode}"), @PostMapping("/use/{promoCode}")
```

**Dampak:** Matcher tidak membatasi method HTTP, jadi pengunjung anonim bisa membuat kode promo 100%, mengubah atau menghapus promo, dan menghabiskan usageLimit lewat POST /api/discounts/use/{code}. Frontend hanya butuh GET (PromoListPage, CheckoutPage).

**Saran perbaikan:** Buka hanya GET, lalu batasi operasi tulis ke role admin/seller:
.requestMatchers(HttpMethod.GET, "/api/discounts", "/api/discounts/*").permitAll()
.requestMatchers("/api/discounts/**").hasRole("ADMIN")
Endpoint /use/{code} sebaiknya dihapus, karena pemakaian promo sudah ditangani OrderService.placeOrder.

### API-03

**PUT /api/reviews/{reviewId} terbuka tanpa login dan tanpa cek pemilik ulasan**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/ReviewService.java:54`
- **Verifikasi:** terkonfirmasi — '/api/reviews/**' permitAll, dan ReviewService.updateReview (54-58) tidak memanggil getCurrentUser sama sekali, jadi PUT anonim bisa mengubah ulasan siapa pun. createReviewByProduct juga tidak memeriksa pembelian atau duplikasi. POST anonim gagal (ClassCastException jadi 400), tapi PUT tetap terbuka.

**Bukti:**

```
public void updateReview(Integer reviewId, ReviewDTO dto) {
    ReviewEntity review = reviewRepository.findByReviewId(reviewId).orElseThrow();
    review.editReview(dto.getComment(), dto.getRating());  // SecurityConfig.java:76 .requestMatchers("/api/reviews/**").permitAll()
```

**Dampak:** Siapa pun, termasuk anonim, bisa mengubah rating dan komentar ulasan orang lain. POST review tidak memvalidasi bahwa user pernah membeli produk (syarat DELIVERED hanya dicek di frontend, ReviewSection.jsx:47-50) dan tidak mencegah ulasan ganda.

**Saran perbaikan:** Hanya GET yang permitAll:
.requestMatchers(HttpMethod.GET, "/api/reviews/**").permitAll()
.requestMatchers("/api/reviews/**").authenticated()
Di service: if (!review.getUser().getUserId().equals(current.getUserId())) throw new AccessDeniedException(...). Di createReviewByProduct, cek orderRepository bahwa ada order DELIVERED milik user berisi productId dan belum ada ulasan dari user itu.

### API-04

**Konfirmasi lupa password hanya memakai kode 4 digit tanpa email, rawan brute force**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/AuthController.java:298`
- **Verifikasi:** terkonfirmasi — confirmForgetPassword hanya menerima verificationCode (nextInt(9000)+1000, int vs Integer di-unbox sehingga perbandingan bekerja) dan mencocokkannya ke semua entri pendingPasswordChanges. Endpoint ini permitAll dan tidak ada rate limit (grep kosong). Kodenya berlaku 5 menit dan password baru dipilih penyerang di forget_password, jadi brute force 9000 kode bisa mengambil alih akun.

**Bukti:**

```
@PostMapping("/confirm_forget_password")
public ResponseEntity<Map<String, String>> confirmForgetPassword(@RequestBody Map<String, Integer> request) {
// UserService.java:298 random.nextInt(9000) + 1000; :335 if (entry.getValue().getVerificationCode() == verificationCodeInput)
```

**Dampak:** Penyerang bisa memanggil forget_password untuk email korban dengan newPassword pilihannya sendiri, lalu mencoba 9000 kemungkinan kode di confirm_forget_password (permitAll, tanpa rate limit). Kode dicocokkan ke semua permintaan yang tertunda, jadi akun korban bisa diambil alih. Kontrak frontend (ForgetPasswordPage.jsx) juga hanya mengirim { verificationCode }.

**Saran perbaikan:** Wajibkan email dalam request konfirmasi dan cocokkan kode per user:
record ConfirmForgetDTO(@Email String email, @NotNull Integer verificationCode) {}
VerificationData d = pendingPasswordChanges.get(userIdByEmail);
Tambahkan batas percobaan (misalnya 5 kali lalu kode hangus), kode 6 digit dengan SecureRandom, dan rate limit per IP. Sesuaikan juga payload di ForgetPasswordPage.jsx.

### API-05

**Detail produk dan pencarian produk wajib login, tamu dilempar ke /login**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:73`
- **Verifikasi:** terkonfirmasi — '/api/products/{productId}' hasAnyRole muncul sebelum '/api/products/**' permitAll, dan pola itu cocok dengan satu segmen apa pun (/search, /active, /1). Tamu mendapat 401 dari entry point. Refresh gagal dengan 400 (RuntimeException 'Refresh token tidak ditemukan'), sehingga interceptor menampilkan alert 'Terjadi masalah dengan autentikasi' dan redirect ke /login. Route /product/:id dan /search tidak dijaga di frontend.

**Bukti:**

```
.requestMatchers("/api/products/{productId}").hasAnyRole("USER", "SELLER") // Product detail endpoint requires authentication for wishlist status
// searchStore.js:14 api.get(`/api/products/search?name=...`)
```

**Dampak:** Pola `{productId}` cocok dengan satu segmen apa pun, jadi GET /api/products/1, /api/products/search, dan /api/products/active semuanya butuh login. Tamu yang membuka /product/:id atau /search mendapat 401. Interceptor api.js (baris 100-121) lalu gagal refresh, memunculkan alert 'Terjadi masalah dengan autentikasi', dan redirect ke /login. Padahal ProductService.getProductById (baris 200-211) sudah menangani user anonim dengan try/catch.

**Saran perbaikan:** Buka semua GET produk untuk publik dan batasi hanya operasi tulis:
.requestMatchers(HttpMethod.GET, "/api/products/**").permitAll()
.requestMatchers(HttpMethod.POST, "/api/products").hasRole("SELLER")
.requestMatchers(HttpMethod.PUT, "/api/products/**").hasRole("SELLER")
.requestMatchers(HttpMethod.DELETE, "/api/products/**").hasRole("SELLER")
Status wishlist tetap bisa dihitung, karena JwtAuthenticationFilter tetap memproses cookie di endpoint permitAll.

### API-06

**`productAPI.getAll` didefinisikan dua kali, pagination /products selalu halaman 0**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/services/api.js:307`
- **Verifikasi:** terkonfirmasi — api.js:303 dan :307 sama-sama mendefinisikan getAll, dan definisi kedua yang dipakai. productStore memanggil getAll(validPage, validSize), sehingga params.page dan params.size dibaca dari angka, hasilnya undefined, dan request selalu page=0&size=12. ProductsPage tanpa filter memakai fetchProducts, jadi pagination macet. Di HomePage hanya over-fetch karena tampilan di-slice(0,4).

**Bukti:**

```
getAll: (page = 0, size = 12) => api.get(`/api/products?page=${page}&size=${size}`),   // line 303
...
getAll: (params = {}) => {  queryParams.append('page', params.page || 0);   // line 307 menimpa definisi pertama
// productStore.js:38 productAPI.getAll(validPage, validSize);
```

**Dampak:** productStore.fetchProducts mengirim angka, tapi definisi kedua membaca params.page dan params.size dari angka itu, sehingga request selalu page=0&size=12. Di /products tanpa filter (ProductsPage.jsx:65) klik halaman 2, 3, dst. selalu menampilkan produk halaman pertama, sementara currentPage di UI ikut berubah (data.currentPage || validPage). HomePage (fetchProducts(0, 4)) juga memuat 12 produk, bukan 4.

**Saran perbaikan:** Hapus definisi pertama, lalu panggil dengan objek di store:
// productStore.fetchProducts
const response = await productAPI.getAll({ page: validPage, size: validSize });
Pakai juga `currentPage: data.currentPage ?? validPage`, supaya nilai 0 tidak dianggap falsy. Tambahkan ESLint `no-dupe-keys`.

### API-08

**Field `isUtama` diserialisasi Jackson sebagai `utama`; checkout dan modal alamat membaca `isUtama`**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/dto/AddressDTO.java:41`
- **Verifikasi:** terkonfirmasi — Lombok 'boolean isUtama' menghasilkan isUtama()/setUtama(), sehingga Jackson memakai nama properti 'utama' (AddressList.jsx memakai address.utama, yang membuktikan ini). CheckoutPage, AddressModal, dan AddressSelectionModal membaca atau mengirim 'isUtama', yang diabaikan. Di updateAddress, dto.isUtama() selalu false dan alamat yang sedang diedit masih utama, sehingga noMainExists=false dan setUtama(false): flag utama hilang.

**Bukti:**

```
private boolean isUtama;   // Lombok -> isUtama()/setUtama() -> JSON "utama"
// CheckoutPage.jsx:65 addresses.find(addr => addr.isUtama) || addresses[0];
// AddressModal.jsx:18 isUtama: address?.isUtama || false,
// AddressList.jsx:75 {address.utama && (
```

**Dampak:** (1) Checkout selalu memilih alamat pertama, bukan alamat utama. (2) Badge 'Utama' di AddressSelectionModal (357/384) tidak pernah muncul. (3) Checkbox 'Jadikan alamat utama' mengirim `isUtama` yang diabaikan Jackson. (4) Saat user mengedit alamat utamanya, dto.isUtama() bernilai false, sehingga AddressService.updateAddress (baris 63-71) menjalankan address.setUtama(false) dan user kehilangan alamat utama.

**Saran perbaikan:** Kunci nama properti di DTO:
@JsonProperty("isUtama")
private boolean isUtama;
Lalu seragamkan AddressList.jsx ke `address.isUtama`. Di updateAddress, jangan menurunkan flag utama bila field tidak dikirim. Gunakan `Boolean isUtama` dan cek null sebelum mengubahnya.

### API-09

**Alur checkout-pembayaran tidak terhubung: tidak ada orderId, metode bayar di-hardcode, order langsung PAID**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:165`
- **Verifikasi:** terkonfirmasi — OrderService.placeOrder hanya mengembalikan {message}, langsung men-set paymentStatus PAID, dan memakai paymentMethodId=1 yang di-hardcode di CheckoutPage:164. PaymentPage.handlePaymentSubmit hanya menjalankan setTimeout lalu sukses tanpa memanggil backend. Akibatnya orderId undefined dan metode bayar yang dipilih user tidak pernah tersimpan.

**Bukti:**

```
paymentMethodId: 1, // Default payment method ID - will be selected properly in payment page
...orderId: result.orderId || result.id,   // line 185
// OrderService.java:48 order.setPaymentStatus("PAID"); :101 response.put("message", "Order placed successfully");
// PaymentPage.jsx:89 // Simulate payment processing for now
```

**Dampak:** Backend hanya mengembalikan {message}, sehingga orderId di PaymentPage selalu undefined. Metode pembayaran yang dipilih user tidak pernah dikirim ke backend; order tersimpan dengan metode id 1 dan berstatus PAID sebelum user membayar. Riwayat pesanan menampilkan metode yang salah, dan countdown atau 'gagal bayar' di PaymentPage tidak berpengaruh apa pun.

**Saran perbaikan:** Kembalikan data order dari POST /api/orders, misalnya ResponseEntity<OrderResponseDTO> berisi id dan total, dengan status awal PENDING. Di PaymentPage, setelah user memilih metode, panggil endpoint baru, misalnya PUT /api/payments/orders/{id} { paymentMethodId }, lalu paymentAPI.updatePaymentStatus(orderId, { paymentStatus: 'PAID' }) setelah gateway sukses. Hapus hardcode `paymentMethodId: 1`.

### API-12

**Chat tidak punya endpoint daftar percakapan; frontend memakai daftar toko palsu dan seller tidak bisa melihat pesan masuk**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/stores/chatStore.js:34`
- **Verifikasi:** terkonfirmasi — ChatController hanya punya /send, /report, dan /history, tanpa endpoint daftar percakapan. fetchConversations membangun mock dari tokoAPI.getAll(0,10) dengan lastMessage palsu. fetchStoreInfo mengembalikan null saat gagal, sehingga sellerId jatuh ke fallback conversationId (idToko). ChatPage tidak membaca storeId dari query. Seller tidak bisa melihat pesan masuk.

**Bukti:**

```
// For now, use toko API to get stores and create mock conversations
const response = await tokoAPI.getAll(0, 10);
...lastMessage: lastMessages[index % lastMessages.length],
// line 131: const sellerId = storeInfo?.idSeller || ... || conversationId;
```

**Dampak:** Daftar chat berisi 10 toko pertama dengan pesan terakhir palsu, bukan lawan bicara sebenarnya. Seller yang membuka 'Chat Pelanggan' (/chat) juga hanya melihat daftar toko, sehingga pesan pembeli tidak pernah bisa dibalas. Bila GET /api/toko/{id} gagal, fallback `|| conversationId` mengirim pesan ke user yang userId-nya sama dengan idToko (salah penerima). TokoPage.jsx:157 menavigasi ke /chat?storeId=... tetapi ChatPage tidak membaca query param itu.

**Saran perbaikan:** Tambahkan endpoint GET /api/chat/conversations yang mengembalikan [{ partnerId, partnerName, storeId, lastMessage, lastTimestamp, unreadCount }] berdasarkan senderId atau receiverId user saat ini. Ganti mock di fetchConversations. Hapus fallback `|| conversationId` dan lempar error bila idSeller tidak ada. Baca `useSearchParams().get('storeId')` di ChatPage untuk membuka percakapan.

### API-13

**Ulasan dan tracking tidak bisa terjadi: belum ada endpoint maupun UI seller untuk memproses order sampai DELIVERED**

- **Severity:** Tinggi · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/components/ReviewSection.jsx:48`
- **Verifikasi:** terkonfirmasi — Order dibuat dengan status PROCESSING. PUT /api/payments/orders/{id}/order-status hanya untuk pemilik order dan hanya dipakai OrderManager, yang hanya ada di DemoPage (tidak di-route). Tidak ada endpoint order untuk seller. Catatan kecil: POST /api/tracking/{id} sebenarnya ada (terbuka untuk semua user login, lihat API-23), tetapi tidak dipakai UI. Kesimpulannya tetap: status tidak pernah DELIVERED, jadi form ulasan tidak pernah muncul.

**Bukti:**

```
const hasPurchased = orders.some(order =>
  order.items?.some(item => item.productId === productId) &&
  order.orderStatus === 'DELIVERED'
// PaymentService.java:73 .filter(o -> o.getUser().getUserId().equals(currentUserId))
```

**Dampak:** Order dibuat dengan status PROCESSING. Satu-satunya endpoint untuk mengubah status (PUT /api/payments/orders/{id}/order-status) hanya bisa dipakai pembeli atas ordernya sendiri dan hanya dipanggil dari DemoPage yang tidak di-route. Seller tidak punya endpoint untuk melihat order tokonya maupun menambah tracking, sehingga status tidak pernah DELIVERED, form ulasan tidak pernah muncul, dan timeline tracking selalu kosong.

**Saran perbaikan:** Tambahkan API seller: GET /api/seller/orders?status=... (order yang berisi produk dari toko seller) dan PUT /api/seller/orders/{id}/status { orderStatus, trackingDescription } dengan validasi kepemilikan toko dan transisi status (PROCESSING->SHIPPED->DELIVERED). Tambahkan menu 'Pesanan' di SellerDashboard dan tombol 'Pesanan Diterima' untuk pembeli (SHIPPED->DELIVERED).

### API-07

**Nilai periode analitik seller tidak dikenali backend, filter periode tidak berfungsi**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1984`
- **Verifikasi:** terkonfirmasi — Frontend mengirim period=7_days/30_days/90_days/1_year, sedangkan parseDateRange hanya mengenali today/week/month/quarter/year. Default-nya minusMonths(1), jadi semua pilihan menampilkan 30 hari. Ini bug fungsional pada data analitik tanpa dampak keamanan atau kehilangan data, jadi severity diturunkan ke medium.

**Bukti:**

```
<option value="7_days">7 Hari Terakhir</option><option value="30_days">...<option value="90_days">...<option value="1_year">
// SalesAnalyticsService.java:108-123 case "today" / "week" / "month" / "quarter" / "year" ... default: start = end.minusMonths(1);
```

**Dampak:** Semua pilihan periode (termasuk default '7_days' di baris 80) jatuh ke cabang default, sehingga grafik dan ringkasan selalu menampilkan 30 hari terakhir. Seller mendapat angka yang salah untuk '7 hari' atau '1 tahun'.

**Saran perbaikan:** Samakan enum periode di kedua sisi, misalnya ubah option di frontend:
<option value="week">7 Hari Terakhir</option><option value="month">30 Hari</option><option value="quarter">3 Bulan</option><option value="year">1 Tahun</option>
Atau terima alias di backend (case "7_days", "week" -> minusWeeks(1)). Nilai yang tidak dikenal sebaiknya mengembalikan 400, bukan default diam-diam.

### API-10

**Setelah daftar seller, modal memanggil `login()` dengan payload salah, user bisa ter-logout**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/SellerRegistrationModal.jsx:47`
- **Verifikasi:** terkonfirmasi — login({user}) memanggil POST /api/auth/login dengan @Valid UserLoginDTO tanpa email/password, sehingga hasilnya 400. Catch di authStore lalu men-set user=null dan isLoggedIn=false (persist), dan karena promise tidak di-await terjadi unhandled rejection. reload() dipanggil tanpa menunggu, sehingga hasilnya bergantung pada race. Role juga tidak diperbarui di klien. Cookie sesi tetap valid dan user cukup login ulang, jadi severity diturunkan ke medium.

**Bukti:**

```
login({ user: updatedUser });

onClose();
window.location.reload();
```

**Dampak:** authStore.login meneruskan objek ini ke POST /api/auth/login tanpa email/password, sehingga backend mengembalikan 400 'Validasi gagal'. Blok catch di authStore lalu menyetel isLoggedIn=false dan user=null (persist ke localStorage), dan promise yang tidak di-await menghasilkan unhandled rejection. Tergantung urutan reload, seller baru bisa langsung ter-logout atau role SELLER tidak tersimpan.

**Saran perbaikan:** Jangan panggil endpoint login. Ambil ulang profil dari server, karena role sudah diperbarui di DB:
const { refreshUser } = useAuthStore();
await refreshUser();   // GET /api/user/profile
onClose(); navigate('/seller');
Atau minimal panggil updateUser({ role: [...user.role, 'SELLER'] }).

### API-11

**`price` pada item order adalah subtotal baris, frontend memperlakukannya sebagai harga satuan**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:219`
- **Verifikasi:** terkonfirmasi — OrderService:64 menyimpan price = harga x qty, dan getOrders meneruskannya apa adanya. OrderHistoryPage:216/219 menampilkan 'qty x price' dan qty*price, sehingga subtotal dobel untuk qty>1, sementara di CartService price adalah harga satuan. Dampaknya hanya salah tampilan (total order tetap benar), jadi severity diturunkan ke medium.

**Bukti:**

```
<p className="text-sm text-slate-600 mt-1">{item.quantity} x {formatPrice(item.price)}</p>   // line 216
<p className="font-semibold text-slate-800">{formatPrice(item.quantity * item.price)}</p>  // line 219
// OrderService.java:64 item.setPrice(product.getPrice() * itemDto.getQuantity());
```

**Dampak:** Untuk item dengan qty lebih dari 1, riwayat pesanan menampilkan '2 x Rp(total baris)' dan subtotal qty x total baris, misalnya 2 x 50rb tampil sebagai 2 x 100rb = 200rb. Semantik `price` juga tidak konsisten antar endpoint: di CartResponseDTO `price` adalah harga satuan (CartService.java:49).

**Saran perbaikan:** Pisahkan field di kontrak: OrderItemResponseDTO { Double unitPrice; Double subtotal; }. Simpan unitPrice di OrderItemEntity (snapshot harga saat beli). Frontend lalu memakai `item.unitPrice` dan `item.subtotal`.

### API-14

**Pencarian produk di dashboard seller memakai pencarian global, produk toko lain ikut tampil**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/stores/sellerStore.js:46`
- **Verifikasi:** terkonfirmasi — Saat ada searchTerm, sellerStore:46 memakai /api/products/search (findByProductNameContainingIgnoreCase global) tanpa filter toko maupun paginasi. Koreksi kecil: edit atau hapus produk toko lain gagal dengan 400 (controller menangkap RuntimeException/AccessDeniedException), bukan 403, sehingga alert 403 global tidak muncul.

**Bukti:**

```
prodUrl = `/api/products/search?name=${encodeURIComponent(searchTerm)}`;
```

**Dampak:** Seller yang mencari di tab Produk melihat produk dari semua toko, lengkap dengan tombol edit dan hapus yang akan gagal 403 (sekaligus memunculkan alert global dari interceptor). Hasil juga tidak dipaginasi (totalPages selalu 1).

**Saran perbaikan:** Gunakan filter backend yang sudah ada:
prodUrl = `/api/products?tokoId=${toko.idToko}&productName=${encodeURIComponent(searchTerm)}&page=${(page||1)-1}&size=${itemsPerPage}&activeOnly=false`;

### API-16

**wishlistAPI memanggil endpoint yang tidak ada dan menampilkan produk palsu sebagai fallback**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/stores/wishlistStore.js:117`
- **Verifikasi:** terkonfirmasi — WishlistController tidak punya POST /api/wishlist (hasilnya 405), /user/{id}, maupun PUT /{id}. Bila wishlist null (state awal saat fetchWishlist belum dipanggil, misalnya dari TokoPage) atau wishlistId null, create gagal, lalu getAll mengembalikan objek (bukan array) sehingga muncul Error tanpa response, dan fallback menambahkan produk palsu 'Product {id}' seharga Rp100.000.

**Bukti:**

```
const createResponse = await wishlistAPI.create({ userId: null, products: [] });
...
productName: `Product ${productId}`, price: 100000,   // line 159-162 mock fallback
// api.js:447-451 create/getById/getByUserId/update -> /api/wishlist, /api/wishlist/user/{id} (tidak ada di WishlistController)
```

**Dampak:** Bila wishlist di state belum punya wishlistId (misalnya fetch awal gagal), addToWishlist memanggil POST /api/wishlist (405). getAll lalu dicek sebagai array padahal responsnya objek, sehingga error tanpa response memicu fallback yang menambahkan produk palsu seharga Rp100.000 ke wishlist lokal dengan notifikasi 'backend unavailable'. Data yang tampil ke user salah dan tidak tersimpan.

**Saran perbaikan:** Hapus create/getById/getByUserId/update dari api.js, karena backend sudah membuat wishlist otomatis di POST /api/wishlist/{productId}. Langsung panggil addProduct(productId) dan ambil `response.data.data`. Hapus fallback mock. Tampilkan error dan biarkan state tetap konsisten dengan server.

### API-18

**`isWishlisted` hanya diisi di GET /api/products/{id}; tombol hati di TokoPage selalu 'tambah'**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:136`
- **Verifikasi:** terkonfirmasi — setIsWishlisted hanya ada di ProductService.getProductById. TokoPage memakai product.isWishlisted (null) untuk ikon dan toggle, sehingga selalu memanggil addToWishlist. Untuk produk yang sudah ada di wishlist, service melempar 'sudah ada' (409), store melempar ulang, dan muncul toast 'Gagal mengubah wishlist'.

**Bukti:**

```
if (product.isWishlisted) {
  await removeFromWishlist(product.productId);
// ProductService.java:203 productDTO.setIsWishlisted(isWishlisted);  (hanya di getProductById)
```

**Dampak:** Produk dari GET /api/products/toko/{id} selalu punya isWishlisted=null, sehingga ikon hati tidak pernah terisi. Klik kedua pada produk yang sudah di-wishlist memanggil POST lagi, backend membalas 409 'sudah ada', dan user melihat toast 'Gagal mengubah wishlist'.

**Saran perbaikan:** Di TokoPage gunakan `useWishlistStore().isInWishlist(product.productId)` (panggil fetchWishlist saat mount bila login), atau isi isWishlisted di endpoint list dengan satu query (ambil set productId wishlist user lalu tandai DTO).

### API-19

**Batas multipart 10MB total bertentangan dengan UI '5 gambar x 10MB'**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `backend/src/main/resources/application.properties:31`
- **Verifikasi:** terkonfirmasi — max-request-size=10MB, sedangkan SellerDashboard mengirim semua gambar dalam satu POST /api/products dan hanya memvalidasi 10MB per file dengan teks 'hingga 10MB (maksimal 5 gambar)'. MaxUploadSizeExceededException adalah RuntimeException, sehingga ditangani handler generik menjadi 400 (atau koneksi di-reset oleh Tomcat).

**Bukti:**

```
spring.servlet.multipart.max-request-size=10MB
// SellerDashboard.jsx:877 PNG, JPG, WEBP hingga 10MB (maksimal 5 gambar)
// SellerDashboard.jsx:500 const isValidSize = file.size <= 10 * 1024 * 1024;
```

**Dampak:** Seller yang mengunggah beberapa foto dengan total di atas 10MB (misalnya 3 foto 4MB) mendapat MaxUploadSizeExceededException, yang ditangani handler RuntimeException menjadi 400 dengan pesan teknis. Produk gagal dibuat padahal validasi frontend lolos.

**Saran perbaikan:** Samakan aturannya: set `max-request-size=55MB` (5 x 10MB + JSON), atau batasi total ukuran di frontend (sum(file.size) <= 10MB) dan perbarui teks bantuan. Tambahkan @ExceptionHandler(MaxUploadSizeExceededException.class) yang mengembalikan 413 dengan pesan ramah.

### API-20

**Upload foto toko langsung menghapus foto lama sebelum form toko disimpan**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/ImageUpload.jsx:56`
- **Verifikasi:** terkonfirmasi — ImageUpload mengirim oldImageUrl=form.profilePictureToko, dan /upload/store langsung menghapus file lama tanpa memperbarui DB. handleImage hanya melakukan setForm, sehingga bila modal ditutup tanpa simpan, DB masih menunjuk ke file yang sudah dihapus. (imageType 'product' tidak dipakai di UI yang di-route, tetapi jalur store terbukti.)

**Bukti:**

```
formData.append('oldImageUrl', currentImageUrl);
// ImageUploadService.java:84-86 if (oldImageUrl != null && !oldImageUrl.isEmpty()) { deleteOldImage(oldImageUrl); }
```

**Dampak:** Untuk imageType 'store' dan 'product', backend tidak memperbarui DB, hanya menghapus file lama. Bila seller mengganti foto lalu menutup modal tanpa menyimpan (PUT /api/toko/{id}), profilePictureToko di DB tetap menunjuk ke file yang sudah dihapus, sehingga gambar toko rusak.

**Saran perbaikan:** Untuk store dan product jangan kirim oldImageUrl. Hapus gambar lama di server saat entitas disimpan (TokoService.updateToko: bila profilePictureToko berubah, hapus file lama milik toko itu). Alternatifnya, perlakukan endpoint upload seperti profile: perbarui entitas dan hapus file lama dalam satu transaksi.

### API-21

**PUT /api/user/update_profile mengizinkan ganti nomor HP dan password tanpa OTP**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:143`
- **Verifikasi:** terkonfirmasi — updateUserProfile menerima phoneNumber baru (hanya cek duplikat) dan newPassword (cukup currentPassword) tanpa OTP, sementara EditProfile memakai alur request-profile-otp/verify-profile-otp. Endpoint ini bisa dipanggil langsung untuk melewati OTP. Email juga bisa diganti tanpa verifikasi.

**Bukti:**

```
if (request.getPhoneNumber() != null && !request.getPhoneNumber().isEmpty()) {
...
if (request.getNewPassword() != null && !request.getNewPassword().isEmpty()) {   // line 164
```

**Dampak:** Frontend (EditProfile.jsx) mengarahkan perubahan HP dan password lewat request-profile-otp/verify-profile-otp, tetapi endpoint update_profile tetap menerima phoneNumber baru dan newPassword (password hanya perlu currentPassword). Verifikasi OTP WhatsApp jadi bisa dilewati, termasuk ganti nomor HP tanpa bukti kepemilikan.

**Saran perbaikan:** Batasi UserUpdateDTO untuk update_profile hanya ke name dan email (atau tolak bila phoneNumber berbeda dari yang tersimpan atau newPassword terisi): if (!normalized.equals(user.getPhoneNumber())) throw new IllegalArgumentException("Perubahan nomor HP wajib melalui OTP"); Perubahan sensitif hanya lewat verify-profile-otp.

### API-22

**POST /api/auth/get-registration-info (publik) membocorkan nama dan nomor HP user yang belum terverifikasi**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/UserService.java:552`
- **Verifikasi:** terkonfirmasi — /api/auth/** permitAll. getRegistrationInfo mengembalikan email, phoneNumber lengkap, dan name untuk pending registration maupun user unverified hanya dengan email. VerifyRegistrationPage memang sudah memakai maskPhoneNumber untuk tampilan, jadi nomor penuh tidak perlu dikirim.

**Bukti:**

```
response.put("email", user.getEmail());
response.put("phoneNumber", user.getPhoneNumber());
response.put("name", user.getName());
response.put("status", "existing_unverified");
```

**Dampak:** Siapa pun bisa mengirim email sembarang dan mendapat nomor WhatsApp lengkap serta nama pendaftar yang belum verifikasi. Frontend sendiri sudah memakai maskPhoneNumber, jadi nomor penuh tidak perlu dikirim.

**Saran perbaikan:** Kirim nomor yang sudah dimask dari server ("0812****7890") dan jangan kirim nama. Tambahkan rate limit pada /api/auth/get-registration-info dan /resend-registration-otp.

### API-23

**Endpoint tracking tidak memeriksa kepemilikan order (IDOR)**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/service/TrackingService.java:25`
- **Verifikasi:** terkonfirmasi — TrackingService.addTracking dan getTrackingByOrderId hanya melakukan orderRepository.findById tanpa cek user atau seller. /api/tracking/** hanya jatuh ke anyRequest().authenticated(), sehingga user login mana pun bisa membaca dan menambah tracking order lain, dan status tidak divalidasi.

**Bukti:**

```
OrderEntity order = orderRepository.findById(orderId)
        .orElseThrow(() -> new IllegalArgumentException("Order not found"));
// TrackingController.java:19 @PostMapping("/{orderId}")
```

**Dampak:** User login mana pun bisa membaca riwayat tracking order orang lain (GET) dan menambahkan status palsu (POST) ke order apa pun hanya dengan menebak ID berurutan.

**Saran perbaikan:** GET: izinkan hanya pemilik order atau seller yang produknya ada di order itu. POST: hanya seller pemilik toko terkait (lihat API-13), dengan status divalidasi dari enum. Contoh: if (!order.getUser().getUserId().equals(current.getUserId())) throw new AccessDeniedException(...).

### API-24

**Format respons error dan sukses tidak konsisten antar controller, frontend terpaksa parsing ad-hoc**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/services/api.js:56`
- **Verifikasi:** terkonfirmasi — UserService.getCurrentUser melempar RuntimeException('User not authenticated'), yang dipetakan handler menjadi 400, dan api.js:56 bergantung pada string itu. Ada dua bentuk body 401: EntryPoint/Filter memakai {error,message}, sedangkan handler memakai {status,message,error_code}. Beberapa controller mengembalikan plain string. Grep 'data?.errors' di frontend kosong.

**Bukti:**

```
(error.response?.status === 400 && error.response?.data?.message === 'User not authenticated')
// UserService.java:123 throw new RuntimeException("User not authenticated");  -> GlobalExceptionHandler RuntimeException -> BAD_REQUEST
// AddressController.java:59 ResponseEntity.ok("Alamat utama berhasil diperbarui."); UserController.java:58 ok("OTP sent successfully"); ChatController.java:37 ok("Reported successfully")
```

**Dampak:** Kondisi tidak login dikembalikan sebagai 400, bukan 401, sehingga interceptor bergantung pada string pesan. Body 401 punya dua bentuk ({error,message} dari EntryPoint/Filter dan {status,message,error_code} dari handler). Sebagian endpoint mengembalikan plain text, void, Map, DTO, atau {message,data}. Detail validasi `errors` dari MethodArgumentNotValidException tidak pernah dibaca frontend (grep `data?.errors` kosong), sehingga user hanya melihat 'Validasi gagal'.

**Saran perbaikan:** Definisikan satu envelope, misalnya ApiResponse<T>{status,message,data,errors,error_code}, dan pakai di semua controller. Untuk user anonim lempar AuthenticationCredentialsNotFoundException (sudah dipetakan ke 401), bukan RuntimeException. Samakan JwtAuthenticationEntryPoint dengan GlobalExceptionHandler. Di frontend buat helper `getErrorMessage(err)` yang menggabungkan `err.response.data.errors`.

### API-25

**Rating dihitung di klien: setiap ProductCard memuat seluruh ulasan (N+1 request)**

- **Severity:** Sedang · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/components/ProductRating.jsx:21`
- **Verifikasi:** terkonfirmasi — ProductRating (dipakai di setiap ProductCard dan TokoPage) memanggil fetchReviewsByProduct per productId untuk menghitung rata-rata di klien. SearchPage memakai size=100, sehingga muncul hingga 100 request GET /api/reviews/product/{id}.

**Bukti:**

```
useEffect(() => {
  if (productId && !isProductReviewsLoaded(productId)) {
    const timer = setTimeout(() => {
      fetchReviewsByProduct(productId);
```

**Dampak:** Halaman berisi 12-100 produk (ProductsPage, SearchPage size=100) memicu 12-100 request GET /api/reviews/product/{id} yang masing-masing mengunduh semua ulasan hanya untuk menghitung rata-rata. Halaman lambat dan backend terbebani.

**Saran perbaikan:** Tambahkan `averageRating` dan `reviewCount` ke ProductDTO, dihitung dengan satu query agregat (SELECT r.product.id, AVG(r.rating), COUNT(r) ... GROUP BY) di endpoint list. ProductRating cukup membaca props dari produk.

### API-36

**Halaman toko dan kategori tidak memakai pagination backend (dipotong 20 produk / 10 kategori)**

- **Severity:** Sedang (awal: Rendah) · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:67`
- **Verifikasi:** terkonfirmasi — TokoPage.jsx:67-68 loads only page 0 with size 20 (products) and the default size 10 (categories), has no pagination or load-more control, and filters search/category client-side over those 20 items (lines 89-92). CategoryPage.jsx:30 is also capped at 20 with no pagination. GET /api/products already supports tokoId/productName/categoryId/page/size. Raised to medium because buyers cannot see a store's products beyond the 20th at all.

**Bukti:**

```
fetchProductsByTokoId(id, 0, 20);
fetchCategoriesByTokoId(id);   // default size 10
// CategoryPage.jsx:30 fetchProductsWithFilters(0, 20, { generalCategory: categoryValue });
```

**Dampak:** Toko dengan lebih dari 20 produk atau lebih dari 10 kategori tidak bisa menampilkan sisanya. Pencarian dan filter kategori di TokoPage hanya berjalan di 20 produk yang sudah dimuat.

**Saran perbaikan:** Gunakan GET /api/products?tokoId=..&productName=..&categoryId=..&page=..&size=.. (filter server-side) dan tambahkan kontrol halaman atau infinite scroll. Untuk dropdown kategori, ambil dengan size=100 atau buat endpoint non-paginated.

### API-15

**Opsi sort 'productName' tidak dikenali backend, sort nama tidak berfungsi**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/ProductsPage.jsx:41`
- **Verifikasi:** terkonfirmasi — ProductsPage dan SearchPage mengirim sortBy=productName. createPageableWithSort memakai switch(sortBy.toLowerCase()) dengan case 'name', sehingga 'productname' jatuh ke default createdAt DESC tanpa error. Dampaknya kecil (hanya urutan sort), jadi severity diturunkan ke low.

**Bukti:**

```
{ value: 'productName', label: 'Nama Produk' },   // juga SearchPage.jsx:49
// ProductService.java:168 case "name": sort = Sort.by(direction, "productName");
```

**Dampak:** sortBy=productName jatuh ke default `createdAt DESC`, sehingga urutan nama (asc/desc) diabaikan tanpa pesan error.

**Saran perbaikan:** Ubah value option menjadi 'name', atau tambahkan `case "productname":` di createPageableWithSort. Sebaiknya backend mengembalikan 400 untuk sortBy yang tidak dikenal.

### API-17

**WishlistPage membaca field yang tidak ada di ProductResponseDTO (category, rating, reviewCount, originalPrice)**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/WishlistPage.jsx:56`
- **Verifikasi:** terkonfirmasi — ProductResponseDTO tidak punya category, rating, reviewCount, originalPrice, maupun discount. Akibatnya bintang selalu 0, '(0 reviews)', dan sort 'rating'/'discount' (yang dirender) tidak berpengaruh. Koreksi: filter kategori tidak punya UI (setFilterCategory tidak pernah dipanggil, categories tidak di-render), jadi skenario 'daftar kosong' tidak bisa terjadi. Dampaknya hanya tampilan, jadi severity diturunkan ke low.

**Bukti:**

```
const categories = ['all', 'Gaming', 'Electronics', 'Furniture', 'Real Estate'];   // line 29
const matchesCategory = filterCategory === 'all' || item.category === filterCategory;
{renderStars(item.rating)}  // line 304
{item.originalPrice && ...   // line 316
```

**Dampak:** Memilih kategori selain 'all' selalu menghasilkan daftar kosong. Bintang rating selalu 0, sort 'Rating Tertinggi' dan 'Diskon Terbesar' tidak berpengaruh, dan label diskon tidak pernah muncul. ProductResponseDTO hanya punya categoryName, generalCategory, dan namaToko.

**Saran perbaikan:** Gunakan field yang ada: `item.generalCategory` dengan opsi diambil dari GET /api/general-categories (atau enum yang sama). Tambahkan `averageRating` dan `reviewCount` ke ProductResponseDTO dan ProductDTO (hitung via ReviewRepository), atau sembunyikan UI rating dan diskon sampai backend mendukungnya.

### API-26

**productAPI.create/update dan ProductCreator tidak cocok dengan kontrak POST /api/products**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/services/api.js:339`
- **Verifikasi:** terkonfirmasi — productStore.createProduct mewajibkan FormData, sementara productAPI.create membaca data.productName dan field lain (hasilnya undefined dari FormData) dan tidak mengirim idToko (@NotNull). ProductCreator meneruskan FormData ke productAPI.create, sehingga JSON categoryId/tokoId miliknya tidak pernah terkirim (poin ObjectMapper jadi tidak relevan), tetapi request tetap rusak (images juga hilang). Hanya dipakai di DemoPage yang tidak di-route.

**Bukti:**

```
formData.append('productData', JSON.stringify({
  productName: data.productName, ... idCategory: ..., isActive: data.isActive, generalCategory: ...   // tanpa idToko
// productStore.js:207 if (!(productData instanceof FormData)) throw ...
// ProductCreator.jsx:157-158 categoryId: ..., tokoId: ...
```

**Dampak:** productStore.createProduct mewajibkan FormData, lalu productAPI.create membaca data.productName dari FormData sehingga semua field undefined. productAPI.create juga tidak mengirim idToko (NotNull, dipakai ProductService.createProduct:315). ProductCreator mengirim `categoryId`/`tokoId`, sedangkan ProductController memakai `new ObjectMapper()` (baris 193) yang gagal pada properti tidak dikenal. Saat ini hanya dipakai DemoPage yang tidak di-route, tapi rawan dipakai ulang.

**Saran perbaikan:** Satukan menjadi satu fungsi yang menerima objek biasa dan menyertakan idToko:
create: ({ images, ...p }) => { const fd = new FormData(); fd.append('productData', JSON.stringify({ ...p, idToko: Number(p.idToko) })); images.forEach(i => fd.append('images', i)); return api.post('/api/products', fd); }
Di backend inject ObjectMapper milik Spring (@Autowired) dan validasi DTO dengan Validator. Hapus ProductCreator/DemoPage atau perbaiki nama field.

### API-27

**Base URL di-hardcode dan sebagian request melewati instance `api`**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/stores/cartStore.js:60`
- **Verifikasi:** terkonfirmasi — Ada 37 kemunculan 'http://localhost:6060' di src. cartStore:60 dan SearchPage memakai fetch langsung (tanpa interceptor). CheckoutPage memakai axios global (baseURL di-set di main.jsx, tetapi tanpa interceptor refresh) dan kuponCode tidak di-encode. CartResponseDTO tidak punya foto toko, sehingga ada fetch per toko.

**Bukti:**

```
const storeResponse = await fetch(`http://localhost:6060/api/toko/${storeId}`);
// api.js:4 baseURL: 'http://localhost:6060'; SearchPage.jsx:107 fetch(`http://localhost:6060/api/products?...`); CheckoutPage.jsx:92 axios.get(`/api/discounts/${kuponCode}`)
```

**Dampak:** Sekitar 30 tempat (termasuk semua URL gambar `http://localhost:6060${url}`) harus diubah manual saat deploy. Request lewat fetch/axios global tidak mendapat interceptor refresh token dan penanganan error yang sama. Kode promo tidak di-encodeURIComponent. Keranjang juga melakukan satu request per toko hanya untuk foto toko, karena CartResponseDTO tidak membawa profilePictureToko.

**Saran perbaikan:** Pakai `import.meta.env.VITE_API_BASE_URL` di api.js dan helper `assetUrl(path)` untuk gambar. Ganti semua fetch/axios global dengan `api`. Tambahkan `storeProfilePicture` ke CartResponseDTO supaya loop fetch per toko tidak perlu.

### API-28

**Urutan matcher SecurityConfig membuat aturan role tidak berlaku, dan @PreAuthorize tidak aktif**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/config/SecurityConfig.java:55`
- **Verifikasi:** terkonfirmasi — '/api/toko/{idToko}' dan '/api/categories/{idCategory}' permitAll lebih dulu cocok dengan /my-stores dan /my-categories, sehingga baris hasRole di 57, 62, dan 65-70 tidak pernah tercapai. Tidak ada @EnableMethodSecurity di codebase, jadi @PreAuthorize di SalesAnalyticsController diabaikan. Proteksi hanya bergantung pada getCurrentUser di service (400 untuk tamu).

**Bukti:**

```
.requestMatchers("/api/toko/{idToko}").permitAll()
.requestMatchers("/api/toko/search").permitAll()
.requestMatchers("/api/toko/my-stores").hasRole("SELLER")   // line 57, tidak pernah tercapai
// SalesAnalyticsController.java:31 @PreAuthorize("hasRole('SELLER')")  (tanpa @EnableMethodSecurity)
```

**Dampak:** /api/toko/my-stores, PUT/DELETE /api/toko/{id}, /api/categories/my-categories, POST/PUT/DELETE /api/categories sudah lebih dulu cocok dengan permitAll, sehingga baris hasRole di 57, 62, 66-70 adalah kode mati. Proteksi hanya bergantung pada getCurrentUser() di service, yang untuk tamu mengembalikan 400, bukan 401/403. @PreAuthorize di analytics diabaikan.

**Saran perbaikan:** Gunakan matcher per method dan urutkan dari yang spesifik:
.requestMatchers(HttpMethod.GET, "/api/toko", "/api/toko/search").permitAll()
.requestMatchers("/api/toko/my-stores").hasRole("SELLER")
.requestMatchers(HttpMethod.GET, "/api/toko/*").permitAll()
.requestMatchers(HttpMethod.PUT, "/api/toko/*").hasRole("SELLER")
Tambahkan @EnableMethodSecurity di SecurityConfig.

### API-29

**Error simpan alamat ditelan store, modal tertutup seolah berhasil**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/AddressModal.jsx:34`
- **Verifikasi:** terkonfirmasi — addressStore.addAddress dan updateAddress hanya melakukan set({error}) di catch tanpa re-throw, sehingga try/catch di AddressModal tidak pernah menangkap error, lalu onSuccess dan onClose tetap dipanggil dan modal tertutup. userId juga tidak ada di AddressDTO, sehingga diabaikan.

**Bukti:**

```
await addAddress({ ...formData, userId: user.userId });
}
if (onSuccess) onSuccess();
onClose();
// addressStore.js:40-41 } catch (err) { set({ error: ... }); }  (tidak re-throw)
```

**Dampak:** Bila backend menolak (misalnya field @NotBlank kosong, 400 'Validasi gagal'), addressStore tidak melempar ulang error, sehingga catch di modal tidak pernah jalan, modal tertutup, dan user mengira alamat tersimpan. Field `userId` yang dikirim juga tidak ada di AddressDTO (diabaikan).

**Saran perbaikan:** Di addressStore tambahkan `throw err;` setelah set error. Di modal tampilkan `err.response?.data?.errors` per field. Hapus `userId` dari payload karena backend memakai user dari cookie.

### API-30

**Validasi nomor telepon toko berbeda antara frontend dan TokoUpdateDTO**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1042`
- **Verifikasi:** terkonfirmasi — SellerDashboard:1042 menerima /^[0-9+\-\s()]+$/, sedangkan TokoUpdateDTO memakai @Size(10,13) dan @Pattern("\\d+") dengan @Valid di PUT /api/toko/{id}. Input seperti '+62 812-...' lolos di frontend tetapi ditolak backend dengan 400 'Validasi gagal' tanpa detail per field.

**Bukti:**

```
if (form.noTelpToko && !/^[0-9+\-\s()]+$/.test(form.noTelpToko)) {
// TokoUpdateDTO.java:20-21 @Size(min = 10, max = 13) @Pattern(regexp = "\\d+")
```

**Dampak:** Frontend menerima '+62 812-xxx' atau '(021) ...', tetapi backend menolaknya dengan 400 'Validasi gagal' tanpa detail (lihat API-24), sehingga seller bingung kenapa profil toko gagal disimpan.

**Saran perbaikan:** Samakan regex di frontend: /^\d{10,13}$/, atau normalisasi di frontend (hapus non-digit, ubah +62 menjadi 0) sebelum PUT. Lebih baik lagi, pakai normalizePhoneNumber yang sama seperti user.

### API-31

**Kunci pagination `totalElements` dibaca, padahal backend mengirim `totalItems`**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/stores/tokoStore.js:36`
- **Verifikasi:** terkonfirmasi — TokoService (lines 74 and 133) and CategoryService (77, 134, 328) put `totalItems`, but tokoStore.js:36/98 and categoryStore.js:35/79/104 read `data.totalElements`, so the value is always 0. productStore already reads both keys. Impact is mostly latent: toko and category pages only use totalPages, which is correct. The value is actually shown wrong only in ProductManager.jsx:340 (Demo page), which renders `undefined`.

**Bukti:**

```
totalElements: data.totalElements || 0,
// TokoService.java:74 response.put("totalItems", totalCount);  (juga categoryStore.js:35,79,104; ProductManager.jsx:78)
```

**Dampak:** Total item untuk toko dan kategori selalu 0. productStore sudah menangani keduanya (`data.totalItems || data.totalElements`), store lain belum, jadi inkonsisten.

**Saran perbaikan:** Seragamkan nama di backend (misalnya pakai Spring `Page` atau DTO PageResponse<T>{content,page,size,totalElements,totalPages}) dan buat helper `parsePage(data)` di frontend yang dipakai semua store.

### API-32

**Wrapper API ke endpoint yang tidak ada (users/{id}, tokoAPI.create, upload avatar)**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/services/api.js:266`
- **Verifikasi:** terkonfirmasi — api.js:266 calls GET /api/auth/users/{id}, but AuthController has no such mapping (404). tokoAPI has no `create` (api.js:391 even says POST is not available), so tokoStore.createStore would throw a TypeError. `/api/images/upload` requires the `type` @RequestParam (400 if missing) and returns `imageUrl`, not `avatarUrl`. None of these is ever called: useUserStore is not imported anywhere, and createStore/userAPI.getById have no callers, so they are misleading dead code.

**Bukti:**

```
getById: (userId) => api.get(`/api/auth/users/${userId}`),
// tokoStore.js:117 const response = await tokoAPI.create(storeData);  (tokoAPI tidak punya create)
// userStore.js:72 imageAPI.upload(formData) tanpa 'type'; :78 avatar: response.data.avatarUrl
```

**Dampak:** Bila dipanggil: GET /api/auth/users/{id} menghasilkan 404, tokoStore.createStore melempar TypeError 'tokoAPI.create is not a function', dan uploadAvatar gagal 400 (param `type` wajib) serta membaca `avatarUrl` padahal backend mengirim `imageUrl`. Semuanya saat ini kode mati (userStore tidak di-import), tapi menyesatkan.

**Saran perbaikan:** Hapus userAPI.getById, tokoStore.createStore, dan userStore.js, atau buat endpoint yang sesuai. Untuk avatar gunakan imageAPI.uploadProfile(formData) dan baca `response.data.imageUrl`.

### API-33

**Hitung produk per kategori memicu N request identik**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:280`
- **Verifikasi:** terkonfirmasi — SellerDashboard.jsx:280 calls `api.get('/api/products/seller/${user.userId}')` inside `categories.map`, so the same full product list (List<ProductDTO>, unpaginated) is downloaded once per category. CategoryDTO has no productCount field.

**Bukti:**

```
categories.map(async (category) => {
  const productsResponse = await api.get(`/api/products/seller/${user.userId}`);
```

**Dampak:** Untuk 10 kategori, endpoint yang sama dipanggil 10 kali dan setiap kali mengunduh semua produk seller. Tidak ada field productCount di CategoryDTO.

**Saran perbaikan:** Panggil sekali di luar map lalu hitung dengan reduce, atau tambahkan `productCount` di CategoryDTO (COUNT di repository) untuk GET /api/categories/my-categories.

### API-34

**Daftar kategori umum di-hardcode di 5 tempat, endpoint /api/general-categories wajib login**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/CategoriesListPage.jsx:5`
- **Verifikasi:** terkonfirmasi — GeneralCategoryController (/api/general-categories) is not in any permitAll rule in SecurityConfig, so it falls under anyRequest().authenticated(). The list is hardcoded in 6 places, not 5: CategoriesListPage:5, CategoryPage:7, ProductsPage:26, SearchPage:34, SellerDashboard:816, plus HomePage.jsx:14 which the finding missed. Only the demo components ProductManager/ProductCreator call generalCategoryAPI.

**Bukti:**

```
{ value: 'ELEKTRONIK', label: 'Elektronik', icon: '📱', ... },
// juga CategoryPage.jsx:7, ProductsPage.jsx:26, SearchPage.jsx:34, SellerDashboard.jsx:816
// GeneralCategoryController @RequestMapping("/api/general-categories") tidak ada di permitAll -> anyRequest().authenticated()
```

**Dampak:** Bila enum GeneralCategory berubah, lima file harus diubah manual dan rawan tidak sinkron. Endpoint yang seharusnya menjadi sumber kebenaran tidak bisa dipakai halaman publik karena butuh login.

**Saran perbaikan:** Tambahkan `.requestMatchers(HttpMethod.GET, "/api/general-categories").permitAll()` dan buat hook `useGeneralCategories()` yang memanggil generalCategoryAPI.getAll() sekali (cache di Zustand). Ikon bisa dipetakan di frontend berdasarkan `value`.

### API-35

**Nilai `type` metode pembayaran (UPPERCASE) tidak cocok dengan switch ikon di frontend (lowercase)**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:110`
- **Verifikasi:** terkonfirmasi — PaymentPage.jsx:108-120 switches on lowercase values ('credit_card', 'bank_transfer', 'ewallet', 'qris'). The documented contract in both PaymentMethodEntity and PaymentMethodDTO is BANK_TRANSFER/E_WALLET/CREDIT_CARD/COD, and 'ewallet' would not even match a lowercase 'e_wallet'. Caveat: `type` is a free String with no seed data in the repo, so the real runtime values depend on the DB.

**Bukti:**

```
case 'credit_card':
...
case 'ewallet':
// PaymentMethodDTO.java:24 private String type; // BANK_TRANSFER, E_WALLET, CREDIT_CARD, COD
```

**Dampak:** Ikon fallback selalu jatuh ke default '💰' untuk semua metode yang tidak punya iconUrl.

**Saran perbaikan:** Normalisasi: `switch (method.type?.toUpperCase()) { case 'CREDIT_CARD': ... case 'E_WALLET': ... case 'BANK_TRANSFER': ... case 'COD': ... }`, atau jadikan `type` enum di backend.

### API-37

**`existingImageUrls` di ProductUpdateDTO tidak pernah dikirim; edit foto selalu mengganti semua gambar**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:589`
- **Verifikasi:** terkonfirmasi — The update productData in SellerDashboard.jsx:578-586 never includes `existingImageUrls`. ProductController.updateProduct (lines 293-303) only merges existing URLs when that field is sent, and ProductService then deletes old files that are not in the new list. So any new upload replaces and deletes all old images. The preview UI hides the old images once new ones are selected, which hints at replacement, so this is a feature gap rather than a hidden bug.

**Bukti:**

```
await api.put(`/api/products/${product.productId}`, formData, ...)
// ProductUpdateDTO.java:31 private List<String> existingImageUrls;
```

**Dampak:** Seller tidak bisa menambah satu foto atau menghapus satu foto tertentu. Menambah foto baru langsung menghapus semua foto lama (ProductService.updateProduct menghapus file yang tidak ada di daftar baru).

**Saran perbaikan:** Tampilkan gambar lama dengan tombol hapus per gambar, lalu kirim `existingImageUrls: keptUrls` di productData. Backend sudah menggabungkan existingImageUrls dengan upload baru (ProductController.java:295-300).

### API-38

**Respons POST/PUT /api/discounts terbungkus dua kali (`data.data`)**

- **Severity:** Rendah · **Jenis:** contract · **Lokasi:** `backend/src/main/java/com/TryCatch/NusaCart/controller/DiscountController.java:33`
- **Verifikasi:** terkonfirmasi — DiscountController.java:33/42 wraps `DPService.createPromotion/updatePromotion`, which already return a Map {message, data: DiscountEntity} (DiscountService:45-46, 58-59). The response is therefore {message, data:{message, data: entity}} and exposes the raw JPA entity, while GET returns a DiscountDTO wrapped once.

**Bukti:**

```
response.put("data", DPService.createPromotion(dto));
// DiscountService.java:45-46 response.put("message", ...); response.put("data", promo);
```

**Dampak:** Respons menjadi {message, data:{message, data: DiscountEntity}}, berbeda dengan GET yang {message, data: DiscountDTO}. Entity JPA juga ikut terekspos mentah. Klien harus membaca `res.data.data.data`.

**Saran perbaikan:** Kembalikan DiscountDTO dari service (bukan Map) dan bungkus sekali di controller: return ApiResponse.ok("Promo code created successfully", DPService.createPromotion(dto));

**Catatan auditor API:**

Cakupan: semua 19 controller (sekitar 75 endpoint) dicocokkan dengan services/api.js, 17 store, serta semua pages dan components. Catatan: DemoPage (CartManager, OrderManager, ProductCreator, ProductManager, WishlistManager) tidak terdaftar di routes.jsx, jadi temuan yang hanya menyangkut komponen itu diberi severity rendah. Contoh: WishlistManager.jsx:71 memanggil wishlistAPI.addProduct(wishlistId, productId), padahal signature-nya hanya (productId). Asumsi untuk API-05: matcher di Spring Security 6.3 berbasis pola MVC, sehingga `/api/products/{productId}` juga cocok dengan `/api/products/search` dan `/api/products/active`.

ENDPOINT BACKEND YANG TIDAK DIPAKAI halaman yang di-route (dead endpoints): GET /api/products/active; GET /api/products/category/{id}; PUT /api/products/{id}/json; GET /api/categories (hanya DemoPage); GET /api/categories/{id}; GET /api/categories/search (wrapper categoryAPI.search mengirim page/size yang diabaikan karena endpoint mengembalikan List); DELETE /api/toko/{id}; GET /api/general-categories (hanya DemoPage); POST /api/images/upload/product, /upload/product/multiple, /upload; POST /api/discounts, PUT/DELETE /api/discounts/{code}, POST /api/discounts/use/{code}; POST /api/tracking/{orderId} (hanya DemoPage); PUT /api/payments/orders/{id}/payment-status dan /order-status (hanya DemoPage); GET /api/payment-methods dan /by-type (fungsi store tidak dipakai, PaymentPage hanya memakai /active); GET /api/seller/analytics/quick/{period}.

FITUR FRONTEND TANPA DUKUNGAN BACKEND:
(1) Daftar percakapan chat dan inbox seller (mock dari daftar toko).
(2) Manajemen pesanan seller: list order toko, ubah status, input resi atau tracking. Tidak ada menu Pesanan di SellerDashboard.
(3) Pembayaran nyata: pemilihan metode setelah order, gateway, status PENDING lalu PAID (PaymentPage hanya simulasi).
(4) Menu 'Customers' di SellerDashboard (placeholder 'Akan datang').
(5) Rating agregat produk dan harga coret (field rating, reviewCount, originalPrice di WishlistPage).
(6) CRUD wishlist berbasis id (wishlistAPI.create/getById/getByUserId/update) dan lookup user /api/auth/users/{id}.
(7) Pembuatan toko terpisah dari registrasi seller (tokoStore.createStore).
(8) Pagination dan filter status riwayat order (userStore.fetchOrders(page, status); GET /api/orders tidak menerima parameter).
(9) Jumlah produk per kategori.
(10) Konfirmasi 'pesanan diterima' oleh pembeli, yang menjadi syarat ulasan.

Konsistensi yang sudah benar: kontrak auth (login, register, verify, resend, update-phone, update-email, forget) cocok field-nya; UserBasicDTO.isVerified diserialisasi `verified` dan frontend memang membaca `.verified`; cart, address CRUD (kecuali isUtama), report chat, kirim chat, promo GET, dan analytics field summary/topProducts/categorySales cocok.

---

## UI — Antarmuka, UX & aksesibilitas

86 temuan terverifikasi: 1 kritis, 9 tinggi, 35 sedang, 41 rendah.

| ID | Severity | Jenis | Judul | Lokasi |
|---|---|---|---|---|
| [UI-001](#ui-001) | Kritis | bug | Pembayaran hanya disimulasikan dan selalu berhasil | `Frontend/NusaCart/src/pages/PaymentPage.jsx:91` |
| [UI-002](#ui-002) | Tinggi | bug | Tombol tambah ke keranjang di halaman toko memanggil fungsi yang tidak ada | `Frontend/NusaCart/src/pages/TokoPage.jsx:53` |
| [UI-005](#ui-005) | Tinggi | bug | Komponen chat didefinisikan di dalam render sehingga input kehilangan fokus dan draf | `Frontend/NusaCart/src/pages/ChatPage.jsx:285` |
| [UI-006](#ui-006) | Tinggi | ux | Diskon palsu -26% dan harga coret fiktif di semua kartu produk | `Frontend/NusaCart/src/components/ProductCard.jsx:26` |
| [UI-007](#ui-007) | Tinggi | bug | Field alamat utama tidak konsisten (`isUtama` vs `utama`) sehingga alamat default salah | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:65` |
| [UI-008](#ui-008) | Tinggi | bug | Tombol "Lanjut ke Pembayaran" di checkout bisa diklik berkali-kali | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:421` |
| [UI-012](#ui-012) | Tinggi | ui | Dashboard penjual tidak punya navigasi di bawah 1024px | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1412` |
| [UI-013](#ui-013) | Tinggi | ui | Halaman profil tidak responsif (sidebar w-80 tetap) | `Frontend/NusaCart/src/pages/profile.jsx:108` |
| [UI-014](#ui-014) | Tinggi | accessibility | Kartu produk berupa div yang bisa diklik, bukan tautan | `Frontend/NusaCart/src/components/ProductCard.jsx:56` |
| [UI-015](#ui-015) | Tinggi | accessibility | Tombol ikon di navbar tidak punya nama yang dapat diakses | `Frontend/NusaCart/src/components/navbar.jsx:82` |
| [UI-003](#ui-003) | Sedang | bug | react-hot-toast dipakai tetapi <Toaster/> tidak pernah dipasang | `Frontend/NusaCart/src/pages/TokoPage.jsx:27` |
| [UI-004](#ui-004) | Sedang | ui | Preview gambar produk di dashboard penjual tertutup lapisan hitam pekat (Tailwind v4) | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:410` |
| [UI-009](#ui-009) | Sedang | bug | Status pembayaran 'expired' tidak punya tampilan, form tetap bisa dipakai | `Frontend/NusaCart/src/pages/PaymentPage.jsx:50` |
| [UI-010](#ui-010) | Sedang | ux | Tombol checkout di wishlist tidak berfungsi | `Frontend/NusaCart/src/pages/WishlistPage.jsx:361` |
| [UI-011](#ui-011) | Sedang | bug | Menu mobile navbar berisi tautan `href="#"` yang tidak ke mana-mana | `Frontend/NusaCart/src/components/navbar.jsx:138` |
| [UI-016](#ui-016) | Sedang | ui | Backdrop modal `bg-black bg-opacity-50` jadi hitam pekat di Tailwind v4 | `Frontend/NusaCart/src/components/EditProfile.jsx:358` |
| [UI-017](#ui-017) | Sedang | accessibility | Semua modal tanpa semantik dialog, Escape, maupun focus trap | `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:292` |
| [UI-018](#ui-018) | Sedang | accessibility | Label form tidak terhubung ke input (99 <label>, hanya 13 htmlFor) | `Frontend/NusaCart/src/pages/LoginPage.jsx:160` |
| [UI-019](#ui-019) | Sedang | accessibility | Outline fokus dihapus tanpa pengganti (focus-visible: 0 kemunculan) | `Frontend/NusaCart/src/pages/LoginPage.jsx:166` |
| [UI-022](#ui-022) | Sedang | bug | Hasil pencarian basi setelah filter diterapkan | `Frontend/NusaCart/src/pages/SearchPage.jsx:63` |
| [UI-025](#ui-025) | Sedang | ui | Elemen sticky tergelincir ke bawah navbar fixed | `Frontend/NusaCart/src/pages/CartPage.jsx:277` |
| [UI-026](#ui-026) | Sedang | ux | Tidak ada ScrollRestoration, halaman baru terbuka di posisi scroll lama | `Frontend/NusaCart/src/pages/layout.jsx:10` |
| [UI-030](#ui-030) | Sedang | ui | Pesan status ImageUpload tidak terbaca di atas kartu merah, labelnya tak terlihat di latar abu-abu | `Frontend/NusaCart/src/components/ImageUpload.jsx:156` |
| [UI-031](#ui-031) | Sedang | ui | Menu lampiran chat w-96 meluber di layar ponsel | `Frontend/NusaCart/src/components/ChatInput.jsx:284` |
| [UI-032](#ui-032) | Sedang | bug | Total pesanan di menu lampiran tampil Rp 0 dan gambar preview produk rusak | `Frontend/NusaCart/src/components/ChatInput.jsx:323` |
| [UI-033](#ui-033) | Sedang | ui | ChatPage memakai h-screen di dalam Layout sehingga input terdorong ke bawah lipatan | `Frontend/NusaCart/src/pages/ChatPage.jsx:526` |
| [UI-034](#ui-034) | Sedang | bug | CTA "Chat Penjual" dari halaman toko tidak membuka percakapan toko | `Frontend/NusaCart/src/pages/TokoPage.jsx:157` |
| [UI-035](#ui-035) | Sedang | ux | Info kontak toko hanya muncul jika deskripsi lebih dari 150 karakter | `Frontend/NusaCart/src/pages/TokoPage.jsx:287` |
| [UI-036](#ui-036) | Sedang | ui | Toolbar dan baris list di TokoPage tidak wrap di mobile | `Frontend/NusaCart/src/pages/TokoPage.jsx:483` |
| [UI-037](#ui-037) | Sedang | ui | Baris item keranjang padat di mobile dan tombol jumlah tanpa label | `Frontend/NusaCart/src/pages/CartPage.jsx:243` |
| [UI-043](#ui-043) | Sedang | ux | Halaman pembayaran banyak berbahasa Inggris | `Frontend/NusaCart/src/pages/PaymentPage.jsx:336` |
| [UI-044](#ui-044) | Sedang | ux | Footer hampir seluruhnya berbahasa Inggris | `Frontend/NusaCart/src/components/footer.jsx:42` |
| [UI-045](#ui-045) | Sedang | ux | Detail produk dan ulasan berbahasa Inggris | `Frontend/NusaCart/src/components/ProductDetail.jsx:239` |
| [UI-046](#ui-046) | Sedang | bug | Gambar fallback detail produk menunjuk file yang tidak ada | `Frontend/NusaCart/src/components/ProductDetail.jsx:182` |
| [UI-047](#ui-047) | Sedang | ux | Form kontak dan newsletter hanya pura-pura terkirim | `Frontend/NusaCart/src/pages/kontak.jsx:26` |
| [UI-048](#ui-048) | Sedang | ux | Klaim gratis ongkir saling bertentangan | `Frontend/NusaCart/src/pages/HomePage.jsx:52` |
| [UI-049](#ui-049) | Sedang | ux | FAQ menjanjikan fitur yang tidak ada | `Frontend/NusaCart/src/pages/FAQ.jsx:24` |
| [UI-050](#ui-050) | Sedang | ux | Sistem notifikasi mati, pengguna dibombardir alert()/confirm() native | `Frontend/NusaCart/src/pages/layout.jsx:8` |
| [UI-051](#ui-051) | Sedang | ux | Statistik dashboard penjual menyesatkan | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1505` |
| [UI-052](#ui-052) | Sedang | bug | Validasi stok menolak stok 0 dengan pesan "negatif" | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:551` |
| [UI-053](#ui-053) | Sedang | tech-debt | Modal-modal SellerDashboard didefinisikan di dalam render, ditambal dengan backup localStorage | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:426` |
| [UI-054](#ui-054) | Sedang | bug | Komponen Wishlist didefinisikan di dalam render sehingga gambar berkedip | `Frontend/NusaCart/src/pages/WishlistPage.jsx:184` |
| [UI-055](#ui-055) | Sedang | ux | Toggle tampilan list di Wishlist tidak berpengaruh | `Frontend/NusaCart/src/pages/WishlistPage.jsx:582` |
| [UI-056](#ui-056) | Sedang | bug | Password pengguna dicetak ke console saat registrasi | `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:88` |
| [UI-057](#ui-057) | Sedang | ui | Palet warna merek tidak konsisten antar halaman | `Frontend/NusaCart/src/pages/HomePage.jsx:222` |
| [UI-020](#ui-020) | Rendah | accessibility | Bahasa dokumen dideklarasikan Inggris padahal konten Indonesia | `Frontend/NusaCart/index.html:2` |
| [UI-021](#ui-021) | Rendah | bug | Identifier liar `git` di callback onSuccess ReviewSection | `Frontend/NusaCart/src/components/ReviewSection.jsx:284` |
| [UI-023](#ui-023) | Rendah | bug | @keyframes slideDown global dari halaman auth menimpa animasi menu mobile | `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:11` |
| [UI-024](#ui-024) | Rendah | ui | Menu mobile memakai top tetap 88px sehingga menumpuk navbar di tablet | `Frontend/NusaCart/src/components/navbar.css:162` |
| [UI-027](#ui-027) | Rendah | ux | ErrorPage selalu menampilkan "404" untuk semua error dan tanpa navbar | `Frontend/NusaCart/src/pages/ErrorPage.jsx:10` |
| [UI-028](#ui-028) | Rendah | bug | Menu "Keranjang Saya" di profil merender EditProfile | `Frontend/NusaCart/src/pages/profile.jsx:113` |
| [UI-029](#ui-029) | Rendah | bug | Tombol "Cancel" di EditProfile tidak melakukan apa-apa | `Frontend/NusaCart/src/components/EditProfile.jsx:340` |
| [UI-039](#ui-039) | Rendah | ux | Riwayat pesanan menampilkan enum mentah dan tidak ada CTA bayar/batal | `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:176` |
| [UI-042](#ui-042) | Rendah | ux | Pesan error produk menampilkan penyebab teknis ke pembeli | `Frontend/NusaCart/src/pages/ProductsPage.jsx:251` |
| [UI-058](#ui-058) | Rendah | ui | Format Rupiah tidak konsisten (Rp1.000 / Rp 1.000 / Rp. 1.000) | `Frontend/NusaCart/src/pages/CheckoutPage.jsx:402` |
| [UI-059](#ui-059) | Rendah | ux | Tombol "Kembali ke Beranda" di empty state Beranda menuju halaman yang sama | `Frontend/NusaCart/src/pages/HomePage.jsx:221` |
| [UI-060](#ui-060) | Rendah | ui | Gambar hero duplikat dan tanpa lazy loading | `Frontend/NusaCart/src/pages/HomePage.jsx:29` |
| [UI-061](#ui-061) | Rendah | ux | Input OTP lupa password memakai type=number (maxLength diabaikan) | `Frontend/NusaCart/src/pages/ForgetPasswordPage.jsx:286` |
| [UI-062](#ui-062) | Rendah | ui | Modal registrasi penjual dan alamat tidak ramah layar kecil | `Frontend/NusaCart/src/components/SellerRegistrationModal.jsx:67` |
| [UI-063](#ui-063) | Rendah | accessibility | Area unggah foto berupa div yang bisa diklik | `Frontend/NusaCart/src/components/ImageUpload.jsx:124` |
| [UI-064](#ui-064) | Rendah | ux | Fitur setengah jadi di dashboard penjual | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1971` |
| [UI-065](#ui-065) | Rendah | ux | Pencarian produk penjual tanpa debounce | `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1488` |
| [UI-067](#ui-067) | Rendah | ux | Tombol Info dan Blokir di chat hanyalah placeholder | `Frontend/NusaCart/src/pages/ChatPage.jsx:258` |
| [UI-068](#ui-068) | Rendah | ux | Daftar promo mengurutkan promo kedaluwarsa paling atas | `Frontend/NusaCart/src/pages/PromoListPage.jsx:84` |
| [UI-069](#ui-069) | Rendah | ui | Paginasi daftar produk meluber di mobile | `Frontend/NusaCart/src/pages/ProductsPage.jsx:319` |
| [UI-070](#ui-070) | Rendah | tech-debt | URL backend `localhost:6060` di-hardcode di banyak komponen | `Frontend/NusaCart/src/pages/SearchPage.jsx:107` |
| [UI-071](#ui-071) | Rendah | ux | Navigasi desktop memakai <a href> sehingga halaman reload penuh | `Frontend/NusaCart/src/components/navbar.jsx:49` |
| [UI-072](#ui-072) | Rendah | ux | Label ikon navbar mobile "Orders" berbahasa Inggris | `Frontend/NusaCart/src/components/navbar.jsx:156` |
| [UI-073](#ui-073) | Rendah | accessibility | Rating bintang tampilan dibuat dari 5 tombol | `Frontend/NusaCart/src/components/StarRating.jsx:49` |
| [UI-074](#ui-074) | Rendah | tech-debt | Setiap kartu produk mengambil ulasannya sendiri (N+1) | `Frontend/NusaCart/src/components/ProductRating.jsx:23` |
| [UI-075](#ui-075) | Rendah | tech-debt | Banyak komponen duplikat dan mati | `Frontend/NusaCart/src/pages/CategoriesListPage.jsx:4` |
| [UI-076](#ui-076) | Rendah | ui | Lompatan anchor di Syarat & Privasi tertutup navbar fixed | `Frontend/NusaCart/src/pages/Terms.jsx:168` |
| [UI-077](#ui-077) | Rendah | accessibility | Accordion FAQ tanpa aria-expanded/aria-controls | `Frontend/NusaCart/src/pages/FAQ.jsx:156` |
| [UI-078](#ui-078) | Rendah | accessibility | Kontras teks footer rendah dan tautan sosial tanpa label | `Frontend/NusaCart/src/components/footer.jsx:160` |
| [UI-079](#ui-079) | Rendah | bug | Tombol "Toko" di footer tidak punya aksi | `Frontend/NusaCart/src/components/footer.jsx:66` |
| [UI-080](#ui-080) | Rendah | ux | Informasi kontak tidak konsisten antara footer dan halaman Kontak | `Frontend/NusaCart/src/components/footer.jsx:112` |
| [UI-081](#ui-081) | Rendah | ux | Halaman Tentang memakai foto stok untuk nama tim dan klaim yang tidak terverifikasi | `Frontend/NusaCart/src/pages/tentang.jsx:75` |
| [UI-082](#ui-082) | Rendah | accessibility | Pesan error login hilang otomatis setelah 4 detik dan berkedip | `Frontend/NusaCart/src/pages/LoginPage.jsx:52` |
| [UI-083](#ui-083) | Rendah | ux | Tombol "Lihat Detail" di kartu lampiran chat tidak berfungsi | `Frontend/NusaCart/src/components/AttachmentCard.jsx:53` |
| [UI-084](#ui-084) | Rendah | ui | Foto makanan dari Unsplash dipakai sebagai fallback gambar produk | `Frontend/NusaCart/src/pages/TokoPage.jsx:502` |
| [UI-085](#ui-085) | Rendah | accessibility | Tautan "Kunjungi Toko" di hasil pencarian hanya muncul saat hover | `Frontend/NusaCart/src/pages/SearchPage.jsx:387` |
| [UI-086](#ui-086) | Rendah | ux | Halaman kategori tanpa paginasi dan tanpa tombol coba lagi | `Frontend/NusaCart/src/pages/CategoryPage.jsx:30` |
| [UI-087](#ui-087) | Rendah | ux | Checkbox "Pilih Semua Produk" tidak terhubung ke teksnya dan item tidak tercentang default | `Frontend/NusaCart/src/pages/CartPage.jsx:160` |
| [UI-088](#ui-088) | Rendah | tech-debt | Tidak ada design token, font Inter/Poppins tidak pernah dimuat | `Frontend/NusaCart/src/App.css:3` |
| [UI-089](#ui-089) | Rendah | tech-debt | Langkah registrasi ke-2 tidak pernah tercapai | `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:234` |
| [UI-090](#ui-090) | Rendah | tech-debt | Route duplikat /contact dan /kontak, sedangkan /tentang tidak ada | `Frontend/NusaCart/src/pages/routes.jsx:69` |

### UI-001

**Pembayaran hanya disimulasikan dan selalu berhasil**

- **Severity:** Kritis · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:91`
- **Verifikasi:** terkonfirmasi — PaymentPage.jsx L88-99 hanya menunggu 2 detik lalu set 'success', tanpa panggilan API, dan metode yang dipilih tidak pernah dikirim (checkout meng-hardcode paymentMethodId: 1). Satu koreksi: backend OrderService.placeOrder L48 sudah menyetel paymentStatus "PAID" saat order dibuat, jadi masalahnya bukan status yang tidak berubah. Pesanan justru langsung tercatat PAID tanpa pembayaran sama sekali, dan itu memperburuk dampaknya.

**Bukti:**

```
await new Promise(resolve => setTimeout(resolve, 2000));
      // For demo purposes, always succeed
      setPaymentStep('success');
```

**Dampak:** Pengguna melihat "Payment Successful!" lalu diarahkan ke /orders tanpa ada panggilan ke backend atau payment gateway. Status pembayaran pesanan tidak pernah berubah, sehingga pembeli yakin sudah membayar padahal belum. Ini menyesatkan dan memicu komplain.

**Saran perbaikan:** Panggil endpoint pembayaran yang nyata, lalu tentukan langkah berikutnya dari responsnya. Contoh: `const res = await api.post(`/api/orders/${orderId}/pay`, {methodId}); setPaymentStep(res.data.success ? 'success' : 'failed');`. Sampai gateway siap, tampilkan status "Menunggu Pembayaran" beserta instruksi transfer, bukan "berhasil".

### UI-002

**Tombol tambah ke keranjang di halaman toko memanggil fungsi yang tidak ada**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:53`
- **Verifikasi:** terkonfirmasi — TokoPage L53 mengambil `addToCart` dari useCartStore, padahal store hanya punya `addProductToCart` (cartStore.js L113). Pemanggilan di L120 melempar TypeError yang ditangkap catch lalu diteruskan ke toast yang tidak pernah tampil. Hanya mode list yang terdampak (L561), karena ProductCard di mode grid mengabaikan prop onAddToCart.

**Bukti:**

```
const { addToCart } = useCartStore();
...
await addToCart(product.productId, 1);
```

**Dampak:** cartStore hanya menyediakan `addProductToCart`, jadi `addToCart` bernilai undefined dan memicu TypeError. Error ini ditangkap lalu dikirim ke toast yang tidak pernah tampil (lihat UI-003). Akibatnya tombol keranjang di mode list TokoPage gagal tanpa pemberitahuan apa pun.

**Saran perbaikan:** Gunakan aksi yang memang ada: `const { addProductToCart } = useCartStore(); await addProductToCart(product.productId, 1);`. Tampilkan juga umpan balik yang benar-benar terlihat.

### UI-005

**Komponen chat didefinisikan di dalam render sehingga input kehilangan fokus dan draf**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/ChatPage.jsx:285`
- **Verifikasi:** terkonfirmasi — ChatPage L285 dan L339 mendefinisikan `ChatListSidebar` dan `ChatArea` sebagai komponen di dalam body render, lalu memakainya sebagai `<ChatListSidebar />` dan `<ChatArea />` (L528-529). Setiap setSearchQuery atau re-render menghasilkan tipe komponen baru, sehingga input pencarian dan ChatInput (state `message` lokal) di-unmount: fokus dan draf hilang.

**Bukti:**

```
const ChatListSidebar = () => (
...
const ChatArea = () => (
```

**Dampak:** Setiap re-render ChatPage menghasilkan tipe komponen baru, sehingga React me-unmount/mount ulang seluruh sidebar dan area chat. Input pencarian kehilangan fokus setiap kali satu huruf diketik, ChatInput di-mount ulang sehingga draf pesan dan fokus hilang saat pesan masuk atau loading berubah, dan posisi scroll ikut ter-reset.

**Saran perbaikan:** Pindahkan `ChatListSidebar` dan `ChatArea` ke file terpisah, misalnya components/chat/ChatListSidebar.jsx, dengan data dikirim sebagai props. Bisa juga render sebagai JSX inline (`{renderSidebar()}`), bukan `<ChatListSidebar/>`.

### UI-006

**Diskon palsu -26% dan harga coret fiktif di semua kartu produk**

- **Severity:** Tinggi · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/ProductCard.jsx:26`
- **Verifikasi:** terkonfirmasi — ProductCard L26-27 menghitung originalPrice = price*1.35, sehingga diskon selalu round(25.9) = 26%. Karena 26 > 5, badge -26% dan harga coret palsu selalu tampil untuk semua produk aktif.

**Bukti:**

```
const originalPrice = product.price * 1.35;
    const discount = Math.round(((originalPrice - product.price) / originalPrice) * 100);
```

**Dampak:** Setiap produk selalu menampilkan badge "-26%" dan harga coret palsu (L71-80, L156-160). Ini menyesatkan konsumen, berpotensi melanggar aturan perlindungan konsumen, dan bertentangan dengan data promo yang sebenarnya.

**Saran perbaikan:** Tampilkan diskon hanya jika backend mengirim data diskon: `const hasDiscount = product.originalPrice > product.price; const discount = hasDiscount ? Math.round((1 - product.price/product.originalPrice)*100) : 0;`. Jika data itu tidak ada, hapus badge dan harga coret.

### UI-007

**Field alamat utama tidak konsisten (`isUtama` vs `utama`) sehingga alamat default salah**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:65`
- **Verifikasi:** terkonfirmasi — AddressDTO memakai `private boolean isUtama` dengan Lombok @Data, sehingga getter-nya `isUtama()` dan Jackson menserialisasinya sebagai "utama". Tidak ada @JsonProperty atau konfigurasi Jackson, dan findByUser tidak mengurutkan. Akibatnya CheckoutPage L65, L257 dan AddressSelectionModal L357, L384 tidak pernah melihat `isUtama`. AddressList memakai `utama` sehingga perilakunya tidak konsisten. Selain itu, `isUtama` yang dikirim frontend diabaikan saat deserialisasi.

**Bukti:**

```
const primaryAddress = addresses.find(addr => addr.isUtama) || addresses[0];
```

**Dampak:** Backend AddressDTO memakai `private boolean isUtama;` dengan Lombok, yang diserialisasi Jackson menjadi `"utama"`. Akibatnya:
- Checkout selalu memilih alamat pertama, bukan alamat utama.
- Badge "Utama" (L257) tidak pernah muncul.
- AddressSelectionModal (L357, L384) menampilkan "Jadikan Utama" di semua alamat.
- AddressModal (L18) selalu mengosongkan centang saat edit.
Risikonya, barang terkirim ke alamat yang salah.

**Saran perbaikan:** Seragamkan nama field. Di backend tambahkan `@JsonProperty("isUtama")` pada field DTO, atau di frontend buat helper `const isPrimary = a => a.utama ?? a.isUtama;` lalu pakai di CheckoutPage, AddressSelectionModal, AddressModal, dan AddressList.

### UI-008

**Tombol "Lanjut ke Pembayaran" di checkout bisa diklik berkali-kali**

- **Severity:** Tinggi · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:421`
- **Verifikasi:** terkonfirmasi — Tombol di L421-426 tidak punya `disabled` maupun state loading, dan handleCreateOrder (L129) tidak punya guard terhadap submit ganda. Klik ganda menghasilkan beberapa POST createOrder. Backend placeOrder mengurangi stok tiap kali, jadi bisa terjadi pesanan dan pengurangan stok ganda.

**Bukti:**

```
<button
    onClick={handleCreateOrder}
    className="w-full mt-6 bg-red-600 text-white py-3 rounded-lg ..."
```

**Dampak:** Tidak ada state loading atau disabled. Klik ganda atau jaringan lambat bisa membuat beberapa pesanan duplikat, dan pengguna tidak mendapat umpan balik bahwa proses sedang berjalan.

**Saran perbaikan:** Tambahkan `const [submitting, setSubmitting] = useState(false);`. Di handleCreateOrder: `if (submitting) return; setSubmitting(true); try {...} finally { setSubmitting(false); }`. Pada tombol: `disabled={submitting}` dengan teks `{submitting ? 'Memproses…' : 'Lanjut ke Pembayaran'}` dan kelas `disabled:opacity-60 disabled:cursor-not-allowed`.

### UI-012

**Dashboard penjual tidak punya navigasi di bawah 1024px**

- **Severity:** Tinggi · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1412`
- **Verifikasi:** terkonfirmasi — Sidebar di L1412 memakai `hidden lg:flex`, dan di file itu tidak ada `lg:hidden`, hamburger, maupun drawer. Header (L1477) hanya berisi judul dan search `hidden md:block`. Di bawah 1024px tidak ada cara mengganti activeMenu dashboard.

**Bukti:**

```
<aside className="w-64 min-h-screen flex-col bg-white border-r border-gray-200 sticky top-0 z-20 hidden lg:flex">
```

**Dampak:** Di ponsel dan tablet, sidebar disembunyikan tanpa pengganti (tidak ada hamburger, tab, atau drawer). Penjual tidak bisa berpindah ke menu Produk, Toko, Kategori, atau Bantuan dari perangkat mobile.

**Saran perbaikan:** Tambahkan tombol menu di header (`lg:hidden`) yang membuka drawer berisi `navItems` yang sama, atau bottom tab bar: `<nav className="lg:hidden fixed bottom-0 inset-x-0 flex justify-around bg-white border-t">{navItems.map(...)}</nav>`.

### UI-013

**Halaman profil tidak responsif (sidebar w-80 tetap)**

- **Severity:** Tinggi · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/profile.jsx:108`
- **Verifikasi:** terkonfirmasi — profile.jsx L108-110 memakai `<div className="flex">` dengan sidebar `w-80` tanpa breakpoint, sedangkan kolom konten `flex-1` (basis 0). Di layar 390px sidebar mempertahankan sekitar 320px, sehingga konten terjepit atau meluber.

**Bukti:**

```
<div className="flex">
    ...
    <div className="w-80 bg-white p-6 ">
```

**Dampak:** Di layar 390px, sidebar selebar 320px memakan hampir seluruh layar, sehingga form EditProfile/AddressList terjepit atau meluber horizontal. Breadcrumb (L95) juga tidak wrap.

**Saran perbaikan:** Gunakan layout bertumpuk di mobile: `<div className="flex flex-col md:flex-row">` dan `<div className="w-full md:w-80 ...">`. Menu bisa dijadikan tab horizontal yang bisa di-scroll (`flex overflow-x-auto md:flex-col`).

### UI-014

**Kartu produk berupa div yang bisa diklik, bukan tautan**

- **Severity:** Tinggi · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/components/ProductCard.jsx:56`
- **Verifikasi:** terkonfirmasi — ProductCard L56 adalah `<div onClick>` tanpa role, tabIndex, atau onKeyDown, sehingga tidak bisa dijangkau keyboard dan tidak dikenali sebagai link. Pola yang sama terverifikasi di WishlistPage L249-255, ChatItem L17-21, kontak L130-134, dan AddressSelectionModal L344-352.

**Bukti:**

```
<div 
            onClick={handleProductClick}
            className={`group relative bg-white rounded-2xl ...
```

**Dampak:** Kartu tidak bisa difokus dengan Tab, tidak bisa dibuka dengan Enter, tidak bisa dibuka di tab baru (Ctrl/middle-click), dan tidak dikenali screen reader sebagai link. Pola yang sama ada di WishlistPage (L250-256), ChatItem (L17-21), kontak (L130-134), dan kartu alamat AddressSelectionModal (L344-352).

**Saran perbaikan:** Bungkus area judul atau gambar dengan `<Link to={`/product/${product.productId}`} className="focus-visible:ring-2 ...">`. Tombol di dalam kartu tetap `<button>` dengan `e.stopPropagation()`. Untuk kartu non-navigasi, gunakan `<button>` atau `role="button" tabIndex={0} onKeyDown`.

### UI-015

**Tombol ikon di navbar tidak punya nama yang dapat diakses**

- **Severity:** Tinggi · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/components/navbar.jsx:82`
- **Verifikasi:** terkonfirmasi — Tombol ikon navbar (L82-97) dan hamburger (L100-105) tidak punya teks, aria-label, maupun aria-expanded. Input pencarian tidak berlabel, dan tombol submit memakai tabIndex={-1}. Di seluruh src hanya ada 2 aria-label (StarRating dan CategoriesListPage).

**Bukti:**

```
<button className="icon-button" onClick={() => navigate('/wishlist')}>
                <HeartIcon className="icon" />
              </button>
```

**Dampak:** Screen reader hanya membaca "button" untuk wishlist, keranjang, chat, akun (L82-97), dan hamburger (L100-105). Hamburger juga tidak punya `aria-expanded`. Tombol submit pencarian `tabIndex={-1}` (L73) tidak punya label, dan input pencarian tidak punya label. Di seluruh JSX hanya ada 2 `aria-label`.

**Saran perbaikan:** Tambahkan `aria-label="Wishlist"`, `aria-label="Keranjang"`, dan seterusnya. Untuk hamburger: `aria-label="Buka menu" aria-expanded={isMenuOpen} aria-controls="mobile-menu"`. Untuk input pencarian: `aria-label="Cari produk"`. Hapus `tabIndex={-1}` dan beri `aria-label="Cari"` pada submit.

### UI-003

**react-hot-toast dipakai tetapi <Toaster/> tidak pernah dipasang**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:27`
- **Verifikasi:** terkonfirmasi — Pencarian `Toaster` di src tidak menemukan hasil, dan main.jsx, App.jsx, maupun layout.jsx tidak memasangnya. react-hot-toast hanya dipakai di TokoPage, sehingga semua toast di halaman itu tidak terlihat. Dampaknya terbatas pada satu halaman, jadi severity diturunkan ke medium.

**Bukti:**

```
import { toast } from 'react-hot-toast';
```

**Dampak:** Pencarian "Toaster" di src tidak menemukan hasil. Akibatnya semua `toast.success`/`toast.error` di TokoPage (wishlist, keranjang, error) tidak pernah terlihat oleh pengguna.

**Saran perbaikan:** Pasang satu kali di root, misalnya di layout.jsx: `import { Toaster } from 'react-hot-toast'; ... <Toaster position="top-center" />`. Setelah itu jadikan toast sebagai sistem notifikasi tunggal (lihat UI-050).

### UI-004

**Preview gambar produk di dashboard penjual tertutup lapisan hitam pekat (Tailwind v4)**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:410`
- **Verifikasi:** terkonfirmasi — Klaim ini hanya benar sebagian. Tailwind 4.1.6 tidak menghasilkan bg-opacity-*: dist CSS tidak memuatnya, sedangkan `.bg-black` solid. Overlay di L938 menutup gambar produk lama menjadi kotak hitam di modal edit. Untuk L410 (preview gambar baru), img-nya `absolute` dengan inline zIndex:1 sehingga dilukis di atas overlay z-auto; preview tetap terlihat dan hanya border-nya yang hitam.

**Bukti:**

```
<div className="absolute inset-0 bg-black bg-opacity-0 group-hover:bg-opacity-20 rounded-lg transition-all flex items-center justify-center">
```

**Dampak:** Tailwind 4 sudah menghapus utilitas `bg-opacity-*`; build dist tidak memuat kelas tersebut, sedangkan `.bg-black` solid. Overlay absolut ini membuat preview gambar baru (L410) dan gambar lama (L938) tampil sebagai kotak hitam, sehingga penjual tidak bisa melihat gambar yang diunggah.

**Saran perbaikan:** Ganti dengan sintaks alpha v4: `className="absolute inset-0 bg-black/0 group-hover:bg-black/20 ..."`. Label di L411/L939 juga perlu `bg-black/50`. Jalankan grep `bg-opacity` untuk memperbaiki semua kemunculannya.

### UI-009

**Status pembayaran 'expired' tidak punya tampilan, form tetap bisa dipakai**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:50`
- **Verifikasi:** terkonfirmasi — L50 menyetel 'expired', tetapi tidak ada cabang render untuk nilai itu: L411 jatuh ke else, sehingga form detail dan tombol bayar tetap aktif sementara timer (L398) hilang. Severity diturunkan karena pembayarannya sendiri hanya simulasi (UI-001).

**Bukti:**

```
setPaymentStep('expired');
```

**Dampak:** Tidak ada cabang render untuk 'expired'. Countdown hanya tampil saat `paymentStep === 'details'` (L398), dan L411 jatuh ke cabang else, sehingga timer hilang tetapi form detail pembayaran tetap aktif. Pengguna bisa "membayar" pesanan yang sudah kedaluwarsa tanpa diberi tahu.

**Saran perbaikan:** Tambahkan blok `if (paymentStep === 'expired') return (<div>…Waktu pembayaran habis… <button onClick={()=>navigate('/orders')}>Lihat Pesanan</button></div>);`, dan nonaktifkan tombol bayar saat `countdown === 0`.

### UI-010

**Tombol checkout di wishlist tidak berfungsi**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/WishlistPage.jsx:361`
- **Verifikasi:** terkonfirmasi — Tombol 'Checkout Sekarang' (L358-375) hanya berisi komentar TODO. 'Checkout Semua' (L445-451) dan 'Checkout Dipilih' (L529-535) tidak punya onClick. Tombol 'Tambah ke Keranjang' masih berfungsi, jadi pengguna masih punya jalan alternatif.

**Bukti:**

```
// TODO: Implement checkout functionality
...
Checkout Semua
...
Checkout Dipilih
```

**Dampak:** "Checkout Sekarang" di tiap kartu hanya berisi TODO, sedangkan "Checkout Semua" (L451) dan "Checkout Dipilih" (L535) tidak punya onClick. Tombol utama di halaman tidak melakukan apa-apa, sehingga pengguna bingung dan konversi hilang.

**Saran perbaikan:** Implementasikan alurnya: masukkan item ke cart (`addProductToCart`), set item checkout di cartStore, lalu `navigate('/checkout')`. Jika belum siap, sembunyikan tombol atau beri `disabled` dengan tooltip "Segera hadir".

### UI-011

**Menu mobile navbar berisi tautan `href="#"` yang tidak ke mana-mana**

- **Severity:** Sedang (awal: Tinggi) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/navbar.jsx:138`
- **Verifikasi:** terkonfirmasi — Menu mobile L138-140 berisi tautan `href="#"` tanpa setIsMenuOpen, padahal route /about dan /contact ada. Klaim 'satu-satunya navigasi rusak' berlebihan: logo `<a href="/">` dan grid ikon mobile (wishlist, orders, dan lainnya) tetap berfungsi.

**Bukti:**

```
<a href="#" className="mobile-menu-item">Beranda</a>
<a href="#" className="mobile-menu-item">Kontak</a>
<a href="#" className="mobile-menu-item">Tentang</a>
```

**Dampak:** Di ponsel, menu hamburger tidak bisa membawa pengguna ke Beranda, Kontak, atau Tentang. Satu-satunya navigasi utama di mobile rusak, dan menu juga tidak tertutup setelah diklik.

**Saran perbaikan:** Ganti dengan `<Link to="/" onClick={()=>setIsMenuOpen(false)} className="mobile-menu-item">Beranda</Link>`, begitu juga untuk `/contact` dan `/about`. Gunakan `NavLink` agar route aktif mendapat gaya khusus.

### UI-016

**Backdrop modal `bg-black bg-opacity-50` jadi hitam pekat di Tailwind v4**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/components/EditProfile.jsx:358`
- **Verifikasi:** terkonfirmasi — grep menemukan `bg-black bg-opacity-50/60` di EditProfile L358, AddressSelectionModal L107/L445, ReportChat L98/L116, OrderHistoryPage L292, ImageUpload L139, plus WishlistManager dan OrderManager. Dist CSS v4 tidak punya aturan bg-opacity, sehingga backdrop menjadi hitam solid.

**Bukti:**

```
<div className="fixed inset-0 bg-black bg-opacity-50 flex items-center justify-center z-50">
```

**Dampak:** Modal OTP EditProfile, AddressSelectionModal (L107, L445), ReportChat (L98, L116), modal OrderHistoryPage (`bg-opacity-60`, L292), dan overlay loading ImageUpload (L139) menutup halaman dengan hitam solid. Konteks halaman hilang dan tampilannya terasa rusak.

**Saran perbaikan:** Ganti semua `bg-black bg-opacity-50` dengan `bg-black/50`, seperti yang sudah dipakai AddressModal (`bg-black/50`). Bisa dicari dengan `grep -rn "bg-opacity" src`.

### UI-017

**Semua modal tanpa semantik dialog, Escape, maupun focus trap**

- **Severity:** Sedang · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:292`
- **Verifikasi:** terkonfirmasi — Di src tidak ada `role="dialog"`, `aria-modal`, maupun handler Escape. Modal dirender sebagai div fixed biasa tanpa pengelolaan fokus.

**Bukti:**

```
<div className="fixed inset-0 bg-black bg-opacity-60 z-40 transition-opacity" aria-hidden="true"></div>
```

**Dampak:** Di seluruh JSX tidak ada `role="dialog"` maupun `aria-modal`. Modal di OrderHistory, EditProfile, Address*, ReportChat, SellerRegistrationModal, dan SellerDashboard tidak bisa ditutup dengan Escape. Fokus tidak dipindah ke dalam modal dan tidak dikembalikan saat modal ditutup. Pengguna keyboard dan screen reader tersesat di belakang modal. Tombol tutup "×" (misalnya OrderHistory L304/L327) juga tidak punya label.

**Saran perbaikan:** Buat satu komponen `<Modal>` bersama: `role="dialog" aria-modal="true" aria-labelledby={titleId}`, listener `keydown` untuk Escape, fokus awal lewat `ref.current.focus()`, dan fokus dikembalikan ke pemicu saat ditutup. Alternatifnya pakai `@headlessui/react` Dialog. Semua modal lalu memakai komponen ini.

### UI-018

**Label form tidak terhubung ke input (99 <label>, hanya 13 htmlFor)**

- **Severity:** Sedang · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/pages/LoginPage.jsx:160`
- **Verifikasi:** terkonfirmasi — Di src ada 99 `<label` tetapi hanya 13 `htmlFor`. Label Email dan Password di LoginPage L160 dan L173 tidak terhubung ke input, begitu pula label di PaymentPage L177-230.

**Bukti:**

```
<label className="block text-white text-sm mb-2 text-left">Email</label>
							<input
								type="email"
```

**Dampak:** Screen reader tidak membacakan nama field, dan klik pada label tidak memfokuskan input. Masalah yang sama ada di UserRegisterPage, ForgetPasswordPage, EditProfile, CheckoutPage (input kupon), PaymentPage (L177-230), ReviewForm, kontak, dan modal-modal SellerDashboard. AddressModal dan SellerRegistrationModal hanya mengandalkan placeholder.

**Saran perbaikan:** Gunakan `useId()`: `const id = useId(); <label htmlFor={id}>Email</label><input id={id} autoComplete="email" …/>`. Tambahkan juga `autoComplete` yang tepat: `current-password`, `new-password`, `tel`, `postal-code`, `cc-number`.

### UI-019

**Outline fokus dihapus tanpa pengganti (focus-visible: 0 kemunculan)**

- **Severity:** Sedang · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/pages/LoginPage.jsx:166`
- **Verifikasi:** terkonfirmasi — LoginPage L166 dan L179 memakai `focus:outline-none` tanpa pengganti. FAQ L158 hanya memakai `focus:bg-gray-50` yang nyaris tidak terlihat. `focus-visible` tidak muncul di mana pun di src. Sebagian kecil tombol (misalnya OrderHistory) memang punya focus:ring, tetapi klaim untuk lokasi yang dikutip akurat.

**Bukti:**

```
className="w-full px-4 md:px-6 py-2 md:py-3 rounded-2xl bg-white text-black focus:outline-none text-sm md:text-base"
```

**Dampak:** Pengguna keyboard tidak bisa melihat elemen mana yang sedang fokus, misalnya di input login (L166, L179) dan accordion FAQ (`focus:outline-none focus:bg-gray-50`, FAQ.jsx L158). Ini melanggar WCAG 2.4.7.

**Saran perbaikan:** Ganti dengan `focus:outline-none focus-visible:ring-2 focus-visible:ring-red-500 focus-visible:ring-offset-2`. Tambahkan juga gaya global di App.css: `:focus-visible { outline: 2px solid #E64646; outline-offset: 2px; }`.

### UI-022

**Hasil pencarian basi setelah filter diterapkan**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/SearchPage.jsx:63`
- **Verifikasi:** terkonfirmasi — Setelah applyFilters, isFiltering tetap true. Navigasi ke /search?name=baru me-reuse komponen yang sama, sehingga effect L63-67 tidak menyalin results baru dan displayResults (L190) tetap menampilkan filteredResults lama. Tidak ada reset filter saat searchName berubah.

**Bukti:**

```
useEffect(() => {
    if (!isFiltering) {
      setFilteredResults(results);
    }
  }, [results, isFiltering]);
```

**Dampak:** Setelah pengguna menerapkan filter, `isFiltering` tetap true. Pencarian baru dari navbar menghasilkan `results` baru, tetapi `displayResults` (L190) masih menampilkan `filteredResults` lama, sehingga pengguna melihat produk yang tidak sesuai kata kunci.

**Saran perbaikan:** Reset filter saat query berubah: `useEffect(() => { setIsFiltering(false); setFilteredResults([]); }, [query]);`. Lebih baik lagi, simpan filter di URL (`useSearchParams`) dan ambil data dari server berdasarkan query + filter.

### UI-025

**Elemen sticky tergelincir ke bawah navbar fixed**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/CartPage.jsx:277`
- **Verifikasi:** terkonfirmasi — Navbar `position:fixed` z-50 setinggi 88-120px, sedangkan CartPage L277 memakai `sticky top-8` dan ProductsPage L149 `sticky top-4`. SellerDashboard (route /seller di dalam Layout) juga memakai sticky top-0, sehingga elemen-elemen ini tertutup navbar saat di-scroll.

**Bukti:**

```
<div className="bg-gradient-to-br from-red-600 to-red-700 rounded-xl shadow-lg p-8 text-white sticky top-8">
```

**Dampak:** Navbar global fixed setinggi sekitar 88–120px, sementara ringkasan keranjang (`top-8`), filter ProductsPage (`sticky top-4`, L149), ringkasan PaymentPage (`sticky top-6`, L475), serta sidebar/header SellerDashboard (`sticky top-0`, L1412/L1477) bersembunyi di bawah navbar saat di-scroll. Tombol checkout dan judul jadi tertutup.

**Saran perbaikan:** Definisikan variabel tinggi header, mis. `:root{--header-h:88px} @media(min-width:768px){:root{--header-h:120px}}`, lalu gunakan `className="sticky top-[calc(var(--header-h)+1rem)]"`.

### UI-026

**Tidak ada ScrollRestoration, halaman baru terbuka di posisi scroll lama**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/layout.jsx:10`
- **Verifikasi:** terkonfirmasi — Tidak ada ScrollRestoration atau scrollTo saat pindah route (hanya ProductsPage saat ganti halaman paginasi), dan tidak ada `document.title`. createBrowserRouter tidak otomatis scroll ke atas.

**Bukti:**

```
<div className="min-h-screen flex flex-col">
      <Navbar />
      <main className="main-content flex-grow">
        <Outlet />
```

**Dampak:** Saat berpindah dari bawah daftar produk ke detail produk, halaman detail terbuka di tengah atau bawah. Pengguna harus scroll ke atas sendiri, dan tombol Back juga tidak mengembalikan posisi sebelumnya.

**Saran perbaikan:** Tambahkan `import { ScrollRestoration } from 'react-router-dom'` lalu render `<ScrollRestoration />` di Layout (router sudah memakai createBrowserRouter). Perbarui juga `document.title` per halaman, karena saat ini 0 kemunculan.

### UI-030

**Pesan status ImageUpload tidak terbaca di atas kartu merah, labelnya tak terlihat di latar abu-abu**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/components/ImageUpload.jsx:156`
- **Verifikasi:** terkonfirmasi — Di EditProfile, ImageUpload berada di dalam `bg-[#E64646]`, sehingga pesan error `text-red-500`, sukses hijau, dan loading biru nyaris tidak terbaca. Di StoreModal SellerDashboard (L1139 `bg-gray-50`), label default `text-white` 'Ganti Foto' tidak terlihat.

**Bukti:**

```
<div className="mt-2 text-red-500 text-xs text-center max-w-xs">
          {error}
```

**Dampak:** Di EditProfile, ImageUpload diletakkan di dalam `bg-[#E64646]` (EditProfile L240), sehingga pesan error merah, sukses hijau, dan loading biru tidak terbaca. Sebaliknya label `text-white` (L121) tidak terlihat di StoreModal SellerDashboard yang berlatar `bg-gray-50`.

**Saran perbaikan:** Jadikan warna sebagai prop atau gunakan badge berkontras tetap: `<div role="status" className="mt-2 rounded bg-white/90 px-2 py-1 text-xs text-red-700">`. Untuk label: `labelClassName` dengan default `text-gray-700`, dan EditProfile mengirim `text-white`.

### UI-031

**Menu lampiran chat w-96 meluber di layar ponsel**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/components/ChatInput.jsx:284`
- **Verifikasi:** terkonfirmasi — ChatInput L284 uses a fixed w-96 (384px) absolute panel anchored left-0 at the attachment button. ChatPage wraps it in p-4 plus a rounded-3xl overflow-hidden container, so on a 390px viewport the panel is clipped on the right.

**Bukti:**

```
<div className="absolute bottom-full left-0 mb-2 w-96 bg-white rounded-xl shadow-lg border border-gray-200 py-3 z-50 max-h-96 overflow-y-auto">
```

**Dampak:** Di viewport 390px, panel selebar 384px yang dimulai dari posisi tombol terpotong di sisi kanan, sehingga daftar pesanan/produk tidak bisa dibaca penuh.

**Saran perbaikan:** Gunakan `w-[min(24rem,calc(100vw-2rem))]`, atau `left-0 right-0 sm:right-auto sm:w-96`.

### UI-032

**Total pesanan di menu lampiran tampil Rp 0 dan gambar preview produk rusak**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/ChatInput.jsx:323`
- **Verifikasi:** terkonfirmasi — Backend OrderResponseDTO only exposes `total`, not `totalAmount`, so the list (L323) and AttachmentCard always show Rp 0. The preview (L254) reads raw `imageUrls?.[0]` before the transformed absolute `imageUrl`, which gives a relative path with no host. ChatPage L476 passes data={null}.

**Bukti:**

```
{order.items?.length || 0} item • {formatPrice(order.totalAmount || 0)}
```

**Dampak:** Preview (L244) memakai `total || totalAmount`, sedangkan daftar hanya `totalAmount`, sehingga total di daftar menjadi Rp 0. Preview produk (L254) memakai `imageUrls?.[0]` path relatif mentah tanpa host backend, jadi gambar gagal dimuat. AttachmentCard juga selalu menerima `data={null}` dari ChatPage.

**Saran perbaikan:** Seragamkan dengan helper `const orderTotal = o => o.total ?? o.totalAmount ?? 0;`. Untuk gambar gunakan helper URL yang sama dengan ProductCard, mis. `getImageUrl(path)` yang menambahkan baseURL.

### UI-033

**ChatPage memakai h-screen di dalam Layout sehingga input terdorong ke bawah lipatan**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/ChatPage.jsx:526`
- **Verifikasi:** terkonfirmasi — ChatPage sits inside Layout, whose main.main-content has padding-top 104px (136px on desktop, navbar.css L24/L258) and a Footer below it. ChatPage's root is h-screen, so the chat box bottom and its input end up about 104-136px below the fold.

**Bukti:**

```
<div className="h-screen bg-gradient-to-br from-gray-100 to-gray-200 flex items-center justify-center p-4">
```

**Dampak:** Tinggi 100vh ditambah padding-top navbar (88–136px) dan footer membuat area chat lebih tinggi dari viewport. Kolom input pesan berada di bawah lipatan dan halaman harus di-scroll untuk mengetik.

**Saran perbaikan:** Gunakan `h-[calc(100dvh-var(--header-h))]` (lihat UI-025), atau render ChatPage tanpa footer. Pastikan list pesan saja yang `overflow-y-auto`.

### UI-034

**CTA "Chat Penjual" dari halaman toko tidak membuka percakapan toko**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:157`
- **Verifikasi:** terkonfirmasi — TokoPage L157 navigates to /chat?storeId=...&storeName=..., but ChatPage never reads useSearchParams or location.search, and TokoPage does not call startConversation the way ChatButton does. No conversation with the store is opened.

**Bukti:**

```
navigate(`/chat?storeId=${currentStore.idToko}&storeName=${encodeURIComponent(currentStore.namaToko)}`);
```

**Dampak:** ChatPage tidak membaca `useSearchParams`/`location.search` (grep: 0 hasil), sehingga pengguna mendarat di daftar chat kosong tanpa percakapan dengan toko tersebut.

**Saran perbaikan:** Di ChatPage: `const [sp] = useSearchParams(); useEffect(()=>{ const id = sp.get('storeId'); if (id) startOrOpenConversation(id, sp.get('storeName')); }, [sp]);`

### UI-035

**Info kontak toko hanya muncul jika deskripsi lebih dari 150 karakter**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:287`
- **Verifikasi:** terkonfirmasi — The contact block (L323) only renders when showStoreInfo is true, and the only toggle is the 'Selengkapnya' button, shown only when the description is over 150 chars. Short or missing descriptions therefore never show contacts. One sub-claim is wrong: the null `.length` crash cannot happen because L281 guards with `currentStore.deskripsiToko &&`.

**Bukti:**

```
{currentStore.deskripsiToko.length > 150 && (
                        <button
                          onClick={() => setShowStoreInfo(!showStoreInfo)}
```

**Dampak:** State `showStoreInfo` mengendalikan sekaligus perluasan deskripsi dan blok telepon/email (L323). Toko dengan deskripsi pendek tidak pernah menampilkan kontaknya. Jika `deskripsiToko` null, `.length` juga akan crash.

**Saran perbaikan:** Pisahkan state menjadi `expandedDesc` dan `showContact`, tampilkan kontak selalu atau lewat tombol sendiri, dan gunakan `currentStore.deskripsiToko?.length ?? 0`.

### UI-036

**Toolbar dan baris list di TokoPage tidak wrap di mobile**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:483`
- **Verifikasi:** terkonfirmasi — The list-mode row (L483) is `flex items-center space-x-6` with image, info, a nested non-wrapping price/rating/sold/stock row and actions. The filter toolbar (L364) is `flex items-center space-x-4` with 2 selects and a toggle, also without wrap. The grid/list and heart buttons are icon-only with no aria-label.

**Bukti:**

```
className={`relative bg-white rounded-lg shadow-sm p-6 flex items-center space-x-6 ${
```

**Dampak:** Baris produk mode list (gambar, info, harga, tombol) dan toolbar `flex items-center space-x-4` (L364) meluber horizontal di 390px. Tombol grid/list (L393-404) dan hati (L547-559) juga tanpa `aria-label`/`aria-pressed`.

**Saran perbaikan:** Gunakan `flex flex-col sm:flex-row gap-4` dan `flex-wrap` untuk toolbar. Tambahkan `aria-label="Tampilan grid" aria-pressed={viewMode==='grid'}` pada tombol toggle.

### UI-037

**Baris item keranjang padat di mobile dan tombol jumlah tanpa label**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/CartPage.jsx:243`
- **Verifikasi:** terkonfirmasi — CartPage L225-266: one non-wrapping flex row (checkbox, w-20 image, info, px-4 stepper, remove). The −/+ buttons have no aria-label and − is never disabled; cartStore clamps qty to 1, so the click is a silent no-op. Remove has only `title` and calls removeProductFromCart immediately with no confirmation.

**Bukti:**

```
<button 
    onClick={() => updateQuantity(product.id, -1)}
    className="px-4 py-2 text-lg font-semibold ..."
>
    −
</button>
```

**Dampak:** Checkbox, gambar w-20, info, stepper `px-4`, dan tombol hapus berada dalam satu baris `flex items-center` tanpa wrap (L225-266), sehingga terjepit di 390px. Tombol −/+ tidak punya `aria-label` dan tombol − tidak di-disable saat qty 1. Tombol hapus hanya punya `title` dan tidak ada konfirmasi.

**Saran perbaikan:** Gunakan `flex flex-wrap sm:flex-nowrap` dan pindahkan stepper ke baris kedua di mobile. `<button aria-label="Kurangi jumlah" disabled={product.qty<=1}>`, `<button aria-label="Tambah jumlah">`, `<button aria-label={`Hapus ${product.name}`}>`.

### UI-043

**Halaman pembayaran banyak berbahasa Inggris**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/PaymentPage.jsx:336`
- **Verifikasi:** terkonfirmasi — PaymentPage L336-383 hardcode 'Processing Payment', 'Please wait...', 'Payment Successful!', 'View Orders', 'Payment Failed', 'Try Again' and 'Back to Cart'. L481 has 'Items:'. The rest of the page is Indonesian.

**Bukti:**

```
<h2 ...>Processing Payment</h2>
<p ...>Please wait while we process your payment...</p>
```

**Dampak:** Bahasa bercampur di langkah paling sensitif: "Payment Successful!", "View Orders" (L348-356), "Payment Failed", "Try Again", "Back to Cart" (L368-383), "Items:" (L481). Pengalaman jadi tidak profesional bagi pengguna Indonesia.

**Saran perbaikan:** Terjemahkan: "Memproses Pembayaran", "Mohon tunggu…", "Pembayaran Berhasil!", "Lihat Pesanan", "Pembayaran Gagal", "Coba Lagi", "Kembali ke Keranjang", "Barang:". Kumpulkan string di satu file `src/i18n/id.js`.

### UI-044

**Footer hampir seluruhnya berbahasa Inggris**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/footer.jsx:42`
- **Verifikasi:** terkonfirmasi — footer.jsx has English headings and labels ('Stay Connected', 'Subscribe to Our Newsletter', 'Quick Links', 'Support', 'Contact Us', 'Terms of Use', 'Privacy Policy', 'Follow us:'). It also promises 'Get 10% off your first order', backed by nothing (newsletter submit only calls alert). Some links ('Toko', 'Keranjang', 'Akun Saya') are already Indonesian, so 'hampir seluruhnya' is slightly overstated.

**Bukti:**

```
<h3 className="text-lg font-semibold mb-2">Subscribe to Our Newsletter</h3>
<p ...>Get 10% off your first order and stay updated with our latest offers!</p>
```

**Dampak:** Teks "Stay Connected", "Quick Links", "Support", "Contact Us", "Terms of Use", "Privacy Policy", "Follow us:", dan "All rights reserved" tidak konsisten dengan bagian situs lainnya. Janji "10% off" juga tidak didukung fitur apa pun.

**Saran perbaikan:** Terjemahkan: "Berlangganan Buletin", "Tautan Cepat", "Bantuan", "Hubungi Kami", "Syarat Penggunaan", "Kebijakan Privasi", "Ikuti kami:", "Hak cipta dilindungi". Hapus janji diskon 10% kecuali benar-benar ada.

### UI-045

**Detail produk dan ulasan berbahasa Inggris**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/ProductDetail.jsx:239`
- **Verifikasi:** terkonfirmasi — Verified in ProductDetail: 'In Stock/Out of Stock' (L239), 'Go Back' (L147), 'Product not found' (L157), alert 'Product added to cart successfully!' (L100), 'No description available.' (L251) and 'items available' (L292). ReviewSection has 'Customer Reviews', 'Write a Review', 'Show Reviews'; ReviewForm has English alerts and headings; ProductRating shows 'No reviews'.

**Bukti:**

```
{currentProduct.stock > 0 ? 'In Stock' : 'Out of Stock'}
```

**Dampak:** Teks Inggris lainnya: "Go Back" (L147), "Product not found" (L157), alert 'Product added to cart successfully!' (L100), 'No description available.' (L251), "items available" (L292). ReviewSection memakai "Customer Reviews", "Write a Review", "Show Reviews" (L152-323), ReviewForm seluruhnya Inggris, dan ProductRating memakai "No reviews". Akibatnya pengalaman produk inti terasa tidak konsisten.

**Saran perbaikan:** Terjemahkan: "Stok Tersedia/Stok Habis", "Kembali", "Produk tidak ditemukan", "Ulasan Pelanggan", "Tulis Ulasan", "Belum ada ulasan". Ganti alert dengan toast "Produk ditambahkan ke keranjang".

### UI-046

**Gambar fallback detail produk menunjuk file yang tidak ada**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/ProductDetail.jsx:182`
- **Verifikasi:** terkonfirmasi — ProductDetail L182 falls back to '/placeholder-image.png', but public/ contains only vite.svg, and the <img> has no onError. Other fallbacks are inconsistent: the Unsplash food photo in cartStore, TokoPage and ChatInput, and via.placeholder.com in WishlistPage L190/L202.

**Bukti:**

```
: '/placeholder-image.png'}
```

**Dampak:** Folder public/ hanya berisi vite.svg, sehingga produk tanpa gambar menampilkan ikon gambar rusak. Fallback di tempat lain juga tidak konsisten: foto makanan Unsplash di cartStore/TokoPage/ChatInput, via.placeholder.com di WishlistPage.

**Saran perbaikan:** Tambahkan satu aset `src/assets/product-placeholder.svg` dan konstanta `PLACEHOLDER_IMG`, lalu pakai di semua komponen beserta `onError={e => { e.currentTarget.src = PLACEHOLDER_IMG; }}`.

### UI-047

**Form kontak dan newsletter hanya pura-pura terkirim**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/kontak.jsx:26`
- **Verifikasi:** terkonfirmasi — kontak.jsx handleSubmit only runs setTimeout and alert('Pesan Anda telah terkirim!...') with no API call ('Simulate form submission'). footer handleNewsletterSubmit only calls alert(`Newsletter subscription: ${email}`).

**Bukti:**

```
setTimeout(() => {
            alert('Pesan Anda telah terkirim! Kami akan segera merespon.');
```

**Dampak:** Pesan pengguna tidak pernah dikirim ke mana pun, padahal mereka diberi tahu pesan sudah terkirim. Newsletter footer (footer.jsx L15) juga hanya menampilkan `alert(`Newsletter subscription: ${email}`)`. Kedua hal ini merusak kepercayaan pengguna.

**Saran perbaikan:** Kirim ke endpoint backend (mis. `POST /api/contact`, `POST /api/newsletter`) atau gunakan `mailto:`/WhatsApp link. Sampai tersedia, sembunyikan form atau tulis jelas "Hubungi kami via WhatsApp".

### UI-048

**Klaim gratis ongkir saling bertentangan**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/HomePage.jsx:52`
- **Verifikasi:** terkonfirmasi — HomePage L52 and L132 say 'Gratis ongkir tanpa minimum', and L132 hardcodes 'Berakhir 31 July'. kontak.jsx FAQ (~L91) says free shipping only above Rp 100.000 and otherwise charges by distance and weight. Checkout uses shippingCost = 0 always, so the kontak FAQ is the inaccurate one.

**Bukti:**

```
Gratis ongkir tanpa minimum pembelian!
```

**Dampak:** FAQ di kontak.jsx L91 menyebut "gratis ongkir untuk pembelian di atas Rp 100.000". Banner promo HomePage (L129-132, "Berakhir 31 July") juga di-hardcode. Informasi harga yang kontradiktif membingungkan dan berisiko keluhan.

**Saran perbaikan:** Simpan kebijakan ongkir di satu konstanta atau endpoint (`SHIPPING_POLICY`) dan tampilkan dari sumber yang sama. Banner promo sebaiknya diambil dari API promo yang aktif.

### UI-049

**FAQ menjanjikan fitur yang tidak ada**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/FAQ.jsx:24`
- **Verifikasi:** terkonfirmasi — FAQ L24 promises Google/Facebook sign-up, but LoginPage and UserRegisterPage contain no social login. It also mentions 'cicilan 0%' (L38), cancellation via 'Pesanan Saya' (L42), escrow (L74) and 'Ajukan Pengembalian' (L92), with no matching UI. The h1 at L114 is 'Frequently Asked Questions'.

**Bukti:**

```
atau daftar menggunakan akun Google atau Facebook.
```

**Dampak:** Halaman register tidak punya login sosial. FAQ juga menyebut "cicilan 0%" (L38), pembatalan via "Pesanan Saya", nomor resi, escrow, dan "Ajukan Pengembalian", yang semuanya tidak ada di UI. Judul h1 "Frequently Asked Questions" berbahasa Inggris.

**Saran perbaikan:** Selaraskan jawaban FAQ dengan fitur nyata. Hapus atau tandai "segera hadir" untuk fitur yang belum ada, dan ganti judul menjadi "Pertanyaan yang Sering Diajukan".

### UI-050

**Sistem notifikasi mati, pengguna dibombardir alert()/confirm() native**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/layout.jsx:8`
- **Verifikasi:** terkonfirmasi — useNotifications is local useState in Layout, and grep finds no addNotification/showSuccess callers outside NotificationSystem.jsx, so it never renders anything. There are about 38 alert() calls across pages, components and api.js (session expiry, 403). TokoPage imports react-hot-toast but no <Toaster/> is mounted, so its toasts are also invisible.

**Bukti:**

```
const { notifications, removeNotification } = useNotifications();
```

**Dampak:** `useNotifications` adalah state lokal Layout dan tidak ada yang memanggil `addNotification`, jadi NotificationSystem tidak pernah tampil. Sebagai gantinya ada puluhan `alert()`: CheckoutPage L131-199, WishlistPage, ProductDetail, SellerDashboard, api.js L113-133 (sesi habis), dan ReviewForm. Alert native memblokir UI, tidak bisa diberi gaya, dan sering berbahasa Inggris.

**Saran perbaikan:** Pasang `<Toaster/>` (UI-003) dan ganti `alert(x)` menjadi `toast.success/err(x)`. Ganti `window.confirm` dengan komponen `ConfirmDialog`. Untuk api.js sesi habis: `toast.error('Sesi berakhir, silakan masuk kembali'); navigate('/login')`. Hapus NotificationSystem atau jadikan store Zustand global.

### UI-051

**Statistik dashboard penjual menyesatkan**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1505`
- **Verifikasi:** terkonfirmasi — 'Total Produk' shows products.length, where sellerStore fetches `/api/products/toko/{id}?page=..&size=itemsPerPage` (one page). 'Status Toko: Aktif' is hardcoded, and TokoEntity has no status field to bind to. TokoPage L277 likewise shows products.length from a size-20 page.

**Bukti:**

```
<p className="text-3xl font-bold text-gray-800">{products.length}</p>
...
<p className="text-xl font-bold text-green-600">Aktif</p>
```

**Dampak:** "Total Produk" hanya menghitung produk di halaman saat ini (paginasi), dan "Status Toko: Aktif" (L1523) di-hardcode. Penjual mendapat angka yang salah. Hal yang sama ada di TokoPage (L277).

**Saran perbaikan:** Gunakan `totalElements` dari respons paginasi: `{totalItems}`. Ambil status toko dari data `store.status`, atau hapus kartu tersebut.

### UI-052

**Validasi stok menolak stok 0 dengan pesan "negatif"**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:551`
- **Verifikasi:** terkonfirmasi — `!form.stock` is true for numeric 0. New products default to stock: 0, and editing calls setForm(product) with the API's numeric stock, so saving or editing a sold-out product fails with the wrong message 'tidak boleh negatif'. Only an explicitly typed string '0' passes.

**Bukti:**

```
if (!form.stock || form.stock < 0) {
        setErr('Stok produk tidak boleh negatif');
```

**Dampak:** Penjual tidak bisa menyimpan produk dengan stok 0 (pre-order/habis), dan pesan errornya keliru sehingga membingungkan.

**Saran perbaikan:** Gunakan `if (form.stock === '' || Number(form.stock) < 0) setErr('Stok wajib diisi dan tidak boleh negatif');`.

### UI-053

**Modal-modal SellerDashboard didefinisikan di dalam render, ditambal dengan backup localStorage**

- **Severity:** Sedang · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:426`
- **Verifikasi:** terkonfirmasi — PreviewImage (L298), ProductModal (L426, React.memo plus a custom comparator at L997), StoreModal (L1000), CategoryModal (L1309) and CategoryManagementModal (L1348) are all declared inside the SellerDashboard function body. Each parent render creates a new component type and remounts them. The localStorage 'productFormBackup' workaround (L445-452, L484) can restore stale form data. The file is 2040 lines.

**Bukti:**

```
const ProductModal = React.memo(({ show, onClose, onSave, product, tokoId, onCategoryAdded, newCategoryId }) => {
...
const backup = localStorage.getItem('productFormBackup');
```

**Dampak:** PreviewImage (L298), ProductModal (L426), StoreModal (L1000), CategoryModal (L1309), dan CategoryManagementModal (L1348) dibuat ulang tiap render induk, sehingga state form dan fokus input hilang. Penambalnya (backup localStorage L445-452 dan comparator memo L997) rapuh dan bisa memulihkan data form lama ke produk lain. File ini 2040 baris dan sulit dirawat.

**Saran perbaikan:** Pindahkan ke file sendiri (`components/seller/ProductModal.jsx`, `StoreModal.jsx`, `CategoryModals.jsx`, `ProductsTable.jsx`), kirim data lewat props atau store, lalu hapus mekanisme `productFormBackup`.

### UI-054

**Komponen Wishlist didefinisikan di dalam render sehingga gambar berkedip**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/WishlistPage.jsx:184`
- **Verifikasi:** terkonfirmasi — Notification (L157), ProductImage (L184, React.memo) and WishlistItemCard (L247) are defined inside WishlistPage. Every state change (select, remove) creates new component identities, so cards remount and ProductImage's imageLoading state resets, which causes flicker. The memo is ineffective.

**Bukti:**

```
const ProductImage = React.memo(({ item }) => {
...
const WishlistItemCard = ({ item, isSelected }) => {
```

**Dampak:** `React.memo` tidak berguna karena komponen dibuat ulang setiap render. Setiap pilih/hapus item memicu remount semua kartu, spinner gambar muncul lagi (flicker), dan Notification (L157) ikut remount.

**Saran perbaikan:** Pindahkan `ProductImage`, `WishlistItemCard`, dan `Notification` ke luar fungsi `WishlistPage` (top-level module atau file terpisah).

### UI-055

**Toggle tampilan list di Wishlist tidak berpengaruh**

- **Severity:** Sedang · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/WishlistPage.jsx:582`
- **Verifikasi:** terkonfirmasi — viewMode only changes the toggle button styles (L559-569). The items container at L582 is always the grid. The header row is `flex items-center justify-between` with a text-4xl h1, a count badge and two large px-6 buttons, and no wrap. The 'Checkout Semua' button also has no onClick.

**Bukti:**

```
<div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6">
```

**Dampak:** Tombol grid/list (L555-576) mengubah `viewMode`, tetapi markup selalu grid. Kontrol yang tidak berfungsi menurunkan kepercayaan. Header dengan dua tombol besar (L422-455) juga meluber di mobile.

**Saran perbaikan:** Gunakan `className={viewMode==='grid' ? 'grid …' : 'flex flex-col gap-4'}` dengan varian kartu baris, atau hapus toggle. Header sebaiknya `flex flex-col sm:flex-row gap-3`.

### UI-056

**Password pengguna dicetak ke console saat registrasi**

- **Severity:** Sedang · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:88`
- **Verifikasi:** terkonfirmasi — UserRegisterPage L88 logs formData including the plaintext password, and EditProfile L115 logs formData with currentPassword and newPassword. Some cited examples are wrong: ForgetPasswordPage L108 logs only the email, and SellerRegistrationModal formData holds store info with no password. vite.config has no console-drop setting.

**Bukti:**

```
console.log("Sending data to server:", formData);
```

**Dampak:** Password plaintext terlihat di DevTools (berbahaya di perangkat bersama dan bocor ke tool perekam sesi). Hal serupa ada di ForgetPasswordPage L108, EditProfile L115, dan SellerRegistrationModal L31. Banyak console.log lain di ProductCard (L33-40, di dalam render), TokoPage, SellerDashboard, dan ChatInput.

**Saran perbaikan:** Hapus log data form. Tambahkan `esbuild: { drop: ['console','debugger'] }` untuk build produksi di vite.config, atau gunakan helper `debug()` yang hanya aktif saat `import.meta.env.DEV`.

### UI-057

**Palet warna merek tidak konsisten antar halaman**

- **Severity:** Sedang · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/HomePage.jsx:222`
- **Verifikasi:** terkonfirmasi — Navbar, footer and login use #E64646. HomePage uses indigo CTAs (L222) and purple/indigo category gradients. PaymentPage, AddressSelectionModal and ChatButton are blue-dominant, TokoPage green-dominant, and OrderHistoryPage mostly slate/sky. Color-class counts per file confirm the inconsistency.

**Bukti:**

```
className="px-6 py-3 bg-indigo-600 text-white rounded-xl hover:bg-indigo-700 transition-colors font-semibold shadow-md"
```

**Dampak:** Navbar, footer, dan login memakai merah #E64646, tetapi warna di halaman lain berbeda:
- HomePage dan kategori: indigo/ungu.
- ProductDetail, Payment, AddressSelectionModal, ChatButton: biru.
- TokoPage: hijau.
- OrderHistory: slate/sky.
- SellerDashboard: campuran biru/hijau/ungu/oranye.
Identitas merek jadi lemah dan CTA utama tidak bisa dikenali secara konsisten.

**Saran perbaikan:** Definisikan token di App.css (Tailwind v4): `@theme { --color-brand-500:#E64646; --color-brand-600:#d43c3c; --font-sans:'Inter',sans-serif; }`, lalu ganti `bg-indigo-600`/`bg-blue-600`/`bg-green-600` pada CTA dengan `bg-brand-500`. Buat komponen `<Button variant="primary">`.

### UI-020

**Bahasa dokumen dideklarasikan Inggris padahal konten Indonesia**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/index.html:2`
- **Verifikasi:** terkonfirmasi — index.html L2 memakai `<html lang="en">` dengan `<title>NusaCart</title>` statis dan tanpa meta description. Perbaikannya sepele, jadi severity diturunkan ke low.

**Bukti:**

```
<html lang="en">
```

**Dampak:** Screen reader membaca teks Indonesia dengan pelafalan Inggris, dan mesin pencari/terjemahan salah mendeteksi bahasa. Selain itu tidak ada meta description dan `<title>NusaCart</title>` bersifat statis.

**Saran perbaikan:** Ubah menjadi `<html lang="id">`. Tambahkan juga `<meta name="description" content="NusaCart – marketplace …">`.

### UI-021

**Identifier liar `git` di callback onSuccess ReviewSection**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/ReviewSection.jsx:284`
- **Verifikasi:** terkonfirmasi — ReviewSection L284 berisi `}git` setelah blok try/catch di dalam onSuccess async, sehingga melempar ReferenceError setiap kali submit berhasil. Namun semua update state sudah berjalan sebelumnya, dan ReviewForm L67-68 memanggil onSuccess tanpa await. Dampaknya hanya unhandled rejection di console, tidak ada langkah pemanggil yang batal.

**Bukti:**

```
setRefreshing(false);
                     }git 
                   }}
```

**Dampak:** Setelah ulasan dikirim, ekspresi `git` dievaluasi dan melempar ReferenceError (git is not defined) di dalam onSuccess async. Hasilnya unhandled promise rejection dan langkah lanjutan pemanggil berisiko tidak berjalan.

**Saran perbaikan:** Hapus `git` sehingga menjadi `}` saja. Pertimbangkan juga aturan ESLint `no-undef` di CI agar typo seperti ini tertangkap.

### UI-023

**@keyframes slideDown global dari halaman auth menimpa animasi menu mobile**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:11`
- **Verifikasi:** terkonfirmasi — UserRegisterPage, ForgetPasswordPage, dan VerifyRegistrationPage menyisipkan `@keyframes slideDown` (translate(-50%, ...)) ke head saat modul dievaluasi (diimpor eager di routes.jsx). Karena ditambahkan setelah navbar.css, versi ini menimpa keyframe .mobile-menu. Glitch-nya hanya 300ms. ReportChat menyisipkan fadeIn/slideInUp, bukan slideDown.

**Bukti:**

```
@keyframes slideDown {
    from {
      transform: translate(-50%, -100%);
```

**Dampak:** Halaman ini (juga ForgetPasswordPage L11-34, VerifyRegistrationPage L11-34, ReportChat L6-37) menyisipkan `<style>` ke `document.head` saat modul di-load. Karena routes.jsx mengimpornya secara eager, hal ini terjadi sejak aplikasi start. Akibatnya `.mobile-menu { animation: slideDown }` di navbar.css (L164/L236, translateY) tertimpa versi `translate(-50%, …)`, dan menu mobile bergeser 50% ke kiri saat animasi.

**Saran perbaikan:** Hapus injeksi style manual. Definisikan animasi dengan nama unik di CSS (mis. `@keyframes toastSlideDown`) atau lewat `@theme { --animate-toast-in: … }` di Tailwind v4. Lebih baik lagi, ganti toast buatan sendiri dengan react-hot-toast.

### UI-024

**Menu mobile memakai top tetap 88px sehingga menumpuk navbar di tablet**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/components/navbar.css:162`
- **Verifikasi:** terkonfirmasi — navbar.css memakai `top: 88px` (32+56 di mobile), tetapi pada 768-1023px top-bar 48px ditambah main-nav sekitar 72px sama dengan 120px. .mobile-menu baru disembunyikan mulai 1024px, sehingga menu menutupi sekitar 32px bagian bawah navbar.

**Bukti:**

```
.mobile-menu {
  ...
  position: fixed;
  width: 100%;
  top: 88px;
```

**Dampak:** Pada lebar 768–1023px, top-bar 48px ditambah main-nav sekitar 72px (lihat komentar L258), sementara menu hanya disembunyikan mulai 1024px. Menu muncul di 88px dan menutupi sebagian navbar.

**Saran perbaikan:** Posisikan menu relatif terhadap header (`position:absolute; top:100%` di dalam container navbar yang `position:fixed`), atau tambahkan `@media (min-width:768px){ .mobile-menu{ top:120px; } }`.

### UI-027

**ErrorPage selalu menampilkan "404" untuk semua error dan tanpa navbar**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/ErrorPage.jsx:10`
- **Verifikasi:** terkonfirmasi — Benar bahwa ErrorPage selalu menampilkan '404', tidak memakai useRouteError, dan hanya dipasang sebagai errorElement di route '/' (L50), sehingga tampil tanpa navbar dan footer. Namun klaim 'tidak punya jalan kembali' salah: ErrorPage sudah punya `<Link to="/">Kembali ke Beranda</Link>`.

**Bukti:**

```
<h1 className="text-2xl md:text-4xl font-bold text-gray-800 text-center pb-[16px]">404 <br /> Halaman Tidak Ditemukan</h1>
```

**Dampak:** Error runtime (misalnya crash komponen) juga dilaporkan sebagai "Halaman Tidak Ditemukan", yang menyesatkan. errorElement hanya ada di route "/" (routes.jsx L50), jadi halaman ini dirender tanpa navbar/footer dan pengguna tidak punya jalan kembali. `h-full` juga tidak memusatkan konten secara vertikal. Route /login, /register, /verify-registration, dan /forgot tidak punya errorElement.

**Saran perbaikan:** Gunakan `const err = useRouteError(); const is404 = isRouteErrorResponse(err) && err.status === 404;` dan tampilkan pesan yang sesuai. Tambahkan tombol `<Link to="/">Kembali ke Beranda</Link>`, gunakan `min-h-screen`, dan pasang route `{ path: '*', element: <NotFound/> }` di dalam children Layout.

### UI-028

**Menu "Keranjang Saya" di profil merender EditProfile**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/pages/profile.jsx:113`
- **Verifikasi:** terkonfirmasi — menuItems.slice(0,3) memuat 'cart', dan klik memanggil setActiveMenu('cart'). renderContent jatuh ke default `<EditProfile />` sementara breadcrumb menampilkan 'Keranjang Saya'. PlaceholderContent tidak pernah dipakai.

**Bukti:**

```
{menuItems.slice(0, 3).map((item) => (
...
default:
                return <EditProfile />;
```

**Dampak:** Item ketiga ('cart') memanggil `setActiveMenu`, sehingga breadcrumb menjadi "Keranjang Saya" padahal kontennya form Edit Profil. Ini membingungkan pengguna.

**Saran perbaikan:** Untuk item yang berpindah halaman, gunakan navigasi: `onClick={() => item.id === 'cart' ? navigate('/cart') : setActiveMenu(item.id)}`, atau tambahkan `case 'cart': return <Navigate to="/cart" />`. Hapus juga cabang mati `item.id === 'payment'` (L117) dan `PlaceholderContent` yang tidak dipakai (L8).

### UI-029

**Tombol "Cancel" di EditProfile tidak melakukan apa-apa**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/EditProfile.jsx:340`
- **Verifikasi:** terkonfirmasi — EditProfile menerima `onClose`, tetapi profile.jsx L83 dan L87 merendernya tanpa prop, sehingga `onClick={onClose}` (L340) bernilai undefined dan tidak melakukan apa-apa. Label 'Cancel', 'Save Changes', dan 'Password Changes' masih berbahasa Inggris.

**Bukti:**

```
<button
            type="button"
            onClick={onClose}
```

**Dampak:** profile.jsx merender `<EditProfile />` tanpa prop `onClose`, sehingga klik Cancel tidak mereset perubahan maupun menutup apa pun. Label "Cancel", "Save Changes", dan "Password Changes" juga masih berbahasa Inggris (L307-351).

**Saran perbaikan:** Ubah Cancel menjadi reset form: `onClick={() => setFormData(initialFromUser(user))}` dengan label "Batal". Terjemahkan juga label lain: "Simpan Perubahan", "Ubah Kata Sandi", "Kata Sandi Saat Ini".

### UI-039

**Riwayat pesanan menampilkan enum mentah dan tidak ada CTA bayar/batal**

- **Severity:** Rendah (awal: Sedang) · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:176`
- **Verifikasi:** terkonfirmasi — Raw enums (`{order.orderStatus}`, `Pembayaran: {order.paymentStatus}`) and an index-based 'Pesanan #N' title are accurate, though L172 also shows 'ID: {order.id}'. The 'Bayar Sekarang' CTA concern is largely moot: OrderService.placeOrder sets paymentStatus='PAID' at creation, so unpaid orders do not occur in the normal flow. Severity lowered.

**Bukti:**

```
{order.orderStatus}</span>
...Pembayaran: {order.paymentStatus}</span>
```

**Dampak:** Pengguna melihat teks mentah seperti "PENDING"/"UNPAID", dan pesanan yang belum dibayar tidak punya tombol "Bayar Sekarang" ke /payment/:orderId. Jika PaymentPage di-refresh, state hilang (L39-41), jadi tidak ada cara melanjutkan pembayaran. Judul "Pesanan #N" berbasis indeks (L171), bukan nomor pesanan.

**Saran perbaikan:** Buat map label: `const STATUS_LABEL = { PENDING:'Menunggu Pembayaran', PAID:'Dibayar', SHIPPED:'Dikirim', … }`. Tambahkan `{order.paymentStatus==='PENDING' && <Link to={`/payment/${order.id}`}>Bayar Sekarang</Link>}`, buat PaymentPage memuat order dari API berdasarkan `orderId`, dan tampilkan `order.id` atau nomor invoice.

### UI-042

**Pesan error produk menampilkan penyebab teknis ke pembeli**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/ProductsPage.jsx:251`
- **Verifikasi:** terkonfirmasi — The error state (L249-254) lists 'Server backend tidak berjalan' and 'Database tidak tersedia' to shoppers. Details are partly misdescribed: 'Refresh Data' calls applyFilters(0), not window.location.href (that is the Beranda buttons at L131/L287), and a 'Coba Lagi' button calling applyFilters(0) already exists.

**Bukti:**

```
<li>Server backend tidak berjalan</li>
...
<li>Database tidak tersedia</li>
```

**Dampak:** Bahasa developer membingungkan pembeli dan menurunkan kepercayaan. Tombol "Refresh Data" juga berbahasa Inggris dan memakai `window.location.href` (L131, L287).

**Saran perbaikan:** Ganti dengan pesan ramah, mis. "Gagal memuat produk. Periksa koneksi lalu coba lagi.", dengan tombol "Coba Lagi" yang memanggil ulang `fetchProducts()` tanpa reload penuh.

### UI-058

**Format Rupiah tidak konsisten (Rp1.000 / Rp 1.000 / Rp. 1.000)**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/CheckoutPage.jsx:402`
- **Verifikasi:** terkonfirmasi — Three formats exist: ProductCard `Rp{...}` (L154), CartPage `Rp {...}`, and CheckoutPage `Rp. {subtotal...}` (L402). ChatInput and AttachmentCard use Intl currency format. A shared formatter is a sensible fix.

**Bukti:**

```
<span>Rp. {subtotal.toLocaleString('id-ID')}</span>
```

**Dampak:** ProductCard menulis `Rp{...}` (L154), CartPage `Rp {...}` (L239), dan Checkout `Rp. ` dengan diskon yang bisa berdesimal. Tampilan harga terlihat tidak rapi.

**Saran perbaikan:** Buat `export const formatRupiah = n => new Intl.NumberFormat('id-ID',{style:'currency',currency:'IDR',maximumFractionDigits:0}).format(n ?? 0);` lalu gunakan di semua tempat.

### UI-059

**Tombol "Kembali ke Beranda" di empty state Beranda menuju halaman yang sama**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/HomePage.jsx:221`
- **Verifikasi:** terkonfirmasi — The HomePage empty state's 'Kembali ke Beranda' calls navigate('/') while already on '/', so it does nothing. The retry buttons use window.location.reload(). The comment says 'first 8 products' but the code calls fetchProducts(0, 4).

**Bukti:**

```
onClick={() => navigate('/')}
```

**Dampak:** Di halaman beranda, tombol ini tidak melakukan apa-apa. Retry error di L200 memakai `window.location.reload()`, dan komentar "first 8" tidak cocok dengan `fetchProducts(0, 4)` (L34).

**Saran perbaikan:** Ganti CTA menjadi "Lihat Semua Produk" (`navigate('/products')`) atau "Coba Lagi" yang memanggil `fetchProducts()`.

### UI-060

**Gambar hero duplikat dan tanpa lazy loading**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/HomePage.jsx:29`
- **Verifikasi:** terkonfirmasi — heroImages[0] and heroImages[3] are the same Unsplash URL (L26/L29), and all four are external. grep finds only 3 `loading="lazy"` among 53 <img> tags, and the ProductCard <img> (~L85) has none.

**Bukti:**

```
'https://images.unsplash.com/photo-1506744038136-46273834b3fb?auto=format&fit=crop&w=400&q=80',
```

**Dampak:** Gambar ke-1 dan ke-4 identik (L26, L29) dan semuanya diambil dari Unsplash eksternal. Di seluruh aplikasi hanya 3 dari 53 `<img>` yang memakai `loading="lazy"` (ProductCard L85 juga tidak), sehingga halaman daftar produk memuat semua gambar sekaligus.

**Saran perbaikan:** Gunakan aset lokal yang dioptimalkan dan tidak duplikat. Tambahkan `loading="lazy" decoding="async"` serta `width`/`height` atau `aspect-ratio` pada `<img>` produk.

### UI-061

**Input OTP lupa password memakai type=number (maxLength diabaikan)**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/ForgetPasswordPage.jsx:286`
- **Verifikasi:** terkonfirmasi — L286 is type="number" with maxLength={6} (ignored), and the value is sent through parseInt (L152). Step 1 asks for the new password before the OTP, and step 2 has no resend button. Corrections: the backend OTP is always 1000-9999 (UserService L298), so lost leading zeros never happen in practice and the "1234" placeholder matches the 4-digit verify page. The suggested maxLength should be 4, not 6.

**Bukti:**

```
type="number"
...
placeholder="1234"
```

**Dampak:** `maxLength` tidak berlaku untuk type=number, nol di depan hilang, dan muncul spinner/scroll yang mengubah nilai. Placeholder 4 digit juga tidak konsisten dengan halaman verifikasi. Selain itu password baru diminta sebelum OTP diverifikasi (L240-266) dan langkah 2 tidak punya tombol kirim ulang.

**Saran perbaikan:** Gunakan `type="text" inputMode="numeric" pattern="[0-9]*" autoComplete="one-time-code" maxLength={6}`, terapkan juga di VerifyRegistrationPage (L347-357). Urutkan langkahnya menjadi verifikasi OTP lalu password baru, dan tambahkan "Kirim ulang kode".

### UI-062

**Modal registrasi penjual dan alamat tidak ramah layar kecil**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/components/SellerRegistrationModal.jsx:67`
- **Verifikasi:** terkonfirmasi — The SellerRegistrationModal overlay has no padding, its inputs rely only on placeholders, and it calls alert at L37 and window.location.reload() at L50. AddressModal does have p-4 on the overlay but no max-h or overflow on the panel, and its inputs are also placeholder-only.

**Bukti:**

```
<div className="fixed inset-0 backdrop-blur-sm bg-black/50 flex items-center justify-center z-50">
            <div className="bg-white p-8 rounded-2xl shadow-lg w-full max-w-md">
```

**Dampak:** Tanpa padding overlay, modal menempel ke tepi layar ponsel. AddressModal (L44-45) tidak punya `max-h`/scroll sehingga tombol simpan bisa keluar layar saat keyboard terbuka. Input hanya mengandalkan placeholder. Setelah sukses, SellerRegistrationModal memakai alert lalu `window.location.reload()` (L37, L50).

**Saran perbaikan:** Overlay: `p-4`. Panel: `max-h-[90dvh] overflow-y-auto p-6 sm:p-8`. Setelah sukses, perbarui store (`refreshUser()`) dan `navigate('/seller')` tanpa reload.

### UI-063

**Area unggah foto berupa div yang bisa diklik**

- **Severity:** Rendah · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/components/ImageUpload.jsx:124`
- **Verifikasi:** terkonfirmasi — The upload trigger is a clickable div with no role or tabIndex, and the file input is className="hidden", so keyboard users cannot reach it. alt="Current" is confirmed. The component is used for the profile photo (EditProfile) and the store logo (SellerDashboard L1158).

**Bukti:**

```
<div 
        className={`${currentSize.width} bg-white rounded-full cursor-pointer ...`}
        onClick={handleImageClick}
      >
```

**Dampak:** Pengguna keyboard tidak bisa mengganti foto profil atau logo toko, dan `alt="Current"` (L131) tidak deskriptif.

**Saran perbaikan:** Gunakan `<button type="button" onClick={handleImageClick} aria-label={label} disabled={isLoading}>` dan `alt={label || 'Foto profil'}`.

### UI-064

**Fitur setengah jadi di dashboard penjual**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1971`
- **Verifikasi:** terkonfirmasi — The 'Customers' sidebar label (L183) and the 'Akan datang' placeholders (L1931-1951) are there. The FAQ mentions a floating plus button, but no fixed FAB exists (the only fixed elements are modal overlays). The 'drag & drop' text at L874 has no onDrop/onDragOver handlers, the Live Chat button has no handler, and there is no orders menu for sellers.

**Bukti:**

```
<button className="font-semibold text-blue-600 hover:underline">Mulai Chat (Segera Hadir)</button>
```

**Dampak:** Menu "Customers" (L183, berbahasa Inggris) hanya berisi "Akan datang" (L1931-1951), FAQ menyebut tombol plus (+) melayang yang tidak ada (L1962), teks "drag & drop" (L874) tidak punya handler drop, dan tidak ada menu pengelolaan pesanan untuk penjual.

**Saran perbaikan:** Sembunyikan menu yang belum siap atau beri badge "Segera" dengan `disabled`. Perbaiki teks FAQ, tambahkan `onDragOver/onDrop` di area upload atau hapus kata "drag & drop", dan prioritaskan menu "Pesanan" untuk penjual.

### UI-065

**Pencarian produk penjual tanpa debounce**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/SellerDashboard.jsx:1488`
- **Verifikasi:** terkonfirmasi — searchTerm is in the effect deps (L111) and every keystroke calls fetchStoreAndProducts. That fires 3 requests per keystroke (my-stores, products, categories) with no cancellation. Extra: the search uses the global /api/products/search?name=, so results are not limited to the seller's own store.

**Bukti:**

```
onChange={(e) => setSearchTerm(e.target.value)}
```

**Dampak:** `searchTerm` ada di dependency effect fetch (L111), sehingga setiap ketikan memicu request. Hasil bisa datang tidak berurutan dan tabel berkedip.

**Saran perbaikan:** Gunakan nilai ter-debounce: `const debounced = useDebounce(searchTerm, 400);` lalu jadikan dependency effect, atau batalkan request lama dengan AbortController.

### UI-067

**Tombol Info dan Blokir di chat hanyalah placeholder**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/ChatPage.jsx:258`
- **Verifikasi:** terkonfirmasi — handleBlockUser only logs to the console, and the Info button (L387-389) has no onClick. /chat is not route-protected, so guests do reach the English 'Please Login' screen, which has no login link. The X, ArrowLeft and MoreVertical icon buttons have no aria-label.

**Bukti:**

```
const handleBlockUser = () => {
        // Handle block user logic
        console.log('Block user:', currentConversation?.storeName);
```

**Dampak:** "Blokir Pengguna" tidak melakukan apa-apa dan tombol Info (L387-389) tidak punya onClick. Saat belum login hanya tampil "Please Login…" dalam bahasa Inggris tanpa tautan login (L274-282). Tombol ikon (L292-297, L348-353, L390-395) juga tanpa `aria-label`.

**Saran perbaikan:** Sembunyikan aksi yang belum ada. Untuk tamu tampilkan "Silakan masuk untuk menggunakan chat" dengan `<Link to="/login">Masuk</Link>`, dan tambahkan `aria-label` pada tombol ikon.

### UI-068

**Daftar promo mengurutkan promo kedaluwarsa paling atas**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/PromoListPage.jsx:84`
- **Verifikasi:** terkonfirmasi — The backend getAllPromotions uses repo.findAll(), so expired promos are included, and the ascending sort by validUntil puts them first. The 6-column table relies on overflow-x-auto. handleCopy has no try/catch and no aria-live feedback.

**Bukti:**

```
const sortedPromos = [...(res.data.data || [])].sort((a, b) => {
          const dateA = new Date(a.validUntil).getTime();
```

**Dampak:** Promo yang sudah habis tampil pertama, sementara tabel 6 kolom (L191-206) harus di-scroll horizontal di mobile. Tombol salin tidak punya umpan balik `aria-live` maupun penanganan error clipboard (L99-103).

**Saran perbaikan:** Pisahkan aktif dan kedaluwarsa: `promos.filter(p => new Date(p.validUntil) >= now)` lebih dulu. Di mobile tampilkan sebagai kartu (`md:table`), dan tambahkan `<span aria-live="polite">Kode disalin</span>` beserta try/catch untuk `navigator.clipboard`.

### UI-069

**Paginasi daftar produk meluber di mobile**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/ProductsPage.jsx:319`
- **Verifikasi:** terkonfirmasi — Partly misdescribed: generatePaginationNumbers already windows the page numbers (delta=2 with ellipses), so not all pages are shown. The pagination row is still `flex items-center gap-1` with no wrap, plus the text buttons '← Sebelumnya' and 'Selanjutnya →'. That is roughly 440-630px against about 358px available at 390px, so it overflows. The grid is grid-cols-1 on mobile while Home and Category use grid-cols-2.

**Bukti:**

```
<div className="flex items-center gap-1">
```

**Dampak:** Tombol prev/next dan semua nomor halaman ada dalam satu baris tanpa wrap (L319-353), sehingga melebar di 390px. Grid juga `grid-cols-1` di mobile (L296), padahal Home/Category memakai 2 kolom.

**Saran perbaikan:** Batasi nomor halaman yang tampil (window ±1 dengan elipsis), tambahkan `flex-wrap justify-center`, dan gunakan `grid-cols-2` di mobile agar konsisten.

### UI-070

**URL backend `localhost:6060` di-hardcode di banyak komponen**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/SearchPage.jsx:107`
- **Verifikasi:** terkonfirmasi — There are 31 occurrences in .jsx files plus main.jsx `axios.defaults.baseURL = "http://localhost:6060"`, services/api.js and stores. The navbar hardcodes it at L31-33, and SearchPage L107 uses a raw fetch that silently falls back to client-side filtering on error.

**Bukti:**

```
const response = await fetch(`http://localhost:6060/api/products?${queryParams}`, {
```

**Dampak:** Ada 31 kemunculan di JSX (navbar L31-33, ImageUpload L130, SearchPage, dll.) dan main.jsx juga hardcode baseURL. Gambar dan API akan rusak di lingkungan staging/produksi. SearchPage juga diam-diam beralih ke filter client-side jika fetch gagal.

**Saran perbaikan:** Gunakan `import.meta.env.VITE_API_URL` di satu modul `config.js` dan helper `getImageUrl(path)`. SearchPage cukup memakai instance axios dari services/api.js.

### UI-071

**Navigasi desktop memakai <a href> sehingga halaman reload penuh**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/navbar.jsx:49`
- **Verifikasi:** terkonfirmasi — The desktop menu uses plain <a href> (L46, L49-51) with no active state. LoginPage L186/L196 also use <a href>, and CartPage L98/L143 use window.location.href. Worse still, the mobile menu items (L138-140) are href="#" and go nowhere.

**Bukti:**

```
<a href="/" className="menu-item">Beranda</a>
<a href="/contact" className="menu-item">Kontak</a>
```

**Dampak:** Setiap klik memuat ulang seluruh SPA, sehingga state hilang dan terasa lambat. Tidak ada penanda menu aktif. Pola serupa ada di LoginPage (L186, L196) dan di beberapa `window.location.href` (CartPage L98/L143).

**Saran perbaikan:** Gunakan `<NavLink to="/" className={({isActive}) => `menu-item ${isActive ? 'text-[#E64646] font-semibold' : ''}`}>`, dan ganti `window.location.href = '/'` dengan `navigate('/')`.

### UI-072

**Label ikon navbar mobile "Orders" berbahasa Inggris**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/navbar.jsx:156`
- **Verifikasi:** terkonfirmasi — L156 shows 'Orders' while the others are 'Wishlist' and 'Keranjang'. The Chat and Akun items (L164-171) have no icon-container wrapper. Minor: there are 5 mobile items, not 4.

**Bukti:**

```
<span className="icon-label">Orders</span>
```

**Dampak:** Bahasa navigasi tidak konsisten. Item Chat/Akun (L164-171) juga tidak dibungkus `icon-container` sehingga perataannya berbeda.

**Saran perbaikan:** Ubah menjadi "Pesanan", dan samakan struktur keempat item ikon mobile.

### UI-073

**Rating bintang tampilan dibuat dari 5 tombol**

- **Severity:** Rendah · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/components/StarRating.jsx:49`
- **Verifikasi:** terkonfirmasi — Read-only mode still renders 5 <button disabled aria-label="n star(s)">, so screen readers hear 5 unavailable buttons and never the actual rating. isFilled = starValue <= rating means there are no partial stars, and ReviewSection passes Math.round(averageRating). There is no radiogroup semantics in interactive mode.

**Bukti:**

```
<button
              key={index}
              type={interactive ? 'button' : undefined}
```

**Dampak:** Dalam mode baca, screen reader mengumumkan 5 tombol "n star" tanpa nilai rating sebenarnya. Tidak ada bintang parsial, sehingga 4,5 tampil sebagai 5 atau 4 (ReviewSection memakai `Math.round`). Mode interaktif juga tidak memakai semantik radiogroup.

**Saran perbaikan:** Untuk mode baca, gunakan `<div role="img" aria-label={`Rating ${rating.toFixed(1)} dari 5`}>` dengan ikon `aria-hidden`. Untuk mode input, gunakan `role="radiogroup"` dengan `<input type="radio">` yang tersembunyi secara visual.

### UI-074

**Setiap kartu produk mengambil ulasannya sendiri (N+1)**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/components/ProductRating.jsx:23`
- **Verifikasi:** terkonfirmasi — Each ProductCard renders a ProductRating that calls fetchReviewsByProduct(productId) after a 50ms timeout. That timeout does not batch anything; the store only dedupes repeated IDs, so N products still mean N requests. The backend product DTOs have no averageRating or reviewCount.

**Bukti:**

```
if (productId && !isProductReviewsLoaded(productId)) {
      // Add small delay to batch multiple requests
      const timer = setTimeout(() => {
```

**Dampak:** Grid berisi 20 produk memicu 20 request ulasan, sehingga render rating lambat dan bergeser saat data datang.

**Saran perbaikan:** Minta backend menyertakan `averageRating` dan `reviewCount` di DTO produk, lalu render langsung tanpa fetch.

### UI-075

**Banyak komponen duplikat dan mati**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/CategoriesListPage.jsx:4`
- **Verifikasi:** terkonfirmasi — generalCategories is redefined in CategoriesListPage, CategoryPage, ProductsPage, SearchPage and HomePage (8 entries only); the evidence's identifier is slightly off. PromoCodeInput and ProductReviews are never imported, DemoPage is not routed, and CartManager, WishlistManager, ProductCreator, ProductManager and OrderManager are imported only by DemoPage.

**Bukti:**

```
const categories = [
```

**Dampak:** Daftar kategori ditulis ulang di CategoriesListPage (L4-17), CategoryPage (L6-19), ProductsPage (L25-38), SearchPage (L33-46), dan HomePage (hanya 8 kategori). Komponen PromoCodeInput dan ProductReviews tidak dipakai, DemoPage tidak di-route, dan CartManager, WishlistManager, ProductCreator, ProductManager, serta OrderManager hanya dipakai DemoPage. Akibatnya teks dan perilaku mudah tidak sinkron.

**Saran perbaikan:** Buat `src/constants/categories.js` dan impor di semua halaman. Hapus komponen yang hanya dipakai DemoPage dan komponen mati, lalu konsolidasikan ulasan menjadi ReviewSection + ReviewForm + StarRating.

### UI-076

**Lompatan anchor di Syarat & Privasi tertutup navbar fixed**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/Terms.jsx:168`
- **Verifikasi:** terkonfirmasi — .navbar-container is position:fixed (navbar.css). The anchor targets in Terms L181 and Privacy L215 are divs with id and no scroll-margin, and there is no scroll-mt or scroll-margin anywhere in src.

**Bukti:**

```
href={`#${section.id}`}
```

**Dampak:** Tidak ada `scroll-margin` di mana pun (grep scroll-mt: 0), sehingga judul bagian yang dituju berada di bawah navbar. Hal yang sama terjadi di Privacy.jsx L202.

**Saran perbaikan:** Tambahkan `className="scroll-mt-32"` pada setiap `<section id=…>`, atau aturan global `[id]{scroll-margin-top:var(--header-h)}`, dan gunakan `scroll-behavior:smooth`.

### UI-077

**Accordion FAQ tanpa aria-expanded/aria-controls**

- **Severity:** Rendah · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/pages/FAQ.jsx:156`
- **Verifikasi:** terkonfirmasi — The FAQ toggle button has no aria-expanded or aria-controls, the answer panel has no id, and the ▲/▼ glyph span is not aria-hidden. The button also wraps an <h3>, which is invalid content for a button.

**Bukti:**

```
<button
    onClick={() => toggleFAQ(globalIndex)}
```

**Dampak:** Screen reader tidak tahu apakah jawaban sedang terbuka, dan glyph ▲/▼ (L166) ikut dibacakan.

**Saran perbaikan:** Tambahkan `aria-expanded={isOpen} aria-controls={`faq-${globalIndex}`}`, beri `id` pada panel jawaban, dan `<span aria-hidden="true">`. Atau gunakan `<details><summary>`.

### UI-078

**Kontras teks footer rendah dan tautan sosial tanpa label**

- **Severity:** Rendah · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/components/footer.jsx:160`
- **Verifikasi:** terkonfirmasi — The current state is accurate: white/40 and white/60 text on the red gradient is about 1.8:1. The social links and newsletter submit have no aria-label, the root is a <div>, and navigation uses <button>. The suggestion is insufficient, though: white/80 on #DC3545 is about 3.4:1, and even pure white on #E64646 is about 3.9:1, so the background also needs darkening.

**Bukti:**

```
<p className="text-white/40 text-xs mt-1">Made with ❤️ in Indonesia</p>
```

**Dampak:** Teks putih 40–60% di atas gradien merah tidak memenuhi kontras 4.5:1. Ikon sosial (L139-154) dan submit newsletter (L52) tanpa `aria-label`. Root berupa `<div>`, bukan `<footer>`, dan navigasi memakai `<button>` alih-alih `<Link>`.

**Saran perbaikan:** Gunakan minimal `text-white/80`, tambahkan `aria-label="Instagram NusaCart"` dan seterusnya, ganti root menjadi `<footer>`, dan gunakan `<Link>` untuk tautan.

### UI-079

**Tombol "Toko" di footer tidak punya aksi**

- **Severity:** Rendah · **Jenis:** bug · **Lokasi:** `Frontend/NusaCart/src/components/footer.jsx:66`
- **Verifikasi:** terkonfirmasi — The 'Toko' button at L66-69 has no onClick, unlike its sibling buttons, so it does nothing.

**Bukti:**

```
<button className="flex items-center gap-3 text-white/80 hover:text-white ...">
    <LuShoppingBag className="w-4 h-4 ..." />
    <span>Toko</span>
</button>
```

**Dampak:** Tautan ini mati, sehingga pengguna mengklik tanpa hasil.

**Saran perbaikan:** Arahkan ke halaman yang relevan, mis. `<Link to="/products">Produk</Link>` atau `/seller` untuk "Buka Toko", atau hapus.

### UI-080

**Informasi kontak tidak konsisten antara footer dan halaman Kontak**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/footer.jsx:112`
- **Verifikasi:** terkonfirmasi — The footer shows +62 812 3456 7890, while kontak.jsx shows +62 813-8054-2261 and a personal gmail address. The page claims '24/7' while listing hours of 08:00-22:00 and 09:00-21:00. The WhatsApp card uses the map-pin SVG, and the map placeholder (L319-327) has no click handler or link.

**Bukti:**

```
<span>+62 812 3456 7890</span>
```

**Dampak:** kontak.jsx mencantumkan nomor lain (`+62 813-8054-2261`), menyebut "24/7" (L119) padahal jam operasional 08:00–22:00 (L157-168), dan memakai email gmail pribadi (L55). Kartu WhatsApp memakai ikon pin peta (L61-66), dan placeholder peta "Klik untuk membuka di Google Maps" tidak bisa diklik (L319-327).

**Saran perbaikan:** Simpan kontak di `src/constants/contact.js` (telepon, WA, email domain resmi, jam operasional) dan pakai di footer dan halaman kontak. Gunakan ikon yang sesuai dan tautan `https://maps.google.com/?q=…`.

### UI-081

**Halaman Tentang memakai foto stok untuk nama tim dan klaim yang tidak terverifikasi**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/tentang.jsx:75`
- **Verifikasi:** terkonfirmasi — Named team members use randomuser.me portraits (L13-38). The page contains the 'terdepan di Indonesia' claim and hardcoded 1M+/100K+/500+ stats. The components are lowercase `export default function tentang()` and `kontak()`.

**Bukti:**

```
<span className="text-red-600 font-semibold">1M+ Pengguna</span>
...100K+ Produk...
...500+ Kota
```

**Dampak:** Foto randomuser.me untuk nama anggota tim asli (L13-38) dan klaim "platform e-commerce terdepan" (L66) berisiko dianggap menyesatkan. Nama komponen berhuruf kecil (`kontak`, `tentang`) juga melanggar konvensi React.

**Saran perbaikan:** Gunakan foto asli atau avatar inisial, tampilkan statistik dari API atau hapus, dan ganti nama menjadi `KontakPage`/`TentangPage`.

### UI-082

**Pesan error login hilang otomatis setelah 4 detik dan berkedip**

- **Severity:** Rendah · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/pages/LoginPage.jsx:52`
- **Verifikasi:** terkonfirmasi — The error is cleared by setTimeout after 4000ms (L50-56), and the alerts use animate-pulse. The password field is plain type=password with no toggle, and the logo is an <img onClick> that is not focusable. Note that role="alert" is already present.

**Bukti:**

```
const timer = setTimeout(() => {
				setError("");
			}, 4000);
```

**Dampak:** Pengguna yang membaca lambat atau memakai screen reader bisa melewatkan pesan error. `animate-pulse` pada alert (L131, L149) mengganggu. Tidak ada toggle lihat password, dan logo yang bisa diklik (L111-116) bukan tombol/tautan.

**Saran perbaikan:** Biarkan error tampil sampai input diubah, gunakan `role="alert"` tanpa animasi, tambahkan tombol `aria-label="Tampilkan kata sandi"`, dan bungkus logo dengan `<Link to="/">`.

### UI-083

**Tombol "Lihat Detail" di kartu lampiran chat tidak berfungsi**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/components/AttachmentCard.jsx:53`
- **Verifikasi:** terkonfirmasi — The buttons at L53 and L123 have no onClick. They sit inside `{data && ...}` and ChatPage L476 always passes data={null}, so they never even render. The attachment card therefore offers no way to navigate to the order or product.

**Bukti:**

```
<button className="text-xs text-blue-600 hover:text-blue-800 flex items-center">
```

**Dampak:** Tombol "Lihat Detail"/"Lihat Produk" (L53, L123) tidak punya onClick, dan ChatPage selalu mengirim `data={null}` sehingga detail lampiran tidak pernah tampil.

**Saran perbaikan:** Tambahkan `onClick={() => navigate(`/product/${data.productId}`)}` atau `/orders`, dan kirim data lampiran yang sebenarnya dari pesan.

### UI-084

**Foto makanan dari Unsplash dipakai sebagai fallback gambar produk**

- **Severity:** Rendah · **Jenis:** ui · **Lokasi:** `Frontend/NusaCart/src/pages/TokoPage.jsx:502`
- **Verifikasi:** terkonfirmasi — The same Unsplash food-bowl image (photo-1546069901) is the fallback in TokoPage L502 and L507, cartStore L100 and ChatInput L254.

**Bukti:**

```
: "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?auto=format&fit=crop&w=400&q=80"}
```

**Dampak:** Produk non-makanan tanpa gambar tampil dengan foto salad, yang menyesatkan. Fallback yang sama dipakai di cartStore dan ChatInput L254.

**Saran perbaikan:** Gunakan placeholder netral bersama (lihat UI-046).

### UI-085

**Tautan "Kunjungi Toko" di hasil pencarian hanya muncul saat hover**

- **Severity:** Rendah · **Jenis:** accessibility · **Lokasi:** `Frontend/NusaCart/src/pages/SearchPage.jsx:387`
- **Verifikasi:** terkonfirmasi — The 'Kunjungi Toko →' hint is opacity-0 group-hover:opacity-100 with no focus or mobile variant. It is a hint span inside a clickable button, not a separate link. The back button is icon-only with no label, an empty query just returns from the effect, and the navbar input is local state that is never synced. Minor: the query param is ?name=, not ?q=.

**Bukti:**

```
<div className="mt-3 opacity-0 group-hover:opacity-100 transition-opacity">
```

**Dampak:** Perangkat sentuh dan pengguna keyboard tidak pernah melihat petunjuk ini. Tombol kembali ikon-saja (L197-199) tanpa label, tidak ada state untuk query kosong (L201-203), dan input navbar tidak terisi dengan query aktif.

**Saran perbaikan:** Tampilkan selalu di mobile (`opacity-100 md:opacity-0 md:group-hover:opacity-100 focus-within:opacity-100`), tambahkan `aria-label="Kembali"`, tampilkan pesan "Masukkan kata kunci", dan sinkronkan input navbar dari `?q=`.

### UI-086

**Halaman kategori tanpa paginasi dan tanpa tombol coba lagi**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/CategoryPage.jsx:30`
- **Verifikasi:** terkonfirmasi — fetchProductsWithFilters(0, 20, ...) is called once, and CategoryPage never uses totalPages, so it has no pagination or load-more. The error branch (L71-74) shows only text, with no retry button.

**Bukti:**

```
fetchProductsWithFilters(0, 20, { generalCategory: categoryValue });
```

**Dampak:** Kategori dengan lebih dari 20 produk terpotong diam-diam, dan state error (L71-74) tidak menyediakan aksi "Coba Lagi".

**Saran perbaikan:** Tambahkan paginasi atau "Muat lebih banyak" memakai `totalPages`, beserta tombol `onClick={() => fetchProductsWithFilters(page, 20, …)}` pada error.

### UI-087

**Checkbox "Pilih Semua Produk" tidak terhubung ke teksnya dan item tidak tercentang default**

- **Severity:** Rendah · **Jenis:** ux · **Lokasi:** `Frontend/NusaCart/src/pages/CartPage.jsx:160`
- **Verifikasi:** terkonfirmasi — The select-all checkbox and its text are siblings in a div with no <label>, and the store checkbox is unlabeled too. cartStore maps items with checked:false (L88), so an immediate checkout triggers the alert at L50. The CTA 'Lanjut ke Pembayaran' navigates to /checkout, and the mixed-language SSL text is at L307.

**Bukti:**

```
<input 
    type="checkbox" 
    checked={allSelected} 
    onChange={toggleSelectAll}
```

**Dampak:** Klik pada teks tidak mencentang, dan checkbox toko juga tanpa label. cartStore menyetel `checked: false`, sehingga pengguna yang menekan checkout langsung mendapat alert (L50). Teks "Lanjut ke Pembayaran" sebenarnya menuju checkout, dan ada "Secure checkout dengan enkripsi SSL" yang bercampur bahasa (L304-308).

**Saran perbaikan:** Bungkus dengan `<label className="flex items-center gap-3"><input …/> Pilih Semua Produk</label>`, centang semua item secara default, dan ubah CTA menjadi "Checkout"/"Lanjut ke Checkout".

### UI-088

**Tidak ada design token, font Inter/Poppins tidak pernah dimuat**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/App.css:3`
- **Verifikasi:** terkonfirmasi — App.css only has `.root{font-family:'Inter'}`, and that class is never used (index.html uses id="root"). There is no Google Fonts link or @fontsource for Inter or Poppins, index.css is 0 bytes, and tailwind.config.js has an empty extend.

**Bukti:**

```
.root {
    font-family: 'Inter';
}
```

**Dampak:** Kelas `.root` tidak dipakai, Inter dan Poppins (navbar.css) tidak di-load sehingga jatuh ke font sistem, `tailwind.config.js` `extend: {}` kosong, dan index.css kosong. Tipografi tidak konsisten antar perangkat.

**Saran perbaikan:** Muat font (`@fontsource/inter` atau `<link>` Google Fonts) dan definisikan di App.css: `@theme { --font-sans: 'Inter', system-ui, sans-serif; --color-brand-500: #E64646; }`. Hapus `.root` yang tidak dipakai.

### UI-089

**Langkah registrasi ke-2 tidak pernah tercapai**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/UserRegisterPage.jsx:234`
- **Verifikasi:** terkonfirmasi — setCurrentStep is only called with currentStep-1 (L136), so case 2 (L234) and the currentStep!==2 checks are dead code. There is no phone pattern or JS validation (only a hint text), no terms consent checkbox, and the back button has no aria-label.

**Bukti:**

```
case 2:
				return (
```

**Dampak:** `setCurrentStep(2)` tidak pernah dipanggil (L234-266), jadi ini kode mati. Form registrasi juga tidak punya validasi pola nomor HP (L208-216), indikator kekuatan password, persetujuan syarat, maupun label tombol kembali (L345-350).

**Saran perbaikan:** Hapus cabang mati. Tambahkan `pattern="^(\+62|0)8[0-9]{8,11}$"` dan `inputMode="tel"`, indikator kekuatan password, checkbox "Saya menyetujui Syarat & Kebijakan Privasi", dan `aria-label="Kembali"`.

### UI-090

**Route duplikat /contact dan /kontak, sedangkan /tentang tidak ada**

- **Severity:** Rendah · **Jenis:** tech-debt · **Lokasi:** `Frontend/NusaCart/src/pages/routes.jsx:69`
- **Verifikasi:** terkonfirmasi — /contact and /kontak both render Kontak, and About lives at /about with no /tentang route. There is no '*' route inside the Layout children. Unmatched URLs still fall through to the root errorElement (ErrorPage), but that renders without the navbar and footer.

**Bukti:**

```
path: "/contact",
...
path: "/kontak",
```

**Dampak:** URL tidak konsisten (campuran Inggris/Indonesia) dan duplikat konten buruk untuk SEO. Tidak ada route catch-all `*` di dalam Layout.

**Saran perbaikan:** Pilih satu skema URL (mis. `/kontak`, `/tentang`), arahkan yang lain dengan `<Navigate to="/kontak" replace/>`, dan tambahkan route `*`.

**Catatan auditor UI:**

Cakupan: audit UI/UX/aksesibilitas yang bersifat read-only atas seluruh halaman dan komponen di Frontend/NusaCart/src (beserta navbar.css, App.css, index.html, stores, services/api.js) dan AddressDTO backend untuk memeriksa nama field. Tidak ada file repo yang diubah. Pemeriksaan visual dengan Playwright tidak dijalankan (opsional), jadi tidak ada screenshot dan tidak ada proses yang perlu dihentikan. Semua temuan berasal dari pembacaan kode.

Konfirmasi Tailwind v4: CSS hasil build di dist tidak memuat kelas `.bg-opacity-*`, sedangkan `.bg-black` solid dan `.bg-black/50` tersedia. Ini mendasari UI-004 dan UI-016.

Statistik aksesibilitas global di JSX:
- `aria-label`: 2
- `role="dialog"`: 0
- `aria-modal`: 0
- `aria-expanded`: 0
- `focus-visible`: 0
- `sr-only`: 1
- `htmlFor`: 13 (dari 99 `<label>`)
- `loading="lazy"`: 3 (dari 53 `<img>`)
- `ScrollRestoration`: 0
- `document.title`: 0
- `localhost:6060` yang di-hardcode: 31
- `Toaster`: 0

Rekomendasi prioritas:
1. Perbaiki alur transaksi: pembayaran nyata dan state expired (UI-001, UI-009), anti double-submit di checkout (UI-008), field `utama`/`isUtama` (UI-007), `addToCart` di TokoPage beserta `<Toaster/>` (UI-002, UI-003), dan hapus diskon palsu (UI-006).
2. Lakukan migrasi Tailwind v4: ganti `bg-opacity-*` dengan `bg-black/NN` (UI-004, UI-016).
3. Pindahkan komponen yang didefinisikan di dalam render (ChatPage, WishlistPage, SellerDashboard) ke level modul.
4. Bangun fondasi design system: token `@theme` (brand #E64646, font), komponen bersama `<Modal>` (dialog aksesibel), `<Button>`, `formatRupiah`, `PLACEHOLDER_IMG`, `getImageUrl`, konstanta kategori/kontak/kebijakan ongkir, dan `<Toaster/>` untuk menggantikan alert().
5. Responsif: navigasi mobile untuk SellerDashboard, layout profil, baris keranjang/toko, dan offset sticky terhadap navbar (`--header-h`).
6. Konsistensi bahasa Indonesia (Payment, footer, ulasan, ProductDetail, EditProfile, FAQ) dan `lang="id"`.
7. Bersihkan kode: pecah SellerDashboard (2040 baris) menjadi ProductModal/StoreModal/CategoryModals/ProductsTable, hapus DemoPage beserta manager-nya, PromoCodeInput, ProductReviews, dan NotificationSystem yang mati, serta hapus console.log, terutama yang mencetak password.

Saran fitur UX lanjutan: CTA "Bayar Sekarang" dan "Batalkan" di riwayat pesanan, PaymentPage yang memuat pesanan berdasarkan orderId (tahan refresh), badge jumlah item keranjang di navbar, filter pencarian dan produk yang disinkronkan ke URL, tombol "Beli Sekarang" di detail produk, dan menu manajemen pesanan untuk penjual.

---

## Temuan yang dibantah verifikator

Temuan berikut **tidak** dimasukkan ke rekomendasi karena verifikator membuktikan klaimnya keliru atau tidak berdampak.

- **BE-45** — Handler validasi meng-cast semua error ke FieldError (`backend/src/main/java/com/TryCatch/NusaCart/exception/GlobalExceptionHandler.java:109`)
  - Alasan: Tidak ada constraint level kelas di kode (tidak ada @Constraint/ConstraintValidator/@AssertTrue/@ScriptAssert), jadi ObjectError tidak pernah sampai ke handler; contoh konfirmasi password juga tidak ada. Kalaupun cast gagal, Spring 6 mencatat 'Failure in @ExceptionHandler' lalu DefaultHandlerExceptionResolver mengembalikan 400, bukan 500. Ini hanya hardening laten.
- **FE-21** — Lampiran chat (pesanan/produk) basi saat ganti percakapan, dan ChatInput menimpa store produk global (`Frontend/NusaCart/src/components/ChatInput.jsx:152`)
  - Alasan: ChatInput is rendered inside `const ChatArea = () => (...)`, which is defined inside ChatPage (line 339). Every ChatPage re-render, including the one from a currentConversation change, creates a new ChatArea type and remounts ChatInput, so attachmentData/selectedAttachment reset and nothing stale carries over. The only true part, fetchProductsByTokoId overwriting global productStore.products, is transient because the other pages refetch on mount. The real bug here is the inverse: ChatInput state is wiped on every ChatPage re-render.
- **FE-48** — index.html: favicon menunjuk ke path /src (rusak di build) dan `lang="en"` untuk situs berbahasa Indonesia (`Frontend/NusaCart/index.html:5`)
  - Alasan: The favicon is not broken in the build: Vite rewrites `<link rel=icon href>`, and dist/index.html points to /assets/LogoOnly-BtZNTL30.png, which exists in dist/assets. Only the `<html lang="en">` part is accurate, and on its own it is a minor nit.
- **UI-038** — Checkout menampilkan toko palsu "Nama Toko, Jakarta" (`Frontend/NusaCart/src/pages/CheckoutPage.jsx:28`)
  - Alasan: checkoutItems come only from cartStore.proceedToCheckout. fetchCartItems (cartStore L88-95) always builds `store: {id: item.storeId, name: item.storeName, location: item.storeLocation}`, so the `{id:1,'Nama Toko','Jakarta'}` fallback is effectively dead code. Shipping is a flat `shippingCost = 0`, not per store, so the claimed per-store shipping error does not exist.
- **UI-040** — Detail pesanan crash jika paymentMethod null (`Frontend/NusaCart/src/pages/OrderHistoryPage.jsx:236`)
  - Alasan: OrderEntity.paymentMethod is `@ManyToOne(optional=false)` with `nullable=false`. placeOrder requires a valid active paymentMethodId, and OrderService builds PaymentMethodDTO by dereferencing order.getPaymentMethod(), so the API never returns a null paymentMethod. L236 is also in the order card, not a detail modal.
- **UI-041** — Dropdown arah urutan menampilkan "Ascending" padahal nilai sebenarnya kosong (`Frontend/NusaCart/src/pages/ProductsPage.jsx:13`)
  - Alasan: The select does show 'Ascending' while the value is ''. However, the backend's createPageableWithSort defaults to ASC when sortDirection is null (it is DESC only if equalsIgnoreCase('desc')), so the displayed option matches the effective sort. Picking 'Ascending' changing nothing is harmless. Only the English labels remain, a minor copy issue.
- **UI-066** — Teks paginasi dashboard bisa menampilkan "Halaman 1 dari 0" (`Frontend/NusaCart/src/pages/SellerDashboard.jsx:1741`)
  - Alasan: totalPages starts at 1 in sellerStore (L20) and is set to `prodRes.data.totalPages || 1` (L50), so 0 becomes 1. 'Halaman 1 dari 0' cannot appear; with no products it shows 'Halaman 1 dari 1'.
