import { useState } from 'react';
import { chatAPI, unwrap, getErrorMessage } from '../services/api';
import { notify } from '../lib/notify';
import Modal from './ui/Modal';
import Button from './ui/Button';

const REASONS = [
  'Pesan mengganggu (Spam)',
  'Produk Palsu',
  'Penipuan',
  'Pesan/Gambar/Video yang tidak pantas (Mengandung SARA)',
  'Lainnya',
];
const MAX_DESCRIPTION = 255;

function ReportForm({ reportedUserId, onClose }) {
  const [reason, setReason] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const canSubmit = reason && description.trim() && !submitting && reportedUserId;

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!canSubmit) return;
    setSubmitting(true);
    try {
      const res = unwrap(await chatAPI.report({ reportedUserId, reason, description: description.trim() }));
      notify.success(res?.message || 'Laporan berhasil dikirim');
      onClose();
    } catch (error) {
      notify.error(getErrorMessage(error, 'Laporan belum terkirim. Silakan coba lagi.'));
      setSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      <fieldset>
        <legend className="mb-3 font-medium text-gray-800">Tolong berikan alasan mengapa melaporkan pengguna.</legend>
        <div className="space-y-3">
          {REASONS.map((item) => (
            <label key={item} className="flex cursor-pointer items-center">
              <input
                type="radio"
                name="reportReason"
                value={item}
                checked={reason === item}
                onChange={() => setReason(item)}
                className="h-4 w-4 border-gray-300 text-brand-600 focus:ring-brand-600"
              />
              <span className="ml-3 text-gray-700">{item}</span>
            </label>
          ))}
        </div>
      </fieldset>

      <div>
        <label htmlFor="report-description" className="mb-2 block text-sm font-medium text-gray-700">
          Deskripsi
        </label>
        <textarea
          id="report-description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          placeholder="Ceritakan masalahnya..."
          maxLength={MAX_DESCRIPTION}
          rows={4}
          className="w-full resize-none rounded-lg border border-gray-300 bg-gray-50 px-3 py-3 focus:border-brand-600 focus:ring-2 focus:ring-brand-600"
        />
        <div className="mt-1 text-right text-sm text-gray-500">
          {description.length}/{MAX_DESCRIPTION}
        </div>
      </div>

      <div className="flex justify-end gap-2">
        <Button variant="secondary" onClick={onClose}>Batal</Button>
        <Button type="submit" variant="danger" loading={submitting} disabled={!canSubmit}>
          Laporkan
        </Button>
      </div>
    </form>
  );
}

/** Dialog laporan pengguna lawan chat. Formulir dipasang hanya saat terbuka sehingga isiannya selalu bersih. */
export default function ReportChat({ isOpen, onClose, reportedUserId }) {
  return (
    <Modal open={isOpen} onClose={onClose} title="Lapor Pengguna">
      <ReportForm reportedUserId={reportedUserId} onClose={onClose} />
    </Modal>
  );
}
