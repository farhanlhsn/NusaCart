import { create } from 'zustand';
import { orderAPI, unwrap, getErrorMessage } from '../services/api';
import { getSessionGeneration } from './sessionGeneration';

/** Pesanan milik pembeli. Memuat daftar menyimpan pesan galat di `error`; aksi mengubah pesanan melempar error. */
const useOrderStore = create((set, get) => ({
  orders: [],
  loading: false,
  error: null,
  /** id pesanan yang sedang dibatalkan/diselesaikan. */
  busyOrderId: null,

  clearError: () => set({ error: null }),

  fetchOrders: async () => {
    const generation = getSessionGeneration();
    set({ loading: true, error: null });
    try {
      const orders = unwrap(await orderAPI.getAll()) ?? [];
      if (generation !== getSessionGeneration()) return [];
      set({ orders, loading: false });
      return orders;
    } catch (error) {
      if (generation !== getSessionGeneration()) return [];
      set({ error: getErrorMessage(error, 'Riwayat pesanan belum bisa dimuat. Silakan coba lagi.'), loading: false });
      return [];
    }
  },

  // Ganti pesanan di daftar dengan versi terbaru dari server.
  _applyOrder: (updated) => {
    if (!updated?.id) return;
    set((state) => ({ orders: state.orders.map((o) => (o.id === updated.id ? updated : o)) }));
  },

  _mutate: async (orderId, request) => {
    const generation = getSessionGeneration();
    set({ busyOrderId: orderId });
    try {
      const updated = unwrap(await request());
      if (generation === getSessionGeneration()) get()._applyOrder(updated);
      return updated;
    } finally {
      if (generation === getSessionGeneration()) set({ busyOrderId: null });
    }
  },

  /** Batalkan pesanan (PENDING_PAYMENT belum ditandai bayar, atau PAID). Melempar error dengan pesan backend. */
  cancelOrder: (orderId, reason) => get()._mutate(orderId, () => orderAPI.cancel(orderId, reason)),

  /** Tandai pesanan diterima (SHIPPED/DELIVERED → COMPLETED). */
  completeOrder: (orderId) => get()._mutate(orderId, () => orderAPI.complete(orderId)),

  resetStore: () => set({ orders: [], loading: false, error: null, busyOrderId: null }),
}));

export default useOrderStore;
