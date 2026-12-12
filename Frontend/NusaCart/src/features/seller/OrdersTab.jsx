import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import useSellerStore from '../../stores/sellerStore';
import useConfirm from '../../hooks/useConfirm';
import { getErrorMessage } from '../../services/api';
import { notify } from '../../lib/notify';
import { formatDate, formatRupiah } from '../../utils/format';
import { ORDER_STATUSES, ORDER_STATUS_LABEL, PAYMENT_STATUS_LABEL, statusBadgeClass } from '../../utils/orderStatus';
import Button from '../../components/ui/Button';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { Spinner } from '../../components/ui/Spinner';
import { CancelOrderModal, ShipOrderModal } from './OrderActionModals';

const STATUS_TABS = [{ value: '', label: 'Semua' }, ...ORDER_STATUSES.map((s) => ({ value: s, label: ORDER_STATUS_LABEL[s] }))];

/** Aksi seller yang sah per status pesanan (lihat tabel transisi). */
const ACTIONS_BY_STATUS = {
  PENDING_PAYMENT: ['confirmPayment', 'cancel'],
  PAID: ['process', 'cancel'],
  PROCESSING: ['ship', 'cancel'],
  SHIPPED: ['deliver'],
};

const ACTION_LABEL = {
  confirmPayment: 'Konfirmasi Pembayaran',
  process: 'Proses',
  ship: 'Kirim',
  deliver: 'Tandai Sampai',
  cancel: 'Batalkan',
};

/** Aksi sederhana yang cukup dikonfirmasi lewat dialog. */
function simpleActionDialog(action, order) {
  const total = formatRupiah(order.total);
  if (action === 'confirmPayment') {
    return {
      title: `Konfirmasi pembayaran pesanan #${order.id}?`,
      message:
        order.paymentStatus === 'WAITING_CONFIRMATION'
          ? `Pastikan transfer sebesar ${total} sudah masuk ke rekening Anda.`
          : `Pembeli belum menandai sudah transfer. Konfirmasi hanya jika dana ${total} sudah masuk ke rekening Anda.`,
      confirmText: 'Ya, Konfirmasi',
      success: 'Pembayaran dikonfirmasi.',
    };
  }
  if (action === 'process') {
    return {
      title: `Proses pesanan #${order.id}?`,
      message: 'Siapkan barang pesanan ini untuk dikirim.',
      confirmText: 'Ya, Proses',
      success: 'Pesanan sedang diproses.',
    };
  }
  return {
    title: `Tandai pesanan #${order.id} sudah sampai?`,
    message: 'Pastikan paket sudah diterima di alamat pembeli.',
    confirmText: 'Ya, Tandai Sampai',
    success: 'Pesanan ditandai sudah sampai.',
  };
}

const itemPrice = (item) => item.unitPrice ?? item.price ?? 0;
const itemSubtotal = (item) => item.subtotal ?? itemPrice(item) * item.quantity;

