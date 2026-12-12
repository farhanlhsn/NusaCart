import { create } from 'zustand';
import { reviewAPI, unwrap, getErrorMessage } from '../services/api';
import { getSessionGeneration } from './sessionGeneration';

const key = (productId) => String(productId);

/** Ulasan per produk (`productReviews[productId]`, terbaru dulu). Aksi menulis melempar error agar UI menampilkan pesan backend (409/422). */
const useReviewStore = create((set, get) => ({
  productReviews: {},
  loading: false,
  error: null,
  submitting: false,
  pendingRequests: new Set(),

  clearError: () => set({ error: null }),

  fetchReviewsByProduct: async (productId, { force = false } = {}) => {
    if (!productId || isNaN(parseInt(productId))) return [];
    const id = key(productId);
    const state = get();
    if (!force && Object.prototype.hasOwnProperty.call(state.productReviews, id)) return state.productReviews[id];
    if (state.pendingRequests.has(id)) return state.productReviews[id] || [];

    const generation = getSessionGeneration();
    set((s) => ({ pendingRequests: new Set(s.pendingRequests).add(id), loading: true, error: null }));
    // Ulasan membawa `isMine` milik pengguna yang meminta: respons yang tiba setelah logout/ganti akun dibuang.
    const settle = (patch) => {
      if (generation !== getSessionGeneration()) return;
      set((s) => {
        const pendingRequests = new Set(s.pendingRequests);
        pendingRequests.delete(id);
        return { ...patch(s), pendingRequests, loading: pendingRequests.size > 0 };
      });
    };
    try {
      const body = unwrap(await reviewAPI.getByProduct(productId));
      const reviews = Array.isArray(body) ? body : [];
      settle((s) => ({ productReviews: { ...s.productReviews, [id]: reviews } }));
      return reviews;
    } catch (error) {
      settle(() => ({ error: getErrorMessage(error, 'Ulasan belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.') }));
      return [];
    }
  },

  // Simpan hasil tulis lalu muat ulang daftar dari backend (rating dan urutan mengikuti server).
  _write: async (productId, request, failure) => {
    const generation = getSessionGeneration();
    set({ submitting: true, error: null });
    try {
      const result = unwrap(await request());
      if (generation !== getSessionGeneration()) return result;
      await get().fetchReviewsByProduct(productId, { force: true });
      set({ submitting: false });
      return result;
    } catch (error) {
      if (generation === getSessionGeneration()) set({ error: getErrorMessage(error, failure), submitting: false });
      throw error;
    }
  },

  /** `reviewData`: `{productId, rating, comment}`. Mengembalikan ulasan yang dibuat. */
  createReview: ({ productId, ...payload }) =>
    get()._write(productId, () => reviewAPI.create(productId, payload), 'Ulasan belum bisa dikirim. Silakan coba lagi.'),

  /** `reviewData`: `{productId, rating, comment}`; `productId` hanya untuk memuat ulang daftar. */
  updateReview: (reviewId, { productId, ...payload }) =>
    get()._write(productId, () => reviewAPI.update(reviewId, payload), 'Ulasan belum bisa diperbarui. Silakan coba lagi.'),

  deleteReview: (reviewId, productId) =>
    get()._write(productId, () => reviewAPI.delete(reviewId), 'Ulasan belum bisa dihapus. Silakan coba lagi.'),

  isProductReviewsLoaded: (productId) => Object.prototype.hasOwnProperty.call(get().productReviews, key(productId)),

  getReviewsByProduct: (productId) => get().productReviews[key(productId)] || [],

  getAverageRating: (productId) => {
    const reviews = get().getReviewsByProduct(productId);
    if (reviews.length === 0) return 0;
    return reviews.reduce((sum, review) => sum + review.rating, 0) / reviews.length;
  },

  getRatingDistribution: (productId) => {
    const distribution = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    get().getReviewsByProduct(productId).forEach((review) => {
      if (distribution[review.rating] !== undefined) distribution[review.rating] += 1;
    });
    return distribution;
  },

  /** Apakah pengguna sudah mengulas produk ini: lewat `isMine` dari backend atau `userId`. */
  hasUserReviewedProduct: (productId, userId) =>
    get().getReviewsByProduct(productId).some((review) => review.isMine || (userId && review.userId === userId)),

  getUserReviewForProduct: (productId, userId) =>
    get().getReviewsByProduct(productId).find((review) => review.isMine || (userId && review.userId === userId)) || null,

  resetStore: () => set({ productReviews: {}, loading: false, error: null, submitting: false, pendingRequests: new Set() }),
}));

export default useReviewStore;
