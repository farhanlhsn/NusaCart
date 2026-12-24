import { describe, expect, it } from 'vitest';
import { formatDate, formatRupiah } from './format';

describe('formatRupiah', () => {
  it('memakai format id-ID tanpa spasi antara "Rp" dan nominal', () => {
    expect(formatRupiah(15000)).toBe('Rp15.000');
    expect(formatRupiah(1250000)).toBe('Rp1.250.000');
  });

  it('null, undefined, dan bukan angka menjadi Rp0', () => {
    expect(formatRupiah(null)).toBe('Rp0');
    expect(formatRupiah(undefined)).toBe('Rp0');
    expect(formatRupiah('abc')).toBe('Rp0');
  });

  it('membulatkan ke rupiah penuh dan menerima string angka', () => {
    expect(formatRupiah(15000.6)).toBe('Rp15.001');
    expect(formatRupiah('20000')).toBe('Rp20.000');
  });

  it('nilai negatif tetap terbaca', () => {
    expect(formatRupiah(-5000)).toBe('-Rp5.000');
  });
});

describe('formatDate', () => {
  it('menampilkan tanggal dalam zona Asia/Jakarta', () => {
    // 17:30 UTC = 00:30 WIB keesokan harinya
    expect(formatDate('2026-12-12T17:30:00Z')).toBe('13 Desember 2026');
  });

  it('waktu tanpa zona dari backend (LocalDateTime) dibaca sebagai WIB', () => {
    expect(formatDate('2026-12-12T23:30:00')).toBe('12 Desember 2026');
  });

  it('withTime menambahkan jam WIB', () => {
    const text = formatDate('2026-12-12T03:05:00Z', { withTime: true });
    expect(text).toContain('12 Desember 2026');
    expect(text).toContain('10.05');
  });

  it('nilai kosong atau tidak valid menjadi string kosong', () => {
    expect(formatDate(null)).toBe('');
    expect(formatDate('bukan-tanggal')).toBe('');
  });
});
