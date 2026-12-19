import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import { cartAPI, orderAPI, unwrap, getErrorMessage } from '../services/api';
import { assetUrl } from '../config';
import placeholderImage from '../assets/product-placeholder.svg';
import { getSessionGeneration } from './sessionGeneration';

const QUANTITY_DEBOUNCE_MS = 400;

// Pembaruan jumlah per item (state sementara, tidak dipersist): timer debounce dan nomor permintaan terakhir.
const quantityTimers = new Map();
const quantitySeq = new Map();
// Item yang permintaan ubah-jumlahnya sedang berjalan (id → jumlah permintaan).
const quantityInFlight = new Map();

/** Jumlah lokal belum tersimpan di server: debounce masih menunggu atau permintaannya belum selesai. */
const hasPendingQuantity = (id) => quantityTimers.has(id) || quantityInFlight.has(id);
let fetchSeq = 0;
let placingOrder = null;

const clearQuantityTimers = () => {
  quantityTimers.forEach((timer) => clearTimeout(timer));
  quantityTimers.clear();
  quantitySeq.clear();
  quantityInFlight.clear();
};

const storeIdOf = (product) => product.store?.id ?? product.store?.idToko;

const clampQuantity = (quantity, stock) => {
  const wanted = Math.max(1, Math.floor(Number(quantity)) || 1);
  return stock > 0 ? Math.min(wanted, stock) : wanted;
};

