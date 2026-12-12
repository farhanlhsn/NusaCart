import useCartStore from './cartStore';
import useWishlistStore from './wishlistStore';
import useChatStore from './chatStore';
import useOrderStore from './orderStore';
import useSellerStore from './sellerStore';
import useAddressStore from './addressStore';
import useReviewStore from './reviewStore';
import useTrackingStore from './trackingStore';

/**
 * Store yang isinya milik pengguna yang sedang login; dibersihkan saat logout, ganti akun, atau sesi berakhir.
 * Berupa fungsi, bukan array tingkat modul: chatStore → authStore → modul ini saling mengimpor, jadi store baru
 * boleh disentuh saat dipanggil.
 */
const userScopedStores = () => [
  useCartStore,
  useWishlistStore,
  useChatStore,
  useOrderStore,
  useSellerStore,
  useAddressStore,
  useReviewStore,
  useTrackingStore,
];

/** Kembalikan semua store milik pengguna ke state awal dan hapus salinannya di localStorage. */
export default function resetUserScopedStores() {
  for (const store of userScopedStores()) {
    store.setState(store.getInitialState(), true);
    store.persist?.clearStorage();
  }
}
