import { pageNumbers } from '../../utils/catalog';

/**
 * Paginasi ringkas dan responsif. `page` 0-based seperti backend. Di layar kecil hanya tombol
 * sebelumnya/berikutnya dan penanda "Halaman x dari y".
 */
export default function Pagination({ page, totalPages, onPageChange, className = '' }) {
  if (!totalPages || totalPages <= 1) return null;
  const current = page + 1;
  const go = (p) => {
    if (p >= 1 && p <= totalPages && p !== current) onPageChange(p - 1);
  };
  const base = 'rounded-md border px-3 py-2 text-sm transition-colors';
  return (
    <nav aria-label="Paginasi" className={`flex flex-wrap items-center justify-center gap-1 ${className}`}>
      <button
        type="button"
        onClick={() => go(current - 1)}
        disabled={current === 1}
        className={`${base} border-gray-300 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50`}
      >
        Sebelumnya
      </button>
      <span className="px-3 py-2 text-sm text-gray-600 sm:hidden">
        Halaman {current} dari {totalPages}
      </span>
      <div className="hidden items-center gap-1 sm:flex">
        {pageNumbers(current, totalPages).map((p, i) =>
          p === '...' ? (
            <span key={`gap-${i}`} className="px-2 text-gray-400" aria-hidden="true">
              …
            </span>
          ) : (
            <button
              key={p}
              type="button"
              onClick={() => go(p)}
              aria-label={`Halaman ${p}`}
              aria-current={p === current ? 'page' : undefined}
              className={`${base} ${
                p === current ? 'border-brand-600 bg-brand-600 text-white' : 'border-gray-300 hover:bg-gray-50'
              }`}
            >
              {p}
            </button>
          ),
        )}
      </div>
      <button
        type="button"
        onClick={() => go(current + 1)}
        disabled={current === totalPages}
        className={`${base} border-gray-300 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50`}
      >
        Berikutnya
      </button>
    </nav>
  );
}
