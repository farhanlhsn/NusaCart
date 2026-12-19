import { useState } from 'react';
import useAddressStore from '../stores/addressStore';
import Modal from './ui/Modal';
import Button from './ui/Button';
import { cleanPhone, validateAddress } from '../utils/address';

const FIELDS = [
  { name: 'namaPenerima', label: 'Nama Penerima', autoComplete: 'name' },
  { name: 'phoneNumber', label: 'Nomor Telepon', type: 'tel', autoComplete: 'tel', inputMode: 'tel', hint: '8-15 digit angka, mis. 081234567890' },
];
const AREA_FIELDS = [
  { name: 'kelurahan', label: 'Kelurahan/Desa' },
  { name: 'kecamatan', label: 'Kecamatan' },
  { name: 'kotaKabupaten', label: 'Kota/Kabupaten' },
  { name: 'provinsi', label: 'Provinsi' },
];

const INPUT = 'w-full rounded-lg border border-gray-300 p-3 text-sm focus:border-brand-600 focus:outline-none focus:ring-1 focus:ring-brand-600';

const emptyForm = (address) => ({
  namaPenerima: address?.namaPenerima || '',
  jalan: address?.jalan || '',
  kelurahan: address?.kelurahan || '',
  kecamatan: address?.kecamatan || '',
  kotaKabupaten: address?.kotaKabupaten || '',
  provinsi: address?.provinsi || '',
  kodePos: address?.kodePos || '',
  phoneNumber: address?.phoneNumber || '',
  isUtama: Boolean(address?.isUtama),
});

/**
 * Form tambah/ubah alamat dalam modal. Tetap terbuka saat penyimpanan gagal dan menampilkan pesan backend;
 * `onSaved` dipanggil setelah berhasil, lalu modal ditutup.
 */
export default function AddressModal({ address, onClose, onSaved }) {
  const { addAddress, updateAddress } = useAddressStore();
  const [formData, setFormData] = useState(() => emptyForm(address));
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target;
    setFormData((prev) => ({ ...prev, [name]: type === 'checkbox' ? checked : value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting) return;
    const invalid = validateAddress(formData);
    if (invalid) {
      setError(invalid);
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      const payload = { ...formData, phoneNumber: cleanPhone(formData.phoneNumber), kodePos: formData.kodePos.trim() };
      if (address) await updateAddress(address.addressId, payload);
      else await addAddress(payload);
      onSaved?.();
      onClose();
    } catch (err) {
      setError(err.message);
      setSubmitting(false);
    }
  };

  const input = ({ name, label, type = 'text', autoComplete, inputMode, maxLength, hint }) => (
    <div key={name}>
      <label htmlFor={`address-${name}`} className="mb-1 block text-sm font-medium text-gray-700">{label}</label>
      <input
        id={`address-${name}`}
        type={type}
        name={name}
        value={formData[name]}
        onChange={handleChange}
        autoComplete={autoComplete}
        inputMode={inputMode}
        maxLength={maxLength}
        className={INPUT}
        required
      />
      {hint && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
    </div>
  );

  return (
    <Modal
      open
      onClose={submitting ? undefined : onClose}
      title={address ? 'Ubah Alamat' : 'Tambah Alamat Baru'}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={submitting}>Batal</Button>
          <Button type="submit" form="address-form" loading={submitting}>
            {address ? 'Simpan Alamat' : 'Tambah Alamat'}
          </Button>
        </>
      }
    >
      <form id="address-form" onSubmit={handleSubmit} className="space-y-4">
        {error && <div role="alert" className="rounded-lg border border-brand-300 bg-brand-50 px-4 py-3 text-sm text-brand-700">{error}</div>}
        {FIELDS.map(input)}
        <div>
          <label htmlFor="address-jalan" className="mb-1 block text-sm font-medium text-gray-700">Jalan</label>
          <textarea id="address-jalan" name="jalan" value={formData.jalan} onChange={handleChange} className={INPUT} rows="2" required />
        </div>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">{AREA_FIELDS.map(input)}</div>
        {input({ name: 'kodePos', label: 'Kode Pos', inputMode: 'numeric', maxLength: 5, hint: '5 digit angka' })}
        <div className="flex items-center">
          <input type="checkbox" id="address-isUtama" name="isUtama" checked={formData.isUtama} onChange={handleChange} className="h-4 w-4 rounded border-gray-300 text-brand-600 focus:ring-brand-600" />
          <label htmlFor="address-isUtama" className="ml-2 text-sm text-gray-900">Jadikan alamat utama</label>
        </div>
      </form>
    </Modal>
  );
}