const useCartStore = create(
  persist(
    (set, get) => ({
      // State
      products: [],
      checkoutItems: [],
      isLoading: false, // memuat keranjang
      isAdding: false, // menambah produk ke keranjang
      isPlacing: false, // membuat pesanan
      error: null,

      // Computed values
      getProductsByStore: () =>
        get().products.reduce((acc, product) => {
          const storeId = storeIdOf(product);
          if (!acc[storeId]) acc[storeId] = { store: product.store, products: [] };
          acc[storeId].products.push(product);
          return acc;
        }, {}),

      getSubtotal: () =>
        get()
          .products.filter((p) => p.checked)
          .reduce((sum, p) => sum + p.price * p.qty, 0),

      getCheckedItems: () => get().products.filter((p) => p.checked),

      clearError: () => set({ error: null }),

      /**
       * Muat keranjang. Respons yang kalah cepat dari permintaan lebih baru diabaikan; centang item dipertahankan,
       * begitu pula jumlah lokal yang perubahannya belum tersimpan di server (debounce/permintaan berjalan).
       */
      fetchCartItems: async () => {
        const generation = getSessionGeneration();
        const seq = ++fetchSeq;
        set({ isLoading: true, error: null });
        try {
          const response = await cartAPI.get();
          if (generation !== getSessionGeneration() || seq !== fetchSeq) return;
          const body = unwrap(response);
          const rows = Array.isArray(body) ? body : [];
          const previous = new Map(get().products.map((p) => [p.id, p]));
          const cartItems = rows.map((item) => {
            const id = item.cartItemId ?? item.id;
            const local = previous.get(id);
            return {
              id,
              productId: item.productId,
              name: item.productName,
              price: item.price,
              qty: local && hasPendingQuantity(id) ? local.qty : item.quantity,
              stock: item.stock ?? null,
              isActive: item.isActive !== false,
              checked: previous.get(id)?.checked ?? true,
              store: {
                id: item.storeId,
                idToko: item.storeId,
                name: item.storeName,
                location: item.storeLocation,
              },
              image: item.imageUrl ? assetUrl(item.imageUrl) : placeholderImage,
            };
          });
          set({ products: cartItems, isLoading: false });
        } catch (error) {
          if (generation !== getSessionGeneration() || seq !== fetchSeq) return;
          set({ error: getErrorMessage(error, 'Keranjang belum bisa dimuat. Silakan coba lagi.'), isLoading: false });
        }
      },

      /**
       * Tambah produk ke keranjang. Tidak melempar error dan selalu mengembalikan `{ok, message}`.
       * Gagal menyegarkan keranjang setelah penambahan berhasil tidak dianggap gagal menambah.
       */
      addProductToCart: async (productId, quantity = 1) => {
        const generation = getSessionGeneration();
        set({ isAdding: true });
        try {
          await cartAPI.add({ productId, quantity });
        } catch (error) {
          if (generation === getSessionGeneration()) set({ isAdding: false });
          return { ok: false, message: getErrorMessage(error, 'Produk belum bisa ditambahkan ke keranjang. Silakan coba lagi.') };
        }
        if (generation === getSessionGeneration()) set({ isAdding: false });
        await get().fetchCartItems(); // menangkap galatnya sendiri
        return { ok: true, message: 'Produk ditambahkan ke keranjang.' };
      },

      removeProductFromCart: async (cartItemId) => {
        clearTimeout(quantityTimers.get(cartItemId));
        quantityTimers.delete(cartItemId);
        quantitySeq.delete(cartItemId);
        quantityInFlight.delete(cartItemId);
        set((state) => ({ products: state.products.filter((p) => p.id !== cartItemId) }));
        const generation = getSessionGeneration();
        try {
          await cartAPI.remove(cartItemId);
        } catch (error) {
          if (generation !== getSessionGeneration()) return;
          get().fetchCartItems(); // kembalikan ke data server
          set({ error: getErrorMessage(error, 'Produk belum bisa dihapus dari keranjang. Silakan coba lagi.') });
        }
      },

      /** Ubah jumlah (1..stok). Tampilan berubah seketika; permintaan ke server di-debounce per item. */
      updateCartItemQuantity: (cartItemId, newQuantity) => {
        const current = get().products.find((p) => p.id === cartItemId);
        if (!current) return;
        const quantity = clampQuantity(newQuantity, current.stock);
        if (quantity !== current.qty) {
          set((state) => ({ products: state.products.map((p) => (p.id === cartItemId ? { ...p, qty: quantity } : p)) }));
        }

        clearTimeout(quantityTimers.get(cartItemId));
        const generation = getSessionGeneration();
        quantityTimers.set(
          cartItemId,
          setTimeout(async () => {
            quantityTimers.delete(cartItemId);
            const seq = (quantitySeq.get(cartItemId) ?? 0) + 1;
            quantitySeq.set(cartItemId, seq);
            const latest = get().products.find((p) => p.id === cartItemId);
            if (!latest) return;
            quantityInFlight.set(cartItemId, (quantityInFlight.get(cartItemId) ?? 0) + 1);
            const settled = () => {
              const left = (quantityInFlight.get(cartItemId) ?? 1) - 1;
              if (left > 0) quantityInFlight.set(cartItemId, left);
              else quantityInFlight.delete(cartItemId);
            };
            try {
              await cartAPI.updateQuantity(cartItemId, latest.qty);
              settled();
            } catch (error) {
              settled();
              // Respons basi (sudah ada perubahan yang lebih baru) atau sesi berganti: abaikan.
              if (seq !== quantitySeq.get(cartItemId) || generation !== getSessionGeneration()) return;
              get().fetchCartItems(); // kembalikan ke jumlah di server
              set({ error: getErrorMessage(error, 'Jumlah produk belum bisa diubah. Silakan coba lagi.') });
            }
          }, QUANTITY_DEBOUNCE_MS),
        );
      },

      // Aksi lokal (interaksi UI)
      toggleProductCheck: (id) =>
        set((state) => ({ products: state.products.map((p) => (p.id === id ? { ...p, checked: !p.checked } : p)) })),

      toggleSelectAll: () =>
        set((state) => {
          const allChecked = state.products.every((p) => p.checked);
          return { products: state.products.map((p) => ({ ...p, checked: !allChecked })) };
        }),

      toggleStoreSelection: (storeId) =>
        set((state) => {
          const inStore = (p) => storeIdOf(p) === storeId;
          const allChecked = state.products.filter(inStore).every((p) => p.checked);
          return { products: state.products.map((p) => (inStore(p) ? { ...p, checked: !allChecked } : p)) };
        }),

      updateQuantity: (id, delta) => {
        const current = get().products.find((p) => p.id === id);
        if (current) get().updateCartItemQuantity(id, current.qty + delta);
      },

      // Jumlah di halaman checkout (hanya state lokal, dibatasi 1..stok)
      updateCheckoutQuantity: (id, delta) =>
        set((state) => ({
          checkoutItems: state.checkoutItems.map((item) =>
            item.id === id ? { ...item, qty: clampQuantity(item.qty + delta, item.stock) } : item,
          ),
        })),

      removeProduct: (id) => get().removeProductFromCart(id),

      setCheckoutItems: (items) => set({ checkoutItems: items }),

      proceedToCheckout: () => {
        const checkedItems = get().getCheckedItems().filter((p) => p.isActive !== false);
        set({ checkoutItems: checkedItems });
        return checkedItems;
      },

      /**
       * Buat pesanan dari `checkoutItems`; mengembalikan `CheckoutResponseDTO` dan melempar error jika gagal.
       * Pemanggilan bersamaan berbagi satu permintaan sehingga tidak ada pesanan ganda.
       */
      createOrder: ({ addressId, paymentMethodId, promoCode }) => {
        if (placingOrder) return placingOrder;
        const generation = getSessionGeneration();
        const payload = {
          addressId,
          paymentMethodId,
          items: get().checkoutItems.map((item) => ({ productId: item.productId, quantity: item.qty })),
          ...(promoCode && { promoCode }),
        };
        set({ isPlacing: true });
        placingOrder = (async () => {
          try {
            const checkout = unwrap(await orderAPI.place(payload));
            if (generation === getSessionGeneration()) {
              set({ checkoutItems: [], isPlacing: false });
              get().fetchCartItems(); // buang item yang sudah dipesan dari keranjang
            }
            return checkout;
          } catch (error) {
            if (generation === getSessionGeneration()) set({ isPlacing: false });
            throw error;
          } finally {
            placingOrder = null;
          }
        })();
        return placingOrder;
      },

      clearCheckoutItems: () => set({ checkoutItems: [] }),

      clearCart: () => {
        clearQuantityTimers();
        set({ products: [], checkoutItems: [] });
      },
    }),
    {
      name: 'cart-storage',
      partialize: (state) => ({ products: state.products, checkoutItems: state.checkoutItems }),
    },
  ),
);

export default useCartStore;
