import axios from 'axios';
import { API_BASE_URL } from '../config';
import { notify } from '../lib/notify';

/**
 * Satu-satunya klien HTTP aplikasi. Autentikasi memakai cookie HttpOnly (`access_token` 15 menit,
 * `refresh_token` 7 hari di path /api/auth), jadi tidak ada header Authorization.
 *
 * Opsi tambahan per request:
 * - `skipAuthRedirect: true` — bila sesi ternyata berakhir, jangan jalankan penanganan global
 *   (notifikasi + keluar); pemanggil yang memutuskan.
 */
const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  timeout: 60000,
});

// ========================
// HELPER RESPONS
// ========================

/** Body respons. Amplop lama `{status:"success", message, data}` dibuka menjadi `data`. */
export function unwrap(res) {
  const body = res?.data;
  if (body && typeof body === 'object' && !Array.isArray(body) && body.status === 'success' && 'data' in body) {
    return body.data;
  }
  return body;
}

/** Pesan galat per field dari error validasi backend (`fieldErrors`), atau objek kosong. */
export function getFieldErrors(err) {
  const fieldErrors = err?.response?.data?.fieldErrors;
  return fieldErrors && typeof fieldErrors === 'object' ? fieldErrors : {};
}

/** Pesan galat untuk ditampilkan ke pengguna; `fallback` bila backend tidak memberi pesan. */
export function getErrorMessage(err, fallback = 'Terjadi kesalahan. Silakan coba lagi.') {
  const data = err?.response?.data;
  const message = data && typeof data === 'object' && typeof data.message === 'string' ? data.message.trim() : '';
  const details = Object.values(getFieldErrors(err)).filter((v) => typeof v === 'string' && v);
  if (details.length) return message ? `${message}: ${details.join('; ')}` : details.join('; ');
  return message || fallback;
}

// ========================
// SESI: REFRESH TOKEN
// ========================

const REFRESH_LOCK = 'nusacart-refresh';
const SESSION_MARKER_KEY = 'nusacart:sessionRefreshedAt';

let authHandlers = {
  isAuthenticated: () => false,
  onSessionExpired: () => {},
};

/** Dipanggil authStore: status login saat ini dan tindakan saat sesi dipastikan berakhir. */
export function configureAuthHandlers(handlers) {
  authHandlers = { ...authHandlers, ...handlers };
}

// Penanda "cookie sesi terakhir diperbarui" bersama semua tab: `<epoch ms>:<acak>`. Berubah setiap login/refresh,
// jadi perbandingan string tepat walau dua kejadian jatuh di milidetik yang sama.
let memoryMarker = '';

function readSessionMarker() {
  try {
    return localStorage.getItem(SESSION_MARKER_KEY) ?? '';
  } catch {
    return memoryMarker;
  }
}

const markerTime = (marker) => Number(marker.split(':')[0]) || 0;

/** Catat bahwa cookie sesi baru saja diperbarui (setelah login atau refresh); dibaca semua tab. */
export function markSessionFresh() {
  memoryMarker = `${Date.now()}:${Math.random().toString(36).slice(2, 10)}`;
  try {
    localStorage.setItem(SESSION_MARKER_KEY, memoryMarker);
  } catch {
    // localStorage tidak tersedia: koordinasi antar tab dilewati
  }
}

// Tanpa Web Locks, refresh tetap diserialkan di dalam tab ini.
let tabQueue = Promise.resolve();

/**
 * Refresh token diserialkan antar tab dengan Web Locks: backend menolak (401) refresh kedua yang memakai
 * cookie lama, jadi dua tab tidak boleh me-refresh bersamaan. Tanpa Web Locks hanya diserialkan di tab ini;
 * sisa balapan antar tab ditangani interceptor dengan mengulang request asli sekali.
 */
