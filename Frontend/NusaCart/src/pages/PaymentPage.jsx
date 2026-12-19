import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { orderAPI, unwrap, getErrorMessage } from '../services/api';
import { notify } from '../lib/notify';
import { formatRupiah, formatDate } from '../utils/format';
import { ORDER_STATUS_LABEL, PAYMENT_STATUS_LABEL, REFUND_NOTE, sellerChatPath, statusBadgeClass } from '../utils/orderStatus';
import useConfirm from '../hooks/useConfirm';
import Button from '../components/ui/Button';
import ErrorState from '../components/ui/ErrorState';
import { PageSpinner } from '../components/ui/Spinner';

const CARD = 'rounded-2xl border border-gray-100 bg-white p-4 shadow-md sm:p-6';

const pad = (n) => String(n).padStart(2, '0');

/** Sisa waktu "HH:MM:SS" dari milidetik. */
function formatCountdown(ms) {
  const total = Math.max(0, Math.floor(ms / 1000));
  return `${pad(Math.floor(total / 3600))}:${pad(Math.floor((total % 3600) / 60))}:${pad(total % 60)}`;
}

// LocalDateTime server tanpa zona dibaca sebagai WIB (+07:00), sama seperti formatDate.
const deadlineMs = (value) => {
  if (!value) return null;
  const text = String(value);
  const time = Date.parse(/[zZ]|[+-]\d{2}:?\d{2}$/.test(text) ? text : `${text}+07:00`);
  return Number.isNaN(time) ? null : time;
};

