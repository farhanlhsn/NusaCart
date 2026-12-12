import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    orderAPI: { place: vi.fn() },
    cartAPI: { get: vi.fn() },
    addressAPI: { getAll: vi.fn() },
    paymentMethodAPI: { getActive: vi.fn() },
    discountAPI: { getByCode: vi.fn() },
  };
});

import { orderAPI, cartAPI, addressAPI, paymentMethodAPI, discountAPI } from '../services/api';
import useCartStore from '../stores/cartStore';
import useAddressStore from '../stores/addressStore';
import usePaymentMethodStore from '../stores/paymentMethodStore';
import ConfirmProvider from '../components/ui/ConfirmProvider';
import CheckoutPage from './CheckoutPage';

const ADDRESSES = [
  { addressId: 11, namaPenerima: 'Budi', phoneNumber: '0811', jalan: 'Jl. A', kelurahan: 'K', kecamatan: 'C', kotaKabupaten: 'Bandung', provinsi: 'Jabar', kodePos: '40111', isUtama: false },
  { addressId: 12, namaPenerima: 'Sari', phoneNumber: '0822', jalan: 'Jl. B', kelurahan: 'K', kecamatan: 'C', kotaKabupaten: 'Jakarta', provinsi: 'DKI', kodePos: '10110', isUtama: true },
];
const METHODS = [
  { id: 1, name: 'Transfer BCA', type: 'BANK_TRANSFER', isActive: true },
  { id: 2, name: 'Transfer Mandiri', type: 'BANK_TRANSFER', isActive: true },
  { id: 3, name: 'GoPay', type: 'E_WALLET', isActive: true },
  { id: 4, name: 'Transfer Lama', type: 'BANK_TRANSFER', isActive: false },
  { id: 5, name: 'Transfer BRI (data lama)', type: 'bank_transfer', isActive: true },
];

function renderCheckout() {
  const router = createMemoryRouter(
    [
      { path: '/checkout', element: <CheckoutPage /> },
      { path: '/payment/:checkoutId', element: <div>Halaman Pembayaran</div> },
      { path: '/cart', element: <div>Halaman Keranjang</div> },
    ],
    { initialEntries: ['/checkout'] },
  );
  render(
    <ConfirmProvider>
      <RouterProvider router={router} />
    </ConfirmProvider>,
  );
  return router;
}

beforeEach(() => {
  vi.clearAllMocks();
  useCartStore.setState(useCartStore.getInitialState(), true);
  useAddressStore.setState(useAddressStore.getInitialState(), true);
  usePaymentMethodStore.setState(usePaymentMethodStore.getInitialState(), true);
  useCartStore.setState({
    checkoutItems: [{ id: 1, productId: 10, name: 'Kopi', price: 25000, qty: 2, stock: 9, image: 'x.png', store: { id: 7, name: 'Toko Kopi', location: 'Bandung' } }],
  });
  addressAPI.getAll.mockResolvedValue({ data: ADDRESSES });
  paymentMethodAPI.getActive.mockResolvedValue({ data: METHODS });
  cartAPI.get.mockResolvedValue({ data: [] });
});

