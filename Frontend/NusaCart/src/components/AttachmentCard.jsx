import { Link } from 'react-router-dom';
import { Package, ShoppingCart, ExternalLink } from 'lucide-react';
import { assetUrl } from '../config';
import { formatRupiah } from '../utils/format';
import placeholder from '../assets/product-placeholder.svg';

const LINK_CLASS = 'mt-2 inline-flex items-center border-t border-gray-100 pt-2 text-xs text-blue-600 hover:text-blue-800';

/**
 * Kartu lampiran pada pesan: pesanan atau produk, dengan tautan ke halaman detailnya. `data` opsional.
 * Lampiran pesanan dikirim pembeli: pengirimnya (`mine`) membuka riwayat pesanannya, penerimanya (penjual) membuka
 * daftar pesanan seller.
 */
export default function AttachmentCard({ type, data, orderId, productId, mine = true }) {
  if (type === 'order' || orderId) {
    const id = orderId ?? data?.id;
    return (
      <div className="mt-2 max-w-xs rounded-lg border border-gray-200 bg-white p-3 shadow-sm">
        <div className="flex items-center">
          <div className="mr-2 flex h-8 w-8 items-center justify-center rounded-lg bg-green-100">
            <ShoppingCart className="h-4 w-4 text-green-600" aria-hidden="true" />
          </div>
          <div>
            <div className="text-sm font-medium text-gray-900">Pesanan #{id}</div>
            <div className="text-xs text-gray-500">Lampiran Pesanan</div>
          </div>
        </div>
        {data && (
          <div className="mt-2 text-xs text-gray-600">
            {data.items?.length || 0} item • {formatRupiah(data.total)}
          </div>
        )}
        <Link to={mine ? `/orders?highlight=${id}` : '/seller/orders'} className={LINK_CLASS}>
          <ExternalLink className="mr-1 h-3 w-3" aria-hidden="true" /> Lihat Detail
        </Link>
      </div>
    );
  }

  if (type === 'product' || productId) {
    const id = productId ?? data?.productId;
    const first = data?.imageUrls?.[0] ?? data?.imageUrl;
    return (
      <div className="mt-2 max-w-xs rounded-lg border border-gray-200 bg-white p-3 shadow-sm">
        <div className="flex items-center">
          {data ? (
            <img
              loading="lazy"
              src={first ? assetUrl(first) : placeholder}
              alt={data.productName || ''}
              className="mr-3 h-12 w-12 rounded-lg border border-gray-200 object-cover"
            />
          ) : (
            <div className="mr-3 flex h-12 w-12 items-center justify-center rounded-lg border border-gray-200 bg-gray-100">
              <Package className="h-6 w-6 text-gray-400" aria-hidden="true" />
            </div>
          )}
          <div className="min-w-0 flex-1">
            <div className="truncate text-sm font-medium text-gray-900">{data?.productName || `Produk #${id}`}</div>
            <div className="text-xs text-gray-500">Lampiran Produk</div>
            {data && (
              <div className="mt-1 text-xs text-gray-600">
                {formatRupiah(data.price)} • Stok: {data.stock}
              </div>
            )}
          </div>
        </div>
        <Link to={`/product/${id}`} className={LINK_CLASS}>
          <ExternalLink className="mr-1 h-3 w-3" aria-hidden="true" /> Lihat Detail
        </Link>
      </div>
    );
  }

  return null;
}
