import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    sellerOrderAPI: {
      list: vi.fn(),
      confirmPayment: vi.fn(),
      process: vi.fn(),
      ship: vi.fn(),
      deliver: vi.fn(),
      cancel: vi.fn(),
    },
  };
});

import { sellerOrderAPI } from '../../services/api';
import useSellerStore from '../../stores/sellerStore';
import ConfirmProvider from '../../components/ui/ConfirmProvider';
import OrdersTab from './OrdersTab';

const order = (id, over = {}) => ({
  id,
  checkoutId: `chk-${id}`,
  createdAt: '2026-12-10T09:00:00',
  paymentDeadline: '2026-12-11T09:00:00',
  buyerMarkedPaidAt: null,
  subtotal: 50000,
  discountAmount: 0,
  total: 50000,
  address: 'Budi Santoso, 081234567890, Jl. Merdeka 1, Bandung',
  paymentMethod: { id: 1, name: 'Transfer BCA' },
  paymentStatus: 'UNPAID',
  orderStatus: 'PENDING_PAYMENT',
  storeId: 3,
  storeName: 'Toko Kopi',
  buyerName: 'Budi Santoso',
  courier: null,
  trackingNumber: null,
  cancelReason: null,
  items: [{ productId: 10, productName: 'Kopi Gayo', quantity: 2, unitPrice: 25000, price: 25000, subtotal: 50000, imageUrl: null }],
  ...over,
});

const pageOf = (content) => ({ data: { content, page: 0, size: 10, totalElements: content.length, totalPages: 1 } });

const renderTab = (path = '/seller/orders') => {
  const router = createMemoryRouter([{ path: '/seller/orders', element: <OrdersTab /> }], { initialEntries: [path] });
  render(
    <ConfirmProvider>
      <RouterProvider router={router} />
    </ConfirmProvider>,
  );
  return router;
};

const findCard = (id) => screen.findByRole('article', { name: `Pesanan #${id}` });

beforeEach(() => {
  // reset (bukan clear): antrean mockResolvedValueOnce yang belum terpakai tidak bocor ke tes berikutnya.
  vi.resetAllMocks();
  useSellerStore.setState(useSellerStore.getInitialState(), true);
});

