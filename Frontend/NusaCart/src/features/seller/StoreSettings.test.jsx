import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, tokoAPI: { update: vi.fn() } };
});

import { tokoAPI } from '../../services/api';
import useSellerStore from '../../stores/sellerStore';
import StoreSettings from './StoreSettings';

const STORE = {
  idToko: 3,
  namaToko: 'Toko Kopi',
  deskripsiToko: 'Kopi Nusantara',
  emailToko: 'kopi@contoh.id',
  noTelpToko: '081234567890',
  alamatToko: 'Jl. Merdeka 1, Bandung',
  profilePictureToko: '/uploads/stores/lama.jpg',
};

beforeEach(() => {
  vi.clearAllMocks();
  useSellerStore.setState({ ...useSellerStore.getInitialState(), store: STORE, storeStatus: 'ready' }, true);
});

describe('StoreSettings', () => {
  it('nomor telepon divalidasi sama dengan TokoUpdateDTO (10-13 digit angka)', async () => {
    render(<StoreSettings />);
    const phone = screen.getByLabelText('Nomor telepon toko');

    fireEvent.change(phone, { target: { value: '+62 812-3456' } });
    fireEvent.click(screen.getByRole('button', { name: 'Simpan' }));
    expect(await screen.findByText(/Nomor telepon harus 10-13 digit angka/)).toBeInTheDocument();
    expect(tokoAPI.update).not.toHaveBeenCalled();

    fireEvent.change(phone, { target: { value: '081298765432' } });
    tokoAPI.update.mockResolvedValue({ data: { ...STORE, noTelpToko: '081298765432' } });
    fireEvent.click(screen.getByRole('button', { name: 'Simpan' }));

    await waitFor(() => expect(tokoAPI.update).toHaveBeenCalledTimes(1));
    const [id, payload] = tokoAPI.update.mock.calls[0];
    expect(id).toBe(3);
    expect(payload).toEqual({
      namaToko: 'Toko Kopi',
      deskripsiToko: 'Kopi Nusantara',
      emailToko: 'kopi@contoh.id',
      noTelpToko: '081298765432',
      alamatToko: 'Jl. Merdeka 1, Bandung',
    });
    await waitFor(() => expect(useSellerStore.getState().store.noTelpToko).toBe('081298765432'));
  });

  it('galat validasi backend ditampilkan per field', async () => {
    tokoAPI.update.mockRejectedValue({
      response: {
        status: 409,
        data: { status: 'error', code: 'CONFLICT', message: 'Nama toko sudah digunakan' },
      },
    });
    render(<StoreSettings />);
    fireEvent.click(screen.getByRole('button', { name: 'Simpan' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Nama toko sudah digunakan');
  });
});
