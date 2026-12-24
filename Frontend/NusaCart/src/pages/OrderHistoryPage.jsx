import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import useOrderStore from '../stores/orderStore';
import useTrackingStore from '../stores/trackingStore';
import useAuthStore from '../stores/authStore';
import useReviewStore from '../stores/reviewStore';
import useConfirm from '../hooks/useConfirm';
import { assetUrl } from '../config';
import { getErrorMessage } from '../services/api';
import { notify } from '../lib/notify';
import { formatRupiah, formatDate } from '../utils/format';
import { ORDER_STATUS_LABEL, PAYMENT_STATUS_LABEL, REFUND_NOTE, sellerChatPath, statusBadgeClass } from '../utils/orderStatus';
import placeholderImage from '../assets/product-placeholder.svg';
import Modal from '../components/ui/Modal';
import Button from '../components/ui/Button';
import EmptyState from '../components/ui/EmptyState';
import ErrorState from '../components/ui/ErrorState';
import { PageSpinner, Spinner } from '../components/ui/Spinner';

const VERIFYING_NOTE = 'Pembayaran sedang diverifikasi penjual. Hubungi penjual untuk membatalkan pesanan.';

const itemPrice = (item) => item.unitPrice ?? item.price ?? 0;
const itemSubtotal = (item) => item.subtotal ?? itemPrice(item) * item.quantity;

const canPay = (order) => order.orderStatus === 'PENDING_PAYMENT' && order.paymentStatus === 'UNPAID' && Boolean(order.checkoutId);
const canCancel = (order) =>
  (order.orderStatus === 'PENDING_PAYMENT' && order.paymentStatus === 'UNPAID') || order.orderStatus === 'PAID';
const isVerifying = (order) => order.orderStatus === 'PENDING_PAYMENT' && order.paymentStatus === 'WAITING_CONFIRMATION';
const canComplete = (order) => order.orderStatus === 'SHIPPED' || order.orderStatus === 'DELIVERED';
const needsRefund = (order) => order.paymentStatus === 'REFUND_REQUIRED';
// Saat pembeli perlu bicara dengan penjual: pembayaran diverifikasi, dana perlu dikembalikan, atau pesanan batal.
const showsSellerContact = (order) =>
  Boolean(sellerChatPath(order)) && (isVerifying(order) || needsRefund(order) || order.orderStatus === 'CANCELLED');

const LINK_BUTTON = 'inline-flex items-center justify-center gap-2 rounded-lg border border-gray-300 bg-white px-4 py-2 text-sm font-medium text-gray-800 transition-colors hover:bg-gray-50';

function ProductThumb({ item, size = 'h-16 w-16' }) {
  return (
    <img
      loading="lazy"
      src={item.imageUrl ? assetUrl(item.imageUrl) : placeholderImage}
      alt={item.productName}
      className={`${size} flex-shrink-0 rounded-md bg-slate-100 object-cover`}
      onError={(e) => {
        if (!e.currentTarget.src.endsWith(placeholderImage)) e.currentTarget.src = placeholderImage;
      }}
    />
  );
}

