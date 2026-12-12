import { create } from 'zustand';
import { tokoAPI, unwrap, getErrorMessage } from '../services/api';

/** Toko yang sedang dilihat di halaman toko publik. */
const useTokoStore = create((set) => ({
  currentStore: null,
  loading: false,
  error: null,

  fetchStoreById: async (id) => {
    set({ loading: true, error: null, currentStore: null });
    try {
      const store = unwrap(await tokoAPI.getById(id));
      set({ currentStore: store, loading: false });
      return store;
    } catch (error) {
      set({
        error: getErrorMessage(error, 'Toko belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'),
        loading: false,
      });
      throw error;
    }
  },

  resetStore: () => set({ currentStore: null, loading: false, error: null }),
}));

export default useTokoStore;
