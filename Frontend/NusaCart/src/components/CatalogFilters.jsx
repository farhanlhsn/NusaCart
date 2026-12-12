import { SORT_OPTIONS, priceRangeError } from '../utils/catalog';

const FIELD =
  'w-full rounded-md border border-gray-300 p-2 focus:border-blue-500 focus:ring-2 focus:ring-blue-500';

/** Panel filter katalog (kategori, rentang harga, urutan). `values` mengikuti {@link EMPTY_FILTERS}. */
export default function CatalogFilters({ values, onChange, onApply, onReset, categories, categoriesError, onRetryCategories }) {
  const set = (key) => (e) => onChange({ ...values, [key]: e.target.value });
  const rangeError = priceRangeError(values);
  return (
    <form
      className="sticky top-4 rounded-lg bg-white p-6 shadow-md"
      onSubmit={(e) => {
        e.preventDefault();
        if (!rangeError) onApply();
      }}
    >
      <h2 className="mb-4 text-xl font-semibold text-gray-900">Filter Produk</h2>

      <div className="mb-4">
        <label htmlFor="filter-kategori" className="mb-2 block text-sm font-medium text-gray-700">
          Kategori
        </label>
        <select id="filter-kategori" value={values.generalCategory} onChange={set('generalCategory')} className={FIELD}>
          <option value="">Semua Kategori</option>
          {categories.map((cat) => (
            <option key={cat.value} value={cat.value}>
              {cat.displayName}
            </option>
          ))}
        </select>
        {categoriesError && (
          <p className="mt-1 text-xs text-brand-600">
            Kategori belum bisa dimuat.{' '}
            <button type="button" onClick={onRetryCategories} className="underline">
              Coba lagi
            </button>
          </p>
        )}
      </div>

      <fieldset className="mb-4">
        <legend className="mb-2 block text-sm font-medium text-gray-700">Rentang Harga</legend>
        <div className="flex gap-2">
          <input
            type="number"
            min="0"
            inputMode="numeric"
            placeholder="Min"
            aria-label="Harga minimum"
            value={values.minPrice}
            onChange={set('minPrice')}
            className={`${FIELD} w-1/2`}
          />
          <input
            type="number"
            min="0"
            inputMode="numeric"
            placeholder="Maks"
            aria-label="Harga maksimum"
            value={values.maxPrice}
            onChange={set('maxPrice')}
            className={`${FIELD} w-1/2`}
          />
        </div>
        {rangeError && <p className="mt-1 text-xs text-brand-600">{rangeError}</p>}
      </fieldset>

      <div className="mb-4">
        <label htmlFor="filter-urutan" className="mb-2 block text-sm font-medium text-gray-700">
          Urutkan
        </label>
        <select id="filter-urutan" value={values.sort} onChange={set('sort')} className={FIELD}>
          {SORT_OPTIONS.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
      </div>

      <div className="flex gap-2">
        <button
          type="submit"
          disabled={Boolean(rangeError)}
          className="flex-1 rounded-md bg-blue-600 px-4 py-2 text-white transition-colors hover:bg-blue-700 disabled:cursor-not-allowed disabled:bg-gray-400"
        >
          Terapkan
        </button>
        <button
          type="button"
          onClick={onReset}
          className="flex-1 rounded-md bg-gray-200 px-4 py-2 text-gray-700 transition-colors hover:bg-gray-300"
        >
          Atur Ulang
        </button>
      </div>
    </form>
  );
}
