import { useState } from 'react';

/** Foto profil bundar; bila tidak ada atau gagal dimuat, tampil inisial (tanpa layanan luar). */
export default function Avatar({ src, name, className = 'h-12 w-12' }) {
  const [failed, setFailed] = useState(false);
  const initial = (name || '?').trim().charAt(0).toUpperCase();
  if (src && !failed) {
    return (
      <img
        src={src}
        alt={name || ''}
        loading="lazy"
        onError={() => setFailed(true)}
        className={`${className} shrink-0 rounded-full object-cover shadow-sm`}
      />
    );
  }
  return (
    <span
      aria-hidden="true"
      className={`${className} flex shrink-0 items-center justify-center rounded-full bg-brand-600 font-semibold text-white`}
    >
      {initial}
    </span>
  );
}
