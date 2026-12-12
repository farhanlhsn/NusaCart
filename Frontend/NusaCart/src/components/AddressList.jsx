import { useEffect, useState } from 'react';
import useAuthStore from '../stores/authStore';
import useAddressStore from '../stores/addressStore';
import useConfirm from '../hooks/useConfirm';
import { notify } from '../lib/notify';
import AddressModal from './AddressModal';
import Button from './ui/Button';
import EmptyState from './ui/EmptyState';

/** Daftar alamat di halaman profil: tambah, ubah, hapus, dan jadikan utama. */
export default function AddressList() {
  const userId = useAuthStore((s) => s.user?.userId);
  const confirm = useConfirm();
  const { addresses, loading, error, isModalOpen, editingAddress, fetchAddresses, setMainAddress, deleteAddress, setEditingAddress, setModalOpen } =
    useAddressStore();
  const [busyId, setBusyId] = useState(null);

  useEffect(() => {
    if (userId) fetchAddresses();
  }, [userId, fetchAddresses]);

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
      message: 'Alamat ini akan dihapus dari daftar Anda. Pesanan yang sudah dibuat tidak terpengaruh.',
      confirmText: 'Hapus',
      danger: true,
    });
    if (ok) await run(addressId, deleteAddress, 'Alamat dihapus.');
  };

  const openModal = (address) => {
    setEditingAddress(address);
    setModalOpen(true);
  };

  return (
    <div className="rounded-2xl bg-white p-4 shadow-lg sm:p-6">
      <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <h2 className="text-2xl font-bold text-gray-800">Daftar Alamat Saya</h2>
        <Button onClick={() => openModal(null)}>+ Tambah Alamat Baru</Button>
      </div>

      {loading && addresses.length === 0 && <p className="text-gray-600">Memuat alamat...</p>}
      {error && (
        <div role="alert" className="mb-4 flex items-center justify-between gap-3 rounded-lg bg-brand-50 p-3 text-sm text-brand-700">
          <span>{error}</span>
          <Button size="sm" variant="secondary" onClick={fetchAddresses}>Coba Lagi</Button>
        </div>
      )}

      {!loading && !error && addresses.length === 0 && (
        <EmptyState title="Belum ada alamat" description="Anda belum memiliki alamat tersimpan. Alamat pertama otomatis menjadi alamat utama." />
      )}

      <ul className="space-y-4">
        {addresses.map((address) => (
          <li key={address.addressId} className="flex flex-col gap-3 rounded-lg border p-4 sm:flex-row sm:items-start sm:justify-between">
            <div>
              <div className="mb-2 flex items-center gap-3">
                <span className="text-lg font-semibold">{address.namaPenerima}</span>
                {address.isUtama && <span className="rounded-full bg-green-100 px-2.5 py-0.5 text-xs font-semibold text-green-700">Utama</span>}
              </div>
              <p className="text-gray-600">{address.phoneNumber}</p>
              <p className="text-gray-600">
                {`${address.jalan}, ${address.kelurahan}, ${address.kecamatan}, ${address.kotaKabupaten}, ${address.provinsi}, ${address.kodePos}`}
              </p>
            </div>
            <div className="flex flex-wrap gap-2 sm:flex-col sm:items-end">
              <div className="flex gap-2">
                <Button size="sm" variant="ghost" onClick={() => openModal(address)}>Ubah</Button>
                <Button size="sm" variant="ghost" className="text-brand-600" onClick={() => handleDelete(address.addressId)} disabled={busyId === address.addressId}>
                  Hapus
                </Button>
              </div>
              {!address.isUtama && (
                <Button size="sm" variant="secondary" onClick={() => run(address.addressId, setMainAddress, 'Alamat utama diperbarui.')} loading={busyId === address.addressId}>
                  Jadikan Utama
                </Button>
              )}
            </div>
          </li>
        ))}
      </ul>

      {isModalOpen && <AddressModal address={editingAddress} onClose={() => setModalOpen(false)} />}
    </div>
  );
}
