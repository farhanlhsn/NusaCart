import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

import { MemoryRouter } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    productAPI: { list: vi.fn() },
    generalCategoryAPI: { getAll: vi.fn() },
  };
});

import { productAPI, generalCategoryAPI } from '../services/api';
import useProductStore from '../stores/productStore';
import useCategoryStore from '../stores/categoryStore';
import ProductsPage from './ProductsPage';

const makePage = (page) => ({
  data: {
    content: Array.from({ length: 12 }, (_, i) => ({
      productId: page * 100 + i + 1,
      productName: `Produk ${page * 100 + i + 1}`,
      price: 10000,
      isActive: true,
      imageUrls: [],
    })),
    page,
    size: 12,
    totalElements: 30,
    totalPages: 3,
  },
});

describe('ProductsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    useProductStore.getState().resetStore();
    useCategoryStore.getState().resetStore();
    generalCategoryAPI.getAll.mockResolvedValue({ data: [{ value: 'PAKAIAN', displayName: 'Pakaian' }] });
    productAPI.list.mockImplementation(async (params) => makePage(params.page ?? 0));
  });

  it('klik halaman 2 memanggil list dengan page 1', async () => {
    render(
      <MemoryRouter>
        <ProductsPage />
      </MemoryRouter>,
    );
    expect(await screen.findByText('Produk 1')).toBeInTheDocument();
    expect(productAPI.list).toHaveBeenLastCalledWith(expect.objectContaining({ page: 0 }));

    fireEvent.click(screen.getAllByRole('button', { name: 'Halaman 2' })[0]);

    await waitFor(() => expect(productAPI.list).toHaveBeenLastCalledWith(expect.objectContaining({ page: 1 })));
    expect(await screen.findByText('Produk 101')).toBeInTheDocument();
    expect(screen.getByText('Menampilkan 13 - 24 dari 30 produk')).toBeInTheDocument();
  });

  it('menampilkan pesan ramah dan tombol Coba lagi saat gagal', async () => {
    productAPI.list.mockRejectedValueOnce(new Error('boom'));
    render(
      <MemoryRouter>
        <ProductsPage />
      </MemoryRouter>,
    );
    expect(await screen.findByRole('button', { name: 'Coba lagi' })).toBeInTheDocument();
    expect(screen.queryByText(/Database/i)).toBeNull();
    fireEvent.click(screen.getByRole('button', { name: 'Coba lagi' }));
    expect(await screen.findByText('Produk 1')).toBeInTheDocument();
  });
});
