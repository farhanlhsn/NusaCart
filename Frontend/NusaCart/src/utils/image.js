/**
 * Handler `onError` untuk <img>: ganti ke gambar pengganti bila berkas aslinya gagal dimuat (mis. berkas
 * unggahan lama yang sudah tidak ada), tanpa berulang bila gambar pengganti itu sendiri gagal.
 */
export const fallbackImage = (placeholder) => (event) => {
  const img = event.currentTarget;
  if (img.dataset.fallbackApplied) return;
  img.dataset.fallbackApplied = 'true';
  img.src = placeholder;
};
