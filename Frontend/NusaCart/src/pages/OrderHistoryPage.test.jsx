import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    orderAPI: { getAll: vi.fn(), cancel: vi.fn(), complete: vi.fn() },
    trackingAPI: { getByOrder: vi.fn() },
    reviewAPI: { getByProduct: vi.fn() },
  };
});

import { orderAPI, trackingAPI, reviewAPI } from '../services/api';
import useOrderStore from '../stores/orderStore';
import useTrackingStore from '../stores/trackingStore';
import useReviewStore from '../stores/reviewStore';
import useAuthStore from '../stores/authStore';
import ConfirmProvider from '../components/ui/ConfirmProvider';
import OrderHistoryPage from './OrderHistoryPage';

const order = (id, over = {}) => ({
  id,
  checkoutId: `chk-${id}`,
  createdAt: `2026-12-0${id}T10:00:00`,
  paymentDeadline: '2026-12-20T10:00:00',
  total: 50000,
  address: 'Jl. A, Bandung',
  paymentMethod: { id: 1, name: 'Transfer BCA' },
  paymentStatus: 'UNPAID',
  orderStatus: 'PENDING_PAYMENT',
  storeId: 7,
  storeName: 'Toko Kopi',
  items: [{ productId: 10, productName: `Kopi ${id}`, quantity: 2, unitPrice: 25000, price: 25000, subtotal: 50000, imageUrl: null }],
  ...over,
});

const renderPage = () => {
  const router = createMemoryRouter(
    [
      { path: '/orders', element: <OrderHistoryPage /> },
      { path: '/payment/:checkoutId', element: <div>Halaman Pembayaran</div> },
      { path: '/product/:id', element: <div>Halaman Produk</div> },
    ],
    { initialEntries: ['/orders'] },
  );
  render(
    <ConfirmProvider>
      <RouterProvider router={router} />
    </ConfirmProvider>,
  );
  return router;
};

const card = (id) => screen.getByRole('article', { name: `Pesanan #${id}` });

beforeEach(() => {
  vi.clearAllMocks();
  useOrderStore.getState().resetStore();
  useTrackingStore.getState().resetStore();
  useReviewStore.getState().resetStore();
  useAuthStore.setState({ isAuthenticated: true, user: { userId: 1, name: 'Budi' } });
  reviewAPI.getByProduct.mockResolvedValue({ data: [] });
  trackingAPI.getByOrder.mockResolvedValue({ data: [] });
});

