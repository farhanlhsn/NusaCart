# NusaCart - Platform E-Commerce Indonesia

![NusaCart Logo](Frontend/NusaCart/src/assets/Logo.png)

## 📋 Deskripsi Proyek

NusaCart adalah platform e-commerce modern yang dirancang khusus untuk pasar Indonesia. Platform ini menyediakan solusi lengkap untuk jual-beli online dengan fitur-fitur canggih seperti chat pembeli-penjual (pembaruan berkala), verifikasi OTP melalui WhatsApp, manajemen toko, dan pembayaran transfer bank manual.

## 🏗️ Arsitektur Sistem

### Backend
- **Framework**: Spring Boot 3.3.10
- **Java Version**: Java 21
- **Database**: MySQL
- **Authentication**: JWT (JSON Web Token) dengan Cookie-based session
- **Security**: Spring Security dengan custom JWT filter
- **Build Tool**: Maven
- **Port**: 6060

### Frontend
- **Framework**: React 18
- **Build Tool**: Vite 6.3.1
- **Styling**: TailwindCSS 4.1.6
- **State Management**: Zustand 5.0.4
- **HTTP Client**: Axios 1.9.0
- **Routing**: React Router DOM 7.6.0
- **Charts**: Chart.js 4.4.9 dengan React-ChartJS-2
- **Icons**: Lucide React, React Icons, Heroicons
- **Notifications**: React Hot Toast

## ✨ Fitur Utama

### 🔐 Sistem Autentikasi & Keamanan
- **Registrasi dengan OTP WhatsApp**: Verifikasi nomor telepon menggunakan WhatsApp API
- **Login/Logout dengan JWT**: Cookie-based authentication untuk keamanan maksimal
- **Forget Password**: Reset password dengan kode OTP melalui WhatsApp
- **Proactive Token Refresh**: Otomatis refresh token sebelum expired
- **Phone Number Normalization**: Normalisasi nomor telepon Indonesia ke format internasional

### 👥 Manajemen Pengguna
- **Multi-Role System**: USER, SELLER, dan ADMIN (ADMIN ditentukan lewat `ADMIN_EMAILS`) dengan permission berbeda
- **Profile Management**: Update profil, foto, nomor telepon dengan validasi
- **Address Management**: CRUD alamat pengiriman dengan alamat utama
- **Seller Registration**: Upgrade akun user menjadi seller dengan toko

### 🛍️ E-Commerce Core
- **Product Management**: CRUD produk dengan multiple images dan kategori
- **Category System**: Kategori umum (enum) dan kategori toko (tanpa hierarki)
- **Shopping Cart**: Add to cart, update quantity, checkout dengan multiple stores
- **Wishlist**: Save produk favorit untuk pembelian nanti
- **Order Management**: Checkout multi-toko, riwayat dan pelacakan pesanan, pembayaran transfer manual
- **Search & Filter**: Pencarian produk dengan filter harga, kategori, stok

### 🏪 Fitur Seller
- **Store Management**: Kelola informasi toko, foto, deskripsi
- **Product Analytics**: Dashboard penjualan dengan Chart.js
- **Order Processing**: Daftar pesanan masuk per toko, konfirmasi pembayaran, kirim, dan batalkan
- **Inventory Management**: Kelola stok produk (stok dikurangi saat checkout dan dikembalikan saat pesanan batal/kedaluwarsa)

### 💬 Sistem Komunikasi
- **Chat dengan pembaruan berkala**: Chat antara buyer dan seller (polling, bukan WebSocket)
- **Chat History**: Riwayat percakapan tersimpan
- **Report System**: Laporkan chat yang tidak pantas
- **WhatsApp Integration**: Hanya untuk pengiriman OTP (belum ada notifikasi status pesanan)

