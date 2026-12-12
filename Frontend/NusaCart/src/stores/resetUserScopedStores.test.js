import { describe, expect, it } from 'vitest';
import resetUserScopedStores from './resetUserScopedStores';
import useCartStore from './cartStore';
import useWishlistStore from './wishlistStore';
import useChatStore from './chatStore';
import useOrderStore from './orderStore';
import useSellerStore from './sellerStore';
import useAddressStore from './addressStore';
import useReviewStore from './reviewStore';
import useTrackingStore from './trackingStore';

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
});
