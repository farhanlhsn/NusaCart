import { describe, expect, it } from 'vitest';
import { isOfferedMethod } from './paymentMethodStore';

describe('isOfferedMethod', () => {
  it('tipe transfer bank dibandingkan tanpa peka huruf besar/kecil (baris lama di DB)', () => {
    expect(isOfferedMethod({ type: 'BANK_TRANSFER', isActive: true })).toBe(true);
    expect(isOfferedMethod({ type: 'bank_transfer', isActive: true })).toBe(true);
    expect(isOfferedMethod({ type: ' Bank_Transfer ' })).toBe(true);
    expect(isOfferedMethod({ type: 'bank_transfer', isActive: false })).toBe(false);
    expect(isOfferedMethod({ type: 'E_WALLET', isActive: true })).toBe(false);
    expect(isOfferedMethod({ isActive: true })).toBe(false);
  });
});
