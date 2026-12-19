import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    reviewAPI: { getByProduct: vi.fn(), create: vi.fn(), update: vi.fn(), delete: vi.fn() },
    orderAPI: { getAll: vi.fn() },
  };
});

import { reviewAPI, orderAPI } from '../services/api';
import useReviewStore from '../stores/reviewStore';
import useAuthStore from '../stores/authStore';
import ConfirmProvider from './ui/ConfirmProvider';
import ReviewSection from './ReviewSection';

const renderSection = () =>
  render(
    <MemoryRouter>
      <ConfirmProvider>
        <ReviewSection productId={3} />
      </ConfirmProvider>
    </MemoryRouter>,
  );

const completedOrder = { orderStatus: 'COMPLETED', items: [{ productId: 3 }] };

beforeEach(() => {
  vi.clearAllMocks();
  useReviewStore.getState().resetStore();
  useAuthStore.setState({ isAuthenticated: true, user: { userId: 1, name: 'Sari', roles: ['USER'] } });
  reviewAPI.getByProduct.mockResolvedValue({ data: [] });
  orderAPI.getAll.mockResolvedValue({ data: [completedOrder] });
});

describe('ReviewSection', () => {
  it('menyembunyikan form untuk pengguna tanpa pesanan selesai produk ini', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [{ orderStatus: 'PAID', items: [{ productId: 3 }] }] });
    renderSection();
    expect(await screen.findByText(/hanya dapat mengulas produk yang pesanannya sudah selesai/)).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Tulis Ulasan' })).toBeNull();
  });

  it('menampilkan pesan 409 dari backend di dalam form', async () => {
    reviewAPI.create.mockRejectedValue({
      response: { status: 409, data: { message: 'Anda sudah mengulas produk ini' } },
    });
    renderSection();
    fireEvent.click(await screen.findByRole('button', { name: 'Tulis Ulasan' }));
    fireEvent.change(screen.getByLabelText('Ulasan Anda'), { target: { value: 'Bagus sekali' } });
    fireEvent.click(screen.getByRole('button', { name: 'Kirim Ulasan' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Anda sudah mengulas produk ini');
  });

  it('pemilik ulasan bisa menghapus setelah konfirmasi', async () => {
    reviewAPI.getByProduct
      .mockResolvedValueOnce({ data: [{ reviewId: 11, userName: 'Sari', rating: 4, comment: 'Oke', isMine: true, createdAt: '2026-12-01T10:00:00' }] })
      .mockResolvedValue({ data: [] });
    reviewAPI.delete.mockResolvedValue({ status: 204, data: '' });
    renderSection();
    fireEvent.click(await screen.findByRole('button', { name: 'Hapus' }));
    const dialog = await screen.findByRole('dialog');
    fireEvent.click(within(dialog).getByRole('button', { name: 'Hapus' }));
    await waitFor(() => expect(reviewAPI.delete).toHaveBeenCalledWith(11));
  });
});
