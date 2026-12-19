import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, orderAPI: { getCheckout: vi.fn(), markCheckoutPaid: vi.fn() } };
});

import { orderAPI } from '../services/api';
import ConfirmProvider from '../components/ui/ConfirmProvider';
import PaymentPage from './PaymentPage';

const future = () => new Date(Date.now() + 3 * 3600 * 1000).toISOString();

const checkoutOf = (paymentStatus, orderStatus = 'PENDING_PAYMENT', deadline = future()) => ({
  checkoutId: 'chk-9',
  orderIds: [1, 2],
  grandTotal: 90000,
  paymentDeadline: deadline,
  paymentMethod: { id: 1, name: 'Transfer BCA' },
  paymentInstructions: { bankName: 'BCA', accountNumber: '1234567890', accountName: 'PT NusaCart', amount: 90000 },
  orders: [
    { id: 1, storeId: 7, storeName: 'Toko A', orderStatus, paymentStatus, total: 40000, discountAmount: 0, items: [{ productId: 1, productName: 'Kopi', quantity: 2, unitPrice: 20000, subtotal: 40000 }] },
    { id: 2, storeId: 8, storeName: 'Toko B', orderStatus, paymentStatus, total: 50000, discountAmount: 0, items: [{ productId: 2, productName: 'Teh', quantity: 1, unitPrice: 50000, subtotal: 50000 }] },
  ],
});

const renderPage = () =>
  render(
    <ConfirmProvider>
      <MemoryRouter initialEntries={['/payment/chk-9']}>
        <Routes>
          <Route path="/payment/:checkoutId" element={<PaymentPage />} />
        </Routes>
      </MemoryRouter>
    </ConfirmProvider>,
  );

const CONFIRM_TEXT = 'Pastikan Anda sudah mentransfer Rp90.000 ke BCA; setelah ditandai, pembatalan hanya lewat penjual.';

beforeEach(() => vi.clearAllMocks());

describe('PaymentPage', () => {
  it('memuat checkout, menampilkan instruksi transfer, ringkasan per toko, tanpa form kartu', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('UNPAID') });
    const { container } = renderPage();

    expect(await screen.findByText('1234567890')).toBeInTheDocument();
    expect(orderAPI.getCheckout).toHaveBeenCalledWith('chk-9');
    expect(screen.getByText('PT NusaCart')).toBeInTheDocument();
    expect(screen.getByText('Toko A')).toBeInTheDocument();
    expect(screen.getByText('Toko B')).toBeInTheDocument();
    expect(screen.getByLabelText('Sisa waktu pembayaran')).toHaveTextContent(/^02:5\d:\d\d$|^03:00:00$/);
    expect(container.querySelector('input[name="cardNumber"], input[name="cvv"]')).toBeNull();
    expect(screen.queryByPlaceholderText(/kartu|cvv/i)).toBeNull();
  });

  it('"Saya Sudah Bayar" meminta konfirmasi, memanggil markCheckoutPaid(checkoutId), lalu menampilkan menunggu konfirmasi', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('UNPAID') });
    orderAPI.markCheckoutPaid.mockResolvedValue({ data: checkoutOf('WAITING_CONFIRMATION') });
    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: 'Saya Sudah Bayar' }));
    expect(await screen.findByText(CONFIRM_TEXT)).toBeInTheDocument();
    expect(orderAPI.markCheckoutPaid).not.toHaveBeenCalled();
    fireEvent.click(screen.getByRole('button', { name: 'Ya, Sudah Transfer' }));

    await waitFor(() => expect(orderAPI.markCheckoutPaid).toHaveBeenCalledWith('chk-9'));
    expect(await screen.findByText('Menunggu konfirmasi seller')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Saya Sudah Bayar' })).not.toBeInTheDocument();
  });

  it('konfirmasi dibatalkan: tidak ada yang ditandai', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('UNPAID') });
    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: 'Saya Sudah Bayar' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Belum' }));
    await waitFor(() => expect(screen.queryByText(CONFIRM_TEXT)).not.toBeInTheDocument());
    expect(orderAPI.markCheckoutPaid).not.toHaveBeenCalled();
  });

  it('gagal menandai: status dimuat ulang dari server', async () => {
    orderAPI.getCheckout.mockResolvedValueOnce({ data: checkoutOf('UNPAID') });
    orderAPI.getCheckout.mockResolvedValueOnce({ data: checkoutOf('CANCELLED', 'CANCELLED') });
    orderAPI.markCheckoutPaid.mockRejectedValue(
      Object.assign(new Error('x'), { response: { status: 422, data: { message: 'Batas waktu pembayaran sudah lewat' } } }),
    );
    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: 'Saya Sudah Bayar' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Sudah Transfer' }));

    await waitFor(() => expect(orderAPI.getCheckout).toHaveBeenCalledTimes(2));
    expect(await screen.findByText('Pesanan dibatalkan')).toBeInTheDocument();
  });

  it('menunggu konfirmasi: instruksi transfer tetap terlihat (hanya baca), tanpa tombol bayar', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('WAITING_CONFIRMATION') });
    renderPage();
    expect(await screen.findByText('Menunggu konfirmasi seller')).toBeInTheDocument();
    expect(screen.getByText('1234567890')).toBeInTheDocument();
    expect(screen.getByText('PT NusaCart')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Saya Sudah Bayar' })).not.toBeInTheDocument();
    expect(screen.queryByLabelText('Sisa waktu pembayaran')).not.toBeInTheDocument();
  });

  it('dibatalkan dengan pengembalian dana: panduan refund dan tautan Hubungi Penjual', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('REFUND_REQUIRED', 'CANCELLED') });
    renderPage();
    expect(await screen.findByText('Pesanan dibatalkan')).toBeInTheDocument();
    expect(screen.getByText(/Dana Anda akan dikembalikan oleh penjual; hubungi penjual lewat chat\./)).toBeInTheDocument();
    const links = screen.getAllByRole('link', { name: /Hubungi Penjual/ });
    expect(links.map((a) => a.getAttribute('href'))).toEqual(['/chat?toko=7', '/chat?toko=8']);
  });

  it('pesanan dibatalkan: tampil status dibatalkan dengan CTA Belanja Lagi', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('CANCELLED', 'CANCELLED') });
    renderPage();
    expect(await screen.findByText('Pesanan dibatalkan')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Belanja Lagi' })).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Saya Sudah Bayar' })).not.toBeInTheDocument();
  });

  it('tenggat lewat saat masih UNPAID: tampil kedaluwarsa dan tombol bayar hilang', async () => {
    orderAPI.getCheckout.mockResolvedValue({ data: checkoutOf('UNPAID', 'PENDING_PAYMENT', new Date(Date.now() - 1000).toISOString()) });
    renderPage();
    expect(await screen.findByText('Batas waktu pembayaran telah habis')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Saya Sudah Bayar' })).not.toBeInTheDocument();
  });

  it('gagal memuat: pesan galat dan tombol coba lagi', async () => {
    orderAPI.getCheckout.mockRejectedValueOnce(Object.assign(new Error('x'), { response: { status: 404, data: { message: 'Checkout tidak ditemukan' } } }));
    renderPage();
    expect(await screen.findByText('Checkout tidak ditemukan')).toBeInTheDocument();
    orderAPI.getCheckout.mockResolvedValueOnce({ data: checkoutOf('UNPAID') });
    fireEvent.click(screen.getByRole('button', { name: 'Coba lagi' }));
    expect(await screen.findByText('1234567890')).toBeInTheDocument();
  });
});
