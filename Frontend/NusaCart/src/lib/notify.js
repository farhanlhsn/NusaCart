import toast from 'react-hot-toast';

/**
 * Notifikasi toast tunggal untuk seluruh aplikasi (dipasang lewat <Toaster/> di layout).
 * Berikan `{ id }` di opsi untuk mencegah toast ganda dengan isi yang sama.
 */
export const notify = {
  success: (message, options) => toast.success(message, options),
  error: (message, options) => toast.error(message, options),
  info: (message, options) => toast(message, options),
};

export default notify;
