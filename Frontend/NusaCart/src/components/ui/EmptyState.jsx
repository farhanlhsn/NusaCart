/** Tampilan saat data kosong: ikon opsional, judul, deskripsi, dan aksi (mis. tombol/tautan). */
export default function EmptyState({ icon, title, description, action, className = '' }) {
  return (
    <div className={`flex flex-col items-center justify-center px-4 py-12 text-center ${className}`}>
      {icon && <div className="mb-4 text-gray-400" aria-hidden="true">{icon}</div>}
      <h2 className="text-lg font-semibold text-gray-900">{title}</h2>
      {description && <p className="mt-2 max-w-md text-sm text-gray-600">{description}</p>}
      {action && <div className="mt-6">{action}</div>}
    </div>
  );
}
