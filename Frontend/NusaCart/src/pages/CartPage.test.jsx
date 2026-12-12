import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, cartAPI: { get: vi.fn(), updateQuantity: vi.fn(), remove: vi.fn() } };
});

import { cartAPI } from '../services/api';
import useCartStore from '../stores/cartStore';
import CartPage from './CartPage';

const row = (over) => ({ cartItemId: 1, productId: 10, productName: 'Kopi', price: 25000, quantity: 2, stock: 2, imageUrl: null, storeId: 7, storeName: 'Toko Kopi', storeLocation: 'Bandung', isActive: true, ...over });

beforeEach(() => {
  vi.clearAllMocks();
  useCartStore.setState(useCartStore.getInitialState(), true);
});

describe('CartPage', () => {
  it('item tercentang default, ringkasan memakai Rupiah, tombol jumlah punya aria-label dan batas stok', async () => {
    cartAPI.get.mockResolvedValue({ data: [row()] });
    render(<MemoryRouter><CartPage /></MemoryRouter>);

    expect(await screen.findByRole('checkbox', { name: 'Pilih Kopi' })).toBeChecked();
    expect(screen.getByLabelText(/Pilih Semua Produk/)).toBeChecked();
    expect(screen.getAllByText('Rp50.000').length).toBeGreaterThan(0);
    expect(screen.getByRole('button', { name: 'Tambah jumlah Kopi' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Kurangi jumlah Kopi' })).toBeEnabled();
    // Platform tidak menghitung ongkir: tidak boleh tampil "Gratis".
    expect(screen.getByText('Ongkos kirim')).toBeInTheDocument();
    expect(screen.getByText('Belum termasuk, sepakati dengan penjual')).toBeInTheDocument();
    expect(screen.queryByText('Gratis')).not.toBeInTheDocument();
  });

  it('keranjang kosong menampilkan ajakan belanja', async () => {
    cartAPI.get.mockResolvedValue({ data: [] });
    render(<MemoryRouter><CartPage /></MemoryRouter>);
    expect(await screen.findByText('Keranjang Masih Kosong')).toBeInTheDocument();
  });

  it('produk nonaktif tidak bisa dipilih untuk checkout', async () => {
    cartAPI.get.mockResolvedValue({ data: [row({ isActive: false })] });
    render(<MemoryRouter><CartPage /></MemoryRouter>);
    expect(await screen.findByRole('checkbox', { name: 'Pilih Kopi' })).toBeDisabled();
    expect(screen.getByText('Produk tidak tersedia')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Lanjut ke Checkout' })).toBeDisabled();
    fireEvent.click(screen.getByRole('button', { name: 'Hapus Kopi dari keranjang' }));
  });
});
