/** Nomor telepon tanpa spasi, tanda hubung, titik, dan kurung (boleh diawali +). */
export const cleanPhone = (value) => (value || '').replace(/[\s().-]/g, '');

/** Pesan galat pertama untuk isian alamat, atau string kosong bila valid (aturan sama dengan backend). */
export function validateAddress(form) {
  if (!/^\+?\d{8,15}$/.test(cleanPhone(form.phoneNumber))) return 'Nomor telepon harus 8-15 digit angka.';
  if (!/^\d{5}$/.test((form.kodePos || '').trim())) return 'Kode pos harus 5 digit angka.';
  return '';
}
