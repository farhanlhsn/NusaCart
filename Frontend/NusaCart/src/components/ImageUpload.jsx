import { useEffect, useRef, useState } from 'react';
import { getErrorMessage, imageAPI, unwrap } from '../services/api';
import { assetUrl } from '../config';

const MAX_BYTES = 5 * 1024 * 1024;
const ACCEPT = 'image/jpeg,image/png,image/webp,image/gif';
const MESSAGE_MS = 3000;

const SIZES = {
  small: { box: 'w-8 h-8', text: 'text-xs' },
  medium: { box: 'w-12 h-12', text: 'text-sm' },
  large: { box: 'w-24 h-24', text: 'text-base' },
};

// Badge berlatar putih agar terbaca di atas latar apa pun (mis. kartu merah di Edit Profil).
const MESSAGE_CLASS = {
  error: 'text-brand-700',
  success: 'text-green-800',
  loading: 'text-gray-800',
};

function upload(imageType, file) {
  if (imageType === 'store') return imageAPI.uploadStore(file);
  if (imageType === 'product') return imageAPI.uploadProduct(file);
  return imageAPI.uploadProfile(file);
}

/**
 * Tombol unggah satu foto (profil, toko, atau produk). Hanya mengunggah file baru dan mengembalikan URL-nya lewat
 * `onImageUpdate(url, respons)`; foto lama dihapus server setelah entitasnya disimpan (tidak ada `oldImageUrl`).
 * Unggahan profil langsung tersimpan ke profil; foto toko baru tersimpan saat form toko disimpan.
 */
const ImageUpload = ({
  currentImageUrl,
  onImageUpdate,
  imageType = 'profile', // 'profile' | 'product' | 'store'
  className = '',
  size = 'medium',
  showLabel = true,
  label = 'Ganti Foto',
  labelClassName = 'text-gray-700',
}) => {
  const [isLoading, setIsLoading] = useState(false);
  const [message, setMessage] = useState(null); // { type, text }
  const fileInputRef = useRef(null);
  const timerRef = useRef(null);

  useEffect(() => () => clearTimeout(timerRef.current), []);

  const show = (type, text, autoHide = true) => {
    clearTimeout(timerRef.current);
    setMessage({ type, text });
    if (autoHide) timerRef.current = setTimeout(() => setMessage(null), MESSAGE_MS);
  };

  const handleFileChange = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    if (!file.type.startsWith('image/')) {
      show('error', 'File harus berupa gambar JPG, PNG, WEBP, atau GIF.');
      return;
    }
    if (file.size > MAX_BYTES) {
      show('error', 'Ukuran file maksimal 5MB.');
      return;
    }

    setIsLoading(true);
    show('loading', 'Mengunggah foto...', false);
    try {
      const body = unwrap(await upload(imageType, file));
      if (!body?.imageUrl) throw new Error('Respons unggah tidak memuat URL gambar.');
      show('success', 'Foto berhasil diunggah.');
      onImageUpdate?.(body.imageUrl, body);
    } catch (error) {
      show('error', getErrorMessage(error, 'Foto belum bisa diunggah. Silakan coba lagi.'));
    } finally {
      setIsLoading(false);
    }
  };

  const currentSize = SIZES[size] ?? SIZES.medium;
  const isRowReverse = className.includes('flex-row-reverse');
  const hasGap = className.includes('gap-');
  const containerClass = isRowReverse ? 'flex flex-row-reverse items-center' : 'flex flex-col items-center';
  const labelMargin = hasGap ? '' : isRowReverse ? 'mr-4' : 'mb-2';
  const cleanClassName = className.replace('flex-row-reverse', '').trim();

  return (
    <div className={`${containerClass} ${cleanClassName}`}>
      {showLabel && (
        <span aria-hidden="true" className={`${labelClassName} ${labelMargin} ${currentSize.text}`}>{label}</span>
      )}

      <button
        type="button"
        onClick={() => fileInputRef.current?.click()}
        disabled={isLoading}
        aria-label={label}
        className={`${currentSize.box} relative flex items-center justify-center overflow-hidden rounded-full border-2 border-gray-300 bg-white transition-colors hover:border-gray-400 disabled:cursor-not-allowed disabled:opacity-50`}
      >
        {currentImageUrl ? (
          <img src={assetUrl(currentImageUrl)} alt="" className="h-full w-full object-cover" />
        ) : (
          <span aria-hidden="true" className="text-xl text-gray-500">+</span>
        )}
        {isLoading && (
          <span className="absolute inset-0 flex items-center justify-center rounded-full bg-black/50">
            <span className="h-6 w-6 animate-spin rounded-full border-b-2 border-white" />
          </span>
        )}
      </button>

      <input
        type="file"
        ref={fileInputRef}
        onChange={handleFileChange}
        className="hidden"
        accept={ACCEPT}
        disabled={isLoading}
        tabIndex={-1}
        aria-hidden="true"
      />

      {message && (
        <p
          role={message.type === 'error' ? 'alert' : 'status'}
          className={`mt-2 max-w-xs rounded bg-white/90 px-2 py-1 text-center text-xs ${MESSAGE_CLASS[message.type]}`}
        >
          {message.text}
        </p>
      )}
    </div>
  );
};

export default ImageUpload;
