import { useRef, useState } from 'react';
import { getErrorMessage, getFieldErrors, sellerAPI } from '../services/api';
import useAuthStore from '../stores/authStore';
import { notify } from '../lib/notify';
import Modal from './ui/Modal';
import Button from './ui/Button';

const EMPTY_FORM = {
  namaToko: '',
  alamatToko: '',
  noTelpToko: '',
  emailToko: '',
  descriptionToko: '',
  profilePictureTokoURL: '',
};
const FIELD_CLASS = 'w-full rounded-lg border border-gray-300 p-3 focus:outline-none focus:ring-2 focus:ring-brand-200';

const SellerRegistrationModal = ({ show, onClose }) => {
  const refreshProfile = useAuthStore((state) => state.refreshProfile);
  const [formData, setFormData] = useState(EMPTY_FORM);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const firstFieldRef = useRef(null);

  const handleChange = (e) => {
    setFormData({ ...formData, [e.target.name]: e.target.value });
    setFieldErrors((prev) => ({ ...prev, [e.target.name]: undefined }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setFieldErrors({});
    try {
      await sellerAPI.register(formData);
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err, 'Gagal mendaftar sebagai seller.'));
      setLoading(false);
      return;
    }
    try {
      // Peran SELLER dibaca dari profil terbaru di server, bukan dirakit di klien.
      await refreshProfile();
    } catch {
      // Toko sudah terdaftar; profil akan dimuat ulang pada kunjungan berikutnya.
    }
    setLoading(false);
    setFormData(EMPTY_FORM);
    notify.success('Berhasil mendaftar sebagai seller. Anda sekarang dapat mengelola toko.');
    onClose();
  };

  const field = (name) =>
    fieldErrors[name] ? <p className="mt-1 text-sm text-brand-600">{fieldErrors[name]}</p> : null;

  return (
    <Modal
      open={show}
      onClose={loading ? undefined : onClose}
      title="Daftar Sebagai Seller"
      initialFocusRef={firstFieldRef}
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={loading}>Batal</Button>
          <Button type="submit" form="seller-registration-form" loading={loading}>
            {loading ? 'Mendaftar...' : 'Daftar'}
          </Button>
        </>
      }
    >
      {error && (
        <div className="mb-4 rounded border border-brand-400 bg-brand-100 px-4 py-3 text-brand-700" role="alert">{error}</div>
      )}
      <form id="seller-registration-form" onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label htmlFor="seller-nama" className="mb-1 block text-sm font-medium text-gray-700">Nama Toko *</label>
          <input id="seller-nama" ref={firstFieldRef} type="text" name="namaToko" value={formData.namaToko} onChange={handleChange}
            className={FIELD_CLASS} required />
          {field('namaToko')}
        </div>
        <div>
          <label htmlFor="seller-alamat" className="mb-1 block text-sm font-medium text-gray-700">Alamat Toko *</label>
          <textarea id="seller-alamat" name="alamatToko" value={formData.alamatToko} onChange={handleChange} className={FIELD_CLASS} rows={2} required />
          {field('alamatToko')}
        </div>
        <div>
          <label htmlFor="seller-telp" className="mb-1 block text-sm font-medium text-gray-700">Nomor Telepon Toko (10-13 digit) *</label>
          <input id="seller-telp" type="tel" name="noTelpToko" value={formData.noTelpToko} onChange={handleChange} className={FIELD_CLASS}
            pattern="[0-9]{10,13}" title="Nomor telepon harus 10-13 digit angka" required />
          {field('noTelpToko')}
        </div>
        <div>
          <label htmlFor="seller-email" className="mb-1 block text-sm font-medium text-gray-700">Email Toko *</label>
          <input id="seller-email" type="email" name="emailToko" value={formData.emailToko} onChange={handleChange} className={FIELD_CLASS} required />
          {field('emailToko')}
        </div>
        <div>
          <label htmlFor="seller-deskripsi" className="mb-1 block text-sm font-medium text-gray-700">Deskripsi Toko *</label>
          <textarea id="seller-deskripsi" name="descriptionToko" value={formData.descriptionToko} onChange={handleChange} className={FIELD_CLASS} rows={3} required />
          {field('descriptionToko')}
        </div>
      </form>
    </Modal>
  );
};

export default SellerRegistrationModal;