function withRefreshLock(task) {
  if (typeof navigator !== 'undefined' && navigator.locks?.request) {
    return navigator.locks.request(REFRESH_LOCK, task);
  }
  const run = tabQueue.then(task);
  tabQueue = run.catch(() => {});
  return run;
}

const inFlight = { forced: null, proactive: null };

/**
 * Perbarui cookie sesi; pemanggil dengan mode yang sama di tab ini berbagi satu promise.
 * - Tanpa opsi (dipakai interceptor setelah 401): di dalam kunci, dilewati bila tab ini atau tab lain sudah
 *   me-refresh sejak permintaan dibuat (cookie dipakai bersama semua tab).
 * - `ifOlderThan` (ms, refresh proaktif): dilewati bila refresh terakhir lebih baru dari batas itu.
 */
export function refreshSession({ ifOlderThan } = {}) {
  const mode = ifOlderThan === undefined ? 'forced' : 'proactive';
  if (!inFlight[mode]) {
    const markerAtRequest = readSessionMarker();
    inFlight[mode] = withRefreshLock(async () => {
      const marker = readSessionMarker();
      const skip = mode === 'proactive' ? Date.now() - markerTime(marker) < ifOlderThan : marker !== markerAtRequest;
      if (skip) return;
      await api.post('/api/auth/refresh', null, { timeout: 10000 });
      markSessionFresh();
    }).finally(() => {
      inFlight[mode] = null;
    });
  }
  return inFlight[mode];
}

const isAuthEndpoint = (url = '') => /(^|\/)api\/auth\//.test(url);

api.interceptors.request.use((config) => {
  config._sessionMarker = readSessionMarker();
  return config;
});

api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const config = error.config;
    const status = error.response?.status;
    if (!config || isAuthEndpoint(config.url)) return Promise.reject(error);

    if (status === 401 && authHandlers.isAuthenticated()) {
      if (config._authRetried) {
        if (!config.skipAuthRedirect) authHandlers.onSessionExpired();
        return Promise.reject(error);
      }
      config._authRetried = true;
      // Bila cookie sudah diperbarui setelah request ini dikirim, cukup ulangi request-nya.
      if (readSessionMarker() === config._sessionMarker) {
        try {
          await refreshSession();
        } catch (refreshError) {
          // 401: cookie mungkin sudah dirotasi tab lain, jadi request asli tetap diulang sekali.
          if (refreshError.response?.status !== 401) return Promise.reject(refreshError);
        }
      }
      return api(config);
    }

    if (status === 403) {
      notify.error(getErrorMessage(error, 'Anda tidak memiliki akses untuk melakukan tindakan ini.'), { id: 'forbidden' });
    }
    return Promise.reject(error);
  },
);

// ========================
// PHONE UTILITIES
// ========================

/** Nomor internasional (628xxx) menjadi format lokal (08xxx). */
export const formatPhoneNumberForDisplay = (phoneNumber) => {
  if (!phoneNumber) return '';
  if (phoneNumber.startsWith('62')) return '0' + phoneNumber.substring(2);
  return phoneNumber;
};

/** Samarkan nomor telepon, mis. 081234567890 → 0812****7890. */
export const maskPhoneNumber = (phoneNumber) => {
  if (!phoneNumber) return '';
  const formatted = formatPhoneNumberForDisplay(phoneNumber);
  if (formatted.length < 8) return formatted;
  return formatted.substring(0, 4) + '*'.repeat(formatted.length - 8) + formatted.substring(formatted.length - 4);
};

