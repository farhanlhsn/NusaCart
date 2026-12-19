import { useState } from 'react';
import useSellerStore from '../../stores/sellerStore';
import { getErrorMessage, getFieldErrors, tokoAPI, unwrap } from '../../services/api';
import { notify } from '../../lib/notify';
import { assetUrl } from '../../config';
import ImageUpload from '../../components/ImageUpload';
import Button from '../../components/ui/Button';

const FIELD = 'w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200';
const LABEL = 'mb-1 block text-sm font-medium text-gray-800';
const MAX_DESCRIPTION = 500;
/** Sama dengan TokoUpdateDTO: hanya angka, 10–13 digit. */
const PHONE_PATTERN = /^\d{10,13}$/;
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

const toForm = (store) => ({
  namaToko: store.namaToko ?? '',
  deskripsiToko: store.deskripsiToko ?? '',
  emailToko: store.emailToko ?? '',
  noTelpToko: store.noTelpToko ?? '',
  alamatToko: store.alamatToko ?? '',
  profilePictureToko: store.profilePictureToko ?? '',
});

function validate(form) {
  const errors = {};
  if (!form.namaToko.trim()) errors.namaToko = 'Nama toko wajib diisi';
  if (!EMAIL_PATTERN.test(form.emailToko.trim())) errors.emailToko = 'Format email tidak valid';
  if (!PHONE_PATTERN.test(form.noTelpToko.trim())) {
    errors.noTelpToko = 'Nomor telepon harus 10-13 digit angka, tanpa spasi, tanda +, atau tanda hubung';
  }
  if (!form.alamatToko.trim()) errors.alamatToko = 'Alamat toko wajib diisi';
  return errors;
}

function StoreForm({ store, onSaved }) {
  const [form, setForm] = useState(() => toForm(store));
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((prev) => ({ ...prev, [name]: value }));
    setErrors((prev) => (prev[name] ? { ...prev, [name]: undefined } : prev));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const found = validate(form);
    setErrors(found);
    setSubmitError('');
    if (Object.keys(found).length > 0) return;

    const payload = {
      namaToko: form.namaToko.trim(),
      deskripsiToko: form.deskripsiToko.trim(),
      emailToko: form.emailToko.trim(),
      noTelpToko: form.noTelpToko.trim(),
      alamatToko: form.alamatToko.trim(),
      // Foto hanya dikirim bila diganti; foto lama dihapus server setelah perubahan tersimpan.
      ...(form.profilePictureToko !== (store.profilePictureToko ?? '') ? { profilePictureToko: form.profilePictureToko } : {}),
    };
    setSaving(true);
    try {
      const updated = unwrap(await tokoAPI.update(store.idToko, payload));
      onSaved(updated ?? { ...store, ...payload });
      notify.success('Profil toko berhasil disimpan.');
    } catch (err) {
      setErrors(getFieldErrors(err));
      setSubmitError(getErrorMessage(err, 'Profil toko belum bisa disimpan. Silakan coba lagi.'));
    } finally {
      setSaving(false);
    }
  };

  const field = (name, label, input, hint) => (
    <div>
      <label htmlFor={`store-${name}`} className={LABEL}>{label}</label>
      {input}
      {hint && <p id={`store-${name}-hint`} className="mt-1 text-xs text-gray-500">{hint}</p>}
      {errors[name] && <p id={`store-${name}-error`} className="mt-1 text-sm text-brand-700">{errors[name]}</p>}
    </div>
  );
  const describedBy = (name, hint) =>
    [hint ? `store-${name}-hint` : null, errors[name] ? `store-${name}-error` : null].filter(Boolean).join(' ') || undefined;
  const inputProps = (name, hint) => ({
    id: `store-${name}`,
    name,
    value: form[name],
    onChange: handleChange,
    'aria-invalid': Boolean(errors[name]),
    'aria-describedby': describedBy(name, hint),
    className: FIELD,
  });

  return (
    <form onSubmit={handleSubmit} noValidate className="space-y-5 rounded-xl border border-gray-200 bg-white p-4 sm:p-6">
      {submitError && (
        <p role="alert" className="rounded-lg border border-brand-200 bg-brand-50 p-3 text-sm text-brand-800">{submitError}</p>
      )}

      <div className="flex flex-wrap items-center gap-4">
        <div className="h-20 w-20 overflow-hidden rounded-xl border border-gray-200 bg-gray-100">
          {form.profilePictureToko && (
            <img src={assetUrl(form.profilePictureToko)} alt="Foto toko" className="h-full w-full object-cover" />
          )}
        </div>
        <div>
          <ImageUpload
            imageType="store"
            currentImageUrl={form.profilePictureToko}
            onImageUpdate={(url) => setForm((prev) => ({ ...prev, profilePictureToko: url }))}
            label="Ganti foto toko"
            className="flex-row-reverse gap-3"
          />
          <p className="mt-1 text-xs text-gray-500">Foto baru tersimpan setelah Anda menekan Simpan.</p>
        </div>
      </div>

      {field('namaToko', 'Nama toko', <input {...inputProps('namaToko')} maxLength={100} />)}
      {field(
        'deskripsiToko',
        'Deskripsi',
        <textarea {...inputProps('deskripsiToko', true)} rows={4} maxLength={MAX_DESCRIPTION} />,
        `${form.deskripsiToko.length}/${MAX_DESCRIPTION} karakter`,
      )}
      <div className="grid gap-4 sm:grid-cols-2">
        {field('emailToko', 'Email toko', <input {...inputProps('emailToko')} type="email" autoComplete="email" />)}
        {field(
          'noTelpToko',
          'Nomor telepon toko',
          <input {...inputProps('noTelpToko', true)} type="tel" inputMode="numeric" maxLength={13} />,
          '10-13 digit angka, mis. 081234567890',
        )}
      </div>
      {field('alamatToko', 'Alamat toko', <textarea {...inputProps('alamatToko')} rows={3} />)}

      <div className="flex justify-end border-t border-gray-100 pt-4">
        <Button type="submit" loading={saving}>Simpan</Button>
      </div>
    </form>
  );
}

/** Menu Pengaturan Toko: ubah profil toko (validasi nomor telepon sama dengan backend). */
export default function StoreSettings() {
  const store = useSellerStore((s) => s.store);
  const setStore = useSellerStore((s) => s.setStore);
  if (!store) return null;
  return (
    <section aria-labelledby="seller-store-title" className="space-y-4">
      <div>
        <h2 id="seller-store-title" className="text-xl font-bold text-gray-900">Pengaturan Toko</h2>
        <p className="text-sm text-gray-600">Informasi ini tampil di halaman toko Anda.</p>
      </div>
      <StoreForm key={store.idToko} store={store} onSaved={setStore} />
    </section>
  );
}
