/**
 * Penghitung generasi sesi. Naik setiap kali data milik pengguna dibersihkan (logout, ganti akun, sesi berakhir).
 * Request yang dimulai sebelum pembersihan mencatat generasinya lalu memeriksanya sebelum `set`, sehingga
 * respons yang terlambat tidak mengisi ulang store milik sesi sebelumnya.
 */
let generation = 0;

export const getSessionGeneration = () => generation;
export const bumpSessionGeneration = () => {
  generation += 1;
  return generation;
};