describe('OrderHistoryPage', () => {
  it('menampilkan label status Indonesia, harga satuan/subtotal, dan tombol Bayar menuju /payment/:checkoutId', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [order(1)] });
    const router = renderPage();

    const c = await screen.findByRole('article', { name: 'Pesanan #1' });
    expect(within(c).getByText('Menunggu Pembayaran')).toBeInTheDocument();
    expect(within(c).getByText('Pembayaran: Belum Dibayar')).toBeInTheDocument();
    expect(within(c).getByText('2 × Rp25.000')).toBeInTheDocument();
    expect(within(c).getAllByText('Rp50.000').length).toBeGreaterThan(0);

    fireEvent.click(within(c).getByRole('button', { name: 'Bayar' }));
    expect(await screen.findByText('Halaman Pembayaran')).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/payment/chk-1');
  });

  it('WAITING_CONFIRMATION: tombol Batalkan disembunyikan dan panduan hubungi penjual ditampilkan', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [order(1, { paymentStatus: 'WAITING_CONFIRMATION' })] });
    renderPage();
    const c = await screen.findByRole('article', { name: 'Pesanan #1' });
    expect(within(c).queryByRole('button', { name: 'Batalkan' })).not.toBeInTheDocument();
    expect(within(c).queryByRole('button', { name: 'Bayar' })).not.toBeInTheDocument();
    expect(within(c).getByText('Pembayaran sedang diverifikasi penjual. Hubungi penjual untuk membatalkan pesanan.')).toBeInTheDocument();
  });

  it('Hubungi Penjual menuju chat toko untuk pesanan menunggu konfirmasi, perlu refund, atau dibatalkan', async () => {
    orderAPI.getAll.mockResolvedValue({
      data: [
        order(1, { paymentStatus: 'WAITING_CONFIRMATION' }),
        order(2, { orderStatus: 'CANCELLED', paymentStatus: 'REFUND_REQUIRED' }),
        order(3, { orderStatus: 'CANCELLED', paymentStatus: 'CANCELLED' }),
      ],
    });
    renderPage();
    await screen.findByRole('article', { name: 'Pesanan #1' });
    for (const id of [1, 2, 3]) {
      expect(within(card(id)).getByRole('link', { name: 'Hubungi Penjual' })).toHaveAttribute('href', '/chat?toko=7');
    }
    expect(within(card(2)).getByText('Dana Anda akan dikembalikan oleh penjual; hubungi penjual lewat chat.')).toBeInTheDocument();
    expect(within(card(1)).queryByText(/Dana Anda akan dikembalikan/)).not.toBeInTheDocument();
  });

  it('WAITING_CONFIRMATION: tautan Lihat Pembayaran menuju halaman pembayaran checkout', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [order(1, { paymentStatus: 'WAITING_CONFIRMATION' }), order(2)] });
    renderPage();
    const c = await screen.findByRole('article', { name: 'Pesanan #1' });
    expect(within(c).getByRole('link', { name: 'Lihat Pembayaran' })).toHaveAttribute('href', '/payment/chk-1');
    expect(within(card(2)).queryByRole('link', { name: 'Lihat Pembayaran' })).not.toBeInTheDocument();
  });

  it('Batalkan meminta konfirmasi lalu memanggil cancel dan memperbarui status', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [order(1)] });
    orderAPI.cancel.mockResolvedValue({ data: order(1, { orderStatus: 'CANCELLED', paymentStatus: 'CANCELLED' }) });
    renderPage();
    fireEvent.click(within(await screen.findByRole('article', { name: 'Pesanan #1' })).getByRole('button', { name: 'Batalkan' }));

    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Batalkan' }));
    await waitFor(() => expect(orderAPI.cancel).toHaveBeenCalledWith(1, undefined));
    await waitFor(() => expect(within(card(1)).getByText('Dibatalkan', { selector: 'span' })).toBeInTheDocument());
    expect(within(card(1)).queryByRole('button', { name: 'Batalkan' })).not.toBeInTheDocument();
  });

  it('SHIPPED: Pesanan Diterima memanggil complete; kurir dan resi tampil', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [order(1, { orderStatus: 'SHIPPED', paymentStatus: 'PAID', courier: 'JNE', trackingNumber: 'JNE123' })] });
    orderAPI.complete.mockResolvedValue({ data: order(1, { orderStatus: 'COMPLETED', paymentStatus: 'PAID' }) });
    renderPage();
    const c = await screen.findByRole('article', { name: 'Pesanan #1' });
    expect(within(c).getByText(/JNE · Resi JNE123/)).toBeInTheDocument();

    fireEvent.click(within(c).getByRole('button', { name: 'Pesanan Diterima' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Sudah Diterima' }));
    await waitFor(() => expect(orderAPI.complete).toHaveBeenCalledWith(1));
    expect(await within(card(1)).findByRole('button', { name: /Beri Ulasan/ })).toBeInTheDocument();
  });

  it('timeline pelacakan menampilkan entri terbaru di atas', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [order(1, { orderStatus: 'SHIPPED', paymentStatus: 'PAID' })] });
    trackingAPI.getByOrder.mockResolvedValue({
      data: [
        { trackingId: 1, status: 'PAID', description: 'Pembayaran dikonfirmasi', updatedAt: '2026-12-02T09:00:00' },
        { trackingId: 2, status: 'SHIPPED', description: 'Paket dikirim', updatedAt: '2026-12-03T09:00:00' },
      ],
    });
    renderPage();
    fireEvent.click(within(await screen.findByRole('article', { name: 'Pesanan #1' })).getByRole('button', { name: 'Lacak Pesanan' }));

    const dialog = await screen.findByRole('dialog');
    const entries = await within(dialog).findAllByRole('listitem');
    expect(entries[0]).toHaveTextContent('Dikirim');
    expect(entries[1]).toHaveTextContent('Dibayar');
  });
});