function OrderCard({ order, busy, onAction }) {
  const titleId = `seller-order-${order.id}`;
  const actions = ACTIONS_BY_STATUS[order.orderStatus] ?? [];
  const awaitingTransfer = order.orderStatus === 'PENDING_PAYMENT' && order.paymentStatus === 'UNPAID';

  return (
    <article aria-labelledby={titleId} className="rounded-xl border border-gray-200 bg-white p-4 shadow-sm sm:p-5">
      <header className="flex flex-wrap items-start justify-between gap-3 border-b border-gray-100 pb-3">
        <div>
          <h3 id={titleId} className="font-semibold text-gray-900">Pesanan #{order.id}</h3>
          <p className="text-xs text-gray-500">{formatDate(order.createdAt, { withTime: true })}</p>
        </div>
        <div className="flex flex-wrap items-center gap-2 text-xs text-gray-500">
          <span className={statusBadgeClass(order.orderStatus)}>{ORDER_STATUS_LABEL[order.orderStatus] ?? order.orderStatus}</span>
          <span>Pembayaran</span>
          <span className={statusBadgeClass(order.paymentStatus)}>
            {PAYMENT_STATUS_LABEL[order.paymentStatus] ?? order.paymentStatus}
          </span>
        </div>
      </header>

      <dl className="grid gap-x-6 gap-y-2 py-3 text-sm sm:grid-cols-[auto_1fr]">
        <dt className="text-gray-500">Pembeli</dt>
        <dd className="font-medium text-gray-900">{order.buyerName || '-'}</dd>
        <dt className="text-gray-500">Alamat kirim</dt>
        <dd className="whitespace-pre-line text-gray-800">{order.address || '-'}</dd>
        <dt className="text-gray-500">Metode bayar</dt>
        <dd className="text-gray-800">{order.paymentMethod?.name || '-'}</dd>
      </dl>

      <ul className="divide-y divide-gray-100 rounded-lg bg-gray-50 px-3 text-sm">
        {(order.items ?? []).map((item, index) => (
          <li key={`${item.productId}-${index}`} className="flex flex-wrap justify-between gap-2 py-2">
            <div className="min-w-0">
              <p className="font-medium text-gray-900">{item.productName}</p>
              <p className="text-gray-500">{item.quantity} × {formatRupiah(itemPrice(item))}</p>
            </div>
            <p className="font-medium text-gray-900">{formatRupiah(itemSubtotal(item))}</p>
          </li>
        ))}
      </ul>

      <div className="mt-3 space-y-1 text-sm">
        {order.discountAmount > 0 && (
          <p className="flex justify-between text-gray-600">
            <span>Diskon</span>
            <span>-{formatRupiah(order.discountAmount)}</span>
          </p>
        )}
        <p className="flex justify-between font-semibold text-gray-900">
          <span>Total</span>
          <span>{formatRupiah(order.total)}</span>
        </p>
      </div>

      <div className="mt-3 space-y-2 text-sm">
        {order.buyerMarkedPaidAt && order.orderStatus === 'PENDING_PAYMENT' && (
          <p className="rounded-lg bg-orange-50 p-3 text-orange-900">
            Pembeli menandai sudah transfer pada {formatDate(order.buyerMarkedPaidAt, { withTime: true })}. Periksa mutasi
            rekening Anda sebelum mengonfirmasi.
          </p>
        )}
        {awaitingTransfer && order.paymentDeadline && (
          <p className="text-gray-600">Batas pembayaran: {formatDate(order.paymentDeadline, { withTime: true })}</p>
        )}
        {(order.courier || order.trackingNumber) && (
          <p className="text-gray-700">Dikirim via {order.courier || '-'} · Resi {order.trackingNumber || '-'}</p>
        )}
        {order.cancelReason && <p className="text-gray-700">Alasan pembatalan: {order.cancelReason}</p>}
        {order.paymentStatus === 'REFUND_REQUIRED' && (
          <p className="rounded-lg border border-brand-200 bg-brand-50 p-3 text-brand-800">
            <strong>Perlu pengembalian dana ke pembeli</strong>. Transfer kembali {formatRupiah(order.total)} ke rekening
            pembeli, lalu kabari pembeli lewat chat.
          </p>
        )}
      </div>

      {actions.length > 0 && (
        <div className="mt-4 flex flex-wrap justify-end gap-2">
          {actions.map((action) => (
            <Button
              key={action}
              size="sm"
              variant={action === 'cancel' ? 'secondary' : 'primary'}
              disabled={busy}
              onClick={() => onAction(order, action)}
            >
              {ACTION_LABEL[action]}
            </Button>
          ))}
        </div>
      )}
    </article>
  );
}

const readStatus = (value) => (ORDER_STATUSES.includes(value) ? value : '');
const readPageParam = (value) => Math.max(0, (Number.parseInt(value, 10) || 1) - 1);
/** Parameter URL: `status` bila ada filter, `page` 1-based bila bukan halaman pertama. */
const toSearch = (status, page) => ({ ...(status ? { status } : {}), ...(page > 0 ? { page: String(page + 1) } : {}) });

