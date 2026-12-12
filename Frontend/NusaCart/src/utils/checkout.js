/**
 * Perkiraan total checkout dengan rumus yang sama seperti server: diskon dihitung per toko
 * (`subtotal toko × persen / 100`, dibulatkan ke Rupiah) dan promo hanya berlaku bila subtotal seluruh checkout
 * mencapai `minPurchase`. Angka ini hanya perkiraan; total sebenarnya dihitung server saat pesanan dibuat.
 */
export function computeCheckoutTotals(items, promo) {
  const perStore = new Map();
  let subtotal = 0;
  for (const item of items) {
    const line = (Number(item.price) || 0) * (Number(item.qty) || 0);
    subtotal += line;
    const storeId = item.store?.id ?? item.store?.idToko;
    perStore.set(storeId, (perStore.get(storeId) ?? 0) + line);
  }

  const minPurchase = promo?.minPurchase ?? null;
  const belowMinimum = Boolean(promo) && minPurchase !== null && subtotal < minPurchase;
  let discount = 0;
  if (promo?.valid && !belowMinimum) {
    for (const storeSubtotal of perStore.values()) {
      discount += Math.round((storeSubtotal * promo.discountPercentage) / 100);
    }
  }
  return { subtotal, discount, total: Math.max(subtotal - discount, 0), belowMinimum, minPurchase };
}

/** Platform tidak menghitung ongkos kirim (lihat FAQ dan Syarat): biaya dan kurir disepakati dengan penjual. */
export const SHIPPING_LABEL = 'Ongkos kirim';
export const SHIPPING_NOTE = 'Belum termasuk, sepakati dengan penjual';