describe('CheckoutPage', () => {
  it('hanya menawarkan metode BANK_TRANSFER yang aktif dan memilih alamat utama', async () => {
    renderCheckout();
    expect(await screen.findByRole('radio', { name: /Transfer BCA/ })).toBeChecked();
    expect(screen.getByRole('radio', { name: /Transfer Mandiri/ })).toBeInTheDocument();
    expect(screen.queryByText('GoPay')).not.toBeInTheDocument();
    expect(screen.queryByText('Transfer Lama')).not.toBeInTheDocument();
    // Tipe lama huruf kecil tetap dianggap transfer bank (backend juga membandingkan tanpa peka huruf).
    expect(screen.getByRole('radio', { name: /Transfer BRI \(data lama\)/ })).toBeInTheDocument();
    expect(await screen.findByText('Sari')).toBeInTheDocument();
    expect(screen.getByText('Ongkos kirim')).toBeInTheDocument();
    expect(screen.getByText('Belum termasuk, sepakati dengan penjual')).toBeInTheDocument();
    expect(screen.queryByText('Gratis')).not.toBeInTheDocument();
  });

  it('klik ganda tombol pesan memanggil orderAPI.place sekali, dengan metode pilihan, lalu ke /payment/:checkoutId', async () => {
    let finish;
    orderAPI.place.mockImplementation(() => new Promise((resolve) => (finish = resolve)));
    const router = renderCheckout();

    fireEvent.click(await screen.findByRole('radio', { name: /Transfer Mandiri/ }));
    const submit = await screen.findByRole('button', { name: /Buat Pesanan/ });
    await waitFor(() => expect(submit).toBeEnabled());
    fireEvent.click(submit);
    fireEvent.click(submit);

    await waitFor(() => expect(orderAPI.place).toHaveBeenCalledTimes(1));
    expect(orderAPI.place).toHaveBeenCalledWith({
      addressId: 12,
      paymentMethodId: 2,
      items: [{ productId: 10, quantity: 2 }],
    });

    finish({ data: { checkoutId: 'chk-1', orderIds: [5] } });
    await screen.findByText('Halaman Pembayaran');
    expect(router.state.location.pathname).toBe('/payment/chk-1');
    expect(orderAPI.place).toHaveBeenCalledTimes(1);
  });

  it('kode promo dibaca dari DTO langsung, total tampil sebagai perkiraan, dan promoCode ikut dikirim', async () => {
    discountAPI.getByCode.mockResolvedValue({ data: { promoCode: 'HEMAT10', valid: true, discountPercentage: 10, minPurchase: null } });
    orderAPI.place.mockResolvedValue({ data: { checkoutId: 'chk-2' } });
    renderCheckout();

    fireEvent.change(await screen.findByLabelText('Kode promo'), { target: { value: 'hemat10' } });
    fireEvent.click(screen.getByRole('button', { name: 'Terapkan' }));

    expect(await screen.findByText('Diskon 10%')).toBeInTheDocument();
    expect(screen.getByText(/Diskon Promo \(perkiraan\)/)).toBeInTheDocument();
    expect(screen.getByText('-Rp5.000')).toBeInTheDocument();

    const submit = screen.getByRole('button', { name: /Buat Pesanan/ });
    await waitFor(() => expect(submit).toBeEnabled());
    fireEvent.click(submit);
    await waitFor(() => expect(orderAPI.place).toHaveBeenCalledWith(expect.objectContaining({ promoCode: 'HEMAT10' })));
  });

  it('promo tidak valid menampilkan pesan dan tidak mengubah total', async () => {
    discountAPI.getByCode.mockResolvedValue({ data: { promoCode: 'LAMA', valid: false } });
    renderCheckout();
    fireEvent.change(await screen.findByLabelText('Kode promo'), { target: { value: 'lama' } });
    fireEvent.click(screen.getByRole('button', { name: 'Terapkan' }));
    expect(await screen.findByText(/tidak valid/)).toBeInTheDocument();
    expect(screen.queryByText(/perkiraan/)).not.toBeInTheDocument();
  });

  it('gagal membuat pesanan (409): pesan server ditampilkan dan tombol aktif kembali', async () => {
    orderAPI.place.mockRejectedValue(Object.assign(new Error('x'), { response: { status: 409, data: { message: 'Pesanan sedang diproses, silakan coba lagi.' } } }));
    renderCheckout();
    const submit = await screen.findByRole('button', { name: /Buat Pesanan/ });
    await waitFor(() => expect(submit).toBeEnabled());
    fireEvent.click(submit);
    await waitFor(() => expect(orderAPI.place).toHaveBeenCalled());
    await waitFor(() => expect(screen.getByRole('button', { name: /Buat Pesanan/ })).toBeEnabled());
    expect(screen.queryByText('Halaman Pembayaran')).not.toBeInTheDocument();
  });
});
