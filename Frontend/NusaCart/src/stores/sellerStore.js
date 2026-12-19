import { create } from 'zustand';
import { categoryAPI, getErrorMessage, productAPI, sellerOrderAPI, tokoAPI, unwrap } from '../services/api';
import { readPage } from '../utils/page';
import { getSessionGeneration } from './sessionGeneration';

export const PRODUCT_PAGE_SIZE = 10;
export const ORDER_PAGE_SIZE = 10;
/** Kategori toko dimuat sekaligus untuk pilihan di form produk dan menu Kategori. */
const CATEGORY_LIMIT = 100;

const EMPTY_PAGE = { currentPage: 0, totalPages: 0, totalElements: 0, size: 0 };

// Nomor permintaan terakhir per daftar: respons yang kalah cepat dari permintaan lebih baru diabaikan.
let productSeq = 0;
let orderSeq = 0;

/** Data dashboard seller (toko, kategori, produk, pesanan masuk) milik pengguna yang sedang login. */
const useSellerStore = create((set, get) => ({
  store: null,
  /** idle | loading | ready | missing (belum punya toko) | error */
  storeStatus: 'idle',
  storeError: null,
  categories: [],
  categoriesError: null,

  products: [],
  productPage: EMPTY_PAGE,
  productsLoading: false,
  productsError: null,

  orders: [],
  orderPage: EMPTY_PAGE,
  ordersLoading: false,
  ordersError: null,
  /** Query daftar pesanan terakhir yang diminta: `{ status, page }`. */
  ordersQuery: null,
  /** id pesanan yang sedang diubah statusnya. */
  busyOrderId: null,

  fetchStore: async () => {
    const generation = getSessionGeneration();
    set({ storeStatus: 'loading', storeError: null });
    try {
      const stores = unwrap(await tokoAPI.getMyStores());
      if (generation !== getSessionGeneration()) return null;
      const store = Array.isArray(stores) ? stores[0] ?? null : null;
      set({ store, storeStatus: store ? 'ready' : 'missing' });
      if (store) await get().refreshCategories();
      return store;
    } catch (error) {
      if (generation !== getSessionGeneration()) return null;
      set({ storeStatus: 'error', storeError: getErrorMessage(error, 'Data toko belum bisa dimuat. Silakan coba lagi.') });
      return null;
    }
  },

  setStore: (store) => set({ store }),

  /** Muat ulang kategori toko; bila gagal, daftar lama tetap dipakai dan pesan galat disimpan. */
  refreshCategories: async () => {
    const generation = getSessionGeneration();
    try {
      const { items } = readPage(await categoryAPI.getMyCategories(0, CATEGORY_LIMIT));
      if (generation === getSessionGeneration()) set({ categories: items, categoriesError: null });
      return items;
    } catch (error) {
      if (generation === getSessionGeneration()) {
        set({ categoriesError: getErrorMessage(error, 'Kategori belum bisa dimuat. Silakan coba lagi.') });
      }
      return get().categories;
    }
  },

  /** Produk milik seller (aktif dan nonaktif). `search` dicari di server; `page` 0-based. */
  fetchProducts: async ({ search = '', page = 0 } = {}) => {
    const generation = getSessionGeneration();
    const seq = ++productSeq;
    set({ productsLoading: true, productsError: null });
    try {
      const response = await productAPI.my({ search, page, size: PRODUCT_PAGE_SIZE });
      if (generation !== getSessionGeneration() || seq !== productSeq) return;
      const { items, pagination } = readPage(response, { page, size: PRODUCT_PAGE_SIZE });
      set({ products: items, productPage: pagination, productsLoading: false });
    } catch (error) {
      if (generation !== getSessionGeneration() || seq !== productSeq) return;
      set({ productsLoading: false, productsError: getErrorMessage(error, 'Produk belum bisa dimuat. Silakan coba lagi.') });
    }
  },

  /** Pesanan masuk untuk toko ini. `status` kosong = semua status; `page` 0-based. */
  fetchOrders: async ({ status = '', page = 0 } = {}) => {
    const generation = getSessionGeneration();
    const seq = ++orderSeq;
    set({ ordersLoading: true, ordersError: null, ordersQuery: { status, page } });
    try {
      const response = await sellerOrderAPI.list({ status: status || undefined, page, size: ORDER_PAGE_SIZE });
      if (generation !== getSessionGeneration() || seq !== orderSeq) return;
      const { items, pagination } = readPage(response, { page, size: ORDER_PAGE_SIZE });
      set({ orders: items, orderPage: pagination, ordersLoading: false });
    } catch (error) {
      if (generation !== getSessionGeneration() || seq !== orderSeq) return;
      set({ ordersLoading: false, ordersError: getErrorMessage(error, 'Pesanan belum bisa dimuat. Silakan coba lagi.') });
    }
  },

  /**
   * Jalankan aksi seller (`confirmPayment`, `process`, `ship`, `deliver`, `cancel`). Pesanan di daftar langsung
   * diganti versi terbaru, lalu halaman yang sama dimuat ulang: dengan filter status, pesanan yang pindah status
   * harus keluar dari daftar dan isi/jumlah halaman berikutnya bergeser. Melempar error dengan pesan backend.
   */
  runOrderAction: async (orderId, action, ...args) => {
    const generation = getSessionGeneration();
    set({ busyOrderId: orderId });
    try {
      const updated = unwrap(await sellerOrderAPI[action](orderId, ...args));
      if (generation === getSessionGeneration()) {
        if (updated?.id) {
          set((state) => ({ orders: state.orders.map((o) => (o.id === updated.id ? updated : o)) }));
        }
        get().fetchOrders(get().ordersQuery ?? {});
      }
      return updated;
    } finally {
      if (generation === getSessionGeneration()) set({ busyOrderId: null });
    }
  },
}));

export default useSellerStore;
