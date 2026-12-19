import { describe, expect, it } from 'vitest';

// Seluruh sumber aplikasi (tanpa berkas tes) dibaca sebagai teks mentah.
const sources = import.meta.glob(['../**/*.{js,jsx,css}', '!../**/*.test.{js,jsx}', '!../test/**'], {
  query: '?raw',
  import: 'default',
  eager: true,
});

const offenders = (pattern) =>
  Object.entries(sources)
    .filter(([, text]) => pattern.test(text))
    .map(([file]) => file);

describe('kebersihan kode sumber', () => {
  it('memuat berkas sumber', () => {
    expect(Object.keys(sources).length).toBeGreaterThan(50);
  });

  it.each([
    ['sintaks opasitas Tailwind lama (bg-opacity-/text-opacity-)', /\b(bg|text|border)-opacity-/],
    ['alert(', /(^|[^\w.])alert\(/m],
    ['window.confirm(', /window\.confirm\(/],
    ['confirm( bawaan peramban', /(^|[^\w.])confirm\((?!\s*\{|\s*options|\s*opts)/m],
    ['URL backend yang ditanam (localhost:6060)', /localhost:6060/],
    ['tautan kosong href="#"', /href=["']#["']/],
    ['format Rupiah manual ("Rp.")', /Rp\./],
    ['warna merek ad hoc (#E53935)', /#E53935/i],
    ['warna Tailwind red-* (pakai token brand-*)', /\b(?:bg|text|border|ring|from|to|via|fill|stroke|divide|outline|placeholder|accent|shadow)-red-\d{2,3}/],
    ['kontak resmi yang ditanam (pakai VITE_CONTACT_* lewat CONTACT)', /@nusacart\.|wa\.me\/\d|tel:\+?\d/i],
    ['pesan galat bahasa Inggris ("Failed to")', /Failed to /],
    ['teks putih transparan berkontras rendah (text-white/70, /80)', /(?<!hover:)text-white\/[78]0\b/],
    ['scroll-mt-24 (lebih pendek dari navbar desktop; pakai --navbar-h)', /scroll-mt-24\b/],
    ['"Gratis" untuk ongkos kirim (platform tidak menghitung ongkir)', />\s*Gratis\s*</],
  ])('tidak ada %s', (_label, pattern) => {
    expect(offenders(pattern)).toEqual([]);
  });

  it('kode mati yang sudah dihapus tidak kembali', () => {
    const files = Object.keys(sources);
    const gone = ['DemoPage', 'ProductCreator', 'ProductManager', 'userStore', 'discountStore', 'PromoCodeInput', 'NotificationSystem', 'SellerDashboard'];
    for (const name of gone) {
      expect(files.filter((f) => new RegExp(`/${name}\\.jsx?$`).test(f))).toEqual([]);
    }
  });
});
