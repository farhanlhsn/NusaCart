import { Link } from 'react-router-dom';
import StarRating from './StarRating';
import { assetUrl } from '../config';
import { formatRupiah } from '../utils/format';
import placeholder from '../assets/product-placeholder.svg';

const FRAME =
  'group relative flex h-full flex-col overflow-hidden rounded-2xl border border-gray-100 bg-white shadow-md transition-all duration-300';

/** Kartu produk. Seluruh kartu adalah tautan ke halaman produk; produk nonaktif tampil redup tanpa tautan. */
const ProductCard = ({ product }) => {
  if (!product || !product.productId) return null;

  const active = product.isActive !== false;
  const firstImage = product.imageUrl || (Array.isArray(product.imageUrls) ? product.imageUrls[0] : null);
  const imageSrc = firstImage ? assetUrl(firstImage) : placeholder;
  const hasRating = product.ratingAvg !== null && product.ratingAvg !== undefined && product.ratingCount > 0;

  const body = (
    <>
      {!active && (
        <span className="absolute left-3 top-3 z-10 rounded-full bg-gray-800 px-3 py-1.5 text-xs font-bold text-white shadow-lg">
          Tidak tersedia
        </span>
      )}

      <div className="relative aspect-square w-full overflow-hidden bg-gray-100">
        <img
          loading="lazy"
          src={imageSrc}
          alt={product.productName}
          className="h-full w-full object-cover transition-transform duration-500 group-hover:scale-105"
          onError={(e) => {
            if (e.currentTarget.src !== new URL(placeholder, window.location.href).href) {
              e.currentTarget.src = placeholder;
            }
          }}
        />
      </div>

      <div className="flex flex-grow flex-col p-4 sm:p-5">
        <h3 className="mb-1 line-clamp-2 min-h-[2.5rem] text-sm font-bold leading-tight text-gray-800 sm:text-base">
          {product.productName}
        </h3>
        <p className="truncate text-xs text-gray-600 sm:text-sm">{product.tokoName || product.namaToko || 'Toko'}</p>

        <div className="mt-auto space-y-2 pt-3">
          <p className="text-lg font-bold text-[#E64646] sm:text-xl">{formatRupiah(product.price)}</p>
          <div className="flex items-center justify-between gap-2">
            {hasRating ? (
              <div className="flex items-center gap-1">
                <StarRating rating={product.ratingAvg} size="sm" />
                <span className="text-xs text-gray-500">({product.ratingCount})</span>
              </div>
            ) : (
              <span className="text-xs text-gray-500">Belum ada ulasan</span>
            )}
            <span className="whitespace-nowrap rounded-full bg-gray-100 px-2 py-1 text-xs">
              {product.terjual || 0} terjual
            </span>
          </div>
        </div>
      </div>
    </>
  );

  if (!active) {
    return <div className={`${FRAME} opacity-75`}>{body}</div>;
  }
  return (
    <Link to={`/product/${product.productId}`} className={`${FRAME} hover:-translate-y-1 hover:shadow-xl`}>
      {body}
    </Link>
  );
};

export default ProductCard;
