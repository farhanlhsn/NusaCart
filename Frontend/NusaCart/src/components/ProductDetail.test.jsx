import { beforeEach, describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    productAPI: { getById: vi.fn() },
    reviewAPI: { getByProduct: vi.fn() },
  };
});

import { productAPI, reviewAPI } from '../services/api';
import useProductStore from '../stores/productStore';
import ProductDetail from './ProductDetail';
import ConfirmProvider from './ui/ConfirmProvider';

// Bentuk ProductResponseDTO backend: nama toko dikirim sebagai `namaToko`.
const product = {
  productId: 1,
  productName: 'iPhone 15 128GB',
  description: 'Garansi resmi.',
  price: 12999000,
  stock: 5,
  idToko: 3,
  namaToko: 'Gadget Nusantara',
  imageUrls: [],
  isActive: true,
  ratingAvg: null,
  ratingCount: 0,
};

const renderDetail = () =>
  render(
    <ConfirmProvider>
      <MemoryRouter initialEntries={['/product/1']}>
        <Routes>
          <Route path="/product/:id" element={<ProductDetail />} />
        </Routes>
      </MemoryRouter>
    </ConfirmProvider>,
  );

describe('ProductDetail', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    useProductStore.getState().resetStore();
    productAPI.getById.mockResolvedValue({ data: product });
    reviewAPI.getByProduct.mockResolvedValue({ data: [] });
  });

  it('menampilkan nama toko dari field namaToko backend', async () => {
    renderDetail();

    const storeLink = await screen.findByRole('link', { name: 'Gadget Nusantara' });
    expect(storeLink).toHaveAttribute('href', '/toko/3');
    expect(screen.getByRole('button', { name: /chat dengan toko gadget nusantara/i })).toBeInTheDocument();
  });
});
