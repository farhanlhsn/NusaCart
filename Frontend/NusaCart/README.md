# NusaCart Frontend

React 18 + Vite + TailwindCSS + Zustand. Backend (Spring Boot) ada di `../../backend`; panduan lengkap di [README root](../../README.md).

## Prasyarat
Node.js 22 dan backend NusaCart berjalan (default `http://localhost:6060`).

## Environment
| Variabel | Keterangan |
|---|---|
| `VITE_API_BASE_URL` | Alamat backend tanpa garis miring di akhir. Kosongkan bila frontend dan API satu origin (mis. di balik nginx/reverse proxy). |
| `VITE_CONTACT_EMAIL` | Email resmi (footer, Kontak, Tentang, Kebijakan Privasi). Kosong = tidak ditampilkan. |
| `VITE_CONTACT_WHATSAPP` | Nomor WhatsApp, hanya digit dengan kode negara (mis. `6281xxxxxxxxx`); dipakai untuk tautan `wa.me` dan `tel:`. |
| `VITE_CONTACT_PHONE_DISPLAY` | Opsional: tampilan nomor (mis. `+62 81x xxxx xxxx`); bawaan `+<VITE_CONTACT_WHATSAPP>`. |
| `VITE_CONTACT_ADDRESS` | Alamat/lokasi yang ditampilkan. |

`npm run dev` memakai `.env.development` (`http://localhost:6060`). Untuk nilai lain, buat `.env.development.local` atau `.env.production.local` (lihat `.env.example`). Nilai ini tertanam saat build.

Kontak tidak punya nilai bawaan: saluran yang tidak diisi disembunyikan, dan bila semuanya kosong halaman Kontak menampilkan "Kontak belum dikonfigurasi". Di Docker, isi variabel `VITE_CONTACT_*` di `.env` root; compose meneruskannya sebagai build arg.

## Skrip
```bash
npm ci               # pasang dependensi sesuai package-lock.json
npm run dev          # dev server di http://localhost:5173
npm run build        # build produksi ke dist/
npm run preview      # pratinjau hasil build
npm run lint -- --max-warnings=0   # ESLint (CI gagal bila ada peringatan)
npm test             # vitest run (sekali jalan)
```

## Tes
Vitest + Testing Library (jsdom). File tes `*.test.js(x)` berada di samping file yang diuji; setup di `src/test/setup.js`.

## Docker
```bash
docker build -t nusacart-frontend --build-arg VITE_API_BASE_URL= \
  --build-arg VITE_CONTACT_EMAIL=halo@contoh.id --build-arg VITE_CONTACT_WHATSAPP=6281xxxxxxxxx .
```
Image memakai nginx (port 8080, non-root) dengan fallback SPA (`try_files $uri /index.html`), cache panjang untuk `/assets/` (nama berkas ber-hash), `index.html` tanpa cache, gzip, dan meneruskan `/api/` dan `/uploads/` ke host `backend:6060` (dengan `Host` beserta port dan `X-Forwarded-*`, agar pemeriksaan CORS backend melihat origin publik). Biasanya dijalankan lewat `docker compose up --build` dari root repositori.

## Struktur singkat
`src/pages` (halaman dan rute), `src/features/seller` (dashboard seller), `src/components` (komponen bersama, `ui/`), `src/stores` (Zustand), `src/services/api.js` (klien Axios), `src/config.js` (`API_BASE_URL`, `assetUrl`, `CONTACT`).
