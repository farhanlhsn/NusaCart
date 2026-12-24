import { create } from 'zustand';
import { wishlistAPI, unwrap, getErrorMessage } from '../services/api';
import { getSessionGeneration } from './sessionGeneration';

const productsOf = (wishlist) => (Array.isArray(wishlist?.products) ? wishlist.products : []);

/**
 * Wishlist pengguna yang login. Sumber kebenaran adalah backend: tidak ada salinan lokal dan tidak ada produk
 * pengganti saat error. Setiap permintaan memeriksa generasi sesi sebelum mengisi state (lihat sessionGeneration).
 */
const useWishlistStore = create((set, get) => ({
  wishlist: null,
  wishlistItems: [],
  loading: false,
  error: null,
  /** productId yang sedang ditambah/dihapus, agar tombolnya bisa dinonaktifkan. */
  pendingIds: [],

  clearError: () => set({ error: null }),

  fetchWishlist: async () => {
    const generation = getSessionGeneration();
    const stale = () => generation !== getSessionGeneration();
    set({ loading: true, error: null });
    try {
      const wishlist = unwrap(await wishlistAPI.getAll());
      if (stale()) return null;
      set({ wishlist, wishlistItems: productsOf(wishlist), loading: false });
      return wishlist;
    } catch (error) {
      if (stale()) return null;
      set({
        error: getErrorMessage(error, 'Wishlist belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'),
        loading: false,
      });
      return null;
    }
  },

  addToWishlist: (productId) => get()._mutate(productId, wishlistAPI.addProduct),

  removeFromWishlist: (productId) => get()._mutate(productId, wishlistAPI.removeProduct),

  // Tambah/hapus satu produk; melempar error backend agar pemanggil menampilkan pesannya.
  _mutate: async (productId, request) => {
    if (get().pendingIds.includes(productId)) return null;
    const generation = getSessionGeneration();
    const stale = () => generation !== getSessionGeneration();
    set((state) => ({ pendingIds: [...state.pendingIds, productId] }));
    const release = () => set((state) => ({ pendingIds: state.pendingIds.filter((id) => id !== productId) }));
    try {
      const wishlist = unwrap(await request(productId));
      if (stale()) return null;
      set({ wishlist, wishlistItems: productsOf(wishlist) });
      release();
      return wishlist;
    } catch (error) {
      if (!stale()) release();
      throw error;
    }
  },

  isInWishlist: (productId) => get().wishlistItems.some((item) => item.productId === productId),

  clearWishlist: () => set({ wishlist: null, wishlistItems: [], loading: false, error: null, pendingIds: [] }),
}));

export default useWishlistStore;
