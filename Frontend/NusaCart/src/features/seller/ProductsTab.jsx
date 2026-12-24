import { useEffect, useState } from 'react';
import useSellerStore from '../../stores/sellerStore';
import useConfirm from '../../hooks/useConfirm';
import { getErrorMessage, productAPI } from '../../services/api';
import { notify } from '../../lib/notify';
import { assetUrl } from '../../config';
import { formatRupiah } from '../../utils/format';
import placeholderImage from '../../assets/product-placeholder.svg';
import { fallbackImage } from '../../utils/image';
import Button from '../../components/ui/Button';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { Spinner } from '../../components/ui/Spinner';
import ProductFormModal from './ProductFormModal';

const SEARCH_DEBOUNCE_MS = 300;

function StatusBadge({ active }) {
  return (
    <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${active ? 'bg-green-100 text-green-800' : 'bg-gray-200 text-gray-700'}`}>
      {active ? 'Aktif' : 'Nonaktif'}
    </span>
  );
}

function Thumb({ product }) {
  const src = product.imageUrls?.[0] ? assetUrl(product.imageUrls[0]) : placeholderImage;
  return <img src={src} alt="" loading="lazy" onError={fallbackImage(placeholderImage)} className="h-14 w-14 flex-shrink-0 rounded-lg bg-gray-100 object-cover" />;
}

/** Menu Produk: cari produk milik toko (debounce 300 ms), tambah, ubah, dan nonaktifkan. */
export default function ProductsTab() {
  const confirm = useConfirm();
  const store = useSellerStore((s) => s.store);
  const categories = useSellerStore((s) => s.categories);
  const products = useSellerStore((s) => s.products);
  const productPage = useSellerStore((s) => s.productPage);
  const loading = useSellerStore((s) => s.productsLoading);
  const error = useSellerStore((s) => s.productsError);
  const fetchProducts = useSellerStore((s) => s.fetchProducts);
  const refreshCategories = useSellerStore((s) => s.refreshCategories);

  const [search, setSearch] = useState('');
  const [query, setQuery] = useState({ search: '', page: 0 });
  const [editing, setEditing] = useState(null); // null = tertutup; { product } untuk tambah (null) / ubah

  // Pencarian dikirim setelah pengguna berhenti mengetik; halaman kembali ke awal.
  useEffect(() => {
    const term = search.trim();
    const timer = setTimeout(() => setQuery((q) => (q.search === term ? q : { search: term, page: 0 })), SEARCH_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [search]);

  useEffect(() => {
    fetchProducts(query);
  }, [fetchProducts, query]);

  const reload = () => fetchProducts(query);

  const handleSaved = () => {
    notify.success(editing?.product ? 'Produk berhasil diperbarui.' : 'Produk berhasil ditambahkan.');
    setEditing(null);
    reload();
  };

  const handleDeactivate = async (product) => {
    const ok = await confirm({
      title: `Nonaktifkan ${product.productName}?`,
      message: 'Produk tidak lagi tampil di katalog dan tidak bisa dibeli. Riwayat pesanan tetap tersimpan, dan Anda bisa mengaktifkannya lagi lewat Ubah.',
      confirmText: 'Nonaktifkan',
      danger: true,
    });
    if (!ok) return;
    try {
      await productAPI.delete(product.productId);
      notify.success('Produk dinonaktifkan.');
      reload();
    } catch (err) {
      if (err?.response?.status !== 403) notify.error(getErrorMessage(err, 'Produk belum bisa dinonaktifkan.'));
    }
  };

  const total = productPage.totalElements;
  const actions = (product) => (
    <div className="flex gap-2">
      <Button size="sm" variant="secondary" onClick={() => setEditing({ product })}>Ubah</Button>
      {product.isActive && (
        <Button size="sm" variant="ghost" className="text-brand-700" onClick={() => handleDeactivate(product)}>Nonaktifkan</Button>
      )}
    </div>
  );

  return (
    <section aria-labelledby="seller-products-title" className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 id="seller-products-title" className="text-xl font-bold text-gray-900">Produk</h2>
          <p className="text-sm text-gray-600" aria-live="polite">
            {query.search ? `${total} produk cocok dengan "${query.search}"` : `Total ${total} produk`}
          </p>
        </div>
        <Button onClick={() => setEditing({ product: null })}>+ Tambah Produk</Button>
      </div>

      <div>
        <label htmlFor="seller-product-search" className="sr-only">Cari produk</label>
        <input
          id="seller-product-search"
          type="search"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Cari nama produk..."
          className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200 sm:max-w-sm"
        />
      </div>

      {loading && products.length === 0 ? (
        <div className="flex justify-center py-12 text-brand-600"><Spinner className="h-8 w-8" label="Memuat produk" /></div>
      ) : error ? (
        <ErrorState message={error} onRetry={reload} />
      ) : products.length === 0 ? (
        <EmptyState
          title={query.search ? 'Produk tidak ditemukan' : 'Belum ada produk'}
          description={query.search ? 'Coba kata kunci lain.' : 'Tambahkan produk pertama Anda agar pembeli bisa mulai berbelanja.'}
        />
      ) : (
        <div aria-busy={loading || undefined}>
          {/* Kartu untuk layar kecil */}
          <ul className="space-y-3 lg:hidden">
            {products.map((p) => (
              <li key={p.productId} className="flex gap-3 rounded-xl border border-gray-200 bg-white p-3">
                <Thumb product={p} />
                <div className="min-w-0 flex-1 space-y-1">
                  <p className="font-medium text-gray-900">{p.productName}</p>
                  <p className="text-xs text-gray-600">{p.categoryName || 'Tanpa kategori'} · Stok {p.stock}</p>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm font-semibold text-gray-900">{formatRupiah(p.price)}</span>
                    <StatusBadge active={p.isActive} />
                  </div>
                  {actions(p)}
                </div>
              </li>
            ))}
          </ul>

          {/* Tabel untuk layar besar */}
          <div className="hidden overflow-x-auto rounded-xl border border-gray-200 bg-white lg:block">
            <table className="w-full text-left text-sm">
              <thead className="bg-gray-50 text-xs uppercase text-gray-600">
                <tr>
                  <th scope="col" className="px-4 py-3">Produk</th>
                  <th scope="col" className="px-4 py-3">Harga</th>
                  <th scope="col" className="px-4 py-3">Stok</th>
                  <th scope="col" className="px-4 py-3">Status</th>
                  <th scope="col" className="px-4 py-3"><span className="sr-only">Aksi</span></th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {products.map((p) => (
                  <tr key={p.productId}>
                    <td className="px-4 py-3">
                      <div className="flex items-center gap-3">
                        <Thumb product={p} />
                        <div>
                          <p className="font-medium text-gray-900">{p.productName}</p>
                          <p className="text-xs text-gray-600">{p.categoryName || 'Tanpa kategori'}</p>
                        </div>
                      </div>
                    </td>
                    <td className="px-4 py-3 font-medium text-gray-900">{formatRupiah(p.price)}</td>
                    <td className="px-4 py-3">{p.stock}</td>
                    <td className="px-4 py-3"><StatusBadge active={p.isActive} /></td>
                    <td className="px-4 py-3">{actions(p)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <Pagination
            page={productPage.currentPage}
            totalPages={productPage.totalPages}
            onPageChange={(page) => setQuery((q) => ({ ...q, page }))}
            className="pt-4"
          />
        </div>
      )}

      {editing && store && (
        <ProductFormModal
          product={editing.product}
          storeId={store.idToko}
          categories={categories}
          onClose={() => setEditing(null)}
          onSaved={handleSaved}
          onCategoryCreated={refreshCategories}
        />
      )}
    </section>
  );
}
