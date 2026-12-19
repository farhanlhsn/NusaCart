import { useCallback, useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { Store, MapPin, Phone, Mail, Calendar, Search, Grid, List, MessageCircle, Share2, Heart, ShoppingCart, Package, X } from 'lucide-react';
import useTokoStore from '../stores/tokoStore';
import useProductStore from '../stores/productStore';
import useCategoryStore from '../stores/categoryStore';
import useAuthStore from '../stores/authStore';
import useShopActions from '../hooks/useShopActions';
import ProductCard from '../components/ProductCard';
import StarRating from '../components/StarRating';
import Pagination from '../components/ui/Pagination';
import ErrorState from '../components/ui/ErrorState';
import { notify } from '../lib/notify';
import { assetUrl } from '../config';
import { formatDate, formatRupiah } from '../utils/format';
import { SORT_OPTIONS, sortParams, loginRedirect } from '../utils/catalog';
import placeholder from '../assets/product-placeholder.svg';

const PAGE_SIZE = 12;
const SEARCH_DEBOUNCE_MS = 400;

// Alamat singkat untuk header: bagian kedua (kota) bila alamat dipisah koma.
const formatAddress = (fullAddress) => {
  if (!fullAddress) return '';
  const parts = fullAddress.split(',');
  return parts.length > 1 ? parts[1].trim() : fullAddress;
};

/** Baris produk untuk tampilan daftar. Didefinisikan di luar komponen halaman agar tidak dibuat ulang tiap render. */
function ProductRow({ product, busy, onToggleWishlist, onAddToCart }) {
  const active = product.isActive !== false;
  const outOfStock = (product.stock ?? 0) === 0;
  const image = product.imageUrls?.[0] ? assetUrl(product.imageUrls[0]) : placeholder;
  const hasRating = product.ratingAvg !== null && product.ratingAvg !== undefined && product.ratingCount > 0;
  return (
    <div
      className={`relative flex flex-wrap items-center gap-4 rounded-lg bg-white p-4 shadow-sm sm:flex-nowrap sm:gap-6 sm:p-6 ${
        active ? '' : 'opacity-75'
      }`}
    >
      <img
        loading="lazy"
        src={image}
        alt=""
        className="h-20 w-20 flex-shrink-0 rounded-lg object-cover"
        onError={(e) => {
          if (!e.currentTarget.src.endsWith(placeholder)) e.currentTarget.src = placeholder;
        }}
      />
      <div className="min-w-0 flex-1 basis-40">
        {active ? (
          <Link to={`/product/${product.productId}`} className="text-lg font-semibold text-gray-900 transition-colors hover:text-green-600">
            {product.productName}
          </Link>
        ) : (
          <span className="text-lg font-semibold text-gray-600">
            {product.productName} <span className="text-sm font-normal">(Tidak tersedia)</span>
          </span>
        )}
        <p className="mt-1 line-clamp-2 text-sm text-gray-600">{product.description}</p>
        <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1">
          <span className={`text-xl font-bold ${active ? 'text-green-600' : 'text-gray-500'}`}>
            {formatRupiah(product.price)}
          </span>
          {hasRating ? (
            <span className="flex items-center gap-1">
              <StarRating rating={product.ratingAvg} size="sm" />
              <span className="text-xs text-gray-500">({product.ratingCount})</span>
            </span>
          ) : (
            <span className="text-xs text-gray-500">Belum ada ulasan</span>
          )}
          <span className="text-sm text-gray-500">{product.terjual || 0} terjual</span>
          <span className="text-sm text-gray-500">Stok: {product.stock}</span>
        </div>
      </div>
      <div className="flex items-center gap-2">
        <button
          type="button"
          onClick={() => onToggleWishlist(product)}
          disabled={!active || busy}
          aria-label={product.isWishlisted ? 'Hapus dari wishlist' : 'Tambah ke wishlist'}
          aria-pressed={Boolean(product.isWishlisted)}
          className={`rounded-lg p-2 transition-colors disabled:cursor-not-allowed ${
            !active
              ? 'text-gray-400'
              : product.isWishlisted
                ? 'bg-brand-50 text-brand-600 hover:bg-brand-100'
                : 'text-gray-400 hover:bg-brand-50 hover:text-brand-600'
          }`}
        >
          <Heart className={`h-5 w-5 ${product.isWishlisted ? 'fill-current' : ''}`} />
        </button>
        <button
          type="button"
          onClick={() => onAddToCart(product)}
          disabled={!active || outOfStock || busy}
          className="flex items-center rounded-lg bg-green-600 px-4 py-2 text-white transition-colors hover:bg-green-700 disabled:cursor-not-allowed disabled:bg-gray-300 disabled:text-gray-600"
        >
          <ShoppingCart className="mr-2 h-4 w-4" />
          {!active ? 'Tidak tersedia' : outOfStock ? 'Habis' : 'Keranjang'}
        </button>
      </div>
    </div>
  );
}

const TokoPage = () => {
  const { id } = useParams();
  const navigate = useNavigate();

  const { currentStore, loading: tokoLoading, error: tokoError, fetchStoreById } = useTokoStore();
  const { products, loading: productsLoading, error: productsError, pagination, fetchProductsByTokoId } = useProductStore();
  const { categories, fetchCategoriesByTokoId } = useCategoryStore();
  const { addToCart, toggleWishlist, busyId } = useShopActions();

  const [searchTerm, setSearchTerm] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [viewMode, setViewMode] = useState('grid');
  const [sortBy, setSortBy] = useState('newest');
  const [showFullDescription, setShowFullDescription] = useState(false);

  const loadStore = useCallback(() => {
    fetchStoreById(id).catch(() => {});
    fetchCategoriesByTokoId(id, 0, 100);
  }, [id, fetchStoreById, fetchCategoriesByTokoId]);

  useEffect(() => {
    setSearchTerm('');
    setDebouncedSearch('');
    setSelectedCategory('');
    setSortBy('newest');
    setShowFullDescription(false);
    loadStore();
  }, [loadStore]);

  useEffect(() => {
    const timer = setTimeout(() => setDebouncedSearch(searchTerm.trim()), SEARCH_DEBOUNCE_MS);
    return () => clearTimeout(timer);
  }, [searchTerm]);

  const loadProducts = useCallback(
    (page) =>
      fetchProductsByTokoId(id, page, PAGE_SIZE, {
        productName: debouncedSearch,
        categoryId: selectedCategory,
        ...sortParams(sortBy),
      }),
    [id, debouncedSearch, selectedCategory, sortBy, fetchProductsByTokoId],
  );

  useEffect(() => {
    loadProducts(0);
  }, [loadProducts]);

  const handleChatWithStore = () => {
    if (!currentStore) return;
    const target = `?toko=${currentStore.idToko}`;
    if (!useAuthStore.getState().isAuthenticated) {
      notify.info('Silakan masuk terlebih dahulu.', { id: 'login-required' });
      navigate(loginRedirect('/chat', target));
      return;
    }
    navigate(`/chat${target}`);
  };

  const handleShareStore = async () => {
    const url = window.location.href;
    try {
      if (navigator.share) {
        await navigator.share({
          title: currentStore?.namaToko || 'Toko',
          text: `Lihat toko ${currentStore?.namaToko || 'ini'} di NusaCart`,
          url,
        });
        return;
      }
      await navigator.clipboard.writeText(url);
      notify.success('Tautan toko disalin.');
    } catch (error) {
      // Pengguna menutup dialog bagikan: bukan kesalahan.
      if (error?.name === 'AbortError') return;
      try {
        await navigator.clipboard.writeText(url);
        notify.success('Tautan toko disalin.');
      } catch {
        notify.error('Tautan toko belum bisa disalin.');
      }
    }
  };

  const clearFilters = () => {
    setSearchTerm('');
    setDebouncedSearch('');
    setSelectedCategory('');
  };

  const storeReady = currentStore && String(currentStore.idToko) === String(id);

  if (tokoLoading || (!storeReady && !tokoError)) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-gray-50" role="status">
        <div className="text-center">
          <div className="mx-auto h-12 w-12 animate-spin rounded-full border-b-2 border-green-600" />
          <p className="mt-4 text-gray-600">Memuat toko...</p>
        </div>
      </div>
    );
  }

  if (!storeReady) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-gray-50 px-4">
        <div className="text-center">
          <Store className="mx-auto mb-4 h-16 w-16 text-gray-400" />
          <h2 className="mb-2 text-2xl font-bold text-gray-900">Toko Tidak Ditemukan</h2>
          <p className="mb-6 text-gray-600">{tokoError || 'Toko yang Anda cari tidak ditemukan atau tidak tersedia.'}</p>
          <div className="flex flex-wrap justify-center gap-3">
            <button type="button" onClick={loadStore} className="rounded-lg bg-brand-600 px-6 py-2 text-white hover:bg-brand-700">
              Coba lagi
            </button>
            <Link to="/products" className="rounded-lg bg-green-600 px-6 py-2 text-white transition-colors hover:bg-green-700">
              Lihat Produk Lainnya
            </Link>
          </div>
        </div>
      </div>
    );
  }

  const filtering = Boolean(debouncedSearch || selectedCategory);
  const description = currentStore.deskripsiToko || '';
  const currentPage = pagination.currentPage || 0;
  const totalProducts = pagination.totalElements || 0;
  const selectedCategoryName = categories.find((c) => String(c.idCategory) === String(selectedCategory))?.namaCategory;

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="bg-white shadow-sm">
        <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8">
          <div className="flex flex-col lg:flex-row lg:items-start lg:space-x-8">
            <div className="flex-shrink-0">
              <div className="h-24 w-24 overflow-hidden rounded-full bg-gray-200 lg:h-32 lg:w-32">
                {currentStore.profilePictureToko ? (
                  <img src={assetUrl(currentStore.profilePictureToko)} alt={currentStore.namaToko} className="h-full w-full object-cover" />
                ) : (
                  <div className="flex h-full w-full items-center justify-center">
                    <Store className="h-12 w-12 text-gray-400 lg:h-16 lg:w-16" />
                  </div>
                )}
              </div>
            </div>

            <div className="mt-4 flex-1 lg:mt-0">
              <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
                <div className="flex-1">
                  <h1 className="text-2xl font-bold text-gray-900 lg:text-3xl">{currentStore.namaToko}</h1>

                  <div className="mt-2 flex flex-wrap items-center gap-4 text-sm text-gray-600">
                    {currentStore.alamatToko && (
                      <div className="flex items-center">
                        <MapPin className="mr-1 h-4 w-4" />
                        {formatAddress(currentStore.alamatToko)}
                      </div>
                    )}
                    <div className="flex items-center">
                      <Calendar className="mr-1 h-4 w-4" />
                      Bergabung {formatDate(currentStore.createdAt)}
                    </div>
                    <div className="flex items-center">
                      <Package className="mr-1 h-4 w-4" />
                      {totalProducts} Produk
                    </div>
                  </div>

                  {description && (
                    <p className="mt-3 leading-relaxed text-gray-700">
                      {showFullDescription ? description : `${description.substring(0, 150)}${description.length > 150 ? '...' : ''}`}
                      {description.length > 150 && (
                        <button
                          type="button"
                          onClick={() => setShowFullDescription(!showFullDescription)}
                          className="ml-2 font-medium text-green-600 hover:text-green-700"
                        >
                          {showFullDescription ? 'Sembunyikan' : 'Selengkapnya'}
                        </button>
                      )}
                    </p>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-3">
                  <button
                    type="button"
                    onClick={handleChatWithStore}
                    className="flex items-center rounded-lg bg-green-600 px-4 py-2 text-white transition-colors hover:bg-green-700"
                  >
                    <MessageCircle className="mr-2 h-4 w-4" />
                    Chat Penjual
                  </button>
                  <button
                    type="button"
                    onClick={handleShareStore}
                    className="flex items-center rounded-lg border border-gray-300 px-4 py-2 text-gray-700 transition-colors hover:bg-gray-50"
                  >
                    <Share2 className="mr-2 h-4 w-4" />
                    Bagikan
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <section aria-label="Kontak toko" className="border-t bg-white">
        <div className="mx-auto max-w-7xl px-4 py-4 sm:px-6 lg:px-8">
          <dl className="grid grid-cols-1 gap-4 md:grid-cols-2">
            {currentStore.noTelpToko && (
              <div className="flex items-center text-gray-600">
                <Phone className="mr-3 h-4 w-4 flex-shrink-0" />
                <dt className="sr-only">Telepon</dt>
                <dd>{currentStore.noTelpToko}</dd>
              </div>
            )}
            {currentStore.emailToko && (
              <div className="flex items-center text-gray-600">
                <Mail className="mr-3 h-4 w-4 flex-shrink-0" />
                <dt className="sr-only">Email</dt>
                <dd className="break-all">{currentStore.emailToko}</dd>
              </div>
            )}
            {currentStore.alamatToko && (
              <div className="flex items-start text-gray-600 md:col-span-2">
                <MapPin className="mr-3 mt-0.5 h-4 w-4 flex-shrink-0" />
                <dt className="sr-only">Alamat</dt>
                <dd>{currentStore.alamatToko}</dd>
              </div>
            )}
          </dl>
        </div>
      </section>

      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="mb-6 rounded-lg bg-white p-4 shadow-sm sm:p-6">
          <div className="flex flex-wrap items-center gap-4">
            <div className="relative min-w-[200px] max-w-md flex-1">
              <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" />
              <input
                type="search"
                placeholder="Cari produk di toko ini..."
                aria-label="Cari produk di toko ini"
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                className="w-full rounded-lg border border-gray-300 py-2 pl-10 pr-4 focus:border-transparent focus:ring-2 focus:ring-green-500"
              />
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <select
                value={selectedCategory}
                onChange={(e) => setSelectedCategory(e.target.value)}
                aria-label="Filter kategori"
                className="rounded-lg border border-gray-300 px-3 py-2 focus:border-transparent focus:ring-2 focus:ring-green-500"
              >
                <option value="">Semua Kategori</option>
                {categories.map((category) => (
                  <option key={category.idCategory} value={category.idCategory}>
                    {category.namaCategory}
                  </option>
                ))}
              </select>

              <select
                value={sortBy}
                onChange={(e) => setSortBy(e.target.value)}
                aria-label="Urutkan produk"
                className="rounded-lg border border-gray-300 px-3 py-2 focus:border-transparent focus:ring-2 focus:ring-green-500"
              >
                {SORT_OPTIONS.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>

              <div className="flex overflow-hidden rounded-lg border border-gray-300" role="group" aria-label="Tampilan produk">
                <button
                  type="button"
                  onClick={() => setViewMode('grid')}
                  aria-label="Tampilan kisi"
                  aria-pressed={viewMode === 'grid'}
                  className={`p-2 ${viewMode === 'grid' ? 'bg-green-600 text-white' : 'bg-white text-gray-600 hover:bg-gray-50'}`}
                >
                  <Grid className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => setViewMode('list')}
                  aria-label="Tampilan daftar"
                  aria-pressed={viewMode === 'list'}
                  className={`p-2 ${viewMode === 'list' ? 'bg-green-600 text-white' : 'bg-white text-gray-600 hover:bg-gray-50'}`}
                >
                  <List className="h-4 w-4" />
                </button>
              </div>
            </div>
          </div>
        </div>

        {productsLoading ? (
          <div className="py-12 text-center" role="status">
            <div className="mx-auto h-8 w-8 animate-spin rounded-full border-b-2 border-green-600" />
            <p className="mt-4 text-gray-600">Memuat produk...</p>
          </div>
        ) : productsError ? (
          <ErrorState message={productsError} onRetry={() => loadProducts(currentPage)} />
        ) : products.length === 0 ? (
          <div className="py-12 text-center">
            <Package className="mx-auto mb-4 h-16 w-16 text-gray-400" />
            <h3 className="mb-2 text-xl font-semibold text-gray-900">{filtering ? 'Produk Tidak Ditemukan' : 'Belum Ada Produk'}</h3>
            <p className="text-gray-600">
              {filtering ? 'Coba ubah kata kunci pencarian atau filter kategori.' : 'Toko ini belum memiliki produk yang tersedia.'}
            </p>
            {filtering && (
              <button type="button" onClick={clearFilters} className="mt-4 font-medium text-green-600 hover:text-green-700">
                Hapus Filter
              </button>
            )}
          </div>
        ) : (
          <>
            <div className="mb-6 flex flex-wrap items-center justify-between gap-2">
              <p className="text-gray-600">
                Menampilkan {products.length} dari {totalProducts} produk
                {debouncedSearch && ` untuk "${debouncedSearch}"`}
                {selectedCategoryName && ` dalam kategori "${selectedCategoryName}"`}
              </p>
              {filtering && (
                <button type="button" onClick={clearFilters} className="flex items-center text-gray-500 hover:text-gray-700">
                  <X className="mr-1 h-4 w-4" />
                  Hapus Filter
                </button>
              )}
            </div>

            <div className={viewMode === 'grid' ? 'grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4' : 'space-y-4'}>
              {products.map((product) =>
                viewMode === 'grid' ? (
                  <ProductCard key={product.productId} product={product} />
                ) : (
                  <ProductRow
                    key={product.productId}
                    product={product}
                    busy={busyId === product.productId}
                    onToggleWishlist={toggleWishlist}
                    onAddToCart={addToCart}
                  />
                ),
              )}
            </div>

            <Pagination
              className="mt-8"
              page={currentPage}
              totalPages={pagination.totalPages}
              onPageChange={(page) => {
                loadProducts(page);
                window.scrollTo({ top: 0, behavior: 'smooth' });
              }}
            />
          </>
        )}
      </div>
    </div>
  );
};

export default TokoPage;
