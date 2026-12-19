import { create } from 'zustand';
import { productAPI, unwrap, getErrorMessage } from '../services/api';
import { readPage } from '../utils/page';
import { getSessionGeneration } from './sessionGeneration';

// Penghitung permintaan: hanya respons permintaan terbaru yang boleh mengisi state.
let listRequestId = 0;
let detailRequestId = 0;

const EMPTY_PAGINATION = { currentPage: 0, totalPages: 0, totalElements: 0, size: 12 };

/**
 * Katalog dipakai bersama (tidak dibuang saat logout), tetapi `isWishlisted` milik pengguna yang meminta:
 * respons yang tiba setelah sesi berganti disimpan tanpa tanda wishlist.
 */
const forSession = (generation, product) =>
  generation !== getSessionGeneration() && product?.isWishlisted ? { ...product, isWishlisted: false } : product;

/** Katalog produk publik: daftar (dengan filter dan halaman) dan detail satu produk. */
const useProductStore = create((set, get) => ({
  products: [],
  currentProduct: null,
  loading: false,
  error: null,
  pagination: EMPTY_PAGINATION,

  fetchProducts: (page = 0, size = 12) => get().fetchProductsWithFilters(page, size, {}),

  // Permintaan terbaru menang: respons yang terlambat diabaikan.
  fetchProductsWithFilters: async (page = 0, size = 12, filters = {}) => {
    const validPage = Number.isInteger(page) ? page : 0;
    const validSize = Number.isInteger(size) ? size : 12;
    const requestId = ++listRequestId;
    const generation = getSessionGeneration();

    set({ loading: true, error: null });
    try {
      const response = await productAPI.list({ ...filters, page: validPage, size: validSize });
      if (requestId !== listRequestId) return;
      const { items, pagination } = readPage(response, { page: validPage, size: validSize });
      set({ products: items.map((product) => forSession(generation, product)), pagination, loading: false });
    } catch (error) {
      if (requestId !== listRequestId) return;
      set({ error: getErrorMessage(error, 'Produk belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'), loading: false });
    }
  },

  fetchProductById: async (id) => {
    if (!id || isNaN(parseInt(id))) {
      const error = 'Produk tidak ditemukan.';
      set({ error, loading: false, currentProduct: null });
      throw new Error(error);
    }

    const requestId = ++detailRequestId;
    const generation = getSessionGeneration();
    set({ loading: true, error: null, currentProduct: null });
    try {
      const product = forSession(generation, unwrap(await productAPI.getById(id)));
      if (requestId === detailRequestId) set({ currentProduct: product, loading: false });
      return product;
    } catch (error) {
      if (requestId === detailRequestId) {
        set({
          error: getErrorMessage(error, 'Produk belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'),
          loading: false,
          currentProduct: null,
        });
      }
      throw error;
    }
  },

  fetchProductsByTokoId: (tokoId, page = 0, size = 12, filters = {}) =>
    get().fetchProductsWithFilters(page, size, { ...filters, tokoId }),

  // Ubah sebagian field satu produk yang sudah dimuat (mis. isWishlisted setelah toggle).
  patchProduct: (productId, patch) =>
    set((state) => ({
      products: state.products.map((p) => (p.productId === productId ? { ...p, ...patch } : p)),
      currentProduct:
        state.currentProduct?.productId === productId ? { ...state.currentProduct, ...patch } : state.currentProduct,
    })),

  resetStore: () => set({ products: [], currentProduct: null, loading: false, error: null, pagination: EMPTY_PAGINATION }),
}));

export default useProductStore;
