import { useCallback, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import useAuthStore from '../stores/authStore';
import useCartStore from '../stores/cartStore';
import useWishlistStore from '../stores/wishlistStore';
import useProductStore from '../stores/productStore';
import { getErrorMessage } from '../services/api';
import { notify } from '../lib/notify';
import { loginRedirect } from '../utils/catalog';

/**
 * Aksi belanja dari halaman katalog: tambah ke keranjang dan ubah wishlist. Tamu diarahkan ke
 * `/login?redirect=<halaman ini>`; hasil (sukses atau gagal) selalu diberitahukan lewat toast.
 * `busyId` = productId yang sedang diproses.
 */
export default function useShopActions() {
  const navigate = useNavigate();
  const { pathname, search } = useLocation();
  const [busyId, setBusyId] = useState(null);

  const requireLogin = useCallback(() => {
    if (useAuthStore.getState().isAuthenticated) return true;
    notify.info('Silakan masuk terlebih dahulu.', { id: 'login-required' });
    navigate(loginRedirect(pathname, search));
    return false;
  }, [navigate, pathname, search]);

  // Satu percobaan tambah ke keranjang; mengembalikan null bila berhasil, atau pesan galatnya.
  const tryAdd = useCallback(async (product, quantity) => {
    try {
      // addProductToCart tidak melempar error: kegagalannya dicatat di `error` store, jadi dibaca dari sana.
      await useCartStore.getState().addProductToCart(product.productId, quantity);
      return useCartStore.getState().error || null;
    } catch (error) {
      return getErrorMessage(error, 'Produk belum bisa ditambahkan ke keranjang. Silakan coba lagi.');
    }
  }, []);

  /** Mengembalikan true bila produk berhasil masuk keranjang. */
  const addToCart = useCallback(
    async (product, quantity = 1) => {
      if (!requireLogin()) return false;
      setBusyId(product.productId);
      try {
        const failure = await tryAdd(product, quantity);
        if (failure) {
          notify.error(failure);
          return false;
        }
        notify.success(`${product.productName} ditambahkan ke keranjang.`);
        return true;
      } finally {
        setBusyId(null);
      }
    },
    [requireLogin, tryAdd],
  );

  /** Tambah beberapa produk (1 per produk) dengan satu ringkasan toast; mengembalikan jumlah yang berhasil. */
  const addManyToCart = useCallback(
    async (products) => {
      if (!requireLogin()) return 0;
      let added = 0;
      const failures = [];
      for (const product of products) {
        const failure = await tryAdd(product, 1);
        if (failure) failures.push(`${product.productName}: ${failure}`);
        else added += 1;
      }
      if (added > 0) notify.success(`${added} produk ditambahkan ke keranjang.`);
      if (failures.length > 0) notify.error(`${failures.length} produk gagal ditambahkan. ${failures[0]}`);
      return added;
    },
    [requireLogin, tryAdd],
  );

  /** Menambah atau menghapus dari wishlist sesuai `product.isWishlisted`; mengembalikan status baru, atau null jika gagal. */
  const toggleWishlist = useCallback(
    async (product) => {
      if (!requireLogin()) return null;
      const wishlisted = Boolean(product.isWishlisted);
      setBusyId(product.productId);
      try {
        const wishlist = useWishlistStore.getState();
        if (wishlisted) await wishlist.removeFromWishlist(product.productId);
        else await wishlist.addToWishlist(product.productId);
        useProductStore.getState().patchProduct(product.productId, { isWishlisted: !wishlisted });
        notify.success(wishlisted ? 'Dihapus dari wishlist.' : 'Ditambahkan ke wishlist.');
        return !wishlisted;
      } catch (error) {
        notify.error(getErrorMessage(error, 'Wishlist belum bisa diubah. Silakan coba lagi.'));
        return null;
      } finally {
        setBusyId(null);
      }
    },
    [requireLogin],
  );

  return { addToCart, addManyToCart, toggleWishlist, busyId };
}
