import { useEffect, useMemo, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import useReviewStore from '../stores/reviewStore';
import useAuthStore from '../stores/authStore';
import { useConfirm } from '../hooks/useConfirm';
import { orderAPI, getErrorMessage, unwrap } from '../services/api';
import { notify } from '../lib/notify';
import { formatDate, formatRating } from '../utils/format';
import { loginRedirect } from '../utils/catalog';
import StarRating from './StarRating';
import ReviewForm from './ReviewForm';
import Button from './ui/Button';

const NO_REVIEWS = [];

const ratingText = (rating) => {
  if (rating >= 4.5) return 'Sangat Baik';
  if (rating >= 4) return 'Baik';
  if (rating >= 3) return 'Cukup';
  if (rating >= 2) return 'Kurang';
  return 'Buruk';
};

/** Ulasan produk. Form hanya untuk pembeli dengan pesanan COMPLETED berisi produk ini. */
const ReviewSection = ({ productId }) => {
  const { pathname, search } = useLocation();
  const confirm = useConfirm();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const loaded = useReviewStore((s) => s.productReviews[String(productId)]);
  const reviews = loaded ?? NO_REVIEWS;
  const loading = useReviewStore((s) => s.pendingRequests.has(String(productId)));
  const loadError = useReviewStore((s) => s.error);
  const { fetchReviewsByProduct, deleteReview } = useReviewStore.getState();

  const [showForm, setShowForm] = useState(false);
  const [deleting, setDeleting] = useState(false);
  // null = belum diperiksa / tidak bisa diperiksa, true/false = hasil pemeriksaan pesanan
  const [eligible, setEligible] = useState(null);

  // Muat ulang saat status login berubah: `isMine` hanya terisi untuk pengguna yang login.
  useEffect(() => {
    fetchReviewsByProduct(productId, { force: true });
  }, [productId, isAuthenticated, fetchReviewsByProduct]);

  useEffect(() => {
    setShowForm(false);
    setEligible(null);
    if (!isAuthenticated) return undefined;
    let cancelled = false;
    orderAPI
      .getAll()
      .then((response) => {
        if (cancelled) return;
        const orders = unwrap(response);
        setEligible(
          Array.isArray(orders) &&
            orders.some(
              (order) =>
                order.orderStatus === 'COMPLETED' && order.items?.some((item) => item.productId === productId),
            ),
        );
      })
      .catch(() => {
        if (!cancelled) setEligible(null);
      });
    return () => {
      cancelled = true;
    };
  }, [productId, isAuthenticated]);

  const myReview = reviews.find((review) => review.isMine) || null;
  const average = useMemo(
    () => (reviews.length ? reviews.reduce((sum, r) => sum + r.rating, 0) / reviews.length : 0),
    [reviews],
  );
  const distribution = useMemo(() => {
    const counts = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    reviews.forEach((r) => {
      if (counts[r.rating] !== undefined) counts[r.rating] += 1;
    });
    return counts;
  }, [reviews]);

  const handleDelete = async (review) => {
    const ok = await confirm({
      title: 'Hapus ulasan?',
      message: 'Ulasan Anda akan dihapus dan tidak dapat dikembalikan.',
      confirmText: 'Hapus',
      danger: true,
    });
    if (!ok) return;
    setDeleting(true);
    try {
      await deleteReview(review.reviewId, productId);
      notify.success('Ulasan dihapus.');
    } catch (error) {
      notify.error(getErrorMessage(error, 'Ulasan belum bisa dihapus. Silakan coba lagi.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <section className="mt-12 border-t pt-8" aria-labelledby="judul-ulasan">
      <div className="mb-6 flex flex-wrap items-center gap-4">
        <h2 id="judul-ulasan" className="text-2xl font-bold text-gray-900">
          Ulasan Pembeli
        </h2>
        {reviews.length > 0 && (
          <div className="flex items-center gap-2">
            <StarRating rating={average} />
            <span className="text-lg font-medium text-gray-900">{formatRating(average)}</span>
            <span className="text-sm text-gray-600">({reviews.length} ulasan)</span>
          </div>
        )}
      </div>

      {loading && loaded === undefined ? (
        <div className="flex items-center justify-center py-8" role="status">
          <div className="h-8 w-8 animate-spin rounded-full border-b-2 border-blue-600" />
          <span className="ml-2 text-gray-600">Memuat ulasan...</span>
        </div>
      ) : loaded === undefined ? (
        <div role="alert" className="rounded-lg bg-white p-6 text-center shadow-sm">
          <p className="mb-4 text-gray-600">{loadError || 'Ulasan belum bisa dimuat.'}</p>
          <Button variant="secondary" onClick={() => fetchReviewsByProduct(productId, { force: true })}>
            Coba lagi
          </Button>
        </div>
      ) : (
        <div className="space-y-6">
          {reviews.length > 0 && (
            <div className="rounded-lg bg-gray-50 p-6">
              <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
                <div className="text-center">
                  <div className="mb-2 text-5xl font-bold text-gray-900">{formatRating(average)}</div>
                  <div className="mb-2 flex justify-center">
                    <StarRating rating={average} size="lg" />
                  </div>
                  <p className="font-medium text-gray-600">{ratingText(average)}</p>
                  <p className="text-sm text-gray-500">Berdasarkan {reviews.length} ulasan</p>
                </div>
                <div className="space-y-2">
                  <h3 className="mb-3 font-medium text-gray-900">Sebaran Rating</h3>
                  {[5, 4, 3, 2, 1].map((rating) => (
                    <div key={rating} className="flex items-center gap-3">
                      <span className="w-8 text-sm text-gray-600">{rating}★</span>
                      <div className="h-2 flex-1 rounded-full bg-gray-200">
                        <div
                          className="h-2 rounded-full bg-yellow-400"
                          style={{ width: `${(distribution[rating] / reviews.length) * 100}%` }}
                        />
                      </div>
                      <span className="w-8 text-sm text-gray-600">{distribution[rating]}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          )}

          <div className="border-t pt-6">
            {!isAuthenticated ? (
              <p className="text-gray-600">
                <Link to={loginRedirect(pathname, search)} className="text-blue-600 hover:text-blue-700">
                  Masuk
                </Link>{' '}
                untuk menulis ulasan.
              </p>
            ) : myReview ? (
              showForm ? (
                <ReviewForm
                  productId={productId}
                  initialReview={myReview}
                  onSuccess={() => setShowForm(false)}
                  onCancel={() => setShowForm(false)}
                />
              ) : (
                <p className="text-gray-600">Anda sudah mengulas produk ini.</p>
              )
            ) : eligible === false ? (
              <p className="text-gray-600">
                Anda hanya dapat mengulas produk yang pesanannya sudah selesai.
              </p>
            ) : eligible === null ? (
              <p className="text-gray-600">Riwayat pesanan Anda belum bisa diperiksa untuk menulis ulasan.</p>
            ) : showForm ? (
              <ReviewForm productId={productId} onSuccess={() => setShowForm(false)} onCancel={() => setShowForm(false)} />
            ) : (
              <Button size="lg" onClick={() => setShowForm(true)}>
                Tulis Ulasan
              </Button>
            )}
          </div>

          <div className="border-t pt-6">
            {reviews.length === 0 ? (
              <p className="py-8 text-center text-gray-600">Belum ada ulasan. Jadilah yang pertama mengulas produk ini!</p>
            ) : (
              <ul className="space-y-6">
                {reviews.map((review) => (
                  <li key={review.reviewId} className="border-b pb-6 last:border-b-0">
                    <div className="flex items-start gap-4">
                      <div
                        className="flex h-10 w-10 flex-shrink-0 items-center justify-center rounded-full bg-blue-600 font-medium text-white"
                        aria-hidden="true"
                      >
                        {(review.userName || 'P').charAt(0).toUpperCase()}
                      </div>
                      <div className="min-w-0 flex-1">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div className="flex flex-wrap items-center gap-x-3">
                            <span className="font-medium text-gray-900">{review.userName || 'Pembeli'}</span>
                            <StarRating rating={review.rating} />
                            <span className="text-sm text-gray-600">{formatDate(review.createdAt)}</span>
                          </div>
                          {review.isMine && (
                            <div className="flex items-center gap-3 text-sm">
                              <button
                                type="button"
                                onClick={() => setShowForm(true)}
                                className="text-blue-600 hover:text-blue-700"
                              >
                                Ubah
                              </button>
                              <button
                                type="button"
                                disabled={deleting}
                                onClick={() => handleDelete(review)}
                                className="text-brand-600 hover:text-brand-700 disabled:opacity-50"
                              >
                                Hapus
                              </button>
                            </div>
                          )}
                        </div>
                        <p className="mt-1 whitespace-pre-line break-words leading-relaxed text-gray-700">
                          {review.comment}
                        </p>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
    </section>
  );
};

export default ReviewSection;
