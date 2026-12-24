import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    cartAPI: { get: vi.fn(), add: vi.fn(), updateQuantity: vi.fn(), remove: vi.fn() },
    orderAPI: { place: vi.fn() },
  };
});

import { cartAPI, orderAPI } from '../services/api';
import useCartStore from './cartStore';

const row = (over = {}) => ({
  cartItemId: 1,
  productId: 10,
  productName: 'Kopi',
  price: 25000,
  quantity: 2,
  stock: 5,
  imageUrl: null,
  storeId: 7,
  storeName: 'Toko Kopi',
  storeLocation: 'Bandung',
  isActive: true,
  ...over,
});

const apiError = (status, message) => Object.assign(new Error(message), { response: { status, data: { message } } });

beforeEach(() => {
  vi.clearAllMocks();
  useCartStore.setState(useCartStore.getInitialState(), true);
  cartAPI.get.mockResolvedValue({ data: [row()] });
});

afterEach(() => {
  vi.useRealTimers();
});

describe('cartStore.addProductToCart', () => {
  it('sukses: isLoading kembali false, keranjang dimuat ulang, mengembalikan ok', async () => {
    cartAPI.add.mockResolvedValue({ data: {} });
    const result = await useCartStore.getState().addProductToCart(10, 2);

    expect(result.ok).toBe(true);
    expect(cartAPI.add).toHaveBeenCalledWith({ productId: 10, quantity: 2 });
    expect(cartAPI.get).toHaveBeenCalledTimes(1);
    const state = useCartStore.getState();
    expect(state.isLoading).toBe(false);
    expect(state.isAdding).toBe(false);
    expect(state.products).toHaveLength(1);
  });

  it('gagal (422 stok): mengembalikan {ok:false, message} dan tidak memuat ulang', async () => {
    cartAPI.add.mockRejectedValue(apiError(422, 'Stok tidak mencukupi'));
    const result = await useCartStore.getState().addProductToCart(10, 99);

    expect(result).toEqual({ ok: false, message: 'Stok tidak mencukupi' });
    expect(cartAPI.get).not.toHaveBeenCalled();
    expect(useCartStore.getState().isAdding).toBe(false);
  });

  it('gagal menyegarkan keranjang setelah tambah sukses tetap dilaporkan ok', async () => {
    cartAPI.add.mockResolvedValue({ data: {} });
    cartAPI.get.mockRejectedValue(apiError(500, 'Server error'));
    const result = await useCartStore.getState().addProductToCart(10, 1);

    expect(result.ok).toBe(true);
    expect(useCartStore.getState().error).toBe('Server error');
  });
});

describe('cartStore.fetchCartItems', () => {
  it('memakai data toko dari respons cart tanpa fetch toko dan memakai placeholder lokal', async () => {
    await useCartStore.getState().fetchCartItems();
    const [item] = useCartStore.getState().products;

    expect(item).toMatchObject({ id: 1, productId: 10, qty: 2, stock: 5, checked: true });
    expect(item.store).toMatchObject({ id: 7, name: 'Toko Kopi', location: 'Bandung' });
    expect(item.image).not.toContain('unsplash');
  });

  it('mempertahankan pilihan checkbox saat refresh', async () => {
    cartAPI.get.mockResolvedValue({ data: [row(), row({ cartItemId: 2, productId: 11 })] });
    await useCartStore.getState().fetchCartItems();
    useCartStore.getState().toggleProductCheck(1);
    await useCartStore.getState().fetchCartItems();

    const byId = Object.fromEntries(useCartStore.getState().products.map((p) => [p.id, p.checked]));
    expect(byId).toEqual({ 1: false, 2: true });
  });

  it('tidak terblokir oleh isLoading milik aksi lain', async () => {
    useCartStore.setState({ isLoading: true });
    await useCartStore.getState().fetchCartItems();
    expect(cartAPI.get).toHaveBeenCalledTimes(1);
  });

  it('respons basi dari permintaan lebih lama diabaikan', async () => {
    let resolveOld;
    cartAPI.get.mockImplementationOnce(() => new Promise((r) => (resolveOld = r)));
    cartAPI.get.mockResolvedValueOnce({ data: [row({ productName: 'Baru' })] });

    const old = useCartStore.getState().fetchCartItems();
    await useCartStore.getState().fetchCartItems();
    resolveOld({ data: [row({ productName: 'Lama' })] });
    await old;

    expect(useCartStore.getState().products[0].name).toBe('Baru');
  });
});

