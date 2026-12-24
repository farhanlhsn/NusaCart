import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import useProductStore from '../stores/productStore';
import useCategoryStore from '../stores/categoryStore';
import ProductCard from '../components/ProductCard';
import CatalogFilters from '../components/CatalogFilters';
import Pagination from '../components/ui/Pagination';
import ErrorState from '../components/ui/ErrorState';
import EmptyState from '../components/ui/EmptyState';
import { EMPTY_FILTERS, sortParams } from '../utils/catalog';

const PAGE_SIZE = 12;

const toParams = (filters) => ({
  generalCategory: filters.generalCategory,
  minPrice: filters.minPrice,
  maxPrice: filters.maxPrice,
  ...sortParams(filters.sort),
});

export default function ProductsPage() {
  const { products, loading, error, fetchProductsWithFilters, pagination } = useProductStore();
  const { generalCategories, generalError, fetchGeneralCategories } = useCategoryStore();
  const [draft, setDraft] = useState(EMPTY_FILTERS);
  const [applied, setApplied] = useState(EMPTY_FILTERS);
  const [showFilters, setShowFilters] = useState(false);

  const load = useCallback(
    (page, filters) => fetchProductsWithFilters(page, PAGE_SIZE, toParams(filters)),
    [fetchProductsWithFilters],
  );

  useEffect(() => {
    load(0, EMPTY_FILTERS);
    fetchGeneralCategories();
  }, [load, fetchGeneralCategories]);

  const currentPage = pagination.currentPage || 0;
  const totalItems = pagination.totalElements || 0;
  const pageSize = pagination.size || PAGE_SIZE;

  const handleApply = () => {
    setApplied(draft);
    load(0, draft);
  };
  const handleReset = () => {
    setDraft(EMPTY_FILTERS);
    setApplied(EMPTY_FILTERS);
    load(0, EMPTY_FILTERS);
  };
  const handlePageChange = (page) => {
    load(page, applied);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <div className="min-h-screen bg-gray-50 px-4 py-8">
      <div className="mx-auto max-w-7xl">
        <nav aria-label="Breadcrumb" className="mb-6 flex items-center space-x-2 text-sm text-gray-600">
          <Link to="/" className="transition-colors hover:text-brand-600">
            Beranda
          </Link>
          <span aria-hidden="true">|</span>
          <span className="font-medium text-brand-600">Produk</span>
        </nav>

        <div className="mb-8 flex items-center justify-between gap-4">
          <h1 className="text-3xl font-extrabold text-gray-900">Semua Produk</h1>
          <button
            type="button"
            onClick={() => setShowFilters(!showFilters)}
            aria-expanded={showFilters}
            className="rounded-lg bg-blue-600 px-4 py-2 text-white transition-colors hover:bg-blue-700 lg:hidden"
          >
            {showFilters ? 'Sembunyikan Filter' : 'Tampilkan Filter'}
          </button>
        </div>

        <div className="flex flex-col gap-6 lg:flex-row">
          <div className={`lg:w-1/4 ${showFilters ? 'block' : 'hidden lg:block'}`}>
            <CatalogFilters
              values={draft}
              onChange={setDraft}
              onApply={handleApply}
              onReset={handleReset}
              categories={generalCategories}
              categoriesError={generalError}
              onRetryCategories={() => fetchGeneralCategories({ force: true })}
            />
          </div>

          <div className="lg:w-3/4">
            {loading ? (
              <div className="flex items-center justify-center py-20" role="status">
                <div className="h-10 w-10 animate-spin rounded-full border-b-2 border-brand-600" />
                <span className="ml-4 text-lg text-gray-600">Memuat produk...</span>
              </div>
            ) : error ? (
              <ErrorState message={error} onRetry={() => load(currentPage, applied)} />
            ) : products.length === 0 ? (
              <EmptyState
                title="Tidak Ada Produk Ditemukan"
                description="Belum ada produk yang sesuai. Coba ubah atau atur ulang filter."
                action={
                  <button
                    type="button"
                    onClick={handleReset}
                    className="rounded-lg bg-blue-600 px-6 py-2 text-white hover:bg-blue-700"
                  >
                    Atur Ulang Filter
                  </button>
                }
              />
            ) : (
              <>
                <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 md:grid-cols-3 xl:grid-cols-4">
                  {products.map((product) => (
                    <ProductCard key={product.productId} product={product} />
                  ))}
                </div>
                <div className="mt-8 flex flex-col items-center justify-between gap-4 md:flex-row">
                  <p className="text-sm text-gray-500">
                    Menampilkan {currentPage * pageSize + 1} - {currentPage * pageSize + products.length} dari{' '}
                    {totalItems} produk
                  </p>
                  <Pagination page={currentPage} totalPages={pagination.totalPages} onPageChange={handlePageChange} />
                </div>
              </>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