export default function PaymentPage() {
  const { checkoutId } = useParams();
  const navigate = useNavigate();
  const confirm = useConfirm();
  const [checkout, setCheckout] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [marking, setMarking] = useState(false);
  const [now, setNow] = useState(() => Date.now());
  const expiryRefetched = useRef(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setCheckout(unwrap(await orderAPI.getCheckout(checkoutId)));
    } catch (err) {
      setError(getErrorMessage(err, 'Informasi pembayaran belum bisa dimuat. Silakan coba lagi.'));
    } finally {
      setLoading(false);
    }
  }, [checkoutId]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);

  const orders = checkout?.orders ?? [];
  const activeOrders = orders.filter((o) => o.orderStatus !== 'CANCELLED');
  const awaitingPayment = activeOrders.filter((o) => o.orderStatus === 'PENDING_PAYMENT' && o.paymentStatus === 'UNPAID');
  const awaitingConfirmation = activeOrders.filter((o) => o.paymentStatus === 'WAITING_CONFIRMATION');
  const deadline = deadlineMs(checkout?.paymentDeadline);
  const remaining = deadline === null ? null : deadline - now;
  const expired = awaitingPayment.length > 0 && remaining !== null && remaining <= 0;

  // Saat tenggat lewat, muat ulang sekali agar status pembatalan dari server tampil.
  useEffect(() => {
    if (expired && !expiryRefetched.current) {
      expiryRefetched.current = true;
      load();
    }
  }, [expired, load]);

  const handleMarkPaid = async () => {
    if (marking) return;
    const instructions = checkout?.paymentInstructions;
    const ok = await confirm({
      title: 'Sudah mentransfer?',
      message: `Pastikan Anda sudah mentransfer ${formatRupiah(instructions?.amount ?? checkout?.grandTotal)} ke ${
        instructions?.bankName ?? 'rekening tujuan'}; setelah ditandai, pembatalan hanya lewat penjual.`,
      confirmText: 'Ya, Sudah Transfer',
      cancelText: 'Belum',
    });
    if (!ok) return;
    setMarking(true);
    try {
      setCheckout(unwrap(await orderAPI.markCheckoutPaid(checkoutId)));
      notify.success('Terima kasih. Pembayaran Anda menunggu konfirmasi seller.');
    } catch (err) {
      notify.error(getErrorMessage(err, 'Pembayaran belum bisa ditandai. Silakan coba lagi.'));
      // Status di server mungkin sudah berubah (mis. tenggat lewat atau dibatalkan): tampilkan yang terbaru.
      load();
    } finally {
      setMarking(false);
    }
  };

  if (loading && !checkout) return <PageSpinner />;
  if (error && !checkout) {
    return (
      <div className="mx-auto max-w-xl p-4">
        <ErrorState message={error} onRetry={load} />
      </div>
    );
  }
  if (!checkout) return null;

  const instructions = checkout.paymentInstructions;
  const allCancelled = orders.length > 0 && activeOrders.length === 0;
  const canMarkPaid = awaitingPayment.length > 0 && !expired;
  // Setelah ditandai, rekening dan jumlah tetap terlihat (hanya baca) sampai penjual mengonfirmasi.
  const showInstructions = Boolean(instructions) && (canMarkPaid || awaitingConfirmation.length > 0);
  const refundOrders = orders.filter((o) => o.paymentStatus === 'REFUND_REQUIRED');

  let banner;
  if (allCancelled || expired) {
    banner = {
      tone: 'bg-gray-100 text-gray-800',
      title: allCancelled ? 'Pesanan dibatalkan' : 'Batas waktu pembayaran telah habis',
      text: refundOrders.length > 0
        ? REFUND_NOTE
        : 'Pesanan ini tidak dapat dibayar lagi. Anda bisa berbelanja kembali kapan saja.',
      contacts: refundOrders.filter((o) => sellerChatPath(o)),
    };
  } else if (awaitingPayment.length === 0 && awaitingConfirmation.length > 0) {
    banner = {
      tone: 'bg-orange-50 text-orange-800',
      title: 'Menunggu konfirmasi seller',
      text: 'Seller sedang memeriksa pembayaran Anda. Status pesanan akan diperbarui setelah dikonfirmasi.',
    };
  } else if (awaitingPayment.length === 0) {
    banner = { tone: 'bg-green-50 text-green-800', title: 'Pembayaran terkonfirmasi', text: 'Terima kasih, pesanan Anda sedang diproses.' };
  }

  return (
    <div className="min-h-screen bg-gray-50 p-4">
      <div className="mx-auto max-w-3xl space-y-6">
        <h1 className="text-2xl font-bold text-gray-900 sm:text-3xl">Pembayaran</h1>

        {banner && (
          <div role="status" className={`rounded-xl p-4 ${banner.tone}`}>
            <p className="font-semibold">{banner.title}</p>
            <p className="text-sm">{banner.text}</p>
            {banner.contacts?.length > 0 && (
              <div className="mt-3 flex flex-wrap gap-2">
                {banner.contacts.map((order) => (
                  <Link key={order.id} to={sellerChatPath(order)}
                    className="inline-flex items-center rounded-lg border border-gray-300 bg-white px-3 py-1.5 text-sm font-medium text-gray-800 hover:bg-gray-50">
                    Hubungi Penjual{banner.contacts.length > 1 && order.storeName ? ` ${order.storeName}` : ''}
                  </Link>
                ))}
              </div>
            )}
          </div>
        )}

        {showInstructions && (
          <section className={CARD} aria-labelledby="pay-instructions">
            <h2 id="pay-instructions" className="mb-4 text-xl font-bold text-gray-800">Instruksi Transfer</h2>
            {!canMarkPaid && (
              <p className="mb-4 rounded-lg bg-orange-50 p-3 text-sm text-orange-800">
                Pembayaran sudah ditandai. Simpan bukti transfer; penjual akan mencocokkannya dengan data di bawah ini.
              </p>
            )}
            <dl className="space-y-3">
              <div className="flex justify-between gap-4"><dt className="text-gray-600">Metode</dt><dd className="font-medium">{checkout.paymentMethod?.name ?? 'Transfer Bank'}</dd></div>
              <div className="flex justify-between gap-4"><dt className="text-gray-600">Bank</dt><dd className="font-medium">{instructions.bankName}</dd></div>
              <div className="flex justify-between gap-4"><dt className="text-gray-600">Nomor Rekening</dt><dd className="font-mono text-lg font-semibold">{instructions.accountNumber}</dd></div>
              <div className="flex justify-between gap-4"><dt className="text-gray-600">Atas Nama</dt><dd className="font-medium">{instructions.accountName}</dd></div>
              <div className="flex justify-between gap-4 border-t pt-3"><dt className="text-gray-600">Jumlah Transfer</dt><dd className="text-xl font-bold text-brand-600">{formatRupiah(instructions.amount)}</dd></div>
            </dl>
            {canMarkPaid && remaining !== null && (
              <p className="mt-4 rounded-lg bg-amber-50 p-3 text-sm text-amber-800">
                Selesaikan pembayaran dalam <strong aria-label="Sisa waktu pembayaran">{formatCountdown(remaining)}</strong>
                {' '}(sebelum {formatDate(checkout.paymentDeadline, { withTime: true })}). Pesanan dibatalkan otomatis jika melewati batas waktu.
              </p>
            )}
            {canMarkPaid && (
              <Button className="mt-6 w-full" size="lg" onClick={handleMarkPaid} loading={marking}>
                Saya Sudah Bayar
              </Button>
            )}
          </section>
        )}

        <section className={CARD} aria-labelledby="pay-orders">
          <div className="mb-4 flex items-center justify-between">
            <h2 id="pay-orders" className="text-xl font-bold text-gray-800">Ringkasan Pesanan</h2>
            <p className="text-sm text-gray-600">Total: <strong className="text-gray-900">{formatRupiah(checkout.grandTotal)}</strong></p>
          </div>
          <div className="space-y-4">
            {orders.map((order) => (
              <div key={order.id} className="rounded-xl border border-gray-200">
                <div className="flex flex-wrap items-center justify-between gap-2 border-b border-gray-200 bg-gray-50 p-3">
                  <span className="font-semibold text-gray-800">{order.storeName ?? 'Toko'}</span>
                  <span className="flex flex-wrap gap-2">
                    <span className={statusBadgeClass(order.orderStatus)}>{ORDER_STATUS_LABEL[order.orderStatus] ?? order.orderStatus}</span>
                    <span className={statusBadgeClass(order.paymentStatus)}>{PAYMENT_STATUS_LABEL[order.paymentStatus] ?? order.paymentStatus}</span>
                  </span>
                </div>
                <ul className="divide-y p-3">
                  {(order.items ?? []).map((item, index) => (
                    <li key={`${item.productId}-${index}`} className="flex justify-between gap-4 py-2 text-sm">
                      <span className="text-gray-700">{item.productName} <span className="text-gray-500">× {item.quantity}</span></span>
                      <span className="font-medium">{formatRupiah(item.subtotal ?? item.unitPrice * item.quantity)}</span>
                    </li>
                  ))}
                </ul>
                <div className="space-y-1 border-t p-3 text-sm">
                  {order.discountAmount > 0 && (
                    <div className="flex justify-between text-green-700"><span>Diskon</span><span>-{formatRupiah(order.discountAmount)}</span></div>
                  )}
                  <div className="flex justify-between font-semibold"><span>Total toko</span><span>{formatRupiah(order.total)}</span></div>
                </div>
              </div>
            ))}
          </div>
        </section>

        <div className="flex flex-col gap-3 sm:flex-row">
          {(allCancelled || expired) && (
            <Button size="lg" onClick={() => navigate('/products')}>Belanja Lagi</Button>
          )}
          <Link to="/orders" className="inline-flex items-center justify-center rounded-lg border border-gray-300 bg-white px-6 py-3 text-base font-medium text-gray-800 hover:bg-gray-50">
            Lihat Pesanan Saya
          </Link>
        </div>
      </div>
    </div>
  );
}
