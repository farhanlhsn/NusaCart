/**
 * Alamat backend, dari env VITE_API_BASE_URL (tanpa garis miring di akhir).
 * Nilai pengembangan ada di .env.development. Bila kosong, request memakai origin yang sama
 * dengan frontend (mis. di balik reverse proxy).
 */
export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/+$/, '');

/** URL lengkap untuk berkas dari backend (mis. `/uploads/...`). URL absolut, data:, dan blob: dikembalikan apa adanya. */
export function assetUrl(path) {
  if (!path) return '';
  if (/^(https?:|data:|blob:)/i.test(path)) return path;
  return `${API_BASE_URL}${path.startsWith('/') ? '' : '/'}${path}`;
}

/** Kontak resmi NusaCart: dipakai bersama oleh footer dan halaman Kontak agar selalu sama. */
export const CONTACT = {
  email: 'halo@nusacart.id',
  phoneDisplay: '+62 812 3456 7890',
  phoneDigits: '6281234567890',
  address: 'Bandung, Indonesia',
};
