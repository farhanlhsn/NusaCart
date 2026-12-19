# Keputusan & catatan tertunda — perbaikan menyeluruh

Dokumen ini merekam setiap keputusan (ruling) yang diambil pengendali selama eksekusi rencana, beserta catatan kecil hasil review yang ditunda. Keduanya perlu dibaca pemilik proyek.

## Keputusan (ruling)

- Ruling R1: T3 tests obtain OTP codes by capturing the message passed to the mocked `WhatsAppClient.send` (Mockito ArgumentCaptor); no test-only accessor in `OtpService` — keeps test hooks out of production code — if wrong, tests need a small helper; low cost.
- Ruling R2: T9 deletes `entity/PaymentEntity.java` only if no code references it after T6 — T6 uses ManualTransferProvider instead — if wrong, a table stays unused; negligible.
- Ruling R3: `formatRupiah` returns Intl id-ID currency output with the whitespace between "Rp" and the number removed ("Rp15.000"), consistent everywhere — UI-058 asks for one consistent format — if wrong, a one-line change.
- Ruling R4: Commits per task, each prefixed `[Tahap N]`; stages remain separable by prefix — finer granularity than spec, same separability — if wrong, squash per stage later.
- Ruling R5 (on #3, plan-mandated): add a per-subject cap — spec Tujuan 1 demands "dibatasi jumlah percobaan" and SEC-01 recommends per-email limit; cap: max 5 codes issued per (purpose, subject) per rolling hour AND lock the subject (429) after 15 failed verifications in 24h — cost if wrong: legit users may wait up to 1h after many retries.
- Ruling R6 (on #1): add a server-side grace window — if the presented refresh token matches a row rotated < 30 s ago (derive rotation time from expiredAt − TTL, or equivalent without schema change), return 401 without revoking; true reuse after the window still revokes all. Task 11 additionally serializes refresh across tabs. Spec intent (revoke on theft) preserved — cost if wrong: a stolen token replayed within 30 s isn't detected (still rejected).
- Ruling R7 (re-rule of #2 design): BCrypt check on an unlocked read; then findByEmailForUpdate and require stored hash == the hash just verified (else 401 BadCredentials) before issuing session; lock held only for the short write. Keeps the race fixed without serializing BCrypt. Cost if wrong: a login concurrent with a reset is rejected (user retries).
- Ruling R6 tightening (ruling-compliance): grace only when the presented token is the direct predecessor (store predecessor iat in refresh_tokens.created_at on rotate; grace iff presented iat == stored and rotation < 30 s).
- Ruling R8 (trailer): do not rewrite pushed history (83d45e5 already on remote); fix commits carry the correct trailer; future dispatches state the trailer verbatim — cost: one commit with a wrong co-author line.
- Ruling R9: elevate two reviewer Minors into round 1 because they conflict with spec/clarification: (a) legacy stored URL equal to currentUrl must not block edits (spec anti-goal: don't break existing data); (b) WebConfig must use AppProperties upload dir (controller clarification).
- Ruling R10 (on #3): buyer cancel is REJECTED (422 "Pembayaran sedang diverifikasi penjual. Hubungi penjual untuk membatalkan pesanan.") while paymentStatus=WAITING_CONFIRMATION; seller cancel of PENDING_PAYMENT with buyerMarkedPaidAt != null sets paymentStatus=REFUND_REQUIRED (not CANCELLED); expose `buyerMarkedPaidAt` in OrderResponseDTO. Contract table amended accordingly. — preserves money tracking; cost if wrong: buyer must contact seller to cancel after claiming payment.
- Ruling R11 (elevate Minor #5, spec anti-goal "don't break running system"): DataSeeder ensures an active BANK_TRANSFER payment method exists (check by type, idempotent) even when the table is non-empty; getCheckout/markCheckoutPaid must not fail for orders whose payment method type isn't BANK_TRANSFER (fallback to manual instructions).
- Ruling R12: accept the placeOrder fallback — spec makes manual transfer the only payment mode and the running frontend hard-codes paymentMethodId 1 — Task 14 must list/send only active BANK_TRANSFER methods — cost if wrong: a buyer picking a non-transfer method sees transfer instructions (Task 14 removes that path).
- Ruling R13: resolve #1 via the reviewer's option (b) — binding Task 12 hand-off: EditProfile initial/Cancel values must come from a fresh profile (`refreshProfile()`/GET /api/user/profile), never from the persisted user; Task 12 rewrites EditProfile anyway and its review verifies it — cost if wrong: name-only edit broken between T11 and T12 commits (unreleased branch).
- Ruling R14: elevate Minor #2 (refreshProfile ignores session generation/isAuthenticated → in-flight profile can persist previous account) — it violates carried requirement 2 (in-flight requests must not repopulate after clearSession); elevate Minor #8 (English "Logout"/"User" on profile page) — violates global constraint "UI text in Bahasa Indonesia".
- Ruling R15: final whole-branch review split into 3 parallel opus reviewers (backend, frontend, FE↔BE contract + deploy) because the branch diff is ~2.6 MB (excluding lockfiles/docs), too large for one reviewer context — cost if wrong: cross-area issues between reviewers' scopes could be missed (mitigated by the dedicated contract reviewer).
- Ruling R16 (FE-I3): contact details become env-driven (VITE_CONTACT_*) and channels without values are hidden — the original Kontak page used a team member's personal Gmail/phone and the footer a placeholder; choosing public contact channels is the owner's call — cost if wrong: Kontak page shows "belum dikonfigurasi" until env is set.
- Ruling R17: targeted column widening user_roles.roles ENUM→VARCHAR(32) via idempotent MySQL-only startup step (exception to "no column type changes") — required for the ADMIN role at all; widening is non-destructive — cost if wrong: one ALTER on a small table at startup.
- Ruling R18: block registration/email-change to ADMIN_EMAILS addresses; admin must register before being listed; ADMIN re-synced on refresh; .env.example ADMIN_EMAILS empty — cost if wrong: owner must follow the documented order.
- Ruling R19 (parked): payment-confirmation model (platform account vs seller confirmation) is an owner decision; not changed — surfaced in the final message.
- Ruling R20: timezone cutover — configurable analytics DB storage zone (DB_TIME_ZONE) + README cutover section with two documented policies; no data-migration code — cost if wrong: operator must pick a policy at cutover.

## Catatan kecil yang ditunda

Status: **selesai belakangan**, **sebagian**, atau **terbuka**.

- Task 3: #4 timing oracle on forget_password/login (dummy BCrypt for unknown email; async send). → **terbuka**
- Task 3: #5 resend cooldown check not atomic (parallel sends). → **terbuka**
- Task 3: #6 test gaps (numeric verificationCode coercion, profile password-change success path). → **terbuka**
- Task 3: #7 consumed REGISTRATION OTP rows (with BCrypt hash payload) linger until purge. → **terbuka**
- Task 3: #8 verify-registration doesn't validate 6-digit format (malformed burns an attempt). → **terbuka**
- Task 3: failed send not counted toward hourly cap (flaky gateway edge); stale comment RegistrationFlowTest:124. → **terbuka**
- Task 4: a BCrypt encode before otp verify on every verify-profile-otp attempt (CPU burn; no rate limit there). → **selesai belakangan** — perbaikan akhir (BE-I6)
- Task 4: b cross-site forced logout (check Sec-Fetch-Site/Origin on logout). → **terbuka**
- Task 4: c legacy refresh_token cookie with Path=/ never cleared. → **terbuka**
- Task 4: d hand-built 429 JSON in RateLimitFilter may drift from GlobalExceptionHandler. → **terbuka**
- Task 4: e noisy WARN/ERROR in test output. → **terbuka**
- Task 4: f per-IPv4 login limit vs carrier-grade NAT (plan-level; raise with user). → **terbuka**
- Task 4: rotation time derived from expiredAt − current TTL skews if refresh TTL config changes. → **terbuka**
- Task 4: OSIV-specific behavior of login phase 2 not pinned by a MockMvc test. → **terbuka**
- Task 4: login response fields may be one BCrypt-duration stale under OSIV (nothing written). → **terbuka**
- Task 5: WebP accepted on 12-byte header, not resized/EXIF-stripped (validate VP8/VP8L/VP8X chunk + RIFF size). → **terbuka**
- Task 5: no test for rollback after deletion scheduled (BE-50 scenario with bad idCategory). → **terbuka**
- Task 5: decompression bomb — check dimensions via ImageReader before decode (pre-existing). → **selesai belakangan** — perbaikan akhir (BE-M6)
- Task 5: shared legacy files deleted from one owner (re-check isReferenced after commit). → **terbuka**
- Task 5: nits (test naming, unused @Slf4j, "dikompres" message for WebP). → **terbuka**
- Task 6: #4 lock-order inversion checkout (promo→products) vs restoreInventory (products→promo) → possible deadlock 500; call incrementUsage first. → **selesai belakangan** — Tugas 6 putaran 1 (kunci promo lebih dulu)
- Task 6: #6 grandTotal includes cancelled sub-orders while paymentInstructions.amount excludes them. → **terbuka**
- Task 6: #7 DiscountDTO primitives usageLimit/valid serialize as 0/false in order responses → Task 8 (make nullable/omit). → **selesai belakangan** — Tugas 8 (DTO nullable)
- Task 6: #8 items:[null] → NPE 500 (add @NotNull on list elements). → **selesai belakangan** — perbaikan akhir (BE-M3)
- Task 6: #9 id-only equality for unsaved entities; @ToString on OrderEntity includes user→password hash. → **sebagian** — sebagian: hash password dikeluarkan dari toString UserEntity (BE-M2); equality id-only tetap
- Task 6: #10 no test for transitioning a legacy order (null checkoutId); comment that H2 test doesn't prove MySQL concurrency. → **terbuka**
- Task 6: lockForTransition locks promo row on every transition (serializes popular-promo orders). → **terbuka**
- Task 6: DataSeeder reactivates an old inactive BANK_TRANSFER row (old name/description resurface). → **terbuka**
- Task 6: global 409 lock-failure message "Pesanan sedang diproses…" shown for non-order endpoints too (wording). → **terbuka**
- Task 7: #1 lockForTransition before ownership check — any authenticated user can lock any checkout/promo row via tracking POST (DoS on popular promo); check ownership with plain read first. [prioritize in final fix wave] → **selesai belakangan** — perbaikan akhir (BE-I4)
- Task 7: #2 tracking POST 403-vs-404 enumeration inconsistent with GET. → **selesai belakangan** — perbaikan akhir (BE-I4)
- Task 7: #3 storeOf fallback vs list query MIN(id) disagree for legacy orders with null product/toko on first item. → **terbuka**
- Task 7: #4 expiry job no batch limit; failing order re-logs ERROR every 60s; no index on (order_status,payment_status,payment_deadline). → **terbuka**
- Task 7: #5 job failure-isolation and re-check-under-lock untested. → **terbuka**
- Task 7: #6 huge page number → 500 (offset overflow); cap page. → **selesai belakangan** — perbaikan akhir (BE-M4)
- Task 7: #7 seller list N+1 via toResponseDTO (bounded by size 100). → **terbuka**
- Task 7: #9 expiry test depends on global DB state. → **terbuka**
- Task 8: delete promo races concurrent checkout (FK → 500); use lockByPromoCode in delete/update. → **selesai belakangan** — hapus promo mengunci baris promo lebih dulu
- Task 8: updatePromotion unlocked read-modify-write can overwrite concurrent decrementUsage. → **selesai belakangan** — perbaikan akhir (BE-I3)
- Task 8: PUT requires promoCode in body though ignored; mismatch silently accepted. → Task 15 FE must send promoCode. → **selesai belakangan** — Tugas 15 (frontend mengirim promoCode)
- Task 8: DiscountAdminTest leaks rows into shared H2; delete response lacks `deactivated` flag. → **terbuka**
- Task 9: soft-deleted product still blocks reuse of its name (409); exclude inactive or point to reactivation. → **terbuka**
- Task 9: inactive product detail publicly reachable by id (FE must handle isActive:false) → Task 13. → **selesai belakangan** — Tugas 13 (halaman menampilkan "Produk tidak tersedia")
- Task 9: legacy users with multiple carts — add/checkout use oldest cart only. → **terbuka**
- Task 9: store name/email uniqueness not race-safe across users (no unique index). → **terbuka**
- Task 9: wishlist 409/404 and store-delete-with-orders branch untested. → **terbuka**
- Task 9: nits (unused @Slf4j, mixed @Transactional imports, duplicated owner check, createStoreFor RC requirement only in Javadoc). → **terbuka**
- Task 10: #2 primary-address invariants under concurrent same-user writes (lock findActiveByUser on write paths). → **terbuka**
- Task 10: #3 chat table lacks (sender_id,receiver_id) indexes. → **terbuka**
- Task 10: #4 any DataIntegrityViolation on review insert reported as "already reviewed". → **terbuka**
- Task 10: #5 two test assertions can't fail on JSON null (asText "null"). → **terbuka**
- Task 10: #6 repeated chat reports not throttled (BE-39 partial). → **terbuka**
- Task 10: #7 'today' growth compares unlike hours (document). → **terbuka**
- Task 10: #8 test fixture duplication; #9 "Unhandled exception" line in suite log (baseline) — track. → **terbuka**
- Task 11: refresh network/5xx failure rejects with refresh's error, not the original request's. → **terbuka**
- Task 11: global 403 toast fires for every 403 (no per-request opt-out). → **terbuka**
- Task 11: SellerDashboard double fetch on load (user object swap). → **terbuka**
- Task 11: Modal nested overflow restore / document-level Escape / replaced confirm focus. → **terbuka**
- Task 11: tentang.jsx hero logo lazy-loaded above the fold; duplicated fakeServer test helper. → **selesai belakangan** — Tugas 17 (logo eager)
- Task 12: AuthBanner animation translate mismatch. → **terbuka**
- Task 12: EditProfile doesn't validate new password length (≥8) before sending OTP. → **terbuka**
- Task 12: VerifyRegistrationPage hides code input without token; wrong copy after unverified login (no OTP sent); 429 on update phone/email doesn't start countdown. → **terbuka**
- Task 12: forgot-password step 2 has no resend button. → **selesai belakangan** — tombol "Kirim ulang kode" dengan jeda 60 detik
- Task 12: field errors shown twice (getErrorMessage + inline). → **terbuka**
- Task 12: weak tests (50 ms wait; no EMAIL/429/stale-overwrite tests); unused useRegisterStore. → **terbuka**
- Task 13: ReviewSection eligibility fetches full GET /api/orders per product view (plan-mandated; consider backend flag). → **terbuka**
- Task 13: reviewStore pending-request guard swallows force refetch after write. → **terbuka**
- Task 13: wishlist toggle patches only productStore (searchStore cache stale). → **terbuka**
- Task 13: shared productStore.loading for list+detail. → **terbuka**
- Task 14: #1 cart refetch wipes pending debounced qty edit → PUT sends old value. → **selesai belakangan** — perbaikan akhir (FE-M9)
- Task 14: #2 no "Lihat Pembayaran" link for WAITING_CONFIRMATION orders. → **selesai belakangan** — perbaikan akhir (FE-I5)
- Task 14: #3 mark-paid/checkout failure (409/422) leaves page stale — reload in catch. → **selesai belakangan** — perbaikan akhir (FE-I5)
- Task 14: #4 REFUND_REQUIRED banner on PaymentPage lacks refund guidance. → **selesai belakangan** — perbaikan akhir (FE-I4)
- Task 14: #5 "Pilih Semua" two clicks with inactive items; #6 stock clamp gaps for stock 0/null. → **terbuka**
- Task 14: #7 dead/duplicate code (discountStore.calculateDiscountAmount, trackingStore.getTrackingTimeline, cartStore getProductsByStore/getSubtotal/getCheckedItems, PaymentPage deadline parse duplicate). → **sebagian** — sebagian: discountStore dihapus (Tugas 15) dan metode mati dipangkas (FE-M5)
- Task 14: #8 test gaps (CartPage remove asserts nothing; PaymentPage zoneless LocalDateTime; mark-paid double click). → **terbuka**
- Task 15: #2 AnalyticsTab no stale-response guard on period switch. → **terbuka**
- Task 15: #3 "Tanpa kategori" on edit is a no-op (backend ignores null) — disable/hint. → **terbuka**
- Task 15: #4 out-of-range page shows empty state without pager/refresh. → **terbuka**
- Task 15: #5 OrdersTab error test doesn't assert the message. → **terbuka**
- Task 15: #6 CategoriesTab empty-state flash + double fetch. → **terbuka**
- Task 15: #7 403 in ship/cancel modal shown twice. → **terbuka**
- Task 16: poll response can drop just-sent message for ≤5 s (flicker). → **terbuka**
- Task 16: fetchConversations no in-flight guard; hung request pins inFlightHistory (no axios timeout?); shared historyLoading flag. → **sebagian** — sebagian: guard in-flight daftar percakapan ditambahkan (Tugas 16)
- Task 16: openTokoConversation can override manual selection; ChatArea ignores notice when current set. → **terbuka**
- Task 16: OrderHistoryPage ignores ?highlight=; attachment menu only when partner has tokoId; Enter-to-send ignores IME composition. → **sebagian** — sebagian: lampiran pesanan untuk seller diarahkan ke /seller/orders (FE-M2)
- Task 16: fetchConversations IIFE finally reads `promise` in TDZ if conversations() throws synchronously (theoretical). → **terbuka**
- Task 17: Button danger variant identical to primary after brand sweep. → **terbuka**
- Task 17: Privacy.jsx privacy@nusacart.com vs CONTACT.email; placeholder contact/social values to confirm. → **selesai belakangan** — perbaikan akhir (FE-I3; tautan media sosial masih placeholder)
- Task 17: scroll-mt-24 < desktop navbar height (use var(--navbar-h)). → **selesai belakangan** — perbaikan akhir (FE-M7)
- Task 17: unverifiable claims ("monitoring 24/7", Visi/Misi, "Marketplace tepercaya"); Visi/Misi cards not brand tokens. → **terbuka**
- Task 17: FAQ aria-controls target absent when collapsed; h3 → span lost heading. → **terbuka**
- Task 18: compose PAYMENT_MANUAL_* default ATUR_DI_ENV (not fail-fast); backend connects as root; no backend healthcheck; /uploads lacks X-Forwarded-*; swagger not proxied; FE .env.example comment vs default. → **sebagian** — sebagian: PAYMENT_MANUAL_* wajib (Tugas 18) dan header X-Forwarded di /uploads (CD-C1); sisanya terbuka

## Catatan dari review akhir (masih terbuka)

- `originalStock`/`originalUsageLimit` opsional: klien yang tidak mengirimnya masih bisa menimpa stok/kuota dengan nilai basi (frontend selalu mengirim).
- PaymentPage: panduan refund + "Hubungi Penjual" hanya tampil bila seluruh checkout batal/kedaluwarsa; riwayat pesanan sudah menanganinya per pesanan.
- Tombol "Muat ulang" untuk 409 stok/kuota dikenali dari teks pesan server (regex).
- ~~Kebijakan cutover zona waktu (a) butuh mengubah `DB_URL`, tetapi `docker-compose.yml` menulis `DB_URL` secara langsung.~~ Selesai: URL DB di compose bisa ditimpa lewat `COMPOSE_DB_URL` di `.env`.
- ~~Tautan media sosial di footer masih placeholder.~~ Selesai: diambil dari env `VITE_SOCIAL_*`; yang kosong disembunyikan.
- `OtpPhoneThrottle` dan rate limiter in-memory per instance (tidak berlaku bersama untuk deployment multi-instance).
- Pelebaran kolom `user_roles.roles` (R17) sudah diuji sekali melawan MySQL 8.0 sungguhan: skema dibuat oleh versi `main`, diisi data lama, lalu versi ini dijalankan di atasnya; login, alur pesanan penuh, pesanan lama, hapus promo, dan checkout bersamaan (tanpa stok minus) berjalan. **Masih terbuka:** jalur lewat Docker/nginx (CD-C1) belum dijalankan, dan belum dicoba dengan dump produksi asli.
- Rahasia lama tetap ada di riwayat git; wajib dirotasi (lihat README).
- Model konfirmasi pembayaran (R19) menunggu keputusan pemilik.
- Berkas unggahan contoh tidak lagi dilacak git (`uploads/`, `backend/uploads/`); `git pull` menghapusnya dari salinan kerja, jadi instalasi yang masih menyajikan berkas dari folder itu perlu menyalinnya dulu (masih ada di riwayat git).
- Sisa `npm audit` hanya di dependensi dev (vitest 3 → perlu naik versi mayor); dependensi produksi bersih.
