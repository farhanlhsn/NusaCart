# Catatan cakupan perbaikan

Dokumen ini memetakan setiap temuan terverifikasi di `docs/analisis/lampiran-a-temuan.md` dan celah engineering di `lampiran-b-fitur-roadmap.md` ke tugas rencana (`2026-12-12-perbaikan-menyeluruh.md`) dan rentang commit yang mengerjakannya. Tujuh temuan yang dibantah verifikator tidak dicantumkan.

Temuan bertanda **sebagian/tidak dikerjakan** dijelaskan di kolom catatan. Temuan lain dikerjakan penuh oleh tugas yang tercantum; catatan kecil hasil review yang ditunda tercatat di bagian akhir laporan penyelesaian.

| ID | Judul | Tugas | Commit | Catatan |
|---|---|---|---|---|
| SEC-01 | Reset password bisa di-brute-force: OTP 4 digit dicocokkan ke SEMUA reset yang tertunda, tanpa email dan tanpa batas percobaan, sehingga akun bisa diambil alih | T3 | `96070f2..60550e2` | Selesai |
| SEC-02 | Secret JWT HS512 di-hardcode di source code dan ter-commit, sehingga token untuk user mana pun bisa dipalsukan | T1 | `2572f4b..ed99805` | Selesai |
| SEC-03 | Kredensial root database produksi ter-commit, dengan koneksi ke host publik tanpa TLS | T1 | `2572f4b..ed99805` | Selesai |
| SEC-04 | Endpoint promo (create/update/delete/use/list) terbuka untuk anonim tanpa cek peran apa pun | T2, T8 | `ed99805..96070f2`, `ee5f40e..aeb5d6e` | Selesai |
| SEC-05 | Update review tanpa autentikasi dan tanpa cek pemilik, sehingga review siapa pun bisa diubah | T2, T10 | `ed99805..96070f2`, `011cd75..b14e0fd` | Selesai |
| SEC-06 | Kredensial API WhatsApp ter-commit dan dikirim via HTTP plaintext ke IP publik, bersama isi OTP | T1 | `2572f4b..ed99805` | Selesai |
| SEC-07 | Path traversal dan IDOR pada penghapusan gambar: `oldImageUrl`/`oldImageUrls` dari klien bisa menghapus file apa pun | T5 | `e33d172..449ac55` | Selesai |
| SEC-08 | Endpoint registrasi tanpa autentikasi bisa membajak akun pending atau belum terverifikasi (ganti nomor/email, OTP dikirim ke nomor penyerang) | T3 | `96070f2..60550e2` | Selesai |
| SEC-09 | PUT /api/user/update_profile mengubah email dan nomor HP tanpa OTP, sehingga alur OTP profil tidak ada gunanya | T4 | `60550e2..e33d172` | Selesai |
| SEC-10 | IDOR pada tracking: user mana pun bisa membaca dan menambah status pengiriman untuk pesanan siapa pun | T7 | `98b7650..ee5f40e` | Selesai |
| SEC-11 | Pembeli bisa mengatur status pembayaran (PAID) dan status pesanan (SHIPPED/DELIVERED) sendiri; pesanan baru langsung berstatus PAID | T6 | `449ac55..98b7650` | Selesai |
| SEC-12 | Kuantitas pesanan tidak divalidasi: nilai negatif menambah stok dan membuat total negatif | T6 | `449ac55..98b7650` | Selesai |
| SEC-13 | OTP lemah di semua alur: 4 digit, java.util.Random, tanpa batas percobaan dan tanpa lockout | T3 | `96070f2..60550e2` | Selesai |
| SEC-14 | Tidak ada rate limiting: WhatsApp bisa dipakai untuk spam ke nomor mana pun, dan login bisa di-brute-force | T4 | `60550e2..e33d172` | Selesai |
| SEC-15 | Kebocoran PII tanpa autentikasi: get-registration-info dan resend OTP mengembalikan nama dan nomor HP lengkap berdasarkan email | T3 | `96070f2..60550e2` | Selesai |
| SEC-16 | Enumerasi user lewat pesan error di register dan forget_password | T3 | `96070f2..60550e2` | Selesai |
| SEC-17 | Sesi tidak dicabut setelah reset atau ganti password; flag global `isLogin` menghidupkan lagi token lama; JWT berlaku 10 jam padahal cookie 15 menit | T4 | `60550e2..e33d172` | Selesai |
| SEC-18 | Refresh token diterima sebagai access token karena filter tidak memeriksa `tokenType` | T4 | `60550e2..e33d172` | Selesai |
| SEC-19 | Logout gagal membersihkan cookie dan tidak mencabut refresh token saat access token sudah kedaluwarsa | T4 | `60550e2..e33d172` | Selesai |
| SEC-20 | Cookie token tidak memakai flag Secure, dan refresh token terkirim ke semua path | T4 | `60550e2..e33d172` | Selesai |
| SEC-21 | Aturan SecurityConfig salah urutan dan tidak membatasi metode HTTP, sehingga aturan SELLER tidak pernah tercapai dan semua operasi tulis terbuka di level filter | T2 | `ed99805..96070f2` | Selesai |
| SEC-22 | IDOR pada penghapusan item keranjang: item keranjang user lain bisa dihapus | T9 | `aeb5d6e..011cd75` | Selesai |
| SEC-23 | POST /api/products memproses dan menyimpan gambar sebelum cek autentikasi, dan endpoint ini terbuka untuk anonim | T2 | `ed99805..96070f2` | Selesai |
| SEC-24 | Pesan exception internal dikembalikan ke klien | T2 | `ed99805..96070f2` | Selesai |
| SEC-25 | JSON error disusun dengan konkatenasi string (injeksi JSON), dan token tidak valid memblokir endpoint publik | T2 | `ed99805..96070f2` | Selesai |
| SEC-26 | Validasi upload bergantung pada Content-Type dan ekstensi dari klien | T5 | `e33d172..449ac55` | Selesai |
| SEC-27 | Logging DEBUG dan show-sql aktif di konfigurasi utama; nilai cookie dan PII masuk log | T1 | `2572f4b..ed99805` | Selesai |
| SEC-28 | CSRF dinonaktifkan padahal autentikasi berbasis cookie, dan origin CORS di-hardcode ke localhost | T2 | `ed99805..96070f2` | Selesai |
| SEC-29 | Kebijakan password bisa dilewati di verify-profile-otp karena DTO bersarang tidak divalidasi (tanpa @Valid) | T4 | `60550e2..e33d172` | Selesai |
| SEC-30 | Produk bisa dimasukkan ke kategori milik toko lain (kategori tidak divalidasi terhadap toko) | T9 | `aeb5d6e..011cd75` | Selesai |
| SEC-31 | Siapa pun bisa membuat review untuk produk mana pun tanpa pernah membeli dan tanpa batas jumlah; request anonim menimbulkan ClassCastException | T10 | `011cd75..b14e0fd` | Selesai |
| SEC-32 | @PreAuthorize tidak berlaku karena @EnableMethodSecurity tidak diaktifkan | T2 | `ed99805..96070f2` | Selesai |
| SEC-33 | Refresh token disimpan plaintext tanpa deteksi reuse; state OTP disimpan di memori tanpa pembersihan | T3, T4 | `96070f2..60550e2`, `60550e2..e33d172` | Selesai |
| SEC-34 | URL gambar arbitrer dari klien disimpan untuk toko dan produk (bisa URL eksternal atau path traversal) | T5 | `e33d172..449ac55` | Selesai |
| SEC-35 | Kuantitas keranjang tidak divalidasi (null, nol, atau negatif) | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-01 | Pembeli bisa mengubah sendiri status pembayaran menjadi PAID dan status order menjadi DELIVERED | T6 | `449ac55..98b7650` | Selesai |
| BE-02 | Quantity negatif/nol di order tidak divalidasi: stok bertambah dan total tagihan berkurang | T6 | `449ac55..98b7650` | Selesai |
| BE-03 | Order langsung berstatus PAID saat dibuat tanpa ada pembayaran | T6 | `449ac55..98b7650` | Selesai |
| BE-04 | Race condition stok (oversell / lost update) saat checkout bersamaan | T6 | `449ac55..98b7650` | Selesai |
| BE-05 | Endpoint /api/discounts/use/{code} mengurangi kuota promo tanpa order dan bisa dipanggil berulang | T8 | `ee5f40e..aeb5d6e` | Selesai |
| BE-06 | Aturan promo belum lengkap: tanpa batas per-user, minimal belanja, cakupan toko, dan pengurangan kuota tidak atomik | T6 | `449ac55..98b7650` | Selesai |
| BE-07 | Pembatalan order tidak mengembalikan stok/kuota promo, dan transisi status tidak dibatasi | T7 | `98b7650..ee5f40e` | Selesai |
| BE-08 | Query analitik JOIN o.items tanpa DISTINCT sehingga order dan revenue terhitung ganda | T10 | `011cd75..b14e0fd` | Selesai |
| BE-09 | Analitik seller menghitung item dan total milik toko lain pada order multi-toko | T10 | `011cd75..b14e0fd` | Selesai |
| BE-10 | Validasi ProductCreateDTO/ProductUpdateDTO dilewati pada endpoint multipart (harga/stok negatif bisa tersimpan) | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-11 | Hapus produk berupa hard delete: gagal karena FK pada produk yang sudah dipesan, tetapi file gambar sudah terhapus | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-12 | Membuat promo dengan kode yang sudah ada diam-diam menimpa promo lama | T8 | `ee5f40e..aeb5d6e` | Selesai |
| BE-13 | Review tidak memverifikasi pembelian dan tidak mencegah review ganda | T10 | `011cd75..b14e0fd` | Selesai |
| BE-14 | OrderItem.price menyimpan subtotal baris, tetapi diekspos sebagai harga satuan sehingga harga di riwayat pesanan salah | T6 | `449ac55..98b7650` | Selesai |
| BE-15 | Field boolean `isUtama` diserialisasi Jackson sebagai `utama`, sehingga input `isUtama` dari frontend diabaikan | T10 | `011cd75..b14e0fd` | Selesai |
| BE-16 | Seller tidak bisa memproses order tokonya, dan order multi-toko hanya punya satu status | T7 | `98b7650..ee5f40e` | Selesai |
| BE-17 | Aturan satu toko per seller tidak ditegakkan, padahal analitik hanya membaca toko pertama | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-18 | Produk nonaktif (isActive=false) masih bisa dicari, dimasukkan ke keranjang, dan dipesan | T6, T9 | `449ac55..98b7650`, `aeb5d6e..011cd75` | Selesai |
| BE-19 | addToCart tidak memvalidasi quantity, stok, dan status produk | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-20 | Cart dan cart item bisa terduplikasi (tanpa unique constraint dan tanpa transaksi), sehingga keranjang user bisa rusak | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-21 | Order tidak menyimpan snapshot alamat dan diskon; data historis berubah saat alamat/promo diedit | T6 | `449ac55..98b7650` | Selesai |
| BE-22 | Hapus alamat tanpa transaksi; gagal FK bisa menyisakan dua alamat utama | T10 | `011cd75..b14e0fd` | Selesai |
| BE-23 | Produk bisa diberi kategori milik toko lain | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-24 | Hapus kategori/toko berupa hard delete tanpa menangani relasi (error FK dikembalikan sebagai SQL mentah) | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-25 | placeOrder tidak mengembalikan ID order yang dibuat | T6 | `449ac55..98b7650` | Selesai |
| BE-26 | Ringkasan status (pending/completed/cancelled) mengabaikan rentang tanggal dan menghitung per item | T10 | `011cd75..b14e0fd` | Selesai |
| BE-27 | Perhitungan growthRate salah untuk periode 'today' atau 1 hari, dan batas periode tumpang tindih | T10 | `011cd75..b14e0fd` | Selesai |
| BE-28 | Endpoint analitik memuat seluruh order periode ke memori 4 kali dengan N+1 | T10 | `011cd75..b14e0fd` | Selesai |
| BE-29 | N+1: query SUM 'terjual' dijalankan per produk di setiap listing, ditambah relasi EAGER | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-30 | Pagination dilakukan di memori (findAll lalu skip/limit) | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-31 | Nilai uang disimpan sebagai Double/double | T6 | `449ac55..98b7650` | Sebagian: tipe kolom uang tetap Double (skema aditif); total dibulatkan ke rupiah di server. |
| BE-32 | Lombok @Data pada relasi JPA dua arah (Order↔OrderItem, Cart↔CartItem): risiko StackOverflowError | T6, T9 | `449ac55..98b7650`, `aeb5d6e..011cd75` | Selesai |
| BE-33 | Penanganan error tidak konsisten: semua RuntimeException menjadi 400 dengan pesan internal, NotFound di Payment menjadi 500 | T2 | `ed99805..96070f2` | Selesai |
| BE-34 | Operasi multi-write tanpa @Transactional (alamat, cart, pemakaian promo) | T10 | `011cd75..b14e0fd` | Selesai |
| BE-35 | Timestamp chat dan report hanya 'HH:mm' tanpa tanggal, dan riwayat chat tidak diurutkan | T10 | `011cd75..b14e0fd` | Selesai |
| BE-36 | Status tracking berupa teks bebas dan tidak disinkronkan dengan status order | T7 | `98b7650..ee5f40e` | Selesai |
| BE-37 | Order kosong atau items null tidak ditolak, dan productId duplikat tidak digabung | T6 | `449ac55..98b7650` | Selesai |
| BE-38 | GET /api/cart crash (IndexOutOfBounds) bila ada produk tanpa gambar | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-39 | Chat dan report tanpa validasi; respons report berupa string, bukan JSON | T10 | `011cd75..b14e0fd` | Sebagian: validasi chat/report + respons JSON; throttling laporan berulang belum (minor tertunda). |
| BE-40 | Endpoint review tanpa @Valid, error tidak informatif, dan crash untuk request anonim | T10 | `011cd75..b14e0fd` | Selesai |
| BE-41 | Cek duplikat wishlist bergantung pada equals() @Data entity, dan status HTTP ditentukan dari teks pesan | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-42 | DiscountController tanpa @Valid, respons bersarang data.data, dan mengembalikan entity langsung | T8 | `ee5f40e..aeb5d6e` | Selesai |
| BE-43 | Hapus promo yang sudah dipakai order gagal karena FK | T8 | `ee5f40e..aeb5d6e` | Selesai |
| BE-44 | Tanggal analitik dan order tanpa zona waktu eksplisit (WIB), dan parameter tanggal tidak divalidasi | T10 | `011cd75..b14e0fd` | Selesai |
| BE-46 | Daftar tanpa batas: search, review, chat, dan riwayat order tanpa pagination/urutan, plus N+1 | T6, T9 | `449ac55..98b7650`, `aeb5d6e..011cd75` | Selesai |
| BE-47 | Kode mati: PaymentEntity tidak pernah dipakai dan logika pembuatan toko terduplikasi | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-48 | Status order/pembayaran berupa String literal, bukan enum | T6 | `449ac55..98b7650` | Selesai |
| BE-49 | Tipe ID order tidak konsisten (Long vs Integer) dan ada overload findById | T6 | `449ac55..98b7650` | Selesai |
| BE-50 | Update produk menghapus file gambar lama sebelum transaksi commit | T5 | `e33d172..449ac55` | Selesai |
| BE-51 | Update produk tanpa gambar baru mengabaikan existingImageUrls (gambar tidak bisa dihapus saja) | T5 | `e33d172..449ac55` | Selesai |
| BE-52 | @Builder tanpa @Builder.Default membuat initializer field diabaikan | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-53 | Alamat pertama tidak otomatis menjadi alamat utama saat dibuat | T10 | `011cd75..b14e0fd` | Selesai |
| BE-54 | [Fitur] Produk belum menyertakan agregat rating (rata-rata & jumlah ulasan) | T9 | `aeb5d6e..011cd75` | Selesai |
| BE-55 | [Fitur] Ongkos kirim, kurir, dan resi belum dimodelkan di order | T7 | `98b7650..ee5f40e` | Sebagian: kurir + nomor resi dimodelkan; perhitungan ongkir di luar cakupan (non-tujuan). |
| BE-56 | Keunikan hanya dicek di aplikasi tanpa constraint DB, dan skema dikelola ddl-auto=update | T1 | `2572f4b..ed99805` | Selesai |
| BE-57 | Tidak ada seed metode pembayaran, padahal checkout mewajibkan paymentMethodId aktif | T6 | `449ac55..98b7650` | Selesai |
| FE-01 | Keranjang macet di spinner tanpa akhir setelah 'Tambah ke Keranjang' (isLoading tidak pernah di-reset) | T14 | `508d60b..b863c62` | Selesai |
| FE-02 | Pembayaran hanya simulasi dan selalu 'berhasil', backend tidak pernah dipanggil | T14 | `508d60b..b863c62` | Selesai |
| FE-03 | Tombol 'Lanjut ke Pembayaran' tidak dicegah double-submit sehingga pesanan bisa ganda | T14 | `508d60b..b863c62` | Selesai |
| FE-04 | Data user sebelumnya bocor setelah logout atau ganti akun (cart, wishlist, chat, order tidak dibersihkan) | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-05 | Interceptor refresh token: request antre bisa menggantung selamanya, ada race multi-tab, dan user anonim mendapat alert 'sesi berakhir' | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-06 | Password plaintext dicetak ke console browser | T12 | `d81d7f4..016cf89` | Selesai |
| FE-07 | Path file lama yang dihapus ditentukan klien lewat `oldImageUrl` (memungkinkan penghapusan file sembarang) | T5, T15 | `e33d172..449ac55`, `b863c62..f5362bb` | Selesai |
| FE-08 | Alur lupa password: password baru dikirim sebelum verifikasi, dan konfirmasi OTP tidak terikat ke email | T12 | `d81d7f4..016cf89` | Selesai |
| FE-09 | 'Tambah ke Keranjang' di halaman toko selalu gagal (`addToCart` tidak ada di store) dan toast tidak pernah muncul | T13 | `016cf89..508d60b` | Selesai |
| FE-10 | Paginasi 'Semua Produk' rusak karena key `getAll` duplikat di productAPI | T13 | `016cf89..508d60b` | Selesai |
| FE-11 | Gagal tambah ke keranjang tetap dilaporkan 'berhasil', dan tombol tidak pernah disable | T13 | `016cf89..508d60b` | Selesai |
| FE-12 | Chat tidak real: daftar percakapan palsu dari 10 toko pertama, pesan di-cache permanen tanpa polling | T16 | `f5362bb..e966d36` | Selesai |
| FE-13 | Tidak ada UI bagi penjual untuk mengelola pesanan (status, resi/tracking) | T7, T15 | `98b7650..ee5f40e`, `b863c62..f5362bb` | Selesai |
| FE-14 | Total yang ditampilkan untuk dibayar dihitung di klien dan menimpa total dari server | T6, T14 | `449ac55..98b7650`, `508d60b..b863c62` | Selesai |
| FE-15 | Field alamat utama salah nama (`isUtama` vs JSON `utama`), alamat utama tidak pernah terdeteksi | T14 | `508d60b..b863c62` | Selesai |
| FE-16 | Komponen modal didefinisikan di dalam SellerDashboard sehingga remount tiap render dan input form hilang | T15 | `b863c62..f5362bb` | Selesai |
| FE-17 | Tidak ada route guard terpusat: halaman privat dirender dulu, sebagian tidak dijaga, dan role diambil dari localStorage | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-18 | Base URL API dan gambar di-hardcode `http://localhost:6060` (37 tempat), tanpa env var, proxy, atau HTTPS | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-19 | Lapisan API ganda (axios global, fetch mentah, dan instance `api`) yang melewati interceptor, plus kode promo tidak di-encode | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-20 | addressStore menelan error sehingga modal alamat menutup seolah sukses walaupun gagal | T14 | `508d60b..b863c62` | Selesai |
| FE-22 | Pesan chat bisa terkirim ke user yang salah ketika info toko gagal dimuat | T10, T16 | `011cd75..b14e0fd`, `f5362bb..e966d36` | Selesai |
| FE-23 | Hasil pencarian baru tidak tampil setelah filter pernah diterapkan | T13 | `016cf89..508d60b` | Selesai |
| FE-24 | Status 'expired' di halaman pembayaran tidak punya UI, pembayaran tetap bisa disubmit, dan pesanan tidak bisa dibayar ulang | T14 | `508d60b..b863c62` | Selesai |
| FE-25 | Nomor kartu, tanggal kedaluwarsa, dan CVV dikumpulkan di form React biasa | T14 | `508d60b..b863c62` | Selesai |
| FE-26 | Effect di CheckoutPage memicu navigasi ganda setelah order dibuat dan refetch alamat tiap perubahan kuantitas | T14 | `508d60b..b863c62` | Selesai |
| FE-27 | Update kuantitas keranjang rawan race (tanpa debounce, tanpa batas stok, PUT bisa tiba tidak berurutan) | T14 | `508d60b..b863c62` | Selesai |
| FE-28 | Wishlist menyimpan produk palsu (harga Rp100.000) ke localStorage saat backend error, dan produk itu tidak bisa dihapus | T13 | `016cf89..508d60b` | Selesai |
| FE-29 | Pencarian di dashboard penjual memakai pencarian produk global (produk toko lain ikut tampil) | T15 | `b863c62..f5362bb` | Selesai |
| FE-30 | Tombol 'Chat Penjual' di TokoPage tidak membuka percakapan toko tersebut | T13, T16 | `016cf89..508d60b`, `f5362bb..e966d36` | Selesai |
| FE-31 | `paymentMethodId` di-hardcode 1, sehingga metode bayar yang dipilih user tidak pernah tersimpan | T14 | `508d60b..b863c62` | Selesai |
| FE-32 | Profil user lengkap (email, nomor HP, role) dipersist di localStorage | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-33 | Logging berlebihan di produksi (172 console.*), termasuk alamat, payload order, dan setiap request | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-34 | setInterval tingkat modul (refresh 10 menit dan cek auth 5 menit) tidak pernah dibersihkan dan berjalan di setiap tab | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-35 | fetchCartItems melakukan N+1 fetch toko dan me-reset pilihan checkbox setiap refresh | T14 | `508d60b..b863c62` | Selesai |
| FE-36 | Banyak kode mati atau rusak: userStore, discountStore/PromoCodeInput, DemoPage beserta 5 komponennya, tokoStore.createStore, productAPI.create | T17 | `e966d36..68b7400` | Selesai |
| FE-37 | Keanehan package.json: dependency diri sendiri, paket tidak terpakai, dan versi types tidak cocok | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-38 | Identifier liar `git` di callback ReviewSection memicu ReferenceError | T13 | `016cf89..508d60b` | Selesai |
| FE-39 | Timeline tracking menyorot entri paling lama sebagai status terkini | T14 | `508d60b..b863c62` | Selesai |
| FE-40 | setTimeout navigasi di LoginPage tidak dibersihkan, plus navigasi memakai `<a href>` dan `window.location` (full reload) | T12 | `d81d7f4..016cf89` | Selesai |
| FE-41 | Detail SellerDashboard: 'Total Produk' hanya menghitung satu halaman, request hitung produk per kategori duplikat, dan validasi stok 0 | T15 | `b863c62..f5362bb` | Selesai |
| FE-42 | Tanpa code-splitting: semua halaman, termasuk SellerDashboard dan chart.js, dimuat di bundle awal (~920 KB) | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-43 | Perubahan email (identitas login) disimpan langsung tanpa OTP atau password | T4, T12 | `60550e2..e33d172`, `d81d7f4..016cf89` | Selesai |
| FE-44 | Interceptor memunculkan alert() blocking untuk setiap 403 | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-45 | NotificationSystem tidak bisa dipakai karena state hook lokal di Layout dan tidak ada context | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-46 | ESLint gagal (83 masalah) dan konfigurasi minim | T11 | `b14e0fd..d81d7f4` | Selesai |
| FE-47 | Key list memakai index atau field yang tidak ada | T14 | `508d60b..b863c62` | Selesai |
| FE-49 | Tag <style> yang sama diinjeksi berulang di level modul pada tiga halaman auth | T11, T12 | `b14e0fd..d81d7f4`, `d81d7f4..016cf89` | Selesai |
| API-01 | Parameter `oldImageUrl` dari klien bisa menghapus file apa pun di server (path traversal) | T5 | `e33d172..449ac55` | Selesai |
| API-02 | Endpoint tulis promo (POST/PUT/DELETE/use) terbuka tanpa login | T2, T8 | `ed99805..96070f2`, `ee5f40e..aeb5d6e` | Selesai |
| API-03 | PUT /api/reviews/{reviewId} terbuka tanpa login dan tanpa cek pemilik ulasan | T2, T10 | `ed99805..96070f2`, `011cd75..b14e0fd` | Selesai |
| API-04 | Konfirmasi lupa password hanya memakai kode 4 digit tanpa email, rawan brute force | T3 | `96070f2..60550e2` | Selesai |
| API-05 | Detail produk dan pencarian produk wajib login, tamu dilempar ke /login | T2 | `ed99805..96070f2` | Selesai |
| API-06 | `productAPI.getAll` didefinisikan dua kali, pagination /products selalu halaman 0 | T13 | `016cf89..508d60b` | Selesai |
| API-07 | Nilai periode analitik seller tidak dikenali backend, filter periode tidak berfungsi | T10, T15 | `011cd75..b14e0fd`, `b863c62..f5362bb` | Selesai |
| API-08 | Field `isUtama` diserialisasi Jackson sebagai `utama`; checkout dan modal alamat membaca `isUtama` | T10 | `011cd75..b14e0fd` | Selesai |
| API-09 | Alur checkout-pembayaran tidak terhubung: tidak ada orderId, metode bayar di-hardcode, order langsung PAID | T6, T14 | `449ac55..98b7650`, `508d60b..b863c62` | Selesai |
| API-10 | Setelah daftar seller, modal memanggil `login()` dengan payload salah, user bisa ter-logout | T12 | `d81d7f4..016cf89` | Selesai |
| API-11 | `price` pada item order adalah subtotal baris, frontend memperlakukannya sebagai harga satuan | T6, T14 | `449ac55..98b7650`, `508d60b..b863c62` | Selesai |
| API-12 | Chat tidak punya endpoint daftar percakapan; frontend memakai daftar toko palsu dan seller tidak bisa melihat pesan masuk | T10, T16 | `011cd75..b14e0fd`, `f5362bb..e966d36` | Selesai |
| API-13 | Ulasan dan tracking tidak bisa terjadi: belum ada endpoint maupun UI seller untuk memproses order sampai DELIVERED | T7 | `98b7650..ee5f40e` | Selesai |
| API-14 | Pencarian produk di dashboard seller memakai pencarian global, produk toko lain ikut tampil | T9, T15 | `aeb5d6e..011cd75`, `b863c62..f5362bb` | Selesai |
| API-15 | Opsi sort 'productName' tidak dikenali backend, sort nama tidak berfungsi | T9, T13 | `aeb5d6e..011cd75`, `016cf89..508d60b` | Selesai |
| API-16 | wishlistAPI memanggil endpoint yang tidak ada dan menampilkan produk palsu sebagai fallback | T9, T13 | `aeb5d6e..011cd75`, `016cf89..508d60b` | Selesai |
| API-17 | WishlistPage membaca field yang tidak ada di ProductResponseDTO (category, rating, reviewCount, originalPrice) | T13 | `016cf89..508d60b` | Selesai |
| API-18 | `isWishlisted` hanya diisi di GET /api/products/{id}; tombol hati di TokoPage selalu 'tambah' | T9, T13 | `aeb5d6e..011cd75`, `016cf89..508d60b` | Selesai |
| API-19 | Batas multipart 10MB total bertentangan dengan UI '5 gambar x 10MB' | T5 | `e33d172..449ac55` | Selesai |
| API-20 | Upload foto toko langsung menghapus foto lama sebelum form toko disimpan | T5, T15 | `e33d172..449ac55`, `b863c62..f5362bb` | Selesai |
| API-21 | PUT /api/user/update_profile mengizinkan ganti nomor HP dan password tanpa OTP | T4 | `60550e2..e33d172` | Selesai |
| API-22 | POST /api/auth/get-registration-info (publik) membocorkan nama dan nomor HP user yang belum terverifikasi | T3, T12 | `96070f2..60550e2`, `d81d7f4..016cf89` | Selesai |
| API-23 | Endpoint tracking tidak memeriksa kepemilikan order (IDOR) | T7 | `98b7650..ee5f40e` | Selesai |
| API-24 | Format respons error dan sukses tidak konsisten antar controller, frontend terpaksa parsing ad-hoc | T2, T11 | `ed99805..96070f2`, `b14e0fd..d81d7f4` | Selesai |
| API-25 | Rating dihitung di klien: setiap ProductCard memuat seluruh ulasan (N+1 request) | T9, T13 | `aeb5d6e..011cd75`, `016cf89..508d60b` | Selesai |
| API-26 | productAPI.create/update dan ProductCreator tidak cocok dengan kontrak POST /api/products | T15 | `b863c62..f5362bb` | Selesai |
| API-27 | Base URL di-hardcode dan sebagian request melewati instance `api` | T11 | `b14e0fd..d81d7f4` | Selesai |
| API-28 | Urutan matcher SecurityConfig membuat aturan role tidak berlaku, dan @PreAuthorize tidak aktif | T2 | `ed99805..96070f2` | Selesai |
| API-29 | Error simpan alamat ditelan store, modal tertutup seolah berhasil | T14 | `508d60b..b863c62` | Selesai |
| API-30 | Validasi nomor telepon toko berbeda antara frontend dan TokoUpdateDTO | T15 | `b863c62..f5362bb` | Selesai |
| API-31 | Kunci pagination `totalElements` dibaca, padahal backend mengirim `totalItems` | T9 | `aeb5d6e..011cd75` | Selesai |
| API-32 | Wrapper API ke endpoint yang tidak ada (users/{id}, tokoAPI.create, upload avatar) | T11 | `b14e0fd..d81d7f4` | Selesai |
| API-33 | Hitung produk per kategori memicu N request identik | T15 | `b863c62..f5362bb` | Selesai |
| API-34 | Daftar kategori umum di-hardcode di 5 tempat, endpoint /api/general-categories wajib login | T9, T13 | `aeb5d6e..011cd75`, `016cf89..508d60b` | Selesai |
| API-35 | Nilai `type` metode pembayaran (UPPERCASE) tidak cocok dengan switch ikon di frontend (lowercase) | T14 | `508d60b..b863c62` | Selesai |
| API-36 | Halaman toko dan kategori tidak memakai pagination backend (dipotong 20 produk / 10 kategori) | T9, T13 | `aeb5d6e..011cd75`, `016cf89..508d60b` | Selesai |
| API-37 | `existingImageUrls` di ProductUpdateDTO tidak pernah dikirim; edit foto selalu mengganti semua gambar | T5, T15 | `e33d172..449ac55`, `b863c62..f5362bb` | Selesai |
| API-38 | Respons POST/PUT /api/discounts terbungkus dua kali (`data.data`) | T8 | `ee5f40e..aeb5d6e` | Selesai |
| UI-001 | Pembayaran hanya disimulasikan dan selalu berhasil | T14 | `508d60b..b863c62` | Selesai |
| UI-002 | Tombol tambah ke keranjang di halaman toko memanggil fungsi yang tidak ada | T13 | `016cf89..508d60b` | Selesai |
| UI-003 | react-hot-toast dipakai tetapi <Toaster/> tidak pernah dipasang | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-004 | Preview gambar produk di dashboard penjual tertutup lapisan hitam pekat (Tailwind v4) | T15 | `b863c62..f5362bb` | Selesai |
| UI-005 | Komponen chat didefinisikan di dalam render sehingga input kehilangan fokus dan draf | T16 | `f5362bb..e966d36` | Selesai |
| UI-006 | Diskon palsu -26% dan harga coret fiktif di semua kartu produk | T13 | `016cf89..508d60b` | Selesai |
| UI-007 | Field alamat utama tidak konsisten (`isUtama` vs `utama`) sehingga alamat default salah | T14 | `508d60b..b863c62` | Selesai |
| UI-008 | Tombol "Lanjut ke Pembayaran" di checkout bisa diklik berkali-kali | T14 | `508d60b..b863c62` | Selesai |
| UI-009 | Status pembayaran 'expired' tidak punya tampilan, form tetap bisa dipakai | T14 | `508d60b..b863c62` | Selesai |
| UI-010 | Tombol checkout di wishlist tidak berfungsi | T13 | `016cf89..508d60b` | Selesai |
| UI-011 | Menu mobile navbar berisi tautan `href="#"` yang tidak ke mana-mana | T17 | `e966d36..68b7400` | Selesai |
| UI-012 | Dashboard penjual tidak punya navigasi di bawah 1024px | T15 | `b863c62..f5362bb` | Selesai |
| UI-013 | Halaman profil tidak responsif (sidebar w-80 tetap) | T12 | `d81d7f4..016cf89` | Selesai |
| UI-014 | Kartu produk berupa div yang bisa diklik, bukan tautan | T13 | `016cf89..508d60b` | Selesai |
| UI-015 | Tombol ikon di navbar tidak punya nama yang dapat diakses | T17 | `e966d36..68b7400` | Selesai |
| UI-016 | Backdrop modal `bg-black bg-opacity-50` jadi hitam pekat di Tailwind v4 | T12, T17 | `d81d7f4..016cf89`, `e966d36..68b7400` | Selesai |
| UI-017 | Semua modal tanpa semantik dialog, Escape, maupun focus trap | T17 | `e966d36..68b7400` | Selesai |
| UI-018 | Label form tidak terhubung ke input (99 <label>, hanya 13 htmlFor) | T12 | `d81d7f4..016cf89` | Selesai |
| UI-019 | Outline fokus dihapus tanpa pengganti (focus-visible: 0 kemunculan) | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-020 | Bahasa dokumen dideklarasikan Inggris padahal konten Indonesia | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-021 | Identifier liar `git` di callback onSuccess ReviewSection | T17 | `e966d36..68b7400` | Selesai |
| UI-022 | Hasil pencarian basi setelah filter diterapkan | T13 | `016cf89..508d60b` | Selesai |
| UI-023 | @keyframes slideDown global dari halaman auth menimpa animasi menu mobile | T12 | `d81d7f4..016cf89` | Selesai |
| UI-024 | Menu mobile memakai top tetap 88px sehingga menumpuk navbar di tablet | T17 | `e966d36..68b7400` | Selesai |
| UI-025 | Elemen sticky tergelincir ke bawah navbar fixed | T14 | `508d60b..b863c62` | Selesai |
| UI-026 | Tidak ada ScrollRestoration, halaman baru terbuka di posisi scroll lama | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-027 | ErrorPage selalu menampilkan "404" untuk semua error dan tanpa navbar | T17 | `e966d36..68b7400` | Selesai |
| UI-028 | Menu "Keranjang Saya" di profil merender EditProfile | T12 | `d81d7f4..016cf89` | Selesai |
| UI-029 | Tombol "Cancel" di EditProfile tidak melakukan apa-apa | T12 | `d81d7f4..016cf89` | Selesai |
| UI-030 | Pesan status ImageUpload tidak terbaca di atas kartu merah, labelnya tak terlihat di latar abu-abu | T15 | `b863c62..f5362bb` | Selesai |
| UI-031 | Menu lampiran chat w-96 meluber di layar ponsel | T16 | `f5362bb..e966d36` | Selesai |
| UI-032 | Total pesanan di menu lampiran tampil Rp 0 dan gambar preview produk rusak | T16 | `f5362bb..e966d36` | Selesai |
| UI-033 | ChatPage memakai h-screen di dalam Layout sehingga input terdorong ke bawah lipatan | T16 | `f5362bb..e966d36` | Selesai |
| UI-034 | CTA "Chat Penjual" dari halaman toko tidak membuka percakapan toko | T13 | `016cf89..508d60b` | Selesai |
| UI-035 | Info kontak toko hanya muncul jika deskripsi lebih dari 150 karakter | T13 | `016cf89..508d60b` | Selesai |
| UI-036 | Toolbar dan baris list di TokoPage tidak wrap di mobile | T13 | `016cf89..508d60b` | Selesai |
| UI-037 | Baris item keranjang padat di mobile dan tombol jumlah tanpa label | T14 | `508d60b..b863c62` | Selesai |
| UI-039 | Riwayat pesanan menampilkan enum mentah dan tidak ada CTA bayar/batal | T14 | `508d60b..b863c62` | Selesai |
| UI-042 | Pesan error produk menampilkan penyebab teknis ke pembeli | T13 | `016cf89..508d60b` | Selesai |
| UI-043 | Halaman pembayaran banyak berbahasa Inggris | T14 | `508d60b..b863c62` | Selesai |
| UI-044 | Footer hampir seluruhnya berbahasa Inggris | T17 | `e966d36..68b7400` | Selesai |
| UI-045 | Detail produk dan ulasan berbahasa Inggris | T13 | `016cf89..508d60b` | Selesai |
| UI-046 | Gambar fallback detail produk menunjuk file yang tidak ada | T13 | `016cf89..508d60b` | Selesai |
| UI-047 | Form kontak dan newsletter hanya pura-pura terkirim | T17 | `e966d36..68b7400` | Selesai |
| UI-048 | Klaim gratis ongkir saling bertentangan | T13 | `016cf89..508d60b` | Selesai |
| UI-049 | FAQ menjanjikan fitur yang tidak ada | T17 | `e966d36..68b7400` | Selesai |
| UI-050 | Sistem notifikasi mati, pengguna dibombardir alert()/confirm() native | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-051 | Statistik dashboard penjual menyesatkan | T15 | `b863c62..f5362bb` | Selesai |
| UI-052 | Validasi stok menolak stok 0 dengan pesan "negatif" | T15 | `b863c62..f5362bb` | Selesai |
| UI-053 | Modal-modal SellerDashboard didefinisikan di dalam render, ditambal dengan backup localStorage | T15 | `b863c62..f5362bb` | Selesai |
| UI-054 | Komponen Wishlist didefinisikan di dalam render sehingga gambar berkedip | T13 | `016cf89..508d60b` | Selesai |
| UI-055 | Toggle tampilan list di Wishlist tidak berpengaruh | T13 | `016cf89..508d60b` | Selesai |
| UI-056 | Password pengguna dicetak ke console saat registrasi | T12 | `d81d7f4..016cf89` | Selesai |
| UI-057 | Palet warna merek tidak konsisten antar halaman | T17 | `e966d36..68b7400` | Selesai |
| UI-058 | Format Rupiah tidak konsisten (Rp1.000 / Rp 1.000 / Rp. 1.000) | T14, T17 | `508d60b..b863c62`, `e966d36..68b7400` | Selesai |
| UI-059 | Tombol "Kembali ke Beranda" di empty state Beranda menuju halaman yang sama | T13 | `016cf89..508d60b` | Selesai |
| UI-060 | Gambar hero duplikat dan tanpa lazy loading | T13 | `016cf89..508d60b` | Selesai |
| UI-061 | Input OTP lupa password memakai type=number (maxLength diabaikan) | T12 | `d81d7f4..016cf89` | Selesai |
| UI-062 | Modal registrasi penjual dan alamat tidak ramah layar kecil | T14 | `508d60b..b863c62` | Selesai |
| UI-063 | Area unggah foto berupa div yang bisa diklik | T15 | `b863c62..f5362bb` | Selesai |
| UI-064 | Fitur setengah jadi di dashboard penjual | T15 | `b863c62..f5362bb` | Selesai |
| UI-065 | Pencarian produk penjual tanpa debounce | T15 | `b863c62..f5362bb` | Selesai |
| UI-067 | Tombol Info dan Blokir di chat hanyalah placeholder | T16 | `f5362bb..e966d36` | Selesai |
| UI-068 | Daftar promo mengurutkan promo kedaluwarsa paling atas | T17 | `e966d36..68b7400` | Selesai |
| UI-069 | Paginasi daftar produk meluber di mobile | T13 | `016cf89..508d60b` | Selesai |
| UI-070 | URL backend `localhost:6060` di-hardcode di banyak komponen | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-071 | Navigasi desktop memakai <a href> sehingga halaman reload penuh | T17 | `e966d36..68b7400` | Selesai |
| UI-072 | Label ikon navbar mobile "Orders" berbahasa Inggris | T17 | `e966d36..68b7400` | Selesai |
| UI-073 | Rating bintang tampilan dibuat dari 5 tombol | T13 | `016cf89..508d60b` | Selesai |
| UI-074 | Setiap kartu produk mengambil ulasannya sendiri (N+1) | T13 | `016cf89..508d60b` | Selesai |
| UI-075 | Banyak komponen duplikat dan mati | T17 | `e966d36..68b7400` | Selesai |
| UI-076 | Lompatan anchor di Syarat & Privasi tertutup navbar fixed | T17 | `e966d36..68b7400` | Selesai |
| UI-077 | Accordion FAQ tanpa aria-expanded/aria-controls | T17 | `e966d36..68b7400` | Selesai |
| UI-078 | Kontras teks footer rendah dan tautan sosial tanpa label | T17 | `e966d36..68b7400` | Selesai |
| UI-079 | Tombol "Toko" di footer tidak punya aksi | T17 | `e966d36..68b7400` | Selesai |
| UI-080 | Informasi kontak tidak konsisten antara footer dan halaman Kontak | T17 | `e966d36..68b7400` | Selesai |
| UI-081 | Halaman Tentang memakai foto stok untuk nama tim dan klaim yang tidak terverifikasi | T17 | `e966d36..68b7400` | Selesai |
| UI-082 | Pesan error login hilang otomatis setelah 4 detik dan berkedip | T12 | `d81d7f4..016cf89` | Selesai |
| UI-083 | Tombol "Lihat Detail" di kartu lampiran chat tidak berfungsi | T16 | `f5362bb..e966d36` | Selesai |
| UI-084 | Foto makanan dari Unsplash dipakai sebagai fallback gambar produk | T13 | `016cf89..508d60b` | Selesai |
| UI-085 | Tautan "Kunjungi Toko" di hasil pencarian hanya muncul saat hover | T13 | `016cf89..508d60b` | Selesai |
| UI-086 | Halaman kategori tanpa paginasi dan tanpa tombol coba lagi | T13 | `016cf89..508d60b` | Selesai |
| UI-087 | Checkbox "Pilih Semua Produk" tidak terhubung ke teksnya dan item tidak tercentang default | T14 | `508d60b..b863c62` | Selesai |
| UI-088 | Tidak ada design token, font Inter/Poppins tidak pernah dimuat | T11 | `b14e0fd..d81d7f4` | Selesai |
| UI-089 | Langkah registrasi ke-2 tidak pernah tercapai | T12 | `d81d7f4..016cf89` | Selesai |
| UI-090 | Route duplikat /contact dan /kontak, sedangkan /tentang tidak ada | T17 | `e966d36..68b7400` | Selesai |
| ENG-01 | Kredensial DB, WhatsApp gateway, dan JWT secret ter-commit ke repo | T1 | `2572f4b..ed99805` | Selesai |
| ENG-02 | Matriks otorisasi longgar dan tidak pernah dites | T2 | `ed99805..96070f2` | Selesai |
| ENG-03 | Hampir tanpa tes, dan satu-satunya tes tersambung ke DB remote dengan ddl-auto=update | T1 | `2572f4b..ed99805` | Selesai |
| ENG-04 | Tidak ada CI/CD, sehingga error lint lolos ke main dan menjadi bug runtime | T18 | `68b7400..a64ef7f` | Selesai |
| ENG-05 | Migrasi database tidak terkelola (ddl-auto=update, migrasi Flyway di-gitignore, skrip SQL manual) | T18 | `68b7400..a64ef7f` | Tidak dikerjakan: Flyway butuh dump skema produksi (non-tujuan spec). README menjelaskan kebijakan skema aditif + langkah adopsi Flyway. |
| ENG-06 | Konfigurasi lingkungan hard-coded (URL API, CORS, cookie Secure) | T11 | `b14e0fd..d81d7f4` | Selesai |
| ENG-07 | Tidak ada Docker/compose; lingkungan dev bergantung pada DB remote bersama | T18 | `68b7400..a64ef7f` | Selesai |
| ENG-08 | Penyimpanan gambar di disk lokal: dua direktori, path relatif CWD, biner ter-commit | T18 | `68b7400..a64ef7f` | Sebagian: UPLOAD_DIR dari env + validasi isi file; berkas lama di uploads/ tetap di git (constraint); object storage belum. |
| ENG-09 | State OTP in-memory dan OTP lemah | T3 | `96070f2..60550e2` | Selesai: OTP pindah ke tabel otp_codes (bukan Redis). |
| ENG-10 | Tipe data uang, status, dan waktu tidak tepat | T6 | `449ac55..98b7650` | Sebagian: status jadi enum + LocalDateTime untuk chat; uang tetap Double (lihat BE-31). |
| ENG-11 | Penanganan error dan format respons API tidak konsisten | T2 | `ed99805..96070f2` | Selesai |
| ENG-12 | Dokumentasi API: springdoc terpasang tetapi tidak dikonfigurasi dan terblokir security | T2, T18 | `ed99805..96070f2`, `68b7400..a64ef7f` | Sebagian: Swagger hanya aktif bila SWAGGER_ENABLED=true; anotasi @Operation belum lengkap. |
| ENG-13 | Struktur kode frontend: komponen 2.000 baris, kode mati, dan endpoint fiktif | T15 | `b863c62..f5362bb` | Selesai untuk SellerDashboard & kode mati; TypeScript tidak diadopsi. |
| ENG-14 | Tidak ada seed/fixture data, sehingga instalasi baru gagal checkout | T6 | `449ac55..98b7650` | Selesai |
| ENG-15 | Manajemen dependensi frontend berantakan (package.json ganda, self-dependency, paket tak terpakai) | T11 | `b14e0fd..d81d7f4` | Selesai |
| ENG-16 | Linting/formatting tidak ditegakkan dan konvensi penamaan tidak konsisten | T11 | `b14e0fd..d81d7f4` | Selesai |
| ENG-17 | Logging berlebihan dan tidak ada monitoring | T1, T11 | `2572f4b..ed99805`, `b14e0fd..d81d7f4` | Sebagian: show-sql/DEBUG hanya profil dev, console dibuang di build prod; actuator/monitoring belum. |
| ENG-18 | Performa: query N+1 dan tanpa code splitting | T9, T11 | `aeb5d6e..011cd75`, `b14e0fd..d81d7f4` | Selesai: N+1 katalog diganti agregat per halaman + code-splitting per route. |
| ENG-19 | Kebersihan commit dan repo | T18 | `68b7400..a64ef7f` | Sebagian: .DS_Store dibersihkan & README frontend nyata; aturan commit (commitlint/husky) belum. |
