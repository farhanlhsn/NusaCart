/** Pesan galat ramah dengan tombol "Coba lagi". */
export default function ErrorState({ title = 'Terjadi Kesalahan', message, onRetry, className = '' }) {
  return (
    <div role="alert" className={`rounded-lg bg-white p-8 text-center shadow-md ${className}`}>
      <h3 className="mb-2 text-xl font-semibold text-gray-900">{title}</h3>
      {message && <p className="mb-6 text-gray-600">{message}</p>}
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="rounded-lg bg-brand-600 px-6 py-2 text-white transition-colors hover:bg-brand-700"
        >
          Coba lagi
        </button>
      )}
    </div>
  );
}
