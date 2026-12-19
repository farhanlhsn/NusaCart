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

const clean = (value) => (typeof value === 'string' ? value.trim() : '');

/**
 * Kontak resmi dari env build (`VITE_CONTACT_EMAIL`, `VITE_CONTACT_WHATSAPP` berupa digit mis. 628xxx,
 * `VITE_CONTACT_PHONE_DISPLAY`, `VITE_CONTACT_ADDRESS`). Saluran yang kosong tidak ditampilkan di mana pun;
 * `configured` false bila tidak ada satu pun.
 */
export function buildContact(env = {}) {
  const email = clean(env.VITE_CONTACT_EMAIL);
  const whatsapp = clean(env.VITE_CONTACT_WHATSAPP).replace(/\D/g, '');
  const phoneDisplay = clean(env.VITE_CONTACT_PHONE_DISPLAY) || (whatsapp ? `+${whatsapp}` : '');
  const address = clean(env.VITE_CONTACT_ADDRESS);
  return { email, whatsapp, phoneDisplay, address, configured: Boolean(email || whatsapp || phoneDisplay || address) };
}

/** Kontak resmi NusaCart: dipakai bersama oleh footer, halaman Kontak, Tentang, dan Kebijakan Privasi. */
export const CONTACT = buildContact(import.meta.env);

const SOCIAL_CHANNELS = [
  { key: 'instagram', env: 'VITE_SOCIAL_INSTAGRAM', label: 'Instagram NusaCart' },
  { key: 'twitter', env: 'VITE_SOCIAL_TWITTER', label: 'Twitter NusaCart' },
  { key: 'facebook', env: 'VITE_SOCIAL_FACEBOOK', label: 'Facebook NusaCart' },
  { key: 'youtube', env: 'VITE_SOCIAL_YOUTUBE', label: 'YouTube NusaCart' },
];

/**
 * Tautan media sosial resmi dari env build (`VITE_SOCIAL_INSTAGRAM`, `VITE_SOCIAL_TWITTER`,
 * `VITE_SOCIAL_FACEBOOK`, `VITE_SOCIAL_YOUTUBE`), masing-masing URL https lengkap. Yang kosong atau bukan
 * URL http(s) tidak ditampilkan, sehingga footer tidak pernah menaut ke akun yang bukan milik pengelola.
 */
export function buildSocials(env = {}) {
  return SOCIAL_CHANNELS
    .map(({ key, env: name, label }) => ({ key, label, href: clean(env[name]) }))
    .filter((social) => /^https?:\/\/\S+$/i.test(social.href));
}

export const SOCIALS = buildSocials(import.meta.env);

/** Tautan `tel:` dari nomor WhatsApp, atau dari tampilan telepon bila hanya itu yang diisi; kosong bila tidak ada. */
export function phoneHref(contact) {
  if (contact.whatsapp) return `tel:+${contact.whatsapp}`;
  const dialable = (contact.phoneDisplay ?? '').replace(/[^\d+]/g, '');
  return dialable ? `tel:${dialable}` : '';
}