### 💳 Sistem Pembayaran
- **Transfer Bank Manual**: Satu metode pembayaran; rekening tujuan diatur lewat env `PAYMENT_MANUAL_*` (belum ada integrasi payment gateway)
- **Status Pesanan**: PENDING_PAYMENT -> PAID -> PROCESSING -> SHIPPED -> DELIVERED -> COMPLETED (atau CANCELLED), diatur state machine di backend
- **Pembatalan Otomatis**: Pesanan yang belum ditandai "Saya Sudah Bayar" (UNPAID) dibatalkan setelah 24 jam; stok dan kuota promo dikembalikan. Pesanan yang menunggu konfirmasi penjual tidak dibatalkan otomatis
- **Discount System**: Sistem promo dan diskon dengan kode (dikelola ADMIN)

### 📱 User Experience
- **Responsive Design**: Optimal di desktop, tablet, dan mobile
- **Modern UI/UX**: Interface yang clean dan user-friendly
- **Loading States**: Skeleton loading dan progress indicators
- **Error Handling**: Comprehensive error handling dengan user-friendly messages
- **Toast Notifications**: Umpan balik untuk aksi pengguna

## 🚀 Menjalankan secara lokal

### Prasyarat
- Java 21, Maven 3.6+ (atau `./mvnw`), Node.js 22, MySQL 8.0+ (atau Docker)

### Konfigurasi (variabel lingkungan)
Semua rahasia dibaca dari variabel env; tidak ada yang ditulis di `application.properties`.

```bash
cp .env.example .env     # lalu isi nilainya
openssl rand -hex 64     # hasilnya (satu baris, 128 karakter) untuk JWT_SECRET
```

