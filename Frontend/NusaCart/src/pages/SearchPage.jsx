import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import ProductCard from '../components/ProductCard';
import CatalogFilters from '../components/CatalogFilters';
import Pagination from '../components/ui/Pagination';
import ErrorState from '../components/ui/ErrorState';
import EmptyState from '../components/ui/EmptyState';
import useSearchStore from '../stores/searchStore';
import useCategoryStore from '../stores/categoryStore';
import { assetUrl } from '../config';
import { EMPTY_FILTERS, sortParams } from '../utils/catalog';

const PAGE_SIZE = 12;

const toOptions = (filters) => ({
  generalCategory: filters.generalCategory,
  minPrice: filters.minPrice,
  maxPrice: filters.maxPrice,
  ...sortParams(filters.sort),
});

function StoreCard({ store }) {
  const id = store.idToko;
  return (
    <Link
      to={`/toko/${id}`}
      className="group flex flex-col items-center rounded-xl border border-gray-100 bg-white p-6 shadow-md transition-all duration-300 hover:border-blue-200 hover:shadow-lg"
    >
      <div className="mb-4 h-16 w-16 flex-shrink-0 overflow-hidden rounded-full bg-gray-100">
        {store.profilePictureToko ? (
          <img
            loading="lazy"
            src={assetUrl(store.profilePictureToko)}
            alt=""
            className="h-full w-full object-cover"
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center text-2xl text-gray-400" aria-hidden="true">
            🏪
          </div>
        )}
      </div>
      <h3 className="mb-1 line-clamp-2 text-center text-sm font-bold text-gray-800 transition-colors group-hover:text-blue-600">
        {store.namaToko}
      </h3>
      {store.alamatToko && <p className="mb-2 line-clamp-1 text-center text-xs text-gray-500">{store.alamatToko}</p>}
      <span className="mt-auto text-sm font-medium text-blue-600 group-hover:underline">Kunjungi Toko</span>
    </Link>
  );
}

/** Hasil untuk satu kata kunci. Dipasang dengan `key={kataKunci}` sehingga filter dan halaman otomatis kembali awal saat kata kunci berubah. */
function SearchResults({ searchName }) {
  const navigate = useNavigate();
  const { results, stores, loading, error, pagination, fetchSearchResults } = useSearchStore();
  const { generalCategories, generalError, fetchGeneralCategories } = useCategoryStore();
  const [draft, setDraft] = useState(EMPTY_FILTERS);
  const [applied, setApplied] = useState(EMPTY_FILTERS);
  const [showFilters, setShowFilters] = useState(false);

  const load = useCallback(
    (page, filters) => fetchSearchResults(searchName, { page, size: PAGE_SIZE, ...toOptions(filters) }),
    [fetchSearchResults, searchName],
  );

  useEffect(() => {
    load(0, EMPTY_FILTERS);
    fetchGeneralCategories();
  }, [load, fetchGeneralCategories]);

  const apply = (filters) => {
    setApplied(filters);
    load(0, filters);
  };

  const currentPage = pagination.currentPage || 0;
  const total = pagination.totalElements || 0;

  return (
    <div className="min-h-screen bg-gray-50 px-4 py-8">
      <div className="mx-auto max-w-7xl">
        <div className="mb-8 flex items-center justify-between gap-4">
          <div className="flex items-center gap-4">
            <button
              type="button"
              onClick={() => navigate(-1)}
              aria-label="Kembali"
              className="rounded-full border border-gray-200 bg-white p-2 text-gray-500 shadow-sm hover:text-black"
            >
              <svg className="h-6 w-6" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24" aria-hidden="true">
                <path strokeLinecap="round" strokeLinejoin="round" d="M15 19l-7-7 7-7" />
              </svg>
            </button>
            <div>
              <h1 className="text-2xl font-bold text-gray-900">
                Hasil Pencarian untuk: <span className="text-indigo-600">{searchName}</span>
              </h1>
              {!loading && !error && (
                <p className="mt-1 text-sm text-gray-600">
                  Ditemukan {total} produk{stores.length > 0 && ` dan ${stores.length} toko`}
                </p>
              )}
            </div>
          </div>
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
              onApply={() => apply(draft)}
              onReset={() => {
                setDraft(EMPTY_FILTERS);
                apply(EMPTY_FILTERS);
              }}
              categories={generalCategories}
              categoriesError={generalError}
              onRetryCategories={() => fetchGeneralCategories({ force: true })}
            />
          </div>

          <div className="lg:w-3/4">
            {loading ? (
              <div className="flex items-center justify-center py-20" role="status">
                <div className="h-10 w-10 animate-spin rounded-full border-b-2 border-indigo-500" />
                <span className="ml-4 text-lg text-gray-600">Mencari...</span>
              </div>
            ) : error ? (
              <ErrorState message={error} onRetry={() => load(currentPage, applied)} />
            ) : (
              <>
                {stores.length > 0 && (
                  <section className="mb-10" aria-labelledby="hasil-toko">
                    <h2 id="hasil-toko" className="mb-4 text-xl font-semibold text-gray-800">
                      Toko Terkait ({stores.length})
                    </h2>
                    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
                      {stores.map((store) => (
                        <StoreCard key={store.idToko} store={store} />
                      ))}
                    </div>
                  </section>
                )}

                <section aria-labelledby="hasil-produk">
                  <h2 id="hasil-produk" className="mb-4 text-xl font-semibold text-gray-800">
                    Produk ({total})
                  </h2>
                  {results.length === 0 ? (
                    <EmptyState
                      title="Produk tidak ditemukan"
                      description="Tidak ada produk untuk kata kunci dan filter tersebut. Coba kata kunci lain."
                    />
                  ) : (
                    <>
                      <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 md:grid-cols-3 xl:grid-cols-4">
                        {results.map((product) => (
                          <ProductCard key={product.productId} product={product} />
                        ))}
                      </div>
                      <Pagination
                        className="mt-8"
                        page={currentPage}
                        totalPages={pagination.totalPages}
                        onPageChange={(page) => {
                          load(page, applied);
                          window.scrollTo({ top: 0, behavior: 'smooth' });
                        }}
                      />
                    </>
                  )}
                </section>
              </>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

export default function SearchPage() {
  const [params] = useSearchParams();
  const searchName = (params.get('name') || '').trim();

  if (!searchName) {
    return (
      <div className="min-h-screen bg-gray-50 px-4 py-8">
        <EmptyState
          title="Cari produk atau toko"
          description="Ketik kata kunci pada kolom pencarian untuk mulai mencari."
          action={
            <Link to="/products" className="rounded-lg bg-indigo-600 px-6 py-3 font-semibold text-white hover:bg-indigo-700">
              Lihat Semua Produk
            </Link>
          }
        />
      </div>
    );
  }
  return <SearchResults key={searchName} searchName={searchName} />;
}
