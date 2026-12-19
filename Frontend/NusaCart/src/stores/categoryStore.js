import { create } from 'zustand';
import { categoryAPI, generalCategoryAPI, unwrap, getErrorMessage } from '../services/api';
import { readPage } from '../utils/page';

const EMPTY_PAGINATION = { currentPage: 0, totalPages: 0, totalElements: 0, size: 10 };

/** Kategori umum (enum backend) dan kategori toko yang sedang dilihat. */
const useCategoryStore = create((set, get) => ({
  categories: [],
  generalCategories: [],
  generalLoaded: false,
  generalLoading: false,
  generalError: null,
  loading: false,
  error: null,
  pagination: EMPTY_PAGINATION,

  // Kategori umum `[{value, displayName}]` dari backend (publik); sekali muat kecuali `force`.
  fetchGeneralCategories: async ({ force = false } = {}) => {
    const { generalCategories, generalLoading, generalLoaded } = get();
    if (generalLoading || (!force && generalLoaded)) return generalCategories;
    set({ generalLoading: true, generalError: null });
    try {
      const list = unwrap(await generalCategoryAPI.getAll());
      const loaded = Array.isArray(list) ? list : [];
      set({ generalCategories: loaded, generalLoaded: true, generalLoading: false });
      return loaded;
    } catch (error) {
      set({
        generalError: getErrorMessage(error, 'Kategori belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'),
        generalLoading: false,
      });
      return [];
    }
  },

  // Kategori milik satu toko (halaman toko).
  fetchCategoriesByTokoId: async (tokoId, page = 0, size = 10) => {
    set({ loading: true, error: null });
    try {
      const response = await categoryAPI.getByTokoId(tokoId, page, size);
      const { items, pagination } = readPage(response, { page, size });
      set({ categories: items, pagination, loading: false });
    } catch (error) {
      set({
        error: getErrorMessage(error, 'Kategori belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'),
        loading: false,
      });
    }
  },

  resetStore: () => set({
    categories: [],
    generalCategories: [],
    generalLoaded: false,
    generalLoading: false,
    generalError: null,
    loading: false,
    error: null,
    pagination: EMPTY_PAGINATION,
  }),
}));

export default useCategoryStore;