| Variabel | Keterangan |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Koneksi MySQL |
| `JWT_SECRET` | **Wajib**, minimal 64 byte. Aplikasi menolak start bila kosong/pendek |
| `WHATSAPP_API_URL`, `WHATSAPP_API_USERNAME`, `WHATSAPP_API_PASSWORD` | Gateway WhatsApp untuk OTP |
| `ADMIN_EMAILS` | Email ADMIN dipisah koma (bawaan kosong). Baca [Peran admin](#-peran-admin) sebelum mengisi |
| `APP_PORT` | Khusus Docker Compose: port aplikasi di host (bawaan `8080`); boleh dengan alamat, mis. `127.0.0.1:8088` |
| `CORS_ALLOWED_ORIGINS` | Origin publik frontend yang diizinkan (dipisah koma), termasuk saat di balik nginx/reverse proxy. Contoh: `http://localhost:5173,http://localhost:8080` |
| `TZ` | Zona waktu JVM backend; `Asia/Jakarta` (sudah diatur di Docker) |
| `DB_TIME_ZONE` | Zona nilai DATETIME di DB untuk analitik per jam; kosong = zona JVM. Lihat [Cutover zona waktu](#-cutover-zona-waktu) |
| `COOKIE_SECURE` | Set `true` bila disajikan lewat HTTPS |
| `UPLOAD_DIR` | Folder penyimpanan unggahan gambar |
| `PAYMENT_MANUAL_BANK_NAME`, `PAYMENT_MANUAL_ACCOUNT_NUMBER`, `PAYMENT_MANUAL_ACCOUNT_NAME` | Rekening tujuan transfer manual |
| `SWAGGER_ENABLED` | `true` untuk membuka Swagger UI di `/swagger-ui.html` (default `false`) |
| `SPRING_PROFILES_ACTIVE` | `dev` untuk pengembangan lokal: log verbose (`show-sql`, DEBUG) dan OTP WhatsApp **tidak dikirim** melainkan dicatat di log (WARN). Jangan dipakai di produksi |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `native` bila di balik reverse proxy (lihat Deployment) |
| `VITE_CONTACT_EMAIL`, `VITE_CONTACT_WHATSAPP`, `VITE_CONTACT_PHONE_DISPLAY`, `VITE_CONTACT_ADDRESS` | Kontak resmi di frontend (tertanam saat build); kosong = disembunyikan. Detail di [Frontend/NusaCart/README.md](Frontend/NusaCart/README.md) |
| `VITE_SOCIAL_INSTAGRAM`, `VITE_SOCIAL_TWITTER`, `VITE_SOCIAL_FACEBOOK`, `VITE_SOCIAL_YOUTUBE` | Tautan media sosial resmi di footer (URL https lengkap, tertanam saat build); kosong = disembunyikan |

### Dengan Docker Compose
```bash
cp .env.example .env   # isi DB_PASSWORD, JWT_SECRET, dan rekening transfer (wajib; compose gagal bila kosong)
docker compose up --build
```
Aplikasi di `http://localhost:8080`. nginx menyajikan frontend dan meneruskan `/api` dan `/uploads` ke backend (same-origin, dengan `Host` beserta port dan `X-Forwarded-Proto/-Port`), sehingga `VITE_API_BASE_URL` dikosongkan. `CORS_ALLOWED_ORIGINS` tetap harus memuat origin publik itu (`http://localhost:8080`, sudah ada di `.env.example`): backend memeriksa header `Origin` setiap POST/PUT/DELETE dan menolak origin yang tidak terdaftar dengan 403.

**Port 8080 sudah dipakai?** Isi `APP_PORT` di `.env`, mis. `APP_PORT=8088`, atau `APP_PORT=127.0.0.1:8088` bila aplikasi hanya diakses lewat reverse proxy di host yang sama. Sesuaikan juga `CORS_ALLOWED_ORIGINS` (mis. `http://localhost:8088`, atau domain publiknya).

**Mencoba tanpa gateway WhatsApp:** `WHATSAPP_API_URL=http://localhost:...` menunjuk ke dalam container backend sendiri, jadi registrasi gagal mengirim OTP. Untuk uji coba lokal, set `SPRING_PROFILES_ACTIVE=dev` di `.env`: kode OTP tidak dikirim tetapi dicatat di log backend (`docker compose logs backend`, baris WARN `[DEV] WhatsApp tidak dikirim`, nomor disamarkan). Mode ini hanya aktif di profil `dev`; di profil lain flag `app.whatsapp.log-only` diabaikan.

### Tanpa Docker
```bash
# Backend (port 6060); export isi .env lebih dulu (termasuk TZ=Asia/Jakarta): set -a; source .env; set +a
cd backend && ./mvnw spring-boot:run

# Frontend (port 5173)
cd Frontend/NusaCart && npm ci && npm run dev
```
Pengembangan frontend memakai `VITE_API_BASE_URL=http://localhost:6060` dari `.env.development`. Detail di [Frontend/NusaCart/README.md](Frontend/NusaCart/README.md).

## 🧪 Menjalankan test
```bash
cd backend && mvn -B test
cd Frontend/NusaCart && npm run lint -- --max-warnings=0 && npm run build && npx vitest run
```
Keduanya dijalankan otomatis oleh GitHub Actions (`.github/workflows/ci.yml`).

## 👑 Peran admin
Email tidak diverifikasi, jadi alamat di `ADMIN_EMAILS` **dicadangkan**: pendaftaran baru, aktivasi pendaftaran, dan ganti email (saat pendaftaran maupun di profil) ke alamat itu ditolak dengan pesan "sudah terdaftar". Urutannya wajib:

1. Daftarkan dan verifikasi akun admin seperti pengguna biasa (OTP WhatsApp).
2. **Baru setelah itu** tambahkan emailnya ke `ADMIN_EMAILS` (dipisah koma; bawaan kosong) dan restart backend.
3. Akun tersebut mendapat peran ADMIN saat login berikutnya atau saat refresh token berikutnya (paling lama ±15 menit untuk sesi aktif), lalu dapat mengelola promo di `/admin/promos` dan meninjau laporan chat dari pengguna di `/admin/chat-reports` (daftar per status, tandai selesai, buka kembali; isi percakapan tidak ditampilkan).

Menghapus email dari `ADMIN_EMAILS` mencabut peran ADMIN pada login atau refresh token berikutnya.

> **Peringatan:** jangan mencantumkan email yang belum terdaftar sebagai akun. Siapa pun yang lebih dulu mendaftar dengan email itu (sebelum perlindungan ini, atau lewat alamat yang salah ketik) akan menjadi admin.

## 💸 Alur pembayaran transfer manual
1. Pembeli checkout; pesanan berstatus PENDING_PAYMENT dan halaman pembayaran menampilkan rekening dari `PAYMENT_MANUAL_*`.
2. Pembeli transfer, lalu menekan **"Saya Sudah Bayar"**.
3. Penjual memeriksa mutasi rekening lalu menekan **"Konfirmasi Pembayaran"** di menu Pesanan; status menjadi PAID, lalu diproses dan dikirim.
4. Pesanan yang **belum ditandai** "Saya Sudah Bayar" (status pembayaran UNPAID) dan melewati 24 jam dibatalkan otomatis (stok dan kuota promo dikembalikan). Pesanan yang sudah ditandai (WAITING_CONFIRMATION) tidak dibatalkan otomatis; pesanan itu menunggu konfirmasi atau pembatalan oleh penjual.
5. Pesanan yang dibatalkan setelah dibayar berstatus pembayaran REFUND_REQUIRED: penjual mengembalikan dana, dan pembeli diarahkan menghubungi penjual lewat chat.

## 🌐 Catatan deployment
- **Zona waktu**: jalankan backend dengan `TZ=Asia/Jakarta` (analitik memakai WIB; waktu pesanan mengikuti zona JVM). Sudah diatur di `backend/Dockerfile` dan compose. Memakai DB dari instalasi lama? Baca [Cutover zona waktu](#-cutover-zona-waktu) dulu.
- **Reverse proxy**: set `SERVER_FORWARD_HEADERS_STRATEGY=native` agar pembatas laju (login/registrasi/OTP) melihat IP klien asli; tanpa itu semua klien berbagi satu ember. Pastikan hanya proxy tepercaya yang dapat menjangkau backend.
- **MySQL**: `binlog_format` harus `ROW` atau `MIXED` (bawaan MySQL 8 adalah ROW) karena checkout memakai isolasi READ COMMITTED.
- **CORS dan origin**: `CORS_ALLOWED_ORIGINS` wajib memuat origin publik frontend, juga bila frontend dan API disajikan lewat nginx/reverse proxy yang sama. Proxy harus meneruskan `Host` asli beserta port (nginx: `$http_host`) serta `X-Forwarded-Proto` dan `X-Forwarded-Port`; tanpa itu backend menyusun origin request yang salah dan menolak setiap penulisan dengan 403 "Invalid CORS request" (lihat `Frontend/NusaCart/nginx.conf`).
- **Frontend produksi**: bila tidak memakai proxy `/api` dan `/uploads` seperti di compose, build dengan `--build-arg VITE_API_BASE_URL=https://api.contoh.id`. API harus **same-site** dengan frontend (mis. `api.contoh.id` dan `www.contoh.id`), karena sesi memakai cookie HttpOnly, SameSite=Lax yang tidak dikirim lintas situs. Set `COOKIE_SECURE=true` di HTTPS dan `CORS_ALLOWED_ORIGINS` sesuai origin frontend.
- **Unggahan**: simpan di volume persisten (`UPLOAD_DIR`); di Docker Compose berupa volume `uploads-data` (dimiliki user `app` di container). Saat pindah dari instalasi lama, salin berkas yang sudah ada ke volume itu, mis. `docker compose cp backend/uploads/. backend:/app/uploads/` lalu `docker compose exec -u root backend chown -R app:app /app/uploads`. Bila memakai bind mount sebagai pengganti volume, foldernya harus bisa ditulis user `app` (UID dari image) — tanpa itu unggahan gagal.
- **Metode pembayaran lama**: checkout hanya menawarkan metode aktif bertipe `BANK_TRANSFER` (dibandingkan tanpa peka huruf besar/kecil). Periksa `SELECT id, name, type, is_active FROM payment_methods;` di DB lama: tipe lain tidak ditawarkan, dan bila tidak ada transfer bank aktif, backend membuatnya saat start.
- **Skema database**: `spring.jpa.hibernate.ddl-auto=update`, sehingga perubahan skema harus **aditif saja** (tambah kolom/tabel; jangan hapus atau ubah tipe). Satu pengecualian yang disengaja: saat start (selain profil test), backend memeriksa `user_roles.roles` di MySQL/MariaDB; bila kolom itu masih `ENUM('SELLER','USER')` buatan versi lama (tanpa `ADMIN`), backend menjalankan sekali `ALTER TABLE user_roles MODIFY roles VARCHAR(32) NOT NULL` (non-destruktif; nilai lama tetap). Tanpa itu login admin gagal. Bila user DB tidak punya hak ALTER, jalankan perintah itu manual. Peran kini dipetakan dengan converter (VARCHAR), jadi peran baru berikutnya tidak butuh ALTER lagi. Adopsi Flyway (belum dikerjakan; butuh dump skema produksi): (1) ambil `mysqldump --no-data` dari produksi, (2) jadikan `V1__baseline.sql`, (3) tambahkan dependensi `flyway-core` dan `flyway-mysql`, set `spring.flyway.baseline-on-migrate=true` dan `spring.flyway.baseline-version=1`, (4) ubah `ddl-auto` menjadi `validate`, (5) tulis perubahan berikutnya sebagai `V2__...sql`.

## 🗄️ Memakai DB dari compose lama
Compose lama menyimpan MySQL di volume `mysql_data` (mis. `nusacart_mysql_data`), sedangkan compose ini memakai `mysql-data`. Tanpa langkah di bawah, compose membuat database baru yang **kosong**; data lama tidak terhapus, hanya tidak terpakai.

1. Cari nama volumenya: `docker volume ls | grep mysql`.
2. Hentikan container lama, lalu **backup** volumenya: `docker run --rm -v nusacart_mysql_data:/d:ro -v "$HOME":/b alpine tar czf /b/mysql-lama.tgz -C /d .` (hasilnya di folder home, sengaja di luar repo agar tidak ikut ter-commit)
3. Di `.env`, isi `COMPOSE_FILE=docker-compose.yml:docker-compose.db-lama.yml` dan `MYSQL_VOLUME_NAME=nusacart_mysql_data`.
4. Isi `DB_PASSWORD` dengan password `root` **lama**: MySQL mengabaikan `MYSQL_ROOT_PASSWORD` bila volumenya sudah berisi. Setelah berjalan, rotasi dengan `ALTER USER` lalu perbarui `.env`.
5. Pilih kebijakan [Cutover zona waktu](#-cutover-zona-waktu) sebelum menjalankan backend, dan salin foto lama ke volume `uploads-data` (lihat butir **Unggahan** di atas).

`docker-compose.db-lama.yml` memasang volume itu sebagai `external`, sehingga `docker compose down -v` tidak menghapusnya, dan mengunci MySQL di 8.0. Jangan memasang volume lama langsung ke `mysql:8` (kini 8.4): MySQL akan meng-upgrade isinya dan tidak bisa kembali ke 8.0. Upgrade ke 8.4 sebaiknya dilakukan terpisah, setelah backup.

## 🕖 Cutover zona waktu
Instalasi lama memakai `DB_URL` dengan `serverTimezone=UTC`, sedangkan setup ini menjalankan JVM dengan `TZ=Asia/Jakarta` dan `DB_URL` tanpa parameter itu. Driver MySQL menyimpan dan membaca `DATETIME` dalam zona koneksi, jadi tanpa penanganan, baris lama (tersimpan dalam UTC) terbaca 7 jam lebih awal dan pengelompokan per jam di analitik tidak sejajar. Pilih **satu** kebijakan sebelum memakai DB lama:

- **(a) Pertahankan UTC di DB** (paling sederhana, tanpa mengubah data): tambahkan `?serverTimezone=UTC` ke `DB_URL` (di Docker Compose: isi `COMPOSE_DB_URL=jdbc:mysql://mysql:3306/nusacart?serverTimezone=UTC` di `.env`) dan set `DB_TIME_ZONE=UTC`. Baris lama dan baru sama-sama tersimpan dalam UTC; aplikasi tetap bekerja dalam WIB, dan analitik mengonversi agregat per jam dari UTC.
- **(b) Pindahkan DB ke WIB**: biarkan `DB_URL` tanpa `serverTimezone` dan `DB_TIME_ZONE` kosong, lalu **sekali saja**, dengan aplikasi berhenti dan **setelah backup** (`mysqldump`), geser semua kolom `DATETIME` baris lama `+ INTERVAL 7 HOUR` (`orders`: `created_at`, `payment_deadline`, `paid_at`, `buyer_marked_paid_at`, `shipped_at`, `completed_at`; `tracking.updated_at`; `users.registered_date`, `last_login`; `products`, `toko`, `category`: `created_at`, `updated_at`; `review`, `wishlist`, `report_chat`, `buyer_seller_chat`: `created_at`; `discount_promotion.valid_until`; hanya baris yang dibuat sebelum cutover — tabel sesi/OTP cukup dikosongkan).

Uji kebijakan yang dipilih di staging dengan dump produksi (bandingkan waktu pesanan lama di riwayat pesanan dan grafik analitik harian) sebelum diterapkan. Repositori ini tidak berisi kode migrasi data. Untuk Docker Compose dengan MySQL baru (volume `mysql-data` kosong) tidak ada baris lama, jadi tidak perlu tindakan.

## 🔑 Keamanan: rotasi rahasia
Rahasia lama pernah ter-commit di riwayat git (password DB, password gateway WhatsApp, secret JWT). **Semua harus dirotasi** dan dianggap bocor: ganti password DB (dan pakai user DB khusus aplikasi, bukan `root`), password gateway WhatsApp, dan `JWT_SECRET`. Membersihkan riwayat dengan `git filter-repo` bersifat opsional dan keputusan pemilik repo; hal itu **tidak** menggantikan rotasi.

## 📚 Dokumen analisis
Hasil audit menyeluruh (temuan, klaim README yang dikoreksi, dan roadmap fitur) ada di [`docs/analisis/`](docs/analisis/README.md).

## 📁 Struktur Proyek

### Backend Structure
```
backend/
├── src/main/java/com/TryCatch/NusaCart/
│   ├── controller/          # REST API Controllers
│   │   ├── AuthController.java
│   │   ├── ProductController.java
│   │   ├── OrderController.java
│   │   ├── SellerOrderController.java
│   │   ├── ChatController.java
│   │   └── ...
│   ├── service/            # Business Logic Services
│   │   ├── AuthService.java
│   │   ├── UserService.java
│   │   ├── ProductService.java
│   │   └── ...
│   ├── entity/             # JPA Entities
│   │   ├── UserEntity.java
│   │   ├── ProductEntity.java
│   │   ├── OrderEntity.java
│   │   └── ...
│   ├── dto/                # Data Transfer Objects
│   ├── repository/         # JPA Repositories
│   ├── security/           # JWT filter, RateLimiter, AdminRoleSynchronizer
│   ├── config/             # SecurityConfig, AppProperties, DataSeeder
│   ├── exception/          # Custom Exceptions
│   ├── enums/              # Enumerations
├── src/main/resources/     # application.properties, application-dev.properties
├── src/test/               # Tes unit dan integrasi
├── Dockerfile
└── pom.xml
```

### Frontend Structure
```
Frontend/NusaCart/
├── src/
│   ├── components/         # Reusable Components
│   │   ├── navbar.jsx
│   │   ├── ProductCard.jsx
│   │   ├── AddressModal.jsx
│   │   ├── EditProfile.jsx
│   │   ├── ui/             # Modal, ConfirmDialog, Button, EmptyState
│   │   └── ...
│   ├── features/seller/    # Dashboard seller (produk, kategori, analitik, pesanan, toko)
│   ├── pages/              # Page Components
│   │   ├── HomePage.jsx
│   │   ├── LoginPage.jsx
│   │   ├── UserRegisterPage.jsx
│   │   ├── VerifyRegistrationPage.jsx
│   │   ├── CartPage.jsx
│   │   ├── CheckoutPage.jsx
│   │   ├── ChatPage.jsx
│   │   ├── PaymentPage.jsx
│   │   └── ...
│   ├── stores/             # Zustand State Management
│   │   ├── authStore.js
│   │   ├── cartStore.js
│   │   ├── productStore.js
│   │   ├── chatStore.js
│   │   └── ...
│   ├── services/           # API Services
│   │   └── api.js
│   ├── assets/             # Logo.png, NusaCartLogo.svg, dll.
│   ├── config.js           # API_BASE_URL (VITE_API_BASE_URL) dan CONTACT (VITE_CONTACT_*)
│   └── App.jsx
├── Dockerfile, nginx.conf
├── package.json
├── vite.config.js
└── tailwind.config.js
```

## 🛠️ Teknologi yang Digunakan

### Backend Dependencies
- **Spring Boot Starter Web**: REST API development
- **Spring Boot Starter Data JPA**: Database ORM
- **Spring Boot Starter Security**: Authentication & Authorization
- **Spring Boot Starter Validation**: Input validation
- **MySQL Connector**: Database driver
- **JWT (jjwt)**: Token-based authentication
- **Lombok**: Reduce boilerplate code
- **Springdoc OpenAPI**: Dokumentasi API (aktif hanya bila `SWAGGER_ENABLED=true`)
- **Thumbnailator**: Image processing

### Frontend Dependencies
- **React 18**: Modern React with hooks
- **Vite**: Fast build tool dan dev server
- **TailwindCSS**: Utility-first CSS framework
- **Zustand**: Lightweight state management
- **Axios**: HTTP client dengan interceptors
- **React Router DOM**: Client-side routing
- **Chart.js**: Data visualization
- **Lucide React**: Modern icon library
- **React Hot Toast**: Toast notifications


### Database Schema
Tabel dibuat/diperbarui otomatis oleh JPA/Hibernate (`ddl-auto=update`, aditif saja; lihat Catatan deployment).

### WhatsApp API Integration
Untuk menggunakan fitur OTP WhatsApp, konfigurasikan:
1. Daftar WhatsApp Business API
2. Dapatkan credentials (URL, username, password)
3. Isi `WHATSAPP_API_URL`, `WHATSAPP_API_USERNAME`, `WHATSAPP_API_PASSWORD` di `.env`

OTP dibatasi per nomor tujuan (1 kode per menit, 5 per jam) selain per email dan per IP. Untuk pengembangan lokal tanpa gateway, pakai `SPRING_PROFILES_ACTIVE=dev` (kode dicatat di log, tidak dikirim).


## 📦 Build & Deployment

### Backend Production Build
```bash
cd backend
./mvnw clean package -DskipTests
# butuh env dari .env (terutama JWT_SECRET)
java -jar target/NusaCart-0.0.1-SNAPSHOT.jar
```

### Frontend Production Build
```bash
cd Frontend/NusaCart
npm run build
# Files akan tersedia di folder dist/ (atur VITE_API_BASE_URL bila API di origin lain)
```

## 🔒 Fitur Keamanan

- **JWT Authentication**: Secure token-based auth dengan refresh mechanism
- **Password Encryption**: BCrypt hashing untuk password
- **CORS Configuration**: Proper CORS setup untuk cross-origin requests
- **Input Validation**: Comprehensive validation di backend dan frontend
- **SQL Injection Prevention**: JPA/Hibernate prepared statements
- **XSS**: Perlindungan bergantung pada escaping bawaan React (belum ada sanitasi input di backend)
- **Phone Number Validation**: Validasi format nomor telepon Indonesia

## 📱 Responsive Design

- **Responsive**: Breakpoint responsif untuk desktop, tablet, dan ponsel
- **Touch Friendly**: Interface yang optimal untuk touch devices
- **Performance**: Chart.js dipisah ke chunk tersendiri (hanya dimuat dashboard seller)

## 👥 Tim Pengembang

**TryCatch Team**
- Full-stack development : Farhan, Zacky
- UI/UX Design : Fikri, Adi, Ali
- Backend : Ali, Adi, Akbar, Fikri

---

**NusaCart** - *Membangun Ekosistem E-Commerce Indonesia yang Modern dan Terpercaya*
