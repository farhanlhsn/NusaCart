import useCartStore from './cartStore';
import useWishlistStore from './wishlistStore';
import useChatStore from './chatStore';
import useOrderStore from './orderStore';
import useSellerStore from './sellerStore';
import useAddressStore from './addressStore';
import useReviewStore from './reviewStore';
import useTrackingStore from './trackingStore';
import useProductStore from './productStore';
import useCategoryStore from './categoryStore';
import useTokoStore from './tokoStore';
import useDiscountStore from './discountStore';
import { bumpSessionGeneration } from './sessionGeneration';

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
  bumpSessionGeneration();
  for (const store of userScopedStores()) {
    store.setState(store.getInitialState(), true);
    store.persist?.clearStorage();
  }
  resetUserFieldsInSharedStores();
}

const unflag = (list) =>
  Array.isArray(list) ? list.map((p) => (p && p.isWishlisted ? { ...p, isWishlisted: false } : p)) : list;

/** Store katalog dipakai bersama (tidak direset penuh); hanya bagian milik pengguna yang dibuang. */
function resetUserFieldsInSharedStores() {
  const product = useProductStore.getState();
  useProductStore.setState({
    myProducts: [],
    products: unflag(product.products),
    activeProducts: unflag(product.activeProducts),
    currentProduct: product.currentProduct?.isWishlisted
      ? { ...product.currentProduct, isWishlisted: false }
      : product.currentProduct,
  });
  useCategoryStore.setState({ myCategories: [] });
  useTokoStore.setState({ myStores: [] });
  useDiscountStore.setState({ appliedDiscount: null, discountValidation: null });
}
