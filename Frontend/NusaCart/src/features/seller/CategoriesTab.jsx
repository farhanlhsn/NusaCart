import { useCallback, useEffect, useState } from 'react';
import useSellerStore from '../../stores/sellerStore';
import useConfirm from '../../hooks/useConfirm';
import { categoryAPI, getErrorMessage, productAPI } from '../../services/api';
import { readPage } from '../../utils/page';
import { notify } from '../../lib/notify';
import { formatDate } from '../../utils/format';
import Modal from '../../components/ui/Modal';
import Button from '../../components/ui/Button';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';

/** Batas ukuran halaman backend; jumlah produk per kategori dihitung dari satu permintaan ini. */
const COUNT_SAMPLE = 100;

function CategoryFormModal({ category, storeId, onClose, onSaved }) {
  const [name, setName] = useState(category?.namaCategory ?? '');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    const trimmed = name.trim();
    if (!trimmed) {
      setError('Nama kategori wajib diisi');
      return;
    }
    setSaving(true);
    setError('');
    try {
      if (category) await categoryAPI.update(category.idCategory, { namaCategory: trimmed });
      else await categoryAPI.create({ namaCategory: trimmed, idToko: storeId });
      onSaved(category ? 'Kategori berhasil diperbarui.' : 'Kategori berhasil ditambahkan.');
    } catch (err) {
      setError(getErrorMessage(err, 'Kategori belum bisa disimpan.'));
      setSaving(false);
    }
  };

  return (
    <Modal open onClose={saving ? undefined : onClose} title={category ? 'Ubah Kategori' : 'Tambah Kategori'} size="sm">
      <form onSubmit={handleSubmit} noValidate className="space-y-4">
        <div>
          <label htmlFor="category-name" className="mb-1 block text-sm font-medium text-gray-800">Nama kategori</label>
          <input
            id="category-name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={100}
            aria-invalid={Boolean(error)}
            aria-describedby={error ? 'category-name-error' : undefined}
            className="w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200"
          />
          {error && <p id="category-name-error" role="alert" className="mt-1 text-sm text-brand-700">{error}</p>}
        </div>
        <div className="flex justify-end gap-2 border-t border-gray-100 pt-3">
          <Button variant="secondary" onClick={onClose} disabled={saving}>Batal</Button>
          <Button type="submit" loading={saving}>Simpan</Button>
        </div>
      </form>
    </Modal>
  );
}

/** Menu Kategori: kategori toko dengan jumlah produk (dihitung dari satu permintaan produk). */
export default function CategoriesTab() {
  const confirm = useConfirm();
  const store = useSellerStore((s) => s.store);
  const categories = useSellerStore((s) => s.categories);
  const categoriesError = useSellerStore((s) => s.categoriesError);
  const refreshCategories = useSellerStore((s) => s.refreshCategories);

  const [counts, setCounts] = useState(null); // { byCategory: Map, partial: boolean }
  const [editing, setEditing] = useState(null); // null = tertutup; { category } (null = baru)

  const loadCounts = useCallback(async () => {
    try {
      const { items, pagination } = readPage(await productAPI.my({ page: 0, size: COUNT_SAMPLE }));
      const byCategory = new Map();
      items.forEach((p) => {
        if (p.idCategory != null) byCategory.set(p.idCategory, (byCategory.get(p.idCategory) ?? 0) + 1);
      });
      setCounts({ byCategory, partial: pagination.totalElements > items.length });
    } catch {
      setCounts(null);
    }
  }, []);

  useEffect(() => {
    refreshCategories();
    loadCounts();
  }, [refreshCategories, loadCounts]);

  const handleSaved = (message) => {
    notify.success(message);
    setEditing(null);
    refreshCategories();
  };

  const handleDelete = async (category) => {
    const ok = await confirm({
      title: `Hapus kategori ${category.namaCategory}?`,
      message: 'Kategori yang masih dipakai produk tidak bisa dihapus. Pindahkan produknya ke kategori lain lebih dulu.',
      confirmText: 'Hapus',
      danger: true,
    });
    if (!ok) return;
    try {
      await categoryAPI.delete(category.idCategory);
      notify.success('Kategori dihapus.');
      await refreshCategories();
      loadCounts();
    } catch (err) {
      if (err?.response?.status !== 403) notify.error(getErrorMessage(err, 'Kategori belum bisa dihapus.'));
    }
  };

  const countLabel = (category) => {
    if (!counts) return '–';
    return `${counts.byCategory.get(category.idCategory) ?? 0}${counts.partial ? '+' : ''} produk`;
  };

  return (
    <section aria-labelledby="seller-categories-title" className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 id="seller-categories-title" className="text-xl font-bold text-gray-900">Kategori</h2>
          <p className="text-sm text-gray-600">Kelompokkan produk toko Anda agar mudah dicari pembeli.</p>
        </div>
        <Button onClick={() => setEditing({ category: null })}>+ Tambah Kategori</Button>
      </div>

      {categories.length === 0 && categoriesError ? (
        <ErrorState message={categoriesError} onRetry={refreshCategories} />
      ) : categories.length === 0 ? (
        <EmptyState title="Belum ada kategori" description="Buat kategori pertama untuk mengelompokkan produk Anda." />
      ) : (
        <ul className="divide-y divide-gray-100 rounded-xl border border-gray-200 bg-white">
          {categories.map((category) => (
            <li key={category.idCategory} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3">
              <div>
                <p className="font-medium text-gray-900">{category.namaCategory}</p>
                <p className="text-xs text-gray-600">
                  {countLabel(category)}
                  {category.createdAt && ` · dibuat ${formatDate(category.createdAt)}`}
                </p>
              </div>
              <div className="flex gap-2">
                <Button size="sm" variant="secondary" onClick={() => setEditing({ category })}>Ubah</Button>
                <Button size="sm" variant="ghost" className="text-brand-700" onClick={() => handleDelete(category)}>Hapus</Button>
              </div>
            </li>
          ))}
        </ul>
      )}
      {counts?.partial && (
        <p className="text-xs text-gray-500">Jumlah produk dihitung dari {COUNT_SAMPLE} produk terbaru (tanda +).</p>
      )}

      {editing && store && (
        <CategoryFormModal
          category={editing.category}
          storeId={store.idToko}
          onClose={() => setEditing(null)}
          onSaved={handleSaved}
        />
      )}
    </section>
  );
}
