import { useState } from 'react';
import useAddressStore from '../stores/addressStore';
import useConfirm from '../hooks/useConfirm';
import { notify } from '../lib/notify';
import AddressModal from './AddressModal';
import Modal from './ui/Modal';
import Button from './ui/Button';
import EmptyState from './ui/EmptyState';

/** Pilih alamat pengiriman di checkout; alamat juga bisa ditambah, diubah, dihapus, dan dijadikan utama dari sini. */
export default function AddressSelectionModal({ isOpen, onClose, onSelectAddress, selectedAddressId }) {
  const { addresses, loading, error, deleteAddress, setMainAddress } = useAddressStore();
  const confirm = useConfirm();
  // `form`: null | { address: null } (tambah) | { address } (ubah)
  const [form, setForm] = useState(null);
  const [busyId, setBusyId] = useState(null);

  const run = async (addressId, action, success) => {
    setBusyId(addressId);
    try {
      await action(addressId);
      notify.success(success);
    } catch (err) {
      notify.error(err.message);
    } finally {
      setBusyId(null);
    }
  };

  const handleDelete = async (addressId) => {
    const ok = await confirm({
      title: 'Hapus alamat?',
      message: 'Alamat ini akan dihapus dari daftar Anda.',
      confirmText: 'Hapus',
      danger: true,
    });
    if (ok) await run(addressId, deleteAddress, 'Alamat dihapus.');
  };

  const select = (address) => {
    onSelectAddress(address);
    onClose();
  };

  return (
    <>
      <Modal
        open={isOpen && !form}
        onClose={onClose}
        title="Pilih Alamat Pengiriman"
        size="lg"
        footer={
          <>
            <Button variant="secondary" onClick={onClose}>Tutup</Button>
            <Button onClick={() => setForm({ address: null })}>Tambah Alamat Baru</Button>
          </>
        }
      >
        {error && <p role="alert" className="mb-3 rounded-lg bg-brand-50 p-3 text-sm text-brand-700">{error}</p>}
        {loading && addresses.length === 0 ? (
          <p className="py-8 text-center text-gray-600">Memuat alamat...</p>
        ) : addresses.length === 0 ? (
          <EmptyState title="Belum ada alamat" description="Tambahkan alamat pengiriman untuk melanjutkan checkout." />
        ) : (
          <ul className="space-y-3">
            {addresses.map((address) => {
              const selected = selectedAddressId === address.addressId;
              return (
                <li key={address.addressId} className={`rounded-lg border p-4 ${selected ? 'border-blue-500 bg-blue-50' : 'border-gray-200'}`}>
                  <button type="button" onClick={() => select(address)} aria-pressed={selected} className="block w-full text-left">
                    <span className="flex items-center gap-2">
                      <span className="font-semibold text-gray-800">{address.namaPenerima}</span>
                      {address.isUtama && <span className="rounded-full bg-green-100 px-2 py-0.5 text-xs text-green-800">Utama</span>}
                      {selected && <span className="rounded-full bg-blue-100 px-2 py-0.5 text-xs text-blue-800">Dipilih</span>}
                    </span>
                    <span className="mt-1 block text-sm text-gray-600">{address.phoneNumber}</span>
                    <span className="mt-1 block text-sm leading-relaxed text-gray-600">
                      {address.jalan}, {address.kelurahan}, {address.kecamatan}, {address.kotaKabupaten}, {address.provinsi} {address.kodePos}
                    </span>
                  </button>
                  <div className="mt-3 flex flex-wrap items-center gap-1 border-t border-gray-100 pt-3">
                    {!address.isUtama && (
                      <Button size="sm" variant="ghost" loading={busyId === address.addressId} onClick={() => run(address.addressId, setMainAddress, 'Alamat utama diperbarui.')}>
                        Jadikan Utama
                      </Button>
                    )}
                    <Button size="sm" variant="ghost" onClick={() => setForm({ address })}>Ubah</Button>
                    <Button size="sm" variant="ghost" className="ml-auto text-brand-600" disabled={busyId === address.addressId} onClick={() => handleDelete(address.addressId)}>
                      Hapus
                    </Button>
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </Modal>

      {isOpen && form && <AddressModal address={form.address} onClose={() => setForm(null)} />}
    </>
  );
}
