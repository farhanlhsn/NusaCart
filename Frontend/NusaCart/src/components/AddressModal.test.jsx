import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, addressAPI: { getAll: vi.fn(), create: vi.fn(), update: vi.fn(), delete: vi.fn(), setMain: vi.fn() } };
});

import { addressAPI } from '../services/api';
import useAddressStore from '../stores/addressStore';
import AddressModal from './AddressModal';

const fill = () => {
  for (const [label, value] of [
    ['Nama Penerima', 'Budi'],
    ['Nomor Telepon', '0811'],
    ['Jalan', 'Jl. A'],
    ['Kelurahan/Desa', 'K'],
    ['Kecamatan', 'C'],
    ['Kota/Kabupaten', 'Bandung'],
    ['Provinsi', 'Jabar'],
    ['Kode Pos', '40111'],
  ]) {
    fireEvent.change(screen.getByLabelText(label), { target: { value } });
  }
};

beforeEach(() => {
  vi.clearAllMocks();
  useAddressStore.setState(useAddressStore.getInitialState(), true);
  addressAPI.getAll.mockResolvedValue({ data: [] });
});

describe('AddressModal', () => {
  it('gagal menyimpan: modal tetap terbuka dan menampilkan pesan backend', async () => {
    addressAPI.create.mockRejectedValue(Object.assign(new Error('x'), { response: { status: 400, data: { message: 'Kode pos tidak valid' } } }));
    const onClose = vi.fn();
    render(<AddressModal onClose={onClose} />);
    fill();
    fireEvent.click(screen.getByRole('button', { name: 'Tambah Alamat' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Kode pos tidak valid');
    expect(onClose).not.toHaveBeenCalled();
    expect(screen.getByRole('dialog')).toBeInTheDocument();
  });

  it('berhasil: mengirim isUtama tanpa userId, memuat ulang daftar, lalu menutup', async () => {
    addressAPI.create.mockResolvedValue({ data: {} });
    const onClose = vi.fn();
    const onSaved = vi.fn();
    render(<AddressModal onClose={onClose} onSaved={onSaved} />);
    fill();
    fireEvent.click(screen.getByLabelText('Jadikan alamat utama'));
    fireEvent.click(screen.getByRole('button', { name: 'Tambah Alamat' }));

    await waitFor(() => expect(onClose).toHaveBeenCalled());
    const payload = addressAPI.create.mock.calls[0][0];
    expect(payload).toMatchObject({ namaPenerima: 'Budi', isUtama: true });
    expect(payload).not.toHaveProperty('userId');
    expect(addressAPI.getAll).toHaveBeenCalled();
    expect(onSaved).toHaveBeenCalled();
  });
});
