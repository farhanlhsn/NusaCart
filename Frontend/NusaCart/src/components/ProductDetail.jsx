import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import useProductStore from '../stores/productStore';
import useReviewStore from '../stores/reviewStore';
import useShopActions from '../hooks/useShopActions';
import ReviewSection from './ReviewSection';
import StarRating from './StarRating';
import ChatButton from './ChatButton';
import Button from './ui/Button';
import ErrorState from './ui/ErrorState';
import { assetUrl } from '../config';
import { formatRupiah } from '../utils/format';
import placeholder from '../assets/product-placeholder.svg';

const NO_REVIEWS = [];

const useProductId = () => {
  const { id } = useParams();
  const numeric = Number(id);
  return Number.isInteger(numeric) && numeric > 0 ? numeric : null;
};

const ProductDetail = () => {
  const productId = useProductId();
  const navigate = useNavigate();
  const [selectedImageIndex, setSelectedImageIndex] = useState(0);
  const [quantity, setQuantity] = useState(1);

  const { currentProduct, loading, error, fetchProductById } = useProductStore();
  const loadedReviews = useReviewStore((s) => s.productReviews[String(productId)]);
  const reviewsLoaded = loadedReviews !== undefined;
  const reviews = loadedReviews ?? NO_REVIEWS;
  const { addToCart, toggleWishlist, busyId } = useShopActions();

  const load = useCallback(() => {
    setSelectedImageIndex(0);
    setQuantity(1);
    return fetchProductById(productId).catch(() => {});
  }, [productId, fetchProductById]);

  useEffect(() => {
    if (productId === null) {
      navigate('/products', { replace: true });
      return;
    }
    load();
  }, [productId, load, navigate]);

  if (productId === null || loading) {
    return (
      <div className="flex min-h-screen items-center justify-center" role="status">
        <div className="h-16 w-16 animate-spin rounded-full border-b-2 border-blue-600" />
        <span className="sr-only">Memuat produk...</span>
      </div>
    );
  }

  if (error || !currentProduct) {
    return (
      <div className="mx-auto flex min-h-[60vh] max-w-xl items-center px-4">
        <div className="w-full">
          <ErrorState
            title="Produk tidak dapat ditampilkan"
            message={error || 'Produk tidak ditemukan.'}
            onRetry={load}
          />
          <div className="mt-4 text-center">
            <Button variant="secondary" onClick={() => navigate(-1)}>
              Kembali
            </Button>
          </div>
        </div>
      </div>
    );
  }

  const product = currentProduct;
  // Backend (ProductResponseDTO) mengirim nama toko sebagai `namaToko`.
  const storeName = product.namaToko || product.tokoName || 'Toko';
  const active = product.isActive !== false;
  const inStock = (product.stock ?? 0) > 0;
  const canBuy = active && inStock;
  const busy = busyId === product.productId;
  const images = Array.isArray(product.imageUrls) ? product.imageUrls : [];
  const ratingCount = reviewsLoaded ? reviews.length : product.ratingCount || 0;
  const ratingAvg = reviewsLoaded
    ? reviews.length > 0
      ? reviews.reduce((sum, r) => sum + r.rating, 0) / reviews.length
      : null
    : product.ratingAvg;
  const wishlisted = Boolean(product.isWishlisted);
  const fallbackImage = (e) => {
    if (!e.currentTarget.src.endsWith(placeholder)) e.currentTarget.src = placeholder;
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-8">
      <nav aria-label="Breadcrumb" className="mb-6 flex flex-wrap items-center gap-x-2 text-sm text-gray-600">
        <Link to="/" className="transition-colors hover:text-brand-600">
          Beranda
        </Link>
        <span aria-hidden="true">|</span>
        <Link to="/products" className="transition-colors hover:text-brand-600">
          Produk
        </Link>
        <span aria-hidden="true">|</span>
        <span className="font-medium text-brand-600">{product.productName}</span>
      </nav>

      <div className="grid grid-cols-1 gap-8 lg:grid-cols-2">
        <div className="space-y-4">
          <div className="aspect-square overflow-hidden rounded-lg bg-gray-100">
            <img
              src={images[selectedImageIndex] ? assetUrl(images[selectedImageIndex]) : placeholder}
              alt={product.productName}
              className={`h-full w-full object-cover ${active ? '' : 'opacity-60'}`}
              onError={fallbackImage}
            />
          </div>

          {images.length > 1 && (
            <div className="flex space-x-2 overflow-x-auto">
              {images.map((url, index) => (
                <button
                  key={url + index}
                  type="button"
                  onClick={() => setSelectedImageIndex(index)}
                  aria-label={`Lihat foto ${index + 1}`}
                  className={`h-20 w-20 flex-shrink-0 overflow-hidden rounded-lg border-2 ${
                    selectedImageIndex === index ? 'border-blue-600' : 'border-gray-200'
                  }`}
                >
                  <img
                    loading="lazy"
                    src={assetUrl(url)}
                    alt=""
                    className="h-full w-full object-cover"
                    onError={fallbackImage}
                  />
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="space-y-6">
          <div>
            <h1 className="mb-2 text-3xl font-bold text-gray-900">{product.productName}</h1>

            {!active && (
              <p role="status" className="mb-3 rounded-lg bg-gray-100 px-4 py-3 font-medium text-gray-700">
                Produk tidak tersedia
              </p>
            )}

            <div className="mb-4 flex flex-wrap items-center gap-x-4 gap-y-2">
              {ratingCount > 0 && ratingAvg !== null ? (
                <div className="flex items-center gap-2">
                  <StarRating rating={ratingAvg} showNumber />
                  <span className="text-gray-600">({ratingCount} ulasan)</span>
                </div>
              ) : (
                <span className="text-gray-500">Belum ada ulasan</span>
              )}
              <span className="text-gray-400" aria-hidden="true">
                |
              </span>
              <span className="text-sm text-gray-600">{product.terjual || 0} terjual</span>
              {active && (
                <span
                  className={`rounded-full px-2 py-1 text-sm ${
                    inStock ? 'bg-green-100 text-green-800' : 'bg-brand-100 text-brand-800'
                  }`}
                >
                  {inStock ? 'Stok tersedia' : 'Stok habis'}
                </span>
              )}
            </div>

            <p className="mb-4 text-4xl font-bold text-blue-600">{formatRupiah(product.price)}</p>
          </div>

          <div>
            <h2 className="mb-2 text-lg font-semibold">Deskripsi</h2>
            <p className="whitespace-pre-line leading-relaxed text-gray-700">
              {product.description || 'Belum ada deskripsi.'}
            </p>
          </div>

          <div>
            <h2 className="mb-2 text-lg font-semibold">Informasi Toko</h2>
            <p className="text-gray-700">
              <span className="font-medium">Toko:</span>{' '}
              <Link to={`/toko/${product.idToko}`} className="text-blue-600 hover:underline">
                {storeName}
              </Link>
            </p>
            {product.categoryName && (
              <p className="text-gray-700">
                <span className="font-medium">Kategori:</span> {product.categoryName}
              </p>
            )}
          </div>

          <div className="border-t pt-6">
            <div className="mb-6 flex flex-wrap items-center gap-4">
              <div className="flex items-center gap-3">
                <span id="label-jumlah" className="text-sm font-medium text-gray-700">
                  Jumlah:
                </span>
                <div className="flex items-center rounded-lg border" role="group" aria-labelledby="label-jumlah">
                  <button
                    type="button"
                    aria-label="Kurangi jumlah"
                    onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                    className="px-3 py-2 hover:bg-gray-100 disabled:opacity-50"
                    disabled={!canBuy || quantity <= 1}
                  >
                    -
                  </button>
                  <span className="border-x px-4 py-2" aria-live="polite">
                    {quantity}
                  </span>
                  <button
                    type="button"
                    aria-label="Tambah jumlah"
                    onClick={() => setQuantity((q) => Math.min(product.stock, q + 1))}
                    className="px-3 py-2 hover:bg-gray-100 disabled:opacity-50"
                    disabled={!canBuy || quantity >= product.stock}
                  >
                    +
                  </button>
                </div>
              </div>
              {active && <p className="text-sm text-gray-600">Stok: {product.stock ?? 0}</p>}
            </div>

            <div className="flex flex-wrap gap-4">
              <Button
                size="lg"
                className="flex-1"
                disabled={!canBuy}
                loading={busy}
                onClick={() => addToCart(product, quantity)}
              >
                {!active ? 'Produk tidak tersedia' : !inStock ? 'Stok habis' : 'Tambah ke Keranjang'}
              </Button>

              <Button
                size="lg"
                variant="secondary"
                disabled={!active || busy}
                aria-pressed={wishlisted}
                onClick={() => toggleWishlist(product)}
                className={wishlisted ? 'border-brand-600 text-brand-600' : ''}
              >
                {wishlisted ? '❤️ Di Wishlist' : '♡ Tambah ke Wishlist'}
              </Button>
            </div>

            <div className="mt-4 border-t pt-4">
              <ChatButton
                storeId={product.idToko}
                storeName={storeName}
                variant="outline"
                className="w-full justify-center"
                size="large"
              >
                Chat dengan Toko {storeName}
              </ChatButton>
            </div>
          </div>
        </div>
      </div>

      <ReviewSection productId={productId} />
    </div>
  );
};

export default ProductDetail;
