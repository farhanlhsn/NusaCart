/** Opsi urutan katalog; `sortBy`/`sortDirection` sesuai parameter backend (kosong = terbaru dulu). */
export const SORT_OPTIONS = [
  { value: 'newest', label: 'Terbaru', sortBy: '', sortDirection: '' },
  { value: 'price-asc', label: 'Harga Terendah', sortBy: 'price', sortDirection: 'asc' },
  { value: 'price-desc', label: 'Harga Tertinggi', sortBy: 'price', sortDirection: 'desc' },
  { value: 'name-asc', label: 'Nama A-Z', sortBy: 'name', sortDirection: 'asc' },
  { value: 'name-desc', label: 'Nama Z-A', sortBy: 'name', sortDirection: 'desc' },
];

/** Parameter `sortBy`/`sortDirection` untuk nilai opsi urutan di atas. */
export function sortParams(value) {
  const option = SORT_OPTIONS.find((o) => o.value === value) ?? SORT_OPTIONS[0];
  return { sortBy: option.sortBy, sortDirection: option.sortDirection };
}

/** Ikon dan warna kategori umum (tampilan saja; nama kategori datang dari backend). */
const CATEGORY_STYLE = {
  ELEKTRONIK: { icon: '📱', color: 'bg-gradient-to-r from-blue-500 to-cyan-500' },
  FURNITUR: { icon: '🏠', color: 'bg-gradient-to-r from-yellow-500 to-amber-500' },
  PAKAIAN: { icon: '👗', color: 'bg-gradient-to-r from-pink-500 to-rose-500' },
  MAKANAN_MINUMAN: { icon: '🍕', color: 'bg-gradient-to-r from-amber-500 to-orange-500' },
  KESEHATAN_KECANTIKAN: { icon: '💊', color: 'bg-gradient-to-r from-emerald-500 to-green-500' },
  OLAHRAGA_OUTDOOR: { icon: '⚽', color: 'bg-gradient-to-r from-brand-600 to-orange-500' },
  MAINAN_HOBI: { icon: '🎨', color: 'bg-gradient-to-r from-purple-500 to-indigo-500' },
  RUMAH_TANGGA: { icon: '🏡', color: 'bg-gradient-to-r from-yellow-500 to-amber-500' },
  PERHIASAN_AKSESORIS: { icon: '💍', color: 'bg-gradient-to-r from-pink-400 to-yellow-400' },
  OTOMOTIF: { icon: '🚗', color: 'bg-gradient-to-r from-gray-500 to-slate-500' },
  BUKU_ALAT_TULIS: { icon: '📚', color: 'bg-gradient-to-r from-green-400 to-blue-400' },
  LAINNYA: { icon: '📦', color: 'bg-gradient-to-r from-gray-500 to-slate-500' },
};
const DEFAULT_STYLE = { icon: '🛍️', color: 'bg-gradient-to-r from-gray-500 to-slate-500' };

export const categoryStyle = (value) => CATEGORY_STYLE[value] ?? DEFAULT_STYLE;

/** Tautan masuk dengan kembali ke halaman saat ini setelah login. */
export const loginRedirect = (pathname, search = '') => `/login?redirect=${encodeURIComponent(pathname + search)}`;

export const EMPTY_FILTERS = { generalCategory: '', minPrice: '', maxPrice: '', sort: 'newest' };

/** Pesan galat rentang harga filter, atau '' bila sah. */
export function priceRangeError({ minPrice, maxPrice }) {
  if (minPrice !== '' && maxPrice !== '' && Number(minPrice) > Number(maxPrice)) {
    return 'Harga minimum tidak boleh lebih besar dari harga maksimum.';
  }
  return '';
}

/** Nomor halaman 1-based ringkas dengan elipsis, mis. [1, '...', 4, 5, 6, '...', 20]. */
export function pageNumbers(current, total, delta = 1) {
  if (total <= 1) return [1];
  const pages = [1];
  const from = Math.max(2, current - delta);
  const to = Math.min(total - 1, current + delta);
  if (from > 2) pages.push('...');
  for (let p = from; p <= to; p += 1) pages.push(p);
  if (to < total - 1) pages.push('...');
  pages.push(total);
  return pages;
}
