import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    tokoAPI: { getMyStores: vi.fn() },
    categoryAPI: { getMyCategories: vi.fn() },
  };
});

import { categoryAPI, tokoAPI } from '../../services/api';
import useSellerStore from '../../stores/sellerStore';
import useAuthStore from '../../stores/authStore';
import SellerLayout from './SellerLayout';

const MENU = ['Ringkasan', 'Pesanan', 'Produk', 'Kategori', 'Analitik', 'Toko'];

const renderAt = (path) => {
  const router = createMemoryRouter(
    [
      {
        path: '/seller',
        element: <SellerLayout />,
        children: [
          { index: true, element: <p>Isi ringkasan</p> },
          { path: 'orders', element: <p>Isi pesanan</p> },
        ],
      },
    ],
    { initialEntries: [path] },
  );
  render(<RouterProvider router={router} />);
  return router;
};

beforeEach(() => {
  vi.clearAllMocks();
  useSellerStore.setState(useSellerStore.getInitialState(), true);
  useAuthStore.setState({ isAuthenticated: true, user: { userId: 1, name: 'Sari', roles: ['USER', 'SELLER'] } });
  categoryAPI.getMyCategories.mockResolvedValue({ data: { content: [], page: 0, size: 100, totalElements: 0, totalPages: 0 } });
});

describe('SellerLayout', () => {
  it('sidebar dan navigasi bawah (mobile) memuat menu yang sama dengan menu aktif ditandai; menu Pelanggan tidak ada', async () => {
    tokoAPI.getMyStores.mockResolvedValue({ data: [{ idToko: 3, namaToko: 'Toko Kopi' }] });
    renderAt('/seller/orders');

    expect(await screen.findByText('Isi pesanan')).toBeInTheDocument();
    const navs = screen.getAllByRole('navigation', { name: 'Menu seller' });
    expect(navs).toHaveLength(2);
    for (const nav of navs) {
      expect(within(nav).getAllByRole('link').map((a) => a.textContent.trim())).toEqual(MENU);
      expect(within(nav).getByRole('link', { name: 'Pesanan' })).toHaveAttribute('aria-current', 'page');
      expect(within(nav).getByRole('link', { name: 'Ringkasan' })).not.toHaveAttribute('aria-current');
    }
    expect(screen.queryByText(/Pelanggan|Customers/)).not.toBeInTheDocument();
    expect(screen.getAllByRole('link', { name: 'Lihat halaman toko' })[0]).toHaveAttribute('href', '/toko/3');
  });

  it('seller tanpa toko diarahkan ke profil', async () => {
    tokoAPI.getMyStores.mockResolvedValue({ data: [] });
    renderAt('/seller');
    expect(await screen.findByText('Anda belum memiliki toko')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Buka profil' })).toHaveAttribute('href', '/profile');
  });
});
