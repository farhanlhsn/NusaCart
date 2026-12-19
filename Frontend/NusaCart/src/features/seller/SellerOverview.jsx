import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import useSellerStore from '../../stores/sellerStore';
import { getErrorMessage, productAPI, sellerOrderAPI } from '../../services/api';
import { readPage } from '../../utils/page';
import { assetUrl } from '../../config';
import { formatRupiah } from '../../utils/format';
import placeholderImage from '../../assets/product-placeholder.svg';
import { fallbackImage } from '../../utils/image';
import ErrorState from '../../components/ui/ErrorState';
import { Spinner } from '../../components/ui/Spinner';

const RECENT_PRODUCTS = 4;

function StatLink({ to, label, value, hint }) {
  return (
    <Link to={to} className="block rounded-xl border border-gray-200 bg-white p-4 transition-shadow hover:shadow-md">
      <p className="text-sm text-gray-600">{label}</p>
      <p className="mt-1 text-2xl font-bold text-gray-900">{value}</p>
      {hint && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
    </Link>
  );
}

/** Ringkasan `/seller`: jumlah produk (dari `totalElements`), kategori, pesanan yang perlu ditindaklanjuti. */
export default function SellerOverview() {
  const storeId = useSellerStore((s) => s.store?.idToko);
  const categoryCount = useSellerStore((s) => s.categories.length);
  const [state, setState] = useState({ status: 'loading' });
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setState({ status: 'loading' });
    Promise.all([
      productAPI.my({ page: 0, size: RECENT_PRODUCTS }),
      sellerOrderAPI.list({ status: 'PAID', page: 0, size: 1 }),
      sellerOrderAPI.list({ status: 'PENDING_PAYMENT', page: 0, size: 1 }),
    ])
      .then(([products, paid, pending]) => {
        if (!active) return;
        const productPage = readPage(products);
        setState({
          status: 'ready',
          totalProducts: productPage.pagination.totalElements,
          recent: productPage.items,
          toProcess: readPage(paid).pagination.totalElements,
          awaitingPayment: readPage(pending).pagination.totalElements,
        });
      })
      .catch((error) => {
        if (active) setState({ status: 'error', message: getErrorMessage(error, 'Ringkasan toko belum bisa dimuat.') });
      });
    return () => {
      active = false;
    };
  }, [storeId, reloadKey]);

  if (state.status === 'loading') {
    return <div className="flex justify-center py-12 text-brand-600"><Spinner className="h-8 w-8" label="Memuat ringkasan" /></div>;
  }
  if (state.status === 'error') {
    return <ErrorState message={state.message} onRetry={() => setReloadKey((k) => k + 1)} />;
  }

  return (
    <section aria-labelledby="seller-overview-title" className="space-y-6">
      <h2 id="seller-overview-title" className="text-xl font-bold text-gray-900">Ringkasan Toko</h2>

      <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <StatLink to="/seller/orders?status=PAID" label="Perlu diproses" value={state.toProcess} hint="Pesanan sudah dibayar" />
        <StatLink to="/seller/orders?status=PENDING_PAYMENT" label="Menunggu pembayaran" value={state.awaitingPayment}
          hint="Termasuk yang menunggu konfirmasi Anda" />
        <StatLink to="/seller/products" label="Total produk" value={state.totalProducts} hint="Aktif dan nonaktif" />
        <StatLink to="/seller/categories" label="Kategori" value={categoryCount} />
      </div>

      <div className="rounded-xl border border-gray-200 bg-white p-4">
        <div className="mb-3 flex items-center justify-between gap-3">
          <h3 className="font-semibold text-gray-900">Produk terbaru</h3>
          <Link to="/seller/products" className="text-sm font-medium text-brand-700 hover:underline">Kelola produk</Link>
        </div>
        {state.recent.length === 0 ? (
          <p className="py-6 text-center text-sm text-gray-600">
            Belum ada produk. <Link to="/seller/products" className="font-medium text-brand-700 hover:underline">Tambah produk pertama</Link>
          </p>
        ) : (
          <ul className="divide-y divide-gray-100">
            {state.recent.map((p) => (
              <li key={p.productId} className="flex items-center gap-3 py-2">
                <img src={p.imageUrls?.[0] ? assetUrl(p.imageUrls[0]) : placeholderImage} alt="" loading="lazy"
                  onError={fallbackImage(placeholderImage)}
                  className="h-12 w-12 flex-shrink-0 rounded-lg bg-gray-100 object-cover" />
                <div className="min-w-0 flex-1">
                  <p className="truncate font-medium text-gray-900">{p.productName}</p>
                  <p className="text-xs text-gray-600">Stok {p.stock}{p.isActive ? '' : ' · Nonaktif'}</p>
                </div>
                <p className="text-sm font-semibold text-gray-900">{formatRupiah(p.price)}</p>
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  );
}
