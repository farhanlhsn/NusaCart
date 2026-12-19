import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ProductCard from './ProductCard';
import { formatRupiah } from '../utils/format';

const product = {
  productId: 5,
  productName: 'Kopi Gayo',
  price: 15000,
  stock: 10,
  idToko: 2,
  tokoName: 'Toko Kopi',
  imageUrls: ['/uploads/products/kopi.jpg'],
  isActive: true,
  ratingAvg: null,
  ratingCount: 0,
  terjual: 3,
};

const renderCard = (overrides = {}) =>
  render(
    <MemoryRouter>
      <ProductCard product={{ ...product, ...overrides }} />
    </MemoryRouter>,
  );

describe('ProductCard', () => {
  it('berupa tautan ke halaman produk', () => {
    const { container } = renderCard();
    const root = container.firstElementChild;
    expect(root.tagName).toBe('A');
    expect(root).toHaveAttribute('href', '/product/5');
  });

  it('menampilkan harga sebenarnya tanpa diskon atau harga coret fiktif', () => {
    const { container } = renderCard();
    expect(screen.getByText(formatRupiah(15000))).toBeInTheDocument();
    expect(container.textContent).not.toContain('%');
    expect(container.querySelector('.line-through')).toBeNull();
  });

  it('menampilkan rating dari ratingAvg/ratingCount dalam satu elemen berlabel', () => {
    renderCard({ ratingAvg: 4.5, ratingCount: 12 });
    expect(screen.getByRole('img', { name: 'Rating 4,5 dari 5' })).toBeInTheDocument();
    expect(screen.getByText('(12)')).toBeInTheDocument();
  });

  it('menandai produk tanpa ulasan', () => {
    renderCard();
    expect(screen.getByText('Belum ada ulasan')).toBeInTheDocument();
  });

  it('produk nonaktif tidak bisa dibuka dan diberi label', () => {
    const { container } = renderCard({ isActive: false });
    expect(screen.getByText('Tidak tersedia')).toBeInTheDocument();
    expect(container.querySelector('a')).toBeNull();
  });
});
