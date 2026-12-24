import { useCallback, useEffect, useState } from 'react';
import { discountAPI, getErrorMessage, getFieldErrors, unwrap } from '../../services/api';
import useConfirm from '../../hooks/useConfirm';
import { notify } from '../../lib/notify';
import { formatDate, formatRupiah } from '../../utils/format';
import Modal from '../../components/ui/Modal';
import Button from '../../components/ui/Button';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import { Spinner } from '../../components/ui/Spinner';

const FIELD = 'w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200 disabled:bg-gray-100';
const LABEL = 'mb-1 block text-sm font-medium text-gray-800';

const pad = (n) => String(n).padStart(2, '0');
/** Tanggal dari backend → nilai `<input type="datetime-local">` (waktu lokal peramban). */
function toLocalInput(value) {
  const date = value ? new Date(value) : null;
  if (!date || Number.isNaN(date.getTime())) return '';
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/**
 * Bentuk `DiscountDTO` untuk POST/PUT; `validUntil` dikirim sebagai ISO-8601. Untuk PUT, `originalUsageLimit` (kuota
 * saat data dimuat) diteruskan lewat `overrides` agar server tidak menimpa kuota yang sementara itu dipakai checkout.
 */
const toPayload = (promo, overrides = {}) => ({
  promoCode: promo.promoCode,
  description: promo.description ?? '',
  discountPercentage: promo.discountPercentage,
  validUntil: new Date(promo.validUntil).toISOString(),
  usageLimit: promo.usageLimit,
  minPurchase: promo.minPurchase ?? null,
  perUserLimit: promo.perUserLimit ?? null,
  active: promo.active ?? true,
  ...overrides,
});

function statusOf(promo) {
  if (promo.active === false) return { label: 'Nonaktif', className: 'bg-gray-200 text-gray-700' };
  if (promo.valid === false) return { label: 'Tidak berlaku', className: 'bg-amber-100 text-amber-900' };
  return { label: 'Berlaku', className: 'bg-green-100 text-green-800' };
}

const emptyForm = {
  promoCode: '',
  description: '',
  discountPercentage: '',
  validUntil: '',
  usageLimit: '',
  minPurchase: '',
  perUserLimit: '',
  active: true,
};

const toForm = (promo) =>
  promo
    ? {
        promoCode: promo.promoCode,
        description: promo.description ?? '',
        discountPercentage: String(promo.discountPercentage ?? ''),
        validUntil: toLocalInput(promo.validUntil),
        usageLimit: String(promo.usageLimit ?? ''),
        minPurchase: promo.minPurchase != null ? String(promo.minPurchase) : '',
        perUserLimit: promo.perUserLimit != null ? String(promo.perUserLimit) : '',
        active: promo.active !== false,
      }
    : emptyForm;

function validate(form, isEdit) {
  const errors = {};
  const isInt = (v) => Number.isInteger(Number(v));
  if (!form.promoCode.trim()) errors.promoCode = 'Kode promo wajib diisi';
  const pct = Number(form.discountPercentage);
  if (form.discountPercentage === '' || !(pct >= 1 && pct <= 100)) errors.discountPercentage = 'Persentase diskon harus 1 sampai 100';
  if (!form.validUntil) errors.validUntil = 'Tanggal berakhir wajib diisi';
  else if (!isEdit && new Date(form.validUntil) <= new Date()) errors.validUntil = 'Tanggal berakhir harus setelah saat ini';
  if (form.usageLimit === '' || !isInt(form.usageLimit) || Number(form.usageLimit) < 0) {
    errors.usageLimit = 'Kuota harus bilangan bulat 0 atau lebih';
  }
  if (form.minPurchase !== '' && !(Number(form.minPurchase) >= 0)) errors.minPurchase = 'Minimal belanja tidak boleh negatif';
  if (form.perUserLimit !== '' && (!isInt(form.perUserLimit) || Number(form.perUserLimit) < 1)) {
    errors.perUserLimit = 'Batas per pengguna minimal 1';
  }
  return errors;
}

function PromoFormModal({ promo, onClose, onSaved }) {
  const isEdit = Boolean(promo);
  const [form, setForm] = useState(() => toForm(promo));
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [saving, setSaving] = useState(false);
  // Kuota saat form dibuka; server menolak (409) bila checkout sudah memakai kuota sejak itu.
  const [originalUsageLimit, setOriginalUsageLimit] = useState(() => promo?.usageLimit ?? null);
  const [staleQuota, setStaleQuota] = useState(false);
  const [reloadingQuota, setReloadingQuota] = useState(false);

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target;
    setForm((prev) => ({ ...prev, [name]: type === 'checkbox' ? checked : value }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const found = validate(form, isEdit);
    setErrors(found);
    setSubmitError('');
    if (Object.keys(found).length > 0) return;

    const payload = toPayload({
      promoCode: form.promoCode.trim(),
      description: form.description.trim(),
      discountPercentage: Number(form.discountPercentage),
      validUntil: form.validUntil,
      usageLimit: Number(form.usageLimit),
      minPurchase: form.minPurchase === '' ? null : Number(form.minPurchase),
      perUserLimit: form.perUserLimit === '' ? null : Number(form.perUserLimit),
      active: form.active,
    }, isEdit ? { originalUsageLimit } : {});
    setSaving(true);
    try {
      const saved = unwrap(isEdit ? await discountAPI.update(promo.promoCode, payload) : await discountAPI.create(payload));
      onSaved(saved ?? payload, isEdit ? 'Promo berhasil diperbarui.' : 'Promo berhasil dibuat.');
    } catch (err) {
      setErrors(getFieldErrors(err));
      const message = getErrorMessage(err, 'Promo belum bisa disimpan. Silakan coba lagi.');
      setSubmitError(message);
      setStaleQuota(isEdit && err?.response?.status === 409 && /kuota promo berubah/i.test(message));
      setSaving(false);
    }
  };

  // Ambil kuota terbaru tanpa membuang isian lain, lalu jadikan nilai awal yang baru.
  const reloadQuota = async () => {
    setReloadingQuota(true);
    try {
      const fresh = unwrap(await discountAPI.getByCode(promo.promoCode));
      const usage = fresh?.usageLimit ?? 0;
      setOriginalUsageLimit(usage);
      setForm((prev) => ({ ...prev, usageLimit: String(usage) }));
      setStaleQuota(false);
      setSubmitError('');
    } catch (err) {
      setSubmitError(getErrorMessage(err, 'Kuota terbaru belum bisa dimuat. Silakan coba lagi.'));
    } finally {
      setReloadingQuota(false);
    }
  };

  const field = (name, label, props = {}, hint) => (
    <div>
      <label htmlFor={`promo-${name}`} className={LABEL}>{label}</label>
      <input id={`promo-${name}`} name={name} value={form[name]} onChange={handleChange} className={FIELD}
        aria-invalid={Boolean(errors[name])} aria-describedby={errors[name] ? `promo-${name}-error` : undefined} {...props} />
      {hint && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
      {errors[name] && <p id={`promo-${name}-error`} className="mt-1 text-sm text-brand-700">{errors[name]}</p>}
    </div>
  );

  return (
    <Modal
      open
      onClose={saving ? undefined : onClose}
      title={isEdit ? `Ubah Promo ${promo.promoCode}` : 'Buat Promo'}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>Batal</Button>
          <Button type="submit" form="promo-form" loading={saving}>Simpan</Button>
        </>
      }
    >
      <form id="promo-form" onSubmit={handleSubmit} noValidate className="space-y-4">
        {submitError && (
          <div role="alert" className="rounded-lg border border-brand-200 bg-brand-50 p-3 text-sm text-brand-800">
            <p>{submitError}</p>
            {staleQuota && (
              <Button size="sm" variant="secondary" className="mt-2" onClick={reloadQuota} loading={reloadingQuota}>
                Muat ulang kuota
              </Button>
            )}
          </div>
        )}
        {field('promoCode', 'Kode promo', { disabled: isEdit, maxLength: 50, autoCapitalize: 'characters' })}
        {field('description', 'Deskripsi', { maxLength: 255 })}
        <div className="grid gap-4 sm:grid-cols-2">
          {field('discountPercentage', 'Diskon (%)', { type: 'number', min: 1, max: 100, step: 'any', inputMode: 'decimal' })}
          {field('validUntil', 'Berlaku sampai', { type: 'datetime-local' })}
          {field('usageLimit', 'Sisa kuota pemakaian', { type: 'number', min: 0, step: 1, inputMode: 'numeric' },
            'Berkurang satu setiap checkout yang memakai promo.')}
          {field('perUserLimit', 'Batas per pengguna', { type: 'number', min: 1, step: 1, inputMode: 'numeric' }, 'Kosongkan bila tanpa batas.')}
          {field('minPurchase', 'Minimal belanja (Rp)', { type: 'number', min: 0, step: 'any', inputMode: 'numeric' }, 'Kosongkan bila tanpa minimal.')}
        </div>
        <label className="flex items-center gap-2 text-sm text-gray-800">
          <input type="checkbox" name="active" checked={form.active} onChange={handleChange} className="h-4 w-4 accent-brand-600" />
          Promo aktif
        </label>
      </form>
    </Modal>
  );
}

/** Halaman admin `/admin/promos`: daftar promo, buat/ubah, nonaktifkan, dan hapus. */
export default function PromoAdminPage() {
  const confirm = useConfirm();
  const [promos, setPromos] = useState([]);
  const [status, setStatus] = useState('loading');
  const [loadError, setLoadError] = useState('');
  const [editing, setEditing] = useState(null); // null = tertutup; { promo } (null = baru)
  const [lookup, setLookup] = useState('');
  const [lookupError, setLookupError] = useState('');
  const [busyCode, setBusyCode] = useState(null);

  const load = useCallback(async () => {
    setStatus('loading');
    try {
      const list = unwrap(await discountAPI.list());
      setPromos(Array.isArray(list) ? list : []);
      setStatus('ready');
    } catch (err) {
      setLoadError(getErrorMessage(err, 'Daftar promo belum bisa dimuat.'));
      setStatus('error');
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const upsert = (promo) =>
    setPromos((prev) => (prev.some((p) => p.promoCode === promo.promoCode)
      ? prev.map((p) => (p.promoCode === promo.promoCode ? promo : p))
      : [promo, ...prev]));

  const handleLookup = async (event) => {
    event.preventDefault();
    const code = lookup.trim();
    if (!code) return;
    setLookupError('');
    try {
      upsert(unwrap(await discountAPI.getByCode(code)));
      setLookup('');
    } catch (err) {
      setLookupError(getErrorMessage(err, 'Kode promo tidak ditemukan.'));
    }
  };

  const handleSaved = (promo, message) => {
    upsert(promo);
    setEditing(null);
    notify.success(message);
  };

  const runRowAction = async (promo, task) => {
    setBusyCode(promo.promoCode);
    try {
      await task();
    } catch (err) {
      if (err?.response?.status !== 403) notify.error(getErrorMessage(err, 'Promo belum bisa diubah.'));
    } finally {
      setBusyCode(null);
    }
  };

  const handleDeactivate = async (promo) => {
    const ok = await confirm({
      title: `Nonaktifkan promo ${promo.promoCode}?`,
      message: 'Pembeli tidak bisa memakai kode ini lagi sampai diaktifkan kembali lewat Ubah.',
      confirmText: 'Nonaktifkan',
      danger: true,
    });
    if (!ok) return;
    await runRowAction(promo, async () => {
      upsert(unwrap(await discountAPI.update(promo.promoCode,
        toPayload(promo, { active: false, originalUsageLimit: promo.usageLimit }))));
      notify.success('Promo dinonaktifkan.');
    });
  };

  const handleDelete = async (promo) => {
    const ok = await confirm({
      title: `Hapus promo ${promo.promoCode}?`,
      message: 'Promo yang sudah pernah dipakai pesanan tidak dihapus, melainkan dinonaktifkan agar riwayat pesanan tetap utuh.',
      confirmText: 'Hapus',
      danger: true,
    });
    if (!ok) return;
    await runRowAction(promo, async () => {
      const result = unwrap(await discountAPI.remove(promo.promoCode));
      notify.success(result?.message || 'Promo dihapus.');
      await load();
    });
  };

  return (
    <div className="mx-auto max-w-6xl space-y-4 p-4 sm:p-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Kelola Promo</h1>
          <p className="max-w-2xl text-sm text-gray-600">
            Daftar ini hanya memuat promo yang masih berlaku. Promo nonaktif, kedaluwarsa, atau yang kuotanya habis tidak
            ikut dimuat server; cari dengan kodenya untuk melihat atau mengubahnya.
          </p>
        </div>
        <Button onClick={() => setEditing({ promo: null })}>+ Buat Promo</Button>
      </div>

      <form onSubmit={handleLookup} className="flex flex-wrap items-start gap-2">
        <div className="w-full sm:w-64">
          <label htmlFor="promo-lookup" className="sr-only">Cari kode promo</label>
          <input id="promo-lookup" value={lookup} onChange={(e) => setLookup(e.target.value)} placeholder="Cari kode promo"
            aria-describedby={lookupError ? 'promo-lookup-error' : undefined} className={FIELD} />
          {lookupError && <p id="promo-lookup-error" className="mt-1 text-sm text-brand-700">{lookupError}</p>}
        </div>
        <Button type="submit" variant="secondary">Cari</Button>
      </form>

      {status === 'loading' ? (
        <div className="flex justify-center py-12 text-brand-600"><Spinner className="h-8 w-8" label="Memuat promo" /></div>
      ) : status === 'error' ? (
        <ErrorState message={loadError} onRetry={load} />
      ) : promos.length === 0 ? (
        <EmptyState title="Belum ada promo yang berlaku" description="Buat promo baru atau cari promo lama dengan kodenya." />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-gray-200 bg-white">
          <table className="w-full min-w-[760px] text-left text-sm">
            <thead className="bg-gray-50 text-xs uppercase text-gray-600">
              <tr>
                <th scope="col" className="px-4 py-3">Kode</th>
                <th scope="col" className="px-4 py-3">Diskon</th>
                <th scope="col" className="px-4 py-3">Min. belanja</th>
                <th scope="col" className="px-4 py-3">Kuota</th>
                <th scope="col" className="px-4 py-3">Berlaku sampai</th>
                <th scope="col" className="px-4 py-3">Status</th>
                <th scope="col" className="px-4 py-3"><span className="sr-only">Aksi</span></th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {promos.map((promo) => {
                const badge = statusOf(promo);
                const busy = busyCode === promo.promoCode;
                return (
                  <tr key={promo.promoCode}>
                    <td className="px-4 py-3">
                      <p className="font-semibold text-gray-900">{promo.promoCode}</p>
                      {promo.description && <p className="text-xs text-gray-600">{promo.description}</p>}
                    </td>
                    <td className="px-4 py-3">{promo.discountPercentage}%</td>
                    <td className="px-4 py-3">{promo.minPurchase != null ? formatRupiah(promo.minPurchase) : '—'}</td>
                    <td className="px-4 py-3">
                      {promo.usageLimit}
                      {promo.perUserLimit != null && <span className="block text-xs text-gray-600">maks. {promo.perUserLimit}/pengguna</span>}
                    </td>
                    <td className="px-4 py-3">{formatDate(promo.validUntil, { withTime: true })}</td>
                    <td className="px-4 py-3">
                      <span className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${badge.className}`}>{badge.label}</span>
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex justify-end gap-2">
                        <Button size="sm" variant="secondary" disabled={busy} onClick={() => setEditing({ promo })}>Ubah</Button>
                        {promo.active !== false && (
                          <Button size="sm" variant="ghost" disabled={busy} onClick={() => handleDeactivate(promo)}>Nonaktifkan</Button>
                        )}
                        <Button size="sm" variant="ghost" className="text-brand-700" disabled={busy} onClick={() => handleDelete(promo)}>
                          Hapus
                        </Button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {editing && <PromoFormModal promo={editing.promo} onClose={() => setEditing(null)} onSaved={handleSaved} />}
    </div>
  );
}
