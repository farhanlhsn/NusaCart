import { create } from 'zustand';
import { paymentMethodAPI, unwrap, getErrorMessage } from '../services/api';

/**
 * Hanya metode transfer bank yang aktif yang boleh ditawarkan ke pembeli (Ruling R12). Tipe dibandingkan tanpa peka
 * huruf besar/kecil, sama seperti backend: baris lama di `payment_methods.type` bisa bernilai `bank_transfer`.
 */
export const isOfferedMethod = (method) =>
  method?.isActive !== false && String(method?.type ?? '').trim().toUpperCase() === 'BANK_TRANSFER';

const usePaymentMethodStore = create((set) => ({
  activePaymentMethods: [],
  loading: false,
  error: null,

  clearError: () => set({ error: null }),

  /** Muat metode pembayaran aktif bertipe BANK_TRANSFER; galat disimpan di `error`. */
  fetchActivePaymentMethods: async () => {
    set({ loading: true, error: null });
    try {
      const body = unwrap(await paymentMethodAPI.getActive());
      const methods = (Array.isArray(body) ? body : []).filter(isOfferedMethod);
      set({ activePaymentMethods: methods, loading: false });
      return methods;
    } catch (error) {
      set({ error: getErrorMessage(error, 'Metode pembayaran belum bisa dimuat. Silakan coba lagi.'), loading: false });
      return [];
    }
  },

  resetStore: () => set({ activePaymentMethods: [], loading: false, error: null }),
}));

export default usePaymentMethodStore;