// ========================
// AUTH
// ========================
export const authAPI = {
  login: (data) => api.post('/api/auth/login', data),
  register: (data) => api.post('/api/auth/register', data),
  /** `{email, verificationCode}` — kode 6 digit sebagai string. */
  verifyRegistration: (data) => api.post('/api/auth/verify-registration', data),
  /** `{email, registrationToken}` */
  resendRegistrationOTP: (data) => api.post('/api/auth/resend-registration-otp', data),
  /** `{email, registrationToken, newPhoneNumber}` */
  updatePhoneRegistration: (data) => api.post('/api/auth/update-phone-registration', data),
  /** `{oldEmail, newEmail, registrationToken}` */
  updateEmailRegistration: (data) => api.post('/api/auth/update-email-registration', data),
  /** `{email, registrationToken}` */
  getRegistrationInfo: (data) => api.post('/api/auth/get-registration-info', data),
  logout: () => api.post('/api/auth/logout'),
  refresh: () => refreshSession(),
  /** `{email}` — selalu 200 dengan pesan generik. */
  forgotPassword: (data) => api.post('/api/auth/forget_password', data),
  /** `{email, otp}` → `{resetToken}` */
  verifyResetOtp: (data) => api.post('/api/auth/verify_reset_otp', data),
  /** `{resetToken, newPassword}` */
  resetPassword: (data) => api.post('/api/auth/reset_password', data),
};

// ========================
// USER / PROFIL
// ========================
export const userAPI = {
  getProfile: (config) => api.get('/api/user/profile', config),
  /** Hanya `name`; email, nomor HP, dan password lewat OTP. */
  updateProfile: (data) => api.put('/api/user/update_profile', data),
  /** `{changeType: PHONE|EMAIL|PASSWORD, currentPassword, newEmail?, newPhoneNumber?}` */
  requestProfileOtp: (data) => api.post('/api/user/request-profile-otp', data),
  /** `{changeType, verificationCode (6 digit string), updateData?: {newPassword, confirmPassword}}` */
  verifyProfileOtp: (data) => api.post('/api/user/verify-profile-otp', data),
};

export const sellerAPI = {
  register: (data) => api.post('/api/seller/register', data),
};

// ========================
// KATALOG
// ========================
export const generalCategoryAPI = {
  getAll: () => api.get('/api/general-categories'),
};

export const categoryAPI = {
  getAll: (page = 0, size = 10) => api.get('/api/categories', { params: { page, size } }),
  getById: (id) => api.get(`/api/categories/${id}`),
  getByTokoId: (tokoId, page = 0, size = 10) => api.get(`/api/categories/toko/${tokoId}`, { params: { page, size } }),
  getMyCategories: (page = 0, size = 10) => api.get('/api/categories/my-categories', { params: { page, size } }),
  search: (name, page = 0, size = 10) => api.get('/api/categories/search', { params: { name, page, size } }),
  create: (data) => api.post('/api/categories', data),
  update: (id, data) => api.put(`/api/categories/${id}`, data),
  delete: (id) => api.delete(`/api/categories/${id}`),
};

/** Buang parameter kosong agar tidak terkirim sebagai `?minPrice=` dsb. */
const cleanParams = (params = {}) =>
  Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''));

export const productAPI = {
  /**
   * Daftar produk publik → `{content, page, size, totalElements, totalPages}`.
   * params: page, size, categoryId, tokoId, minPrice, maxPrice, minStock, productName, generalCategory,
   * sortBy, sortDirection.
   */
  list: (params = {}) => api.get('/api/products', { params: cleanParams(params) }),
  getById: (id) => api.get(`/api/products/${id}`),
  /** params: name, page, size, sortBy, sortDirection → objek halaman. */
  search: (params = {}) => api.get('/api/products/search', { params: cleanParams(params) }),
  /** Produk milik seller yang login. params: search, page, size → objek halaman. */
  my: (params = {}) => api.get('/api/products/my', { params: cleanParams(params) }),
  /** FormData berisi `productData` (JSON string) dan `images` (opsional). */
  create: (formData) => api.post('/api/products', formData),
  /** FormData berisi `productData` (JSON string, boleh memuat `existingImageUrls`) dan `images` (opsional). */
  update: (id, formData) => api.put(`/api/products/${id}`, formData),
  /** Soft delete (produk dinonaktifkan). */
  delete: (id) => api.delete(`/api/products/${id}`),
};

