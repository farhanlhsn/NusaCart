import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    productAPI: { my: vi.fn() },
    categoryAPI: { getMyCategories: vi.fn(), create: vi.fn(), update: vi.fn(), delete: vi.fn() },
  };
});
vi.mock('../../lib/notify', () => ({ notify: { success: vi.fn(), error: vi.fn(), info: vi.fn() } }));

import { categoryAPI, productAPI } from '../../services/api';
import { notify } from '../../lib/notify';
import useSellerStore from '../../stores/sellerStore';
import ConfirmProvider from '../../components/ui/ConfirmProvider';
import CategoriesTab from './CategoriesTab';

const CATEGORIES = [
  { idCategory: 1, namaCategory: 'Kopi' },
  { idCategory: 2, namaCategory: 'Teh' },
];
const pageOf = (content, totalElements = content.length) => ({
  data: { content, page: 0, size: 100, totalElements, totalPages: 1 },
});

const renderTab = () =>
  render(
    <ConfirmProvider>
      <CategoriesTab />
    </ConfirmProvider>,
  );
const item = (name) => screen.getByText(name).closest('li');

beforeEach(() => {
  vi.clearAllMocks();
  useSellerStore.setState({ ...useSellerStore.getInitialState(), store: { idToko: 3 }, storeStatus: 'ready' }, true);
  categoryAPI.getMyCategories.mockResolvedValue(pageOf(CATEGORIES));
});

describe('CategoriesTab', () => {
  it('jumlah produk per kategori dihitung dari satu permintaan produk', async () => {
    productAPI.my.mockResolvedValue(pageOf([
      { productId: 1, idCategory: 1 },
      { productId: 2, idCategory: 1 },
      { productId: 3, idCategory: null },
    ]));
    renderTab();

    expect(await screen.findByText('2 produk')).toBeInTheDocument();
    expect(within(item('Teh')).getByText('0 produk')).toBeInTheDocument();
    expect(productAPI.my).toHaveBeenCalledTimes(1);
    expect(productAPI.my).toHaveBeenCalledWith({ page: 0, size: 100 });
  });

  it('hapus kategori yang masih dipakai menampilkan pesan 409 dari backend', async () => {
    productAPI.my.mockResolvedValue(pageOf([]));
    categoryAPI.delete.mockRejectedValue({
      response: { status: 409, data: { status: 'error', code: 'CONFLICT', message: 'Kategori masih dipakai 2 produk' } },
    });
    renderTab();
    await screen.findByText('Kopi');

    fireEvent.click(within(item('Kopi')).getByRole('button', { name: 'Hapus' }));
    const dialog = await screen.findByRole('dialog', { name: 'Hapus kategori Kopi?' });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Hapus' }));

    await waitFor(() => expect(categoryAPI.delete).toHaveBeenCalledWith(1));
    await waitFor(() => expect(notify.error).toHaveBeenCalledWith('Kategori masih dipakai 2 produk'));
  });
});
