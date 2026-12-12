import { useEffect, useMemo } from 'react';
import { useNavigate } from 'react-router-dom';
import useCartStore from '../stores/cartStore';
import { formatRupiah } from '../utils/format';
import { SHIPPING_LABEL, SHIPPING_NOTE } from '../utils/checkout';
import { notify } from '../lib/notify';
import Button from '../components/ui/Button';
import EmptyState from '../components/ui/EmptyState';
import { PageSpinner } from '../components/ui/Spinner';

const CHECKBOX = 'h-5 w-5 rounded border-gray-300 text-brand-600 focus:ring-brand-600';

export default function CartPage() {
  const navigate = useNavigate();
  const products = useCartStore((s) => s.products);
  const isLoading = useCartStore((s) => s.isLoading);
  const error = useCartStore((s) => s.error);
  const {
    toggleProductCheck,
    toggleSelectAll,
    toggleStoreSelection,
    updateQuantity,
    removeProduct,
    proceedToCheckout,
    fetchCartItems,
    clearError,
  } = useCartStore.getState();

  useEffect(() => {
    fetchCartItems();
  }, [fetchCartItems]);

  const productsByStore = useMemo(() => {
    const groups = new Map();
    for (const product of products) {
      const storeId = product.store?.id;
      if (!groups.has(storeId)) groups.set(storeId, { store: product.store, products: [] });
      groups.get(storeId).products.push(product);
    }
    return [...groups.entries()];
  }, [products]);

  const selectable = products.filter((p) => p.isActive !== false);
  const checked = selectable.filter((p) => p.checked);
  const subtotal = checked.reduce((sum, p) => sum + p.price * p.qty, 0);
  const allSelected = selectable.length > 0 && checked.length === selectable.length;

  const handleCheckout = () => {
    if (checked.length === 0) {
      notify.error('Pilih setidaknya satu produk untuk checkout.', { id: 'cart-empty-selection' });
      return;
    }
    proceedToCheckout();
    navigate('/checkout');
  };

  if (isLoading && products.length === 0) return <PageSpinner />;

  return (
    <div className="min-h-screen bg-gradient-to-br from-gray-50 to-gray-100">
      <div className="container mx-auto px-4 py-6 sm:py-8">
        <div className="mx-auto max-w-7xl">
          <div className="mb-6">
            <h1 className="mb-3 text-2xl font-bold text-gray-900 sm:text-3xl">Keranjang Belanja</h1>
            <nav aria-label="Navigasi halaman" className="flex items-center space-x-2 text-sm text-gray-600">
              <button onClick={() => navigate('/')} className="transition-colors hover:text-brand-600">Beranda</button>
              <span>•</span>
              <span className="font-medium text-brand-600">Keranjang</span>
            </nav>
          </div>

          {error && (
            <div role="alert" className="mb-6 flex items-start justify-between gap-3 rounded-lg border-l-4 border-brand-600 bg-brand-50 p-4">
              <p className="text-brand-700">{error}</p>
              <button onClick={clearError} aria-label="Tutup pesan galat" className="text-brand-600 hover:text-brand-800">×</button>
            </div>
          )}

          {products.length === 0 ? (
            <EmptyState
              title="Keranjang Masih Kosong"
              description="Belum ada produk di keranjang Anda. Yuk mulai berbelanja produk terbaik dari berbagai toko di NusaCart!"
              action={<Button size="lg" onClick={() => navigate('/products')}>Mulai Belanja Sekarang</Button>}
            />
          ) : (
            <div className="grid grid-cols-1 gap-6 lg:grid-cols-3 lg:gap-8">
              <div className="space-y-4 lg:col-span-2">
                <label className="flex cursor-pointer items-center gap-4 rounded-xl border border-gray-200 bg-white p-4 shadow-sm">
                  <input type="checkbox" checked={allSelected} onChange={toggleSelectAll} className={CHECKBOX} />
                  <span className="text-lg font-semibold text-gray-800">Pilih Semua Produk</span>
                  <span className="text-sm text-gray-500">({products.length} item)</span>
                </label>

                {productsByStore.map(([storeId, { store, products: storeProducts }]) => {
                  const storeSelectable = storeProducts.filter((p) => p.isActive !== false);
                  const storeAllChecked = storeSelectable.length > 0 && storeSelectable.every((p) => p.checked);
                  return (
                    <section key={storeId} aria-label={`Toko ${store?.name}`} className="overflow-hidden rounded-xl border border-gray-100 bg-white shadow-md">
                      <div className="flex items-center gap-4 border-b border-gray-200 bg-gray-50 p-4">
                        <input
                          type="checkbox"
                          aria-label={`Pilih semua produk dari ${store?.name}`}
                          checked={storeAllChecked}
                          onChange={() => toggleStoreSelection(storeId)}
                          className={CHECKBOX}
                        />
                        <div className="min-w-0">
                          <h2 className="truncate text-lg font-bold text-gray-800">
                            <button onClick={() => navigate(`/toko/${storeId}`)} className="transition-colors hover:text-brand-600">{store?.name}</button>
                          </h2>
                          {store?.location && <p className="truncate text-sm text-gray-600">{store.location}</p>}
                        </div>
                      </div>

                      <ul className="space-y-3 p-4">
                        {storeProducts.map((product) => {
                          const unavailable = product.isActive === false;
                          const atMax = product.stock > 0 && product.qty >= product.stock;
                          return (
                            <li key={product.id} className="flex flex-col gap-3 rounded-xl border border-gray-100 bg-gray-50 p-3 sm:flex-row sm:items-center sm:gap-4 sm:p-4">
                              <div className="flex items-center gap-3 sm:flex-1">
                                <input
                                  type="checkbox"
                                  aria-label={`Pilih ${product.name}`}
                                  checked={product.checked && !unavailable}
                                  disabled={unavailable}
                                  onChange={() => toggleProductCheck(product.id)}
                                  className={CHECKBOX}
                                />
                                <img loading="lazy" src={product.image} alt={product.name} className="h-16 w-16 rounded-xl object-cover shadow-md sm:h-20 sm:w-20" />
                                <div className="min-w-0 flex-1">
                                  <h3 className="truncate font-semibold text-gray-800">{product.name}</h3>
                                  <p className="text-lg font-bold text-brand-600">{formatRupiah(product.price)}</p>
                                  {unavailable && <p className="text-sm text-brand-600">Produk tidak tersedia</p>}
                                  {!unavailable && product.stock > 0 && product.stock <= 5 && <p className="text-xs text-amber-700">Stok tersisa {product.stock}</p>}
                                </div>
                              </div>
                              <div className="flex items-center justify-between gap-3 sm:justify-end">
                                <div className="flex items-center overflow-hidden rounded-lg border-2 border-gray-200 bg-white">
                                  <button
                                    aria-label={`Kurangi jumlah ${product.name}`}
                                    onClick={() => updateQuantity(product.id, -1)}
                                    disabled={product.qty <= 1}
                                    className="px-3 py-2 text-lg font-semibold text-gray-600 hover:bg-gray-100 disabled:text-gray-300"
                                  >
                                    −
                                  </button>
                                  <span aria-label={`Jumlah ${product.name}`} className="min-w-[2.5rem] bg-gray-50 px-3 py-2 text-center font-semibold text-gray-800">{product.qty}</span>
                                  <button
                                    aria-label={`Tambah jumlah ${product.name}`}
                                    onClick={() => updateQuantity(product.id, 1)}
                                    disabled={atMax || unavailable}
                                    className="px-3 py-2 text-lg font-semibold text-gray-600 hover:bg-gray-100 disabled:text-gray-300"
                                  >
                                    +
                                  </button>
                                </div>
                                <button
                                  aria-label={`Hapus ${product.name} dari keranjang`}
                                  title="Hapus dari keranjang"
                                  onClick={() => removeProduct(product.id)}
                                  className="rounded-lg p-2 text-gray-400 hover:bg-brand-50 hover:text-brand-600"
                                >
                                  <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth={2} stroke="currentColor" className="h-6 w-6" aria-hidden="true">
                                    <path strokeLinecap="round" strokeLinejoin="round" d="M6 18L18 6M6 6l12 12" />
                                  </svg>
                                </button>
                              </div>
                            </li>
                          );
                        })}
                      </ul>
                    </section>
                  );
                })}
              </div>

              <aside className="lg:col-span-1">
                <div className="top-[calc(var(--navbar-h,4rem)+1rem)] rounded-xl bg-gradient-to-br from-brand-600 to-brand-700 p-6 text-white shadow-lg lg:sticky sm:p-8">
                  <h2 className="mb-6 text-xl font-bold">Ringkasan Pesanan</h2>
                  <dl className="mb-6 space-y-4">
                    <div className="flex items-center justify-between border-b border-brand-600 py-2">
                      <dt className="text-brand-100">Subtotal ({checked.length} produk)</dt>
                      <dd className="font-semibold">{formatRupiah(subtotal)}</dd>
                    </div>
                    <div className="flex items-start justify-between gap-4 border-b border-brand-600 py-2">
                      <dt className="text-brand-100">{SHIPPING_LABEL}</dt>
                      <dd className="text-right text-sm font-medium">{SHIPPING_NOTE}</dd>
                    </div>
                    <div className="flex items-center justify-between pt-4">
                      <dt className="text-xl font-bold">Total</dt>
                      <dd className="text-2xl font-bold">{formatRupiah(subtotal)}</dd>
                    </div>
                  </dl>
                  <button
                    onClick={handleCheckout}
                    disabled={checked.length === 0}
                    className="w-full rounded-xl bg-white py-4 text-lg font-bold text-brand-600 shadow-lg transition-colors hover:bg-gray-100 disabled:cursor-not-allowed disabled:opacity-60"
                  >
                    Lanjut ke Checkout
                  </button>
                </div>
              </aside>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