export const tokoAPI = {
  getAll: (page = 0, size = 10) => api.get('/api/toko', { params: { page, size } }),
  getById: (id) => api.get(`/api/toko/${id}`),
  getMyStores: () => api.get('/api/toko/my-stores'),
  search: (name, page = 0, size = 10) => api.get('/api/toko/search', { params: cleanParams({ name: name?.trim(), page, size }) }),
  update: (id, data) => api.put(`/api/toko/${id}`, data),
  delete: (id) => api.delete(`/api/toko/${id}`),
};

// ========================
// KERANJANG & PESANAN
// ========================
export const cartAPI = {
  get: () => api.get('/api/cart'),
  add: (data) => api.post('/api/cart', data),
  updateQuantity: (id, quantity) => api.put(`/api/cart/${id}`, null, { params: { quantity } }),
  remove: (id) => api.delete(`/api/cart/${id}`),
};

export const orderAPI = {
  /** `{addressId, paymentMethodId, promoCode?, items:[{productId, quantity}]}` → CheckoutResponseDTO */
  place: (data) => api.post('/api/orders', data),
  getAll: () => api.get('/api/orders'),
  getById: (id) => api.get(`/api/orders/${id}`),
  getCheckout: (checkoutId) => api.get(`/api/orders/checkout/${encodeURIComponent(checkoutId)}`),
  /** Pembeli menandai sudah transfer → pembayaran menunggu konfirmasi seller. */
  markCheckoutPaid: (checkoutId) => api.put(`/api/orders/checkout/${encodeURIComponent(checkoutId)}/mark-paid`),
  cancel: (id, reason) => api.put(`/api/orders/${id}/cancel`, reason ? { reason } : {}),
  complete: (id) => api.put(`/api/orders/${id}/complete`),
};

export const sellerOrderAPI = {
  /** params: status, page, size → `{content, page, size, totalElements, totalPages}` */
  list: (params = {}) => api.get('/api/seller/orders', { params: cleanParams(params) }),
  confirmPayment: (id) => api.put(`/api/seller/orders/${id}/confirm-payment`),
  process: (id) => api.put(`/api/seller/orders/${id}/process`),
  ship: (id, { courier, trackingNumber }) => api.put(`/api/seller/orders/${id}/ship`, { courier, trackingNumber }),
  deliver: (id) => api.put(`/api/seller/orders/${id}/deliver`),
  cancel: (id, reason) => api.put(`/api/seller/orders/${id}/cancel`, { reason }),
};

export const paymentMethodAPI = {
  getAll: () => api.get('/api/payment-methods'),
  getActive: () => api.get('/api/payment-methods/active'),
  getByType: (type) => api.get('/api/payment-methods/by-type', { params: { type } }),
};

export const trackingAPI = {
  getByOrder: (orderId) => api.get(`/api/tracking/${orderId}`),
  /** Seller pemilik toko; `status` harus sama dengan status pesanan saat ini. */
  add: (orderId, data) => api.post(`/api/tracking/${orderId}`, data),
};

/** Alamat memakai properti `isUtama`. */
export const addressAPI = {
  getAll: () => api.get('/api/address'),
  create: (data) => api.post('/api/address/new_address', data),
  update: (id, data) => api.put(`/api/address/update_address/${id}`, data),
  delete: (id) => api.delete(`/api/address/remove_address/${id}`),
  setMain: (id) => api.put(`/api/address/set_main/${id}`),
};

export const wishlistAPI = {
  getAll: () => api.get('/api/wishlist'),
  addProduct: (productId) => api.post(`/api/wishlist/${productId}`),
  removeProduct: (productId) => api.delete(`/api/wishlist/${productId}`),
};

