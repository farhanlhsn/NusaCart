/** Banner di tengah atas untuk halaman autentikasi (animasi `animate-toast-in` ada di index.css). */
export default function AuthBanner({ error, info, onDismiss }) {
  const message = error || info;
  if (!message) return null;
  const isError = Boolean(error);
  return (
    <div className="fixed left-1/2 top-4 z-50 w-full max-w-md -translate-x-1/2 px-4">
      <div
        role={isError ? 'alert' : 'status'}
        className={`${isError ? 'bg-brand-600' : 'bg-green-600'} animate-toast-in flex items-center justify-between gap-4 rounded-lg px-6 py-4 font-medium text-white shadow-lg`}
      >
        <span>{message}</span>
        {onDismiss && (
          <button type="button" onClick={onDismiss} aria-label="Tutup pesan" className="text-xl leading-none text-white/80 hover:text-white">
            &times;
          </button>
        )}
      </div>
    </div>
  );
}
