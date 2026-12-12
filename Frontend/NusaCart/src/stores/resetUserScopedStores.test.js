import { afterEach, describe, expect, it } from 'vitest';
import resetUserScopedStores from './resetUserScopedStores';
import useCartStore from './cartStore';
import useWishlistStore from './wishlistStore';
import useChatStore from './chatStore';
import useOrderStore from './orderStore';
import useSellerStore from './sellerStore';
import useAddressStore from './addressStore';
import useReviewStore from './reviewStore';
import useTrackingStore from './trackingStore';
import useProductStore from './productStore';
import useSearchStore from './searchStore';
import api from '../services/api';

describe('resetUserScopedStores', () => {
  it('mengosongkan keranjang dan menghapus kunci persist-nya', () => {
    useCartStore.setState({ products: [{ id: 1, name: 'Batik' }], checkoutItems: [{ id: 1 }] });
    expect(localStorage.getItem('cart-storage')).toContain('Batik');

    resetUserScopedStores();

    expect(useCartStore.getState().products).toEqual([]);
    expect(useCartStore.getState().checkoutItems).toEqual([]);
    expect(localStorage.getItem('cart-storage')).toBeNull();
    // Aksi store tetap ada setelah reset
    expect(typeof useCartStore.getState().fetchCartItems).toBe('function');
  });

  it('mengembalikan store milik pengguna lain ke state awal', () => {
    useWishlistStore.setState({ wishlistItems: [{ productId: 3 }] });
    useChatStore.setState({ messages: { 9: [{ message: 'rahasia' }] }, currentConversation: { id: 9 } });
    useOrderStore.setState({ orders: [{ id: 1 }] });
    useSellerStore.setState({ store: { idToko: 2 }, products: [{ productId: 1 }] });
    useAddressStore.setState({ addresses: [{ id: 1 }] });
    useReviewStore.setState({ productReviews: { 1: [{ id: 5 }] } });
    useTrackingStore.setState({ trackingData: { 1: [{ status: 'SHIPPED' }] } });

    resetUserScopedStores();

    expect(useWishlistStore.getState().wishlistItems).toEqual([]);
    expect(localStorage.getItem('wishlist-storage')).toBeNull();
    expect(useChatStore.getState().messages).toEqual({});
    expect(useChatStore.getState().currentConversation).toBeNull();
    expect(useOrderStore.getState().orders).toEqual([]);
    expect(useSellerStore.getState().store).toBeNull();
    expect(useSellerStore.getState().products).toEqual([]);
    expect(useAddressStore.getState().addresses).toEqual([]);
    expect(useReviewStore.getState().productReviews).toEqual({});
    expect(useTrackingStore.getState().trackingData).toEqual({});
  });

  it('membuang data pengguna di store katalog tanpa menghapus katalog publik', () => {
    useProductStore.setState({
      products: [{ productId: 1, isWishlisted: true }, { productId: 2, isWishlisted: false }],
      currentProduct: { productId: 1, isWishlisted: true },
    });
    useSearchStore.setState({ results: [{ productId: 3, isWishlisted: true }], stores: [{ idToko: 4 }] });

    resetUserScopedStores();

    expect(useProductStore.getState().products.map((p) => p.isWishlisted)).toEqual([false, false]);
    expect(useProductStore.getState().products).toHaveLength(2);
    expect(useProductStore.getState().currentProduct.isWishlisted).toBe(false);
    expect(useSearchStore.getState().results).toEqual([]);
  });
});

describe('request yang masih berjalan saat sesi dibersihkan', () => {
  const originalAdapter = api.defaults.adapter;
  afterEach(() => {
    api.defaults.adapter = originalAdapter;
  });

  it('tidak mengisi ulang keranjang dan wishlist setelah reset', async () => {
    let release;
    const gate = new Promise((resolve) => {
      release = resolve;
    });
    api.defaults.adapter = async (config) => {
      await gate;
      const data = config.url.includes('wishlist')
        ? { data: { wishlistId: 1, products: [{ productId: 5 }] } }
        : [{ id: 1, productId: 5, productName: 'Batik', price: 1000, quantity: 1, storeId: 1 }];
      if (config.url.includes('toko')) return { data: {}, status: 200, statusText: 'OK', headers: {}, config };
      return { data, status: 200, statusText: 'OK', headers: {}, config };
    };

    const cartFetch = useCartStore.getState().fetchCartItems();
    const wishlistFetch = useWishlistStore.getState().fetchWishlist(1);
    resetUserScopedStores();
    release();
    await Promise.all([cartFetch, wishlistFetch]);

    expect(useCartStore.getState().products).toEqual([]);
    expect(useWishlistStore.getState().wishlistItems).toEqual([]);
  });

  it('respons katalog/ulasan/pencarian yang terlambat tidak membawa data pengguna sebelumnya', async () => {
    let release;
    const gate = new Promise((resolve) => {
      release = resolve;
    });
    api.defaults.adapter = async (config) => {
      await gate;
      let data;
      if (config.url.startsWith('/api/reviews')) data = [{ reviewId: 1, rating: 5, isMine: true }];
      else if (config.url.startsWith('/api/toko')) data = { content: [] };
      else if (config.url === '/api/products/5') data = { productId: 5, isWishlisted: true };
      else data = { content: [{ productId: 5, isWishlisted: true }], page: 0, size: 12, totalElements: 1, totalPages: 1 };
      return { data, status: 200, statusText: 'OK', headers: {}, config };
    };
    useProductStore.setState({ products: [], currentProduct: null });

    const listFetch = useProductStore.getState().fetchProducts(0, 12);
    const detailFetch = useProductStore.getState().fetchProductById(5).catch(() => {});
    const reviewFetch = useReviewStore.getState().fetchReviewsByProduct(5);
    const searchFetch = useSearchStore.getState().fetchSearchResults('batik');
    resetUserScopedStores();
    release();
    await Promise.all([listFetch, detailFetch, reviewFetch, searchFetch]);

    expect(useProductStore.getState().products).toEqual([{ productId: 5, isWishlisted: false }]);
    expect(useProductStore.getState().currentProduct).toEqual({ productId: 5, isWishlisted: false });
    expect(useReviewStore.getState().productReviews).toEqual({});
    expect(useSearchStore.getState().results).toEqual([]);
  });
});