// ========================
// PROMO
// ========================
export const discountAPI = {
  /** Promo yang masih berlaku (publik). */
  list: () => api.get('/api/discounts'),
  /** Validasi kode promo (publik). */
  getByCode: (promoCode) => api.get(`/api/discounts/${encodeURIComponent(promoCode)}`),
  /** Khusus ADMIN. Kode duplikat → 409. */
  create: (data) => api.post('/api/discounts', data),
  /** Khusus ADMIN. Body wajib memuat `promoCode`. */
  update: (promoCode, data) => api.put(`/api/discounts/${encodeURIComponent(promoCode)}`, { ...data, promoCode }),
  /** Khusus ADMIN. Promo yang sudah dipakai dinonaktifkan, bukan dihapus. */
  remove: (promoCode) => api.delete(`/api/discounts/${encodeURIComponent(promoCode)}`),
};

// ========================
// ULASAN
// ========================
export const reviewAPI = {
  getByProduct: (productId) => api.get(`/api/reviews/product/${productId}`),
  /** Mengembalikan ulasan yang dibuat. Hanya untuk pembeli dengan pesanan selesai. */
  create: (productId, data) => api.post(`/api/reviews/product/${productId}`, data),
  update: (reviewId, data) => api.put(`/api/reviews/${encodeURIComponent(reviewId)}`, data),
  /** 204 tanpa body. */
  delete: (reviewId) => api.delete(`/api/reviews/${encodeURIComponent(reviewId)}`),
};

// ========================
// ANALITIK SELLER
// ========================
/** `period` ∈ today|7_days|30_days|90_days|1_year; respons memuat `supportedPeriods`. */
export const analyticsAPI = {
  /** params: period, startDate, endDate, status */
  get: (params = {}) => api.get('/api/seller/analytics', { params: cleanParams(params) }),
  /** params: period, startDate, endDate */
  summary: (params = {}) => api.get('/api/seller/analytics/summary', { params: cleanParams(params) }),
  quick: (period) => api.get(`/api/seller/analytics/quick/${encodeURIComponent(period)}`),
};

// ========================
// UNGGAH GAMBAR
// ========================
const fileForm = (field, files) => {
  const formData = new FormData();
  [].concat(files).forEach((file) => formData.append(field, file));
  return formData;
};

/** Semua unggahan menerima File; backend menentukan nama berkas dan mengembalikan `imageUrl`/`imageUrls`. */
export const imageAPI = {
  /** Langsung tersimpan sebagai foto profil. */
  uploadProfile: (file) => api.post('/api/images/upload/profile', fileForm('file', file)),
  uploadProduct: (file) => api.post('/api/images/upload/product', fileForm('file', file)),
  uploadStore: (file) => api.post('/api/images/upload/store', fileForm('file', file)),
  /** Maksimal 5 berkas. */
  uploadProductMultiple: (files) => api.post('/api/images/upload/product/multiple', fileForm('files', files)),
};

// ========================
// CHAT
// ========================
export const chatAPI = {
  /** `[{partnerId, partnerName, partnerAvatar, tokoId, tokoName, lastMessage, lastMessageAt}]`, terbaru dulu. */
  conversations: () => api.get('/api/chat/conversations'),
  /** Riwayat dengan satu pengguna, urut naik berdasarkan `createdAt`. */
  history: (receiverId) => api.get('/api/chat/history', { params: { receiverId } }),
  send: (data) => api.post('/api/chat/send', data),
  report: (data) => api.post('/api/chat/report', data),
};

// ========================
// ADMIN: LAPORAN CHAT
// ========================
export const adminChatReportAPI = {
  /** params: status (OPEN|RESOLVED), page, size → `{content, page, size, totalElements, totalPages}`, terbaru dulu. */
  list: (params = {}) => api.get('/api/admin/chat-reports', { params: cleanParams(params) }),
  resolve: (id) => api.put(`/api/admin/chat-reports/${id}/resolve`),
  reopen: (id) => api.put(`/api/admin/chat-reports/${id}/reopen`),
};

export default api;