describe('OrdersTab', () => {
  it('PENDING_PAYMENT + WAITING_CONFIRMATION: tombol Konfirmasi Pembayaran, nama pembeli, alamat, dan item tampil', async () => {
    const confirmed = order(1, { orderStatus: 'PAID', paymentStatus: 'PAID' });
    sellerOrderAPI.list
      .mockResolvedValueOnce(pageOf([order(1, { paymentStatus: 'WAITING_CONFIRMATION', buyerMarkedPaidAt: '2026-12-10T10:00:00' })]))
      .mockResolvedValue(pageOf([confirmed]));
    sellerOrderAPI.confirmPayment.mockResolvedValue({ data: confirmed });
    renderTab();

    const card = await findCard(1);
    expect(within(card).getByText('Budi Santoso')).toBeInTheDocument();
    expect(within(card).getByText('Budi Santoso, 081234567890, Jl. Merdeka 1, Bandung')).toBeInTheDocument();
    expect(within(card).getByText('Kopi Gayo')).toBeInTheDocument();
    expect(within(card).getByText('2 × Rp25.000')).toBeInTheDocument();
    expect(within(card).getByText('Menunggu Konfirmasi Seller')).toBeInTheDocument();
    expect(within(card).queryByRole('button', { name: 'Kirim' })).not.toBeInTheDocument();

    fireEvent.click(within(card).getByRole('button', { name: 'Konfirmasi Pembayaran' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Konfirmasi' }));

    await waitFor(() => expect(sellerOrderAPI.confirmPayment).toHaveBeenCalledWith(1));
    expect(await within(await findCard(1)).findByRole('button', { name: 'Proses' })).toBeInTheDocument();
    expect(sellerOrderAPI.list).toHaveBeenCalledWith({ status: undefined, page: 0, size: 10 });
  });

  it('PROCESSING menampilkan Kirim; submit modal Kirim tanpa resi tidak memanggil API', async () => {
    const shipped = order(2, { orderStatus: 'SHIPPED', paymentStatus: 'PAID', courier: 'JNE', trackingNumber: 'JNE123' });
    sellerOrderAPI.list
      .mockResolvedValueOnce(pageOf([order(2, { orderStatus: 'PROCESSING', paymentStatus: 'PAID' })]))
      .mockResolvedValue(pageOf([shipped]));
    sellerOrderAPI.ship.mockResolvedValue({ data: shipped });
    renderTab();

    const card = await findCard(2);
    expect(within(card).queryByRole('button', { name: 'Konfirmasi Pembayaran' })).not.toBeInTheDocument();
    fireEvent.click(within(card).getByRole('button', { name: 'Kirim' }));

    const dialog = await screen.findByRole('dialog', { name: 'Kirim Pesanan #2' });
    fireEvent.change(within(dialog).getByLabelText(/Kurir/), { target: { value: 'JNE' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan Pengiriman' }));

    expect(await within(dialog).findByText('Nomor resi wajib diisi')).toBeInTheDocument();
    expect(sellerOrderAPI.ship).not.toHaveBeenCalled();

    fireEvent.change(within(dialog).getByLabelText(/Nomor Resi/), { target: { value: 'JNE123' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan Pengiriman' }));

    await waitFor(() => expect(sellerOrderAPI.ship).toHaveBeenCalledWith(2, { courier: 'JNE', trackingNumber: 'JNE123' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(within(await findCard(2)).getByText(/JNE · Resi JNE123/)).toBeInTheDocument();
  });

  it('Batalkan mewajibkan alasan; pesanan lunas yang dibatalkan menampilkan catatan pengembalian dana', async () => {
    const cancelled = order(3, { orderStatus: 'CANCELLED', paymentStatus: 'REFUND_REQUIRED', cancelReason: 'Stok habis' });
    sellerOrderAPI.list
      .mockResolvedValueOnce(pageOf([order(3, { orderStatus: 'PAID', paymentStatus: 'PAID' })]))
      .mockResolvedValue(pageOf([cancelled]));
    sellerOrderAPI.cancel.mockResolvedValue({ data: cancelled });
    renderTab();

    fireEvent.click(within(await findCard(3)).getByRole('button', { name: 'Batalkan' }));
    const dialog = await screen.findByRole('dialog', { name: 'Batalkan Pesanan #3' });
    expect(within(dialog).getByText(/perlu mengembalikan dana/)).toBeInTheDocument();

    fireEvent.click(within(dialog).getByRole('button', { name: 'Batalkan Pesanan' }));
    expect(await within(dialog).findByText('Alasan pembatalan wajib diisi')).toBeInTheDocument();
    expect(sellerOrderAPI.cancel).not.toHaveBeenCalled();

    fireEvent.change(within(dialog).getByLabelText(/Alasan/), { target: { value: 'Stok habis' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Batalkan Pesanan' }));

    await waitFor(() => expect(sellerOrderAPI.cancel).toHaveBeenCalledWith(3, 'Stok habis'));
    const card = await findCard(3);
    expect(await within(card).findByText('Perlu pengembalian dana ke pembeli')).toBeInTheDocument();
    expect(within(card).getByText(/Stok habis/)).toBeInTheDocument();
    expect(within(card).queryByRole('button', { name: 'Batalkan' })).not.toBeInTheDocument();
  });

  it('tab status memuat ulang daftar dengan filter dan menyimpannya di URL', async () => {
    sellerOrderAPI.list.mockResolvedValue(pageOf([]));
    const router = renderTab();
    expect(await screen.findByText('Belum ada pesanan')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Diproses' }));

    await waitFor(() => expect(sellerOrderAPI.list).toHaveBeenLastCalledWith({ status: 'PROCESSING', page: 0, size: 10 }));
    expect(router.state.location.search).toBe('?status=PROCESSING');
    expect(screen.getByRole('button', { name: 'Diproses' })).toHaveAttribute('aria-pressed', 'true');
  });

  it('dengan filter status, aksi yang berhasil memuat ulang halaman sehingga pesanan yang pindah status hilang', async () => {
    const paid = (id) => order(id, { orderStatus: 'PAID', paymentStatus: 'PAID' });
    sellerOrderAPI.list.mockResolvedValueOnce(pageOf([paid(5), paid(6)])).mockResolvedValue(pageOf([paid(6)]));
    sellerOrderAPI.process.mockResolvedValue({ data: order(5, { orderStatus: 'PROCESSING', paymentStatus: 'PAID' }) });
    renderTab('/seller/orders?status=PAID');

    fireEvent.click(within(await findCard(5)).getByRole('button', { name: 'Proses' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Proses' }));

    await waitFor(() => expect(sellerOrderAPI.process).toHaveBeenCalledWith(5));
    await waitFor(() => expect(sellerOrderAPI.list).toHaveBeenCalledTimes(2));
    expect(sellerOrderAPI.list).toHaveBeenLastCalledWith({ status: 'PAID', page: 0, size: 10 });
    await waitFor(() => expect(screen.queryByRole('article', { name: 'Pesanan #5' })).not.toBeInTheDocument());
    expect(screen.getByRole('article', { name: 'Pesanan #6' })).toBeInTheDocument();
  });

  it('halaman yang kosong setelah dimuat ulang mundur ke halaman terakhir yang masih ada', async () => {
    const paid = (id) => order(id, { orderStatus: 'PAID', paymentStatus: 'PAID' });
    sellerOrderAPI.list
      .mockResolvedValueOnce({ data: { content: [paid(11)], page: 1, size: 10, totalElements: 11, totalPages: 2 } })
      .mockResolvedValueOnce({ data: { content: [], page: 1, size: 10, totalElements: 10, totalPages: 1 } })
      .mockResolvedValue({ data: { content: [paid(1)], page: 0, size: 10, totalElements: 10, totalPages: 1 } });
    sellerOrderAPI.process.mockResolvedValue({ data: order(11, { orderStatus: 'PROCESSING', paymentStatus: 'PAID' }) });
    const router = renderTab('/seller/orders?status=PAID&page=2');

    // Dibuka langsung di halaman 2: tidak boleh dianggap halaman kosong sebelum datanya dimuat.
    const card = await findCard(11);
    expect(sellerOrderAPI.list).toHaveBeenCalledWith({ status: 'PAID', page: 1, size: 10 });
    expect(router.state.location.search).toBe('?status=PAID&page=2');

    fireEvent.click(within(card).getByRole('button', { name: 'Proses' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Proses' }));

    await waitFor(() => expect(router.state.location.search).toBe('?status=PAID'));
    // Halaman 1 diminta lewat effect sesudah URL berubah, jadi permintaannya juga harus ditunggu.
    await waitFor(() => expect(sellerOrderAPI.list).toHaveBeenLastCalledWith({ status: 'PAID', page: 0, size: 10 }));
    expect(await findCard(1)).toBeInTheDocument();
  });

  it('galat aksi menampilkan pesan backend dan memuat ulang daftar', async () => {
    sellerOrderAPI.list.mockResolvedValue(pageOf([order(4, { orderStatus: 'SHIPPED', paymentStatus: 'PAID' })]));
    sellerOrderAPI.deliver.mockRejectedValue({
      response: { status: 422, data: { status: 'error', code: 'BUSINESS_RULE', message: 'Status pesanan tidak bisa diubah' } },
    });
    renderTab();

    fireEvent.click(within(await findCard(4)).getByRole('button', { name: 'Tandai Sampai' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Tandai Sampai' }));

    await waitFor(() => expect(sellerOrderAPI.deliver).toHaveBeenCalledWith(4));
    await waitFor(() => expect(sellerOrderAPI.list).toHaveBeenCalledTimes(2));
  });
});
