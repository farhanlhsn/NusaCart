import { beforeEach, describe, expect, it, vi } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../lib/notify', () => ({ notify: { success: vi.fn(), error: vi.fn(), info: vi.fn() } }));

import { notify } from '../lib/notify';
import useAuthStore from '../stores/authStore';
import useCartStore from '../stores/cartStore';
import useShopActions from './useShopActions';

const wrapper = ({ children }) => <MemoryRouter>{children}</MemoryRouter>;
const product = { productId: 5, productName: 'Kopi' };

beforeEach(() => {
  vi.clearAllMocks();
  useAuthStore.setState({ isAuthenticated: true });
  useCartStore.setState(useCartStore.getInitialState(), true);
});

describe('useShopActions.addToCart', () => {
  it('memakai hasil {ok, message} dari store, bukan store.error', async () => {
    // Galat basi di store tidak boleh membuat penambahan yang berhasil dianggap gagal.
    useCartStore.setState({ error: 'galat lama', addProductToCart: vi.fn().mockResolvedValue({ ok: true, message: 'ok' }) });
    const { result } = renderHook(() => useShopActions(), { wrapper });

    let ok;
    await act(async () => {
      ok = await result.current.addToCart(product, 1);
    });
    expect(ok).toBe(true);
    expect(notify.success).toHaveBeenCalledWith('Kopi ditambahkan ke keranjang.');
    expect(notify.error).not.toHaveBeenCalled();
  });

  it('gagal: menampilkan pesan dari hasil store', async () => {
    useCartStore.setState({ addProductToCart: vi.fn().mockResolvedValue({ ok: false, message: 'Stok tidak mencukupi' }) });
    const { result } = renderHook(() => useShopActions(), { wrapper });

    let ok;
    await act(async () => {
      ok = await result.current.addToCart(product, 3);
    });
    expect(ok).toBe(false);
    expect(notify.error).toHaveBeenCalledWith('Stok tidak mencukupi');
  });

  it('addManyToCart merangkum berhasil dan gagal', async () => {
    const add = vi.fn().mockResolvedValueOnce({ ok: true, message: '' }).mockResolvedValueOnce({ ok: false, message: 'Habis' });
    useCartStore.setState({ addProductToCart: add });
    const { result } = renderHook(() => useShopActions(), { wrapper });

    let added;
    await act(async () => {
      added = await result.current.addManyToCart([product, { productId: 6, productName: 'Teh' }]);
    });
    expect(added).toBe(1);
    expect(notify.error).toHaveBeenCalledWith('1 produk gagal ditambahkan. Teh: Habis');
  });
});
