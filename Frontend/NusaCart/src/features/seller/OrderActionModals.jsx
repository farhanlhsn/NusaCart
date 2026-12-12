import { useState } from 'react';
import Modal from '../../components/ui/Modal';
import Button from '../../components/ui/Button';

const FIELD = 'w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200';
const MAX_SHIPPING = 100;
const MAX_REASON = 500;

function FieldError({ id, message }) {
  return message ? <p id={id} className="mt-1 text-sm text-brand-700">{message}</p> : null;
}

function SubmitError({ message }) {
  return message ? (
    <p role="alert" className="rounded-lg border border-brand-200 bg-brand-50 p-3 text-sm text-brand-800">{message}</p>
  ) : null;
}

/**
 * Modal isian kurir + nomor resi untuk PROCESSING → SHIPPED. `onSubmit({courier, trackingNumber})` mengembalikan
 * pesan galat atau null; induk menutup modal bila berhasil.
 */
export function ShipOrderModal({ order, onClose, onSubmit }) {
  const [courier, setCourier] = useState(order.courier ?? '');
  const [trackingNumber, setTrackingNumber] = useState(order.trackingNumber ?? '');
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    const next = {};
    if (!courier.trim()) next.courier = 'Nama kurir wajib diisi';
    if (!trackingNumber.trim()) next.trackingNumber = 'Nomor resi wajib diisi';
    setErrors(next);
    if (Object.keys(next).length > 0) return;

    setSaving(true);
    setSubmitError('');
    const message = await onSubmit({ courier: courier.trim(), trackingNumber: trackingNumber.trim() });
    if (message) {
      setSubmitError(message);
      setSaving(false);
    }
  };

  return (
    <Modal open onClose={saving ? undefined : onClose} title={`Kirim Pesanan #${order.id}`}>
      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <SubmitError message={submitError} />
        <div>
          <label htmlFor="ship-courier" className="mb-1 block text-sm font-medium text-gray-800">Kurir</label>
          <input
            id="ship-courier"
            value={courier}
            onChange={(e) => setCourier(e.target.value)}
            maxLength={MAX_SHIPPING}
            placeholder="Mis. JNE REG, SiCepat, J&T"
            aria-invalid={Boolean(errors.courier)}
            aria-describedby={errors.courier ? 'ship-courier-error' : undefined}
            className={FIELD}
          />
          <FieldError id="ship-courier-error" message={errors.courier} />
        </div>
        <div>
          <label htmlFor="ship-tracking" className="mb-1 block text-sm font-medium text-gray-800">Nomor Resi</label>
          <input
            id="ship-tracking"
            value={trackingNumber}
            onChange={(e) => setTrackingNumber(e.target.value)}
            maxLength={MAX_SHIPPING}
            aria-invalid={Boolean(errors.trackingNumber)}
            aria-describedby={errors.trackingNumber ? 'ship-tracking-error' : undefined}
            className={FIELD}
          />
          <FieldError id="ship-tracking-error" message={errors.trackingNumber} />
        </div>
        <div className="flex flex-wrap justify-end gap-2 border-t border-gray-100 pt-3">
          <Button variant="secondary" onClick={onClose} disabled={saving}>Kembali</Button>
          <Button type="submit" loading={saving}>Simpan Pengiriman</Button>
        </div>
      </form>
    </Modal>
  );
}

/** Pembeli sudah membayar atau menandai sudah transfer: pembatalan menimbulkan kewajiban pengembalian dana. */
const needsRefund = (order) =>
  ['PAID', 'WAITING_CONFIRMATION'].includes(order.paymentStatus) || ['PAID', 'PROCESSING'].includes(order.orderStatus);

/** Modal alasan pembatalan (wajib, maks. 500 karakter). `onSubmit(reason)` mengembalikan pesan galat atau null. */
export function CancelOrderModal({ order, onClose, onSubmit }) {
  const [reason, setReason] = useState('');
  const [error, setError] = useState('');
  const [submitError, setSubmitError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!reason.trim()) {
      setError('Alasan pembatalan wajib diisi');
      return;
    }
    setError('');
    setSaving(true);
    setSubmitError('');
    const message = await onSubmit(reason.trim());
    if (message) {
      setSubmitError(message);
      setSaving(false);
    }
  };

  return (
    <Modal open onClose={saving ? undefined : onClose} title={`Batalkan Pesanan #${order.id}`}>
      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <SubmitError message={submitError} />
        {needsRefund(order) ? (
          <p className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-sm text-amber-900">
            Pembeli sudah membayar atau menandai sudah transfer. Setelah dibatalkan, Anda perlu mengembalikan dana ke
            pembeli.
          </p>
        ) : (
          <p className="text-sm text-gray-600">Stok produk dan kuota promo akan dikembalikan otomatis.</p>
        )}
        <div>
          <label htmlFor="cancel-reason" className="mb-1 block text-sm font-medium text-gray-800">Alasan pembatalan</label>
          <textarea
            id="cancel-reason"
            rows={3}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
            maxLength={MAX_REASON}
            placeholder="Mis. stok habis, alamat di luar jangkauan pengiriman"
            aria-invalid={Boolean(error)}
            aria-describedby={error ? 'cancel-reason-hint cancel-reason-error' : 'cancel-reason-hint'}
            className={FIELD}
          />
          <p id="cancel-reason-hint" className="mt-1 text-xs text-gray-500">
            Alasan ini terlihat oleh pembeli. {reason.length}/{MAX_REASON} karakter
          </p>
          <FieldError id="cancel-reason-error" message={error} />
        </div>
        <div className="flex flex-wrap justify-end gap-2 border-t border-gray-100 pt-3">
          <Button variant="secondary" onClick={onClose} disabled={saving}>Kembali</Button>
          <Button type="submit" variant="danger" loading={saving}>Batalkan Pesanan</Button>
        </div>
      </form>
    </Modal>
  );
}