/** Timeline pelacakan, terbaru di atas. */
function OrderTracking({ order }) {
  const entries = useTrackingStore((s) => s.trackingData[order.id]);
  const items = useMemo(
    () => [...(entries ?? [])].sort((a, b) => new Date(b.updatedAt) - new Date(a.updatedAt)),
    [entries],
  );
  const loading = useTrackingStore((s) => s.loading);
  const error = useTrackingStore((s) => s.error);

  return (
    <div>
      {(order.courier || order.trackingNumber) && (
        <p className="mb-4 rounded-lg bg-slate-50 p-3 text-sm text-slate-700">
          Kurir: <strong>{order.courier || '-'}</strong> · No. resi: <strong>{order.trackingNumber || '-'}</strong>
        </p>
      )}
      {loading && items.length === 0 ? (
        <div className="flex justify-center py-10 text-sky-600"><Spinner className="h-8 w-8" label="Memuat pelacakan" /></div>
      ) : error && items.length === 0 ? (
        <p role="alert" className="py-8 text-center text-brand-600">{error}</p>
      ) : items.length === 0 ? (
        <p className="py-8 text-center text-slate-500">Belum ada informasi pelacakan untuk pesanan ini.</p>
      ) : (
        <ol className="space-y-5">
          {items.map((item, index) => (
            <li key={item.trackingId ?? index} className="flex gap-4">
              <span className={`mt-1 h-3 w-3 flex-shrink-0 rounded-full ${index === 0 ? 'bg-sky-600' : 'bg-slate-300'}`} aria-hidden="true" />
              <div className="min-w-0">
                <p className={`text-sm font-semibold ${index === 0 ? 'text-slate-900' : 'text-slate-700'}`}>{ORDER_STATUS_LABEL[item.status] ?? item.status}</p>
                {item.description && <p className="mt-1 text-sm text-slate-500">{item.description}</p>}
                <p className="mt-1 text-xs text-slate-400">{formatDate(item.updatedAt, { withTime: true })}</p>
              </div>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}

export default function OrderHistoryPage() {
  const navigate = useNavigate();
  const confirm = useConfirm();
  const userId = useAuthStore((s) => s.user?.userId);
  const { orders, loading, error, fetchOrders, busyOrderId, cancelOrder, completeOrder } = useOrderStore();
  const fetchTrackingByOrder = useTrackingStore((s) => s.fetchTrackingByOrder);
  const { hasUserReviewedProduct, fetchReviewsByProduct } = useReviewStore();

  const [trackingOrder, setTrackingOrder] = useState(null);
  const [reviewOrder, setReviewOrder] = useState(null);

  useEffect(() => {
    if (userId) fetchOrders();
  }, [userId, fetchOrders]);

  useEffect(() => {
    if (!userId) return;
    for (const order of orders) {
      if (order.orderStatus !== 'COMPLETED') continue;
      for (const item of order.items ?? []) if (item.productId) fetchReviewsByProduct(item.productId);
    }
  }, [orders, userId, fetchReviewsByProduct]);

  const sortedOrders = [...orders].sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
  const unreviewedItems = (order) => (order.items ?? []).filter((item) => item.productId && !hasUserReviewedProduct(item.productId, userId));

  const openTracking = (order) => {
    setTrackingOrder(order);
    fetchTrackingByOrder(order.id);
  };

  const handleCancel = async (order) => {
    const ok = await confirm({
      title: 'Batalkan pesanan?',
      message: order.orderStatus === 'PAID'
        ? 'Pesanan yang sudah dibayar akan dibatalkan dan dana Anda akan dikembalikan oleh penjual.'
        : 'Pesanan ini akan dibatalkan dan tidak dapat dibayar lagi.',
      confirmText: 'Ya, Batalkan',
      cancelText: 'Tidak',
      danger: true,
    });
    if (!ok) return;
    try {
      await cancelOrder(order.id);
      notify.success('Pesanan dibatalkan.');
    } catch (err) {
      notify.error(getErrorMessage(err, 'Pesanan belum bisa dibatalkan. Silakan coba lagi.'));
    }
  };

  const handleComplete = async (order) => {
    const ok = await confirm({
      title: 'Pesanan sudah diterima?',
      message: 'Pastikan barang sudah Anda terima dengan baik. Pesanan yang selesai tidak dapat diubah lagi.',
      confirmText: 'Ya, Sudah Diterima',
      cancelText: 'Belum',
    });
    if (!ok) return;
    try {
      await completeOrder(order.id);
      notify.success('Terima kasih! Pesanan selesai.');
    } catch (err) {
      notify.error(getErrorMessage(err, 'Pesanan belum bisa diselesaikan. Silakan coba lagi.'));
    }
  };

  const handleReview = (order) => {
    const pending = unreviewedItems(order);
    if (pending.length === 1) navigate(`/product/${pending[0].productId}`);
    else setReviewOrder({ ...order, items: pending });
  };

  if (loading && orders.length === 0) return <PageSpinner />;
  if (error && orders.length === 0) {
    return (
      <div className="mx-auto max-w-xl p-4 pt-12">
        <ErrorState message={error} onRetry={fetchOrders} />
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-slate-50">
      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 sm:py-12 lg:px-8">
        <nav aria-label="Navigasi halaman" className="mb-6 flex items-center space-x-2 text-sm text-slate-500">
          <button onClick={() => navigate('/')} className="hover:text-brand-600">Beranda</button>
          <span>|</span>
          <button onClick={() => navigate('/profile')} className="hover:text-brand-600">Profil</button>
          <span>|</span>
          <span className="font-medium text-slate-700">Riwayat Pesanan</span>
        </nav>

        <div className="mb-8">
          <h1 className="text-3xl font-extrabold tracking-tight text-slate-900 sm:text-4xl">Riwayat Pesanan Anda</h1>
          <p className="mt-3 text-slate-600 sm:text-lg">Lihat detail, lacak pengiriman, dan berikan ulasan untuk semua pesanan Anda di sini.</p>
        </div>

        {sortedOrders.length === 0 ? (
          <EmptyState
            className="rounded-xl border border-slate-200 bg-white shadow-md"
            title="Anda Belum Memiliki Pesanan"
            description="Semua pesanan yang Anda buat akan muncul di halaman ini. Mari mulai berbelanja!"
            action={<Button size="lg" onClick={() => navigate('/products')}>Mulai Belanja</Button>}
          />
        ) : (
          <div className="space-y-6">
            {error && <p role="alert" className="rounded-lg bg-brand-50 p-3 text-sm text-brand-700">{error}</p>}
            {sortedOrders.map((order) => {
              const busy = busyOrderId === order.id;
              const pendingReviews = order.orderStatus === 'COMPLETED' ? unreviewedItems(order) : [];
              return (
                <article key={order.id} aria-label={`Pesanan #${order.id}`} className="overflow-hidden rounded-xl border border-slate-200/80 bg-white shadow-lg">
                  <header className="border-b border-slate-200 bg-slate-50/70 p-4 sm:p-6">
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                      <div>
                        <h2 className="text-lg font-bold text-slate-900">Pesanan #{order.id}</h2>
                        {order.storeName && <p className="text-sm text-slate-600">Toko: {order.storeName}</p>}
                        <p className="text-sm text-slate-500">Dipesan pada {formatDate(order.createdAt, { withTime: true })}</p>
                      </div>
                      <div className="flex flex-wrap items-center gap-2">
                        <span className={statusBadgeClass(order.orderStatus)}>{ORDER_STATUS_LABEL[order.orderStatus] ?? order.orderStatus}</span>
                        <span className={statusBadgeClass(order.paymentStatus)}>Pembayaran: {PAYMENT_STATUS_LABEL[order.paymentStatus] ?? order.paymentStatus}</span>
                      </div>
                    </div>
                  </header>

                  <ul className="space-y-4 p-4 sm:p-6">
                    {(order.items ?? []).map((item, index) => (
                      <li key={`${item.productId ?? 'x'}-${index}`} className="flex items-start gap-4">
                        <ProductThumb item={item} />
                        <div className="min-w-0 flex-1">
                          <p className="font-semibold text-slate-800">{item.productName}</p>
                          <p className="mt-1 text-sm text-slate-600">{item.quantity} × {formatRupiah(itemPrice(item))}</p>
                        </div>
                        <div className="flex-shrink-0 text-right">
                          <p className="font-semibold text-slate-800">{formatRupiah(itemSubtotal(item))}</p>
                          {order.orderStatus === 'COMPLETED' && item.productId && hasUserReviewedProduct(item.productId, userId) && (
                            <span className="mt-1 inline-flex rounded-full bg-emerald-100 px-2 py-0.5 text-xs font-medium text-emerald-800">Sudah diulas</span>
                          )}
                        </div>
                      </li>
                    ))}
                  </ul>

                  <div className="border-t border-slate-200 bg-slate-50/70 p-4 sm:p-6">
                    <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
                      <div className="space-y-2 text-sm text-slate-600">
                        {order.address && <p><span className="font-semibold text-slate-700">Alamat:</span> {order.address}</p>}
                        {order.paymentMethod?.name && <p><span className="font-semibold text-slate-700">Pembayaran:</span> {order.paymentMethod.name}</p>}
                        {(order.courier || order.trackingNumber) && (
                          <p><span className="font-semibold text-slate-700">Pengiriman:</span> {order.courier || '-'} · Resi {order.trackingNumber || '-'}</p>
                        )}
                        {order.discount && (
                          <p className="rounded-lg border border-emerald-200 bg-emerald-50 p-2 text-emerald-800">
                            <span className="font-bold">Promo:</span> {order.discount.promoCode} (-{order.discount.discountPercentage}%)
                          </p>
                        )}
                        {order.orderStatus === 'PENDING_PAYMENT' && order.paymentStatus === 'UNPAID' && order.paymentDeadline && (
                          <p className="text-amber-700">Bayar sebelum {formatDate(order.paymentDeadline, { withTime: true })}</p>
                        )}
                        {order.orderStatus === 'CANCELLED' && order.cancelReason && (
                          <p><span className="font-semibold text-slate-700">Alasan pembatalan:</span> {order.cancelReason}</p>
                        )}
                        {isVerifying(order) && <p className="text-orange-700">{VERIFYING_NOTE}</p>}
                        {needsRefund(order) && <p className="font-medium text-brand-700">{REFUND_NOTE}</p>}
                      </div>
                      <div className="md:text-right">
                        {order.discountAmount > 0 && <p className="text-sm text-emerald-700">Diskon -{formatRupiah(order.discountAmount)}</p>}
                        <p className="text-slate-600">Total Pesanan</p>
                        <p className="text-2xl font-bold text-brand-600">{formatRupiah(order.total)}</p>
                      </div>
                    </div>

                    <div className="mt-6 flex flex-col gap-3 border-t border-slate-200 pt-6 sm:flex-row sm:flex-wrap sm:justify-end">
                      {canPay(order) && <Button onClick={() => navigate(`/payment/${encodeURIComponent(order.checkoutId)}`)}>Bayar</Button>}
                      {isVerifying(order) && order.checkoutId && (
                        <Link to={`/payment/${encodeURIComponent(order.checkoutId)}`} className={LINK_BUTTON}>Lihat Pembayaran</Link>
                      )}
                      {showsSellerContact(order) && <Link to={sellerChatPath(order)} className={LINK_BUTTON}>Hubungi Penjual</Link>}
                      {canComplete(order) && <Button variant="primary" loading={busy} onClick={() => handleComplete(order)}>Pesanan Diterima</Button>}
                      {pendingReviews.length > 0 && <Button variant="secondary" onClick={() => handleReview(order)}>Beri Ulasan ({pendingReviews.length})</Button>}
                      {canCancel(order) && <Button variant="danger" loading={busy} onClick={() => handleCancel(order)}>Batalkan</Button>}
                      <Button variant="secondary" onClick={() => openTracking(order)}>Lacak Pesanan</Button>
                    </div>
                  </div>
                </article>
              );
            })}
          </div>
        )}
      </div>

      <Modal open={Boolean(trackingOrder)} onClose={() => setTrackingOrder(null)} title={trackingOrder ? `Lacak Pesanan #${trackingOrder.id}` : ''} size="lg">
        {trackingOrder && <OrderTracking order={trackingOrder} />}
      </Modal>

      <Modal open={Boolean(reviewOrder)} onClose={() => setReviewOrder(null)} title="Pilih Produk untuk Diulas">
        {reviewOrder && (
          <>
            <p className="mb-4 text-slate-600">Pilih salah satu produk dari pesanan ini untuk diberi ulasan.</p>
            <ul className="space-y-3">
              {reviewOrder.items.map((item, index) => (
                <li key={`${item.productId}-${index}`}>
                  <button
                    onClick={() => {
                      setReviewOrder(null);
                      navigate(`/product/${item.productId}`);
                    }}
                    className="flex w-full items-center gap-4 rounded-lg border border-slate-200 p-4 text-left transition-colors hover:border-emerald-500 hover:bg-emerald-50"
                  >
                    <ProductThumb item={item} size="h-12 w-12" />
                    <span className="min-w-0 flex-1">
                      <span className="block font-semibold text-slate-800">{item.productName}</span>
                      <span className="block text-sm text-slate-500">{item.quantity} × {formatRupiah(itemPrice(item))}</span>
                    </span>
                  </button>
                </li>
              ))}
            </ul>
          </>
        )}
      </Modal>
    </div>
  );
}
