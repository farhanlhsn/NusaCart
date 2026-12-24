import { create } from 'zustand';
import { addressAPI, unwrap, getErrorMessage } from '../services/api';
import { getSessionGeneration } from './sessionGeneration';

/**
 * Alamat pengiriman (properti `isUtama`). Memuat daftar menyimpan galat di `error`; aksi mengubah (tambah, ubah,
 * hapus, jadikan utama) melempar error berisi pesan backend agar form/modal tetap terbuka dan menampilkannya.
 */
const useAddressStore = create((set, get) => ({
  addresses: [],
  loading: false,
  saving: false,
  error: '',
  isModalOpen: false,
  editingAddress: null,

  clearError: () => set({ error: '' }),

  fetchAddresses: async () => {
    const generation = getSessionGeneration();
    set({ loading: true, error: '' });
    try {
      const body = unwrap(await addressAPI.getAll());
      if (generation !== getSessionGeneration()) return [];
      const addresses = Array.isArray(body) ? body : [];
      set({ addresses, loading: false });
      return addresses;
    } catch (error) {
      if (generation !== getSessionGeneration()) return [];
      set({ error: getErrorMessage(error, 'Daftar alamat belum bisa dimuat. Silakan coba lagi.'), loading: false });
      return [];
    }
  },

  // Jalankan aksi tulis lalu muat ulang daftar; error diubah menjadi Error berisi pesan Indonesia.
  _write: async (request, failure) => {
    const generation = getSessionGeneration();
    set({ saving: true });
    try {
      const result = unwrap(await request());
      await get().fetchAddresses();
      return result;
    } catch (error) {
      throw Object.assign(new Error(getErrorMessage(error, failure)), { cause: error });
    } finally {
      if (generation === getSessionGeneration()) set({ saving: false });
    }
  },

  setMainAddress: (addressId) =>
    get()._write(() => addressAPI.setMain(addressId), 'Alamat belum bisa dijadikan utama. Silakan coba lagi.'),

  addAddress: (payload) => get()._write(() => addressAPI.create(payload), 'Alamat belum bisa ditambahkan. Silakan coba lagi.'),

  updateAddress: (addressId, payload) =>
    get()._write(() => addressAPI.update(addressId, payload), 'Alamat belum bisa diubah. Silakan coba lagi.'),

  deleteAddress: (addressId) => get()._write(() => addressAPI.delete(addressId), 'Alamat belum bisa dihapus. Silakan coba lagi.'),

  setEditingAddress: (address) => set({ editingAddress: address }),
  setModalOpen: (isOpen) => set({ isModalOpen: isOpen }),
}));

export default useAddressStore;
