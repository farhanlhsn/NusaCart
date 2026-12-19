/** Indikator memuat. `label` dibacakan pembaca layar. */
export function Spinner({ className = 'h-5 w-5', label = 'Memuat' }) {
  return (
    <span role="status" className="inline-flex items-center">
      <svg className={`animate-spin text-current ${className}`} viewBox="0 0 24 24" fill="none" aria-hidden="true">
        <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
        <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z" />
      </svg>
      <span className="sr-only">{label}</span>
    </span>
  );
}

/** Spinner untuk fallback halaman yang sedang dimuat (code-splitting). */
export function PageSpinner() {
  return (
    <div className="flex min-h-[50vh] items-center justify-center text-brand-600">
      <Spinner className="h-10 w-10" label="Memuat halaman" />
    </div>
  );
}

export default Spinner;
