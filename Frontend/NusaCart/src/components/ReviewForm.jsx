import { useState } from 'react';
import StarRating from './StarRating';
import Button from './ui/Button';
import useReviewStore from '../stores/reviewStore';
import { notify } from '../lib/notify';

const MAX_LENGTH = 1000;

/**
 * Form tulis/ubah ulasan. Pesan galat backend (mis. 409 sudah mengulas, 422 pesanan belum selesai)
 * ditampilkan apa adanya di dalam form.
 */
const ReviewForm = ({ productId, initialReview = null, onSuccess = null, onCancel = null, className = '' }) => {
  const [rating, setRating] = useState(initialReview?.rating || 5);
  const [comment, setComment] = useState(initialReview?.comment || '');
  const [formError, setFormError] = useState('');
  const submitting = useReviewStore((s) => s.submitting);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const trimmed = comment.trim();
    if (!trimmed) {
      setFormError('Komentar wajib diisi.');
      return;
    }
    setFormError('');
    const { createReview, updateReview } = useReviewStore.getState();
    try {
      if (initialReview) {
        await updateReview(initialReview.reviewId, { productId, rating, comment: trimmed });
        notify.success('Ulasan diperbarui.');
      } else {
        await createReview({ productId, rating, comment: trimmed });
        notify.success('Ulasan terkirim. Terima kasih!');
      }
      onSuccess?.({ action: initialReview ? 'updated' : 'created' });
    } catch {
      // Pesan galat sudah disimpan store (`error`) dan dibaca di bawah.
      setFormError(useReviewStore.getState().error || 'Ulasan belum bisa disimpan. Silakan coba lagi.');
    }
  };

  return (
    <form
      onSubmit={handleSubmit}
      className={`space-y-4 rounded-lg border border-gray-200 bg-white p-6 ${className}`}
      aria-label={initialReview ? 'Ubah ulasan' : 'Tulis ulasan'}
    >
      <h3 className="text-lg font-semibold text-gray-900">{initialReview ? 'Ubah Ulasan Anda' : 'Tulis Ulasan'}</h3>

      <div>
        <p className="mb-2 block text-sm font-medium text-gray-700">
          Rating
        </p>
        <StarRating rating={rating} interactive onRatingChange={setRating} size="lg" label="Rating produk" />
      </div>

      <div>
        <label htmlFor="isi-ulasan" className="mb-2 block text-sm font-medium text-gray-700">
          Ulasan Anda
        </label>
        <textarea
          id="isi-ulasan"
          value={comment}
          onChange={(e) => setComment(e.target.value)}
          rows={4}
          maxLength={MAX_LENGTH}
          className="w-full resize-y rounded-lg border border-gray-300 px-3 py-2 focus:border-transparent focus:outline-none focus:ring-2 focus:ring-blue-500"
          placeholder="Ceritakan pengalaman Anda dengan produk ini."
        />
        <p className="mt-1 text-xs text-gray-500">
          {comment.length}/{MAX_LENGTH} karakter
        </p>
      </div>

      {formError && (
        <p role="alert" className="rounded-lg border border-brand-200 bg-brand-50 p-3 text-sm text-brand-600">
          {formError}
        </p>
      )}

      <div className="flex gap-3 pt-2">
        <Button type="submit" loading={submitting} disabled={!comment.trim()}>
          {initialReview ? 'Simpan Perubahan' : 'Kirim Ulasan'}
        </Button>
        <Button type="button" variant="secondary" onClick={onCancel ?? undefined}>
          Batal
        </Button>
      </div>
    </form>
  );
};

export default ReviewForm;