/** Menu Pesanan seller: filter status, paginasi, dan aksi sesuai transisi status. */
export default function OrdersTab() {
  const confirm = useConfirm();
  const [params, setParams] = useSearchParams();
  const status = readStatus(params.get('status'));
  const page = readPageParam(params.get('page'));

  const orders = useSellerStore((s) => s.orders);
  const orderPage = useSellerStore((s) => s.orderPage);
  const loading = useSellerStore((s) => s.ordersLoading);
  const error = useSellerStore((s) => s.ordersError);
  const busyOrderId = useSellerStore((s) => s.busyOrderId);
  const ordersQuery = useSellerStore((s) => s.ordersQuery);
  const fetchOrders = useSellerStore((s) => s.fetchOrders);
  const runOrderAction = useSellerStore((s) => s.runOrderAction);

  const [dialog, setDialog] = useState(null); // { type: 'ship' | 'cancel', order }

  const reload = useCallback(() => fetchOrders({ status, page }), [fetchOrders, status, page]);
  useEffect(() => {
    reload();
  }, [reload]);

  // Halaman ini kosong setelah dimuat (mis. semua pesanannya pindah status lewat aksi): mundur ke halaman terakhir
  // yang masih ada. Hanya bila data yang tampil memang hasil query saat ini.
  const showingCurrentQuery =
    !loading && !error && ordersQuery?.status === status && ordersQuery?.page === page;
  const lastPage = Math.max(0, orderPage.totalPages - 1);
  useEffect(() => {
    if (showingCurrentQuery && orders.length === 0 && lastPage < page) {
      setParams(toSearch(status, lastPage), { replace: true });
    }
  }, [showingCurrentQuery, orders.length, lastPage, page, status, setParams]);

  const changeQuery = (next) => {
    const merged = { status, page, ...next };
    setParams(toSearch(merged.status, merged.page));
  };

  /** Jalankan aksi; mengembalikan null bila berhasil, atau `{ message, forbidden }`. */
  const perform = async (order, action, args, successMessage) => {
    try {
      await runOrderAction(order.id, action, ...args);
      notify.success(successMessage);
      return null;
    } catch (err) {
      const httpStatus = err?.response?.status;
      // Status pesanan berubah di tempat lain: muat ulang agar tombol yang tampil sesuai status terbaru.
      if (httpStatus === 422) reload();
      return {
        message: getErrorMessage(err, 'Status pesanan belum bisa diubah. Silakan coba lagi.'),
        forbidden: httpStatus === 403,
      };
    }
  };

  const handleAction = async (order, action) => {
    if (action === 'ship' || action === 'cancel') {
      setDialog({ type: action, order });
      return;
    }
    const options = simpleActionDialog(action, order);
    if (!(await confirm(options))) return;
    const failure = await perform(order, action, [], options.success);
    // 403 sudah diberi notifikasi oleh klien API.
    if (failure && !failure.forbidden) notify.error(failure.message);
  };

  const closeDialog = () => setDialog(null);
  /** Dipakai modal Kirim/Batalkan: modal ditutup bila berhasil, pesan galat ditampilkan di dalam modal. */
  const submitFromDialog = async (action, args, successMessage) => {
    const failure = await perform(dialog.order, action, args, successMessage);
    if (!failure) closeDialog();
    return failure?.message ?? null;
  };

  const activeLabel = STATUS_TABS.find((t) => t.value === status)?.label;

  return (
    <section aria-labelledby="seller-orders-title" className="space-y-4">
      <div>
        <h2 id="seller-orders-title" className="text-xl font-bold text-gray-900">Pesanan Masuk</h2>
        <p className="text-sm text-gray-600">Konfirmasi pembayaran, proses, dan kirim pesanan pembeli.</p>
      </div>

      <div role="group" aria-label="Filter status pesanan" className="-mx-1 flex gap-2 overflow-x-auto px-1 pb-1">
        {STATUS_TABS.map((tab) => (
          <button
            key={tab.value || 'all'}
            type="button"
            aria-pressed={tab.value === status}
            onClick={() => changeQuery({ status: tab.value, page: 0 })}
            className={`whitespace-nowrap rounded-full border px-3 py-1.5 text-sm font-medium transition-colors ${
              tab.value === status
                ? 'border-brand-600 bg-brand-600 text-white'
                : 'border-gray-300 bg-white text-gray-700 hover:bg-gray-50'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {loading && orders.length === 0 ? (
        <div className="flex justify-center py-12 text-brand-600"><Spinner className="h-8 w-8" label="Memuat pesanan" /></div>
      ) : error ? (
        <ErrorState message={error} onRetry={reload} />
      ) : orders.length === 0 ? (
        <EmptyState
          title="Belum ada pesanan"
          description={status ? `Tidak ada pesanan berstatus ${activeLabel}.` : 'Pesanan dari pembeli akan muncul di sini.'}
        />
      ) : (
        <div className="space-y-4" aria-busy={loading || undefined}>
          {orders.map((order) => (
            <OrderCard key={order.id} order={order} busy={busyOrderId === order.id} onAction={handleAction} />
          ))}
          <Pagination
            page={orderPage.currentPage}
            totalPages={orderPage.totalPages}
            onPageChange={(p) => changeQuery({ page: p })}
            className="pt-2"
          />
        </div>
      )}

      {dialog?.type === 'ship' && (
        <ShipOrderModal
          order={dialog.order}
          onClose={closeDialog}
          onSubmit={(shipment) => submitFromDialog('ship', [shipment], 'Pesanan ditandai dikirim.')}
        />
      )}
      {dialog?.type === 'cancel' && (
        <CancelOrderModal
          order={dialog.order}
          onClose={closeDialog}
          onSubmit={(reason) => submitFromDialog('cancel', [reason], 'Pesanan dibatalkan.')}
        />
      )}
    </section>
  );
}
