import { create } from 'zustand';
import { productAPI, tokoAPI, getErrorMessage } from '../services/api';
import { readPage } from '../utils/page';

const EMPTY_PAGINATION = { currentPage: 0, totalPages: 0, totalElements: 0, size: 12 };
const STORE_LIMIT = 20;

// Hanya respons pencarian terbaru yang boleh mengisi state (hasil lama tidak menimpa hasil baru).
let requestId = 0;

const hasValue = (v) => v !== undefined && v !== null && v !== '';

const useSearchStore = create((set) => ({
  results: [],
  stores: [],
  pagination: EMPTY_PAGINATION,
  loading: false,
  error: '',

  /**
   * Cari produk dan toko. `options`: `page`, `size`, dan filter produk (`generalCategory`, `minPrice`, `maxPrice`,
   * `sortBy`, `sortDirection`). Tanpa filter memakai `/api/products/search`; dengan filter memakai daftar
   * produk yang menerima filter yang sama.
   */
  fetchSearchResults: async (searchName, options = {}) => {
    const { page = 0, size = 12, ...filters } = options;
    const name = (searchName || '').trim();
    const id = ++requestId;
    set({ loading: true, error: '' });
    try {
      const sort = { sortBy: filters.sortBy, sortDirection: filters.sortDirection };
      const filtered = ['generalCategory', 'minPrice', 'maxPrice'].some((key) => hasValue(filters[key]));
      const productRequest = filtered
        ? productAPI.list({ ...filters, productName: name, page, size })
        : productAPI.search({ name, page, size, ...sort });
      // Toko hanya dicari pada halaman pertama; pindah halaman produk tidak memuat ulang toko.
      const storeRequest =
        page === 0 ? tokoAPI.search(name, 0, STORE_LIMIT) : Promise.resolve(null);
      const [productsResponse, storesResponse] = await Promise.all([productRequest, storeRequest]);
      if (id !== requestId) return;
      const { items, pagination } = readPage(productsResponse, { page, size });
      set((state) => ({
        results: items,
        pagination,
        stores: storesResponse ? readPage(storesResponse).items : state.stores,
        loading: false,
      }));
    } catch (err) {
      if (id !== requestId) return;
      set({
        error: getErrorMessage(err, 'Pencarian belum bisa dilakukan. Periksa koneksi Anda lalu coba lagi.'),
        loading: false,
        results: [],
        stores: [],
        pagination: EMPTY_PAGINATION,
      });
    }
  },

  clearError: () => set({ error: '' }),
  reset: () => {
    requestId += 1;
    set({ results: [], stores: [], pagination: EMPTY_PAGINATION, loading: false, error: '' });
  },
}));

export default useSearchStore;
