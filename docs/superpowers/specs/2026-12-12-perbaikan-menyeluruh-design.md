# Desain: Perbaikan Menyeluruh NusaCart

**Tanggal:** 12 Desember 2026 · **Status:** disetujui pemilik proyek ("setuju")
**Sumber temuan:** `docs/analisis/` (262 temuan terverifikasi; ID seperti SEC-01, BE-04, FE-10, API-08, UI-012 merujuk ke Lampiran A).

## Maksud

Memperbaiki semua masalah yang ditemukan audit supaya NusaCart aman dan alur belanja berjalan sungguhan dari keranjang sampai pesanan diterima, tanpa celah yang bisa disalahgunakan. Pekerjaan dibagi 4 tahap, masing-masing menjadi commit terpisah di branch `claude/happy-curie-9jcjtc`.

## Tujuan

1. **Keamanan & bug kritis:**
   - Pindahkan rahasia ke environment variable.
   - Buat ulang alur lupa password: OTP 6 digit `SecureRandom`, terikat ke email, dibatasi jumlah percobaan, reset token sekali pakai, dan semua sesi dicabut sesudahnya.
   - Tambahkan peran ADMIN (email admin dari env) dan jadikan pengelolaan promo khusus admin.
   - Ulasan dan tracking hanya bisa diubah pemiliknya.
   - Tolak quantity ≤ 0.
   - Tutup path traversal saat menghapus gambar.
   - Pisahkan aturan keamanan per HTTP method dan aktifkan `@EnableMethodSecurity`.
   - Jadikan produk publik untuk tamu.
   - Tutup celah sesi/token (SEC-17/18/20) dan tambahkan rate limit dasar.
2. **Alur transaksi:**
   - Pesanan dimulai dengan status `PENDING_PAYMENT`.
   - Pembeli menandai "Saya sudah bayar" (transfer manual), lalu seller mengonfirmasi dan status menjadi `PAID`.
   - Seller mendapat menu Pesanan untuk konfirmasi bayar, proses, kirim + resi, dan batal.
   - Pembeli bisa membatalkan pesanan sebelum diproses dan menekan "Pesanan Diterima".
   - Transisi status dikendalikan state machine.
   - Stok dikurangi secara atomik dan dikembalikan saat pesanan batal, begitu juga kuota promo.
   - Pesanan yang tidak dibayar melewati tenggat dibatalkan otomatis (`@Scheduled`).
   - Perbaiki analitik seller (BE-08/09/26/27, API-07).
   - Ulasan hanya untuk pembeli yang pesanannya sudah selesai.
3. **Frontend & UI/UX:**
   - Semua bug fungsional FE/API/UI.
   - `react-hot-toast` menggantikan `alert()`/`confirm()`.
   - Perbaikan responsif dan aksesibilitas, konsistensi bahasa Indonesia, satu helper format Rupiah.
   - Hapus diskon palsu.
   - Pecah `SellerDashboard.jsx` menjadi komponen kecil dan hapus kode mati.
4. **Engineering:**
   - URL API dari env (`VITE_API_BASE_URL`).
   - Profil test backend dengan H2 sehingga tidak lagi menyentuh DB produksi, plus unit/integration test untuk alur inti.
   - ESLint bersih, CI GitHub Actions, Docker Compose untuk dev lokal.
   - Seed metode pembayaran dan format error yang konsisten.

## Non-tujuan

- Fitur roadmap yang tidak dibutuhkan oleh perbaikan di atas: payment gateway pihak ketiga, API ongkir/kurir, varian produk, voucher toko/flash sale, chat WebSocket, PWA, SEO SSR, saldo seller, retur, dan panel admin lengkap.
- Rotasi password di server DB/WhatsApp dan pembersihan riwayat git. Keduanya dilakukan pemilik proyek.
- Perubahan tipe kolom yang sudah ada, misalnya `double` ke `BigDecimal`, dan pemasangan Flyway. Keduanya butuh dump skema produksi.

## Anti-tujuan

- Merusak data atau skema DB yang sudah berjalan. Semua perubahan skema bersifat aditif: kolom baru nullable atau punya default, dan nilai status lama tetap dikenali.
- Menyisakan jalan bagi pembeli untuk mengubah status bayar sendiri.
- Fitur yang tampil di UI tetapi tidak berfungsi (tombol mati, data palsu).

## Kendala

- Tidak ada akses ke DB asli. Verifikasi dilakukan lewat `mvn test` (H2, mode MySQL), `npm run lint`, `npm run build`, dan smoke test Playwright dengan API di-mock bila perlu.
- Backend Spring Boot 3.3 / Java 21 dan frontend React 18 + Vite + Tailwind 4 + Zustand tetap dipakai. Tidak ada pergantian framework.
- Kompatibilitas data lama:
  - Status lama `PAID`/`CONFIRMED`/`SHIPPED`/`DELIVERED`/`CANCELLED` dipetakan ke enum baru.
  - Kolom JSON `isUtama` tetap dikirim.

## Pendekatan pembayaran (dipilih: A)

| Opsi | Ringkas | Kelebihan | Kekurangan |
|---|---|---|---|
| **A. Transfer manual + konfirmasi seller** (dipilih) | Pembeli transfer → "Saya sudah bayar" → seller konfirmasi → `PAID` | Jalan tanpa pihak ketiga; cocok dengan praktik transfer bank | Konfirmasi tetap manual |
| B. Payment gateway sandbox | Webhook bertanda tangan mengubah status | Realistis | Butuh pemilihan penyedia dan server key |
| C. Simulasi di server (dev-only) | Endpoint dev menandai lunas | Paling cepat | Tidak nyata |

Untuk opsi A, logika konfirmasi diletakkan di balik antarmuka `PaymentProvider` (implementasi `ManualTransferProvider`). Payment gateway bisa dipasang di titik yang sama nanti.

## Keputusan yang sudah diambil

- **Admin:** peran ADMIN diberikan kepada user yang emailnya ada di `app.admin.emails` (env `ADMIN_EMAILS`). Admin mengelola promo lewat API dan halaman admin promo sederhana.
- **Pesanan multi-toko:** checkout menghasilkan satu pesanan per toko yang dikelompokkan dengan `checkoutId`, sehingga setiap seller memproses pesanannya sendiri.
- **Pekerjaan per tahap:** setiap tahap menjadi commit terpisah. Build, lint, dan test harus lulus sebelum commit.

## Diserahkan ke pelaksana

Detail implementasi setiap temuan mengikuti saran di Lampiran A, kecuali bertentangan dengan dokumen ini. Rincian lainnya diputuskan pelaksana dan dicatat di commit: nama kolom, struktur komponen, pustaka kecil (misalnya Bucket4j untuk rate limit), serta bentuk respons error (`ProblemDetail` atau `ApiResponse<T>`).