describe('cartStore.updateCartItemQuantity', () => {
  beforeEach(async () => {
    await useCartStore.getState().fetchCartItems();
    vi.useFakeTimers();
    cartAPI.updateQuantity.mockResolvedValue({ data: {} });
  });

  it('di-debounce 400 ms: klik beruntun menghasilkan satu permintaan dengan jumlah akhir', async () => {
    const { updateQuantity } = useCartStore.getState();
    updateQuantity(1, 1);
    updateQuantity(1, 1);
    expect(useCartStore.getState().products[0].qty).toBe(4);
    expect(cartAPI.updateQuantity).not.toHaveBeenCalled();

    await vi.advanceTimersByTimeAsync(400);
    expect(cartAPI.updateQuantity).toHaveBeenCalledTimes(1);
    expect(cartAPI.updateQuantity).toHaveBeenCalledWith(1, 4);
  });

  it('memuat ulang keranjang saat perubahan jumlah masih menunggu tidak menimpa jumlah lokal', async () => {
    useCartStore.getState().updateQuantity(1, 2);
    expect(useCartStore.getState().products[0].qty).toBe(4);

    // Mis. badge/halaman lain memuat ulang keranjang sebelum debounce terkirim: server masih 2.
    await useCartStore.getState().fetchCartItems();
    expect(useCartStore.getState().products[0].qty).toBe(4);

    await vi.advanceTimersByTimeAsync(400);
    expect(cartAPI.updateQuantity).toHaveBeenCalledWith(1, 4);
  });

  it('dibatasi 1..stok', async () => {
    const { updateCartItemQuantity } = useCartStore.getState();
    updateCartItemQuantity(1, 50);
    expect(useCartStore.getState().products[0].qty).toBe(5);
    updateCartItemQuantity(1, 0);
    expect(useCartStore.getState().products[0].qty).toBe(1);
    await vi.advanceTimersByTimeAsync(400);
    expect(cartAPI.updateQuantity).toHaveBeenCalledWith(1, 1);
  });

  it('gagal: pesan galat disimpan dan keranjang dimuat ulang dari server', async () => {
    cartAPI.updateQuantity.mockRejectedValue(apiError(422, 'Stok tidak mencukupi'));
    useCartStore.getState().updateQuantity(1, 1);
    await vi.advanceTimersByTimeAsync(400);

    expect(useCartStore.getState().error).toBe('Stok tidak mencukupi');
    expect(cartAPI.get).toHaveBeenCalledTimes(2);
  });
});

describe('cartStore.createOrder', () => {
  it('mengirim addressId, paymentMethodId, promoCode, items dan mengembalikan CheckoutResponseDTO', async () => {
    await useCartStore.getState().fetchCartItems();
    useCartStore.getState().proceedToCheckout();
    orderAPI.place.mockResolvedValue({ data: { checkoutId: 'abc', orderIds: [1] } });

    const result = await useCartStore.getState().createOrder({ addressId: 3, paymentMethodId: 2, promoCode: 'HEMAT' });

    expect(orderAPI.place).toHaveBeenCalledWith({
      addressId: 3,
      paymentMethodId: 2,
      promoCode: 'HEMAT',
      items: [{ productId: 10, quantity: 2 }],
    });
    expect(result.checkoutId).toBe('abc');
    expect(useCartStore.getState().checkoutItems).toEqual([]);
  });
});
