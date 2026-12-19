import { create } from 'zustand';
import { trackingAPI, unwrap, getErrorMessage } from '../services/api';
import { getSessionGeneration } from './sessionGeneration';

/** Riwayat tracking per pesanan (`trackingData[orderId]`), urut sesuai server. */
const useTrackingStore = create((set, get) => ({
  trackingData: {},
  loading: false,
  error: null,

  clearError: () => set({ error: null }),

  fetchTrackingByOrder: async (orderId) => {
    const generation = getSessionGeneration();
    set({ loading: true, error: null });
    try {
      const body = unwrap(await trackingAPI.getByOrder(orderId));
      const tracking = Array.isArray(body) ? body : [];
      if (generation !== getSessionGeneration()) return [];
      set((state) => ({ trackingData: { ...state.trackingData, [orderId]: tracking }, loading: false }));
      return tracking;
    } catch (error) {
      if (generation !== getSessionGeneration()) return [];
      set({ error: getErrorMessage(error, 'Pelacakan belum bisa dimuat. Silakan coba lagi.'), loading: false });
      return [];
    }
  },

  /** Timeline pesanan, terbaru di atas. */
  getTrackingTimeline: (orderId) =>
    [...(get().trackingData[orderId] ?? [])].sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt)),

  resetStore: () => set({ trackingData: {}, loading: false, error: null }),
}));

export default useTrackingStore;
