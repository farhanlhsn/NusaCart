import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    discountAPI: { list: vi.fn(), getByCode: vi.fn(), create: vi.fn(), update: vi.fn(), remove: vi.fn() },
  };
});

import { discountAPI } from '../../services/api';
import ConfirmProvider from '../../components/ui/ConfirmProvider';
import PromoAdminPage from './PromoAdminPage';

const promo = (over = {}) => ({
  promoCode: 'HEMAT10',
  description: 'Hemat akhir tahun',
  discountPercentage: 10,
  validUntil: '2027-01-31T16:59:00.000+00:00',
  usageLimit: 50,
  minPurchase: 100000,
  perUserLimit: 1,
  active: true,
  valid: true,
  ...over,
});

const renderPage = () =>
  render(
    <ConfirmProvider>
      <PromoAdminPage />
    </ConfirmProvider>,
  );

const row = (code) => screen.getByText(code, { selector: 'p' }).closest('tr');

beforeEach(() => {
  vi.clearAllMocks();
});

describe('PromoAdminPage', () => {
  it('menampilkan tabel promo dan catatan bahwa daftar hanya memuat promo yang berlaku', async () => {
    discountAPI.list.mockResolvedValue({ data: [promo()] });
    renderPage();
    const r = await screen.findByText('HEMAT10', { selector: 'p' });
    expect(within(r.closest('tr')).getByText('Rp100.000')).toBeInTheDocument();
    expect(within(r.closest('tr')).getByText('Berlaku')).toBeInTheDocument();
    expect(screen.getByText(/hanya memuat promo yang masih berlaku/)).toBeInTheDocument();
  });

  it('buat promo mengirim DiscountDTO lengkap; kode duplikat (409) menampilkan pesan backend', async () => {
    discountAPI.list.mockResolvedValue({ data: [] });
    discountAPI.create.mockRejectedValueOnce({
      response: { status: 409, data: { status: 'error', code: 'CONFLICT', message: 'Kode promo BARU sudah dipakai' } },
    });
    discountAPI.create.mockResolvedValueOnce({ data: promo({ promoCode: 'BARU', perUserLimit: null, minPurchase: null }) });
    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: '+ Buat Promo' }));

    const dialog = screen.getByRole('dialog', { name: 'Buat Promo' });
    fireEvent.change(within(dialog).getByLabelText('Kode promo'), { target: { value: ' BARU ' } });
    fireEvent.change(within(dialog).getByLabelText('Diskon (%)'), { target: { value: '15' } });
    fireEvent.change(within(dialog).getByLabelText('Berlaku sampai'), { target: { value: '2030-12-31T23:59' } });
    fireEvent.change(within(dialog).getByLabelText('Sisa kuota pemakaian'), { target: { value: '100' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Kode promo BARU sudah dipakai');
    expect(discountAPI.create).toHaveBeenCalledWith({
      promoCode: 'BARU',
      description: '',
      discountPercentage: 15,
      validUntil: new Date('2030-12-31T23:59').toISOString(),
      usageLimit: 100,
      minPurchase: null,
      perUserLimit: null,
      active: true,
    });

    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    expect(screen.getByText('BARU', { selector: 'p' })).toBeInTheDocument();
  });

  it('validasi form: diskon di luar 1-100 dan kuota negatif tidak dikirim', async () => {
    discountAPI.list.mockResolvedValue({ data: [] });
    renderPage();
    fireEvent.click(await screen.findByRole('button', { name: '+ Buat Promo' }));
    const dialog = screen.getByRole('dialog', { name: 'Buat Promo' });
    fireEvent.change(within(dialog).getByLabelText('Kode promo'), { target: { value: 'X' } });
    fireEvent.change(within(dialog).getByLabelText('Diskon (%)'), { target: { value: '120' } });
    fireEvent.change(within(dialog).getByLabelText('Sisa kuota pemakaian'), { target: { value: '-1' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan' }));

    expect(await within(dialog).findByText('Persentase diskon harus 1 sampai 100')).toBeInTheDocument();
    expect(within(dialog).getByText('Kuota harus bilangan bulat 0 atau lebih')).toBeInTheDocument();
    expect(within(dialog).getByText('Tanggal berakhir wajib diisi')).toBeInTheDocument();
    expect(discountAPI.create).not.toHaveBeenCalled();
  });

  it('Nonaktifkan meminta konfirmasi lalu PUT dengan promoCode dan active:false', async () => {
    discountAPI.list.mockResolvedValue({ data: [promo()] });
    discountAPI.update.mockResolvedValue({ data: promo({ active: false, valid: false }) });
    renderPage();
    await screen.findByText('HEMAT10', { selector: 'p' });

    fireEvent.click(within(row('HEMAT10')).getByRole('button', { name: 'Nonaktifkan' }));
    const confirmDialog = await screen.findByRole('dialog', { name: 'Nonaktifkan promo HEMAT10?' });
    fireEvent.click(within(confirmDialog).getByRole('button', { name: 'Nonaktifkan' }));

    await waitFor(() => expect(discountAPI.update).toHaveBeenCalledTimes(1));
    const [code, body] = discountAPI.update.mock.calls[0];
    expect(code).toBe('HEMAT10');
    // Kuota tidak diubah: originalUsageLimit = usageLimit sehingga server tidak menimpa kuota yang terpakai checkout.
    expect(body).toMatchObject({ promoCode: 'HEMAT10', active: false, usageLimit: 50, originalUsageLimit: 50, discountPercentage: 10 });
    expect(body).not.toHaveProperty('valid');
    expect(await within(row('HEMAT10')).findByText('Nonaktif')).toBeInTheDocument();
  });

  it('ubah kuota mengirim originalUsageLimit; kuota berubah (409) bisa dimuat ulang lalu disimpan', async () => {
    discountAPI.list.mockResolvedValue({ data: [promo()] });
    discountAPI.update
      .mockRejectedValueOnce({
        response: { status: 409, data: { status: 'error', code: 'CONFLICT', message: 'Kuota promo berubah sejak formulir dibuka. Muat ulang lalu coba lagi.' } },
      })
      .mockResolvedValueOnce({ data: promo({ usageLimit: 60 }) });
    discountAPI.getByCode.mockResolvedValue({ data: promo({ usageLimit: 45 }) });
    renderPage();
    await screen.findByText('HEMAT10', { selector: 'p' });

    fireEvent.click(within(row('HEMAT10')).getByRole('button', { name: 'Ubah' }));
    const dialog = screen.getByRole('dialog', { name: 'Ubah Promo HEMAT10' });
    fireEvent.change(within(dialog).getByLabelText('Sisa kuota pemakaian'), { target: { value: '60' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Kuota promo berubah sejak formulir dibuka');
    expect(discountAPI.update.mock.calls[0][1]).toMatchObject({ usageLimit: 60, originalUsageLimit: 50 });

    fireEvent.click(within(dialog).getByRole('button', { name: 'Muat ulang kuota' }));
    await waitFor(() => expect(within(dialog).getByLabelText('Sisa kuota pemakaian')).toHaveValue(45));
    expect(discountAPI.getByCode).toHaveBeenCalledWith('HEMAT10');

    fireEvent.change(within(dialog).getByLabelText('Sisa kuota pemakaian'), { target: { value: '60' } });
    fireEvent.click(within(dialog).getByRole('button', { name: 'Simpan' }));
    await waitFor(() => expect(discountAPI.update).toHaveBeenCalledTimes(2));
    expect(discountAPI.update.mock.calls[1][1]).toMatchObject({ usageLimit: 60, originalUsageLimit: 45 });
  });

  it('Hapus menampilkan pesan dari server (promo terpakai dinonaktifkan) lalu memuat ulang daftar', async () => {
    discountAPI.list.mockResolvedValueOnce({ data: [promo()] }).mockResolvedValueOnce({ data: [] });
    discountAPI.remove.mockResolvedValue({ data: { message: 'Promo sudah pernah dipakai, sehingga dinonaktifkan' } });
    renderPage();
    await screen.findByText('HEMAT10', { selector: 'p' });

    fireEvent.click(within(row('HEMAT10')).getByRole('button', { name: 'Hapus' }));
    const confirmDialog = await screen.findByRole('dialog', { name: 'Hapus promo HEMAT10?' });
    expect(within(confirmDialog).getByText(/dinonaktifkan agar riwayat pesanan tetap utuh/)).toBeInTheDocument();
    fireEvent.click(within(confirmDialog).getByRole('button', { name: 'Hapus' }));

    await waitFor(() => expect(discountAPI.remove).toHaveBeenCalledWith('HEMAT10'));
    expect(await screen.findByText('Belum ada promo yang berlaku')).toBeInTheDocument();
    expect(discountAPI.list).toHaveBeenCalledTimes(2);
  });

  it('cari kode memuat promo nonaktif ke tabel agar bisa diubah', async () => {
    discountAPI.list.mockResolvedValue({ data: [] });
    discountAPI.getByCode.mockResolvedValue({ data: promo({ promoCode: 'LAMA', active: false, valid: false }) });
    renderPage();
    fireEvent.change(await screen.findByLabelText('Cari kode promo'), { target: { value: 'LAMA' } });
    fireEvent.click(screen.getByRole('button', { name: 'Cari' }));

    await waitFor(() => expect(discountAPI.getByCode).toHaveBeenCalledWith('LAMA'));
    expect(within(row('LAMA')).getByText('Nonaktif')).toBeInTheDocument();
    expect(within(row('LAMA')).queryByRole('button', { name: 'Nonaktifkan' })).not.toBeInTheDocument();
  });
});
