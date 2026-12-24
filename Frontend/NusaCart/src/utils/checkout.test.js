import { describe, expect, it } from 'vitest';
import { computeCheckoutTotals } from './checkout';

const items = [
  { price: 10000, qty: 3, store: { id: 1 } },
  { price: 33333, qty: 1, store: { id: 2 } },
];

describe('computeCheckoutTotals', () => {
  it('tanpa promo: total sama dengan subtotal', () => {
    expect(computeCheckoutTotals(items, null)).toMatchObject({ subtotal: 63333, discount: 0, total: 63333 });
  });

  it('diskon dihitung per toko lalu dijumlahkan seperti server', () => {
    const result = computeCheckoutTotals(items, { valid: true, discountPercentage: 15, minPurchase: null });
    // 30000*15% = 4500; 33333*15% = 4999.95 -> 5000
    expect(result.discount).toBe(9500);
    expect(result.total).toBe(53833);
  });

  it('di bawah minPurchase: tanpa diskon dan ditandai', () => {
    const result = computeCheckoutTotals(items, { valid: true, discountPercentage: 10, minPurchase: 100000 });
    expect(result).toMatchObject({ discount: 0, belowMinimum: true, minPurchase: 100000 });
  });
});
