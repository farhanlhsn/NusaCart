import { useEffect, useRef, useState } from 'react';
import { categoryAPI, getErrorMessage, getFieldErrors, productAPI, unwrap } from '../../services/api';
import useCategoryStore from '../../stores/categoryStore';
import { assetUrl } from '../../config';
import Modal from '../../components/ui/Modal';
import Button from '../../components/ui/Button';

export const MAX_IMAGES = 5;
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const ACCEPTED_TYPES = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
const MAX_DESCRIPTION = 1000;

const FIELD = 'w-full rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200';
const LABEL = 'mb-1 block text-sm font-medium text-gray-800';

const toForm = (product) => ({
  productName: product?.productName ?? '',
  description: product?.description ?? '',
  price: product?.price != null ? String(product.price) : '',
  stock: product?.stock != null ? String(product.stock) : '',
  idCategory: product?.idCategory != null ? String(product.idCategory) : '',
  generalCategory: product?.generalCategory ?? 'LAINNYA',
  isActive: product?.isActive ?? true,
});

function validate(form, imageCount) {
  const errors = {};
  if (!form.productName.trim()) errors.productName = 'Nama produk wajib diisi';
  const price = Number(form.price);
  if (form.price === '' || !Number.isFinite(price) || price <= 0) errors.price = 'Harga harus lebih dari 0';
  const stock = Number(form.stock);
  if (form.stock === '') errors.stock = 'Stok wajib diisi (boleh 0)';
  else if (!Number.isInteger(stock) || stock < 0) errors.stock = 'Stok harus bilangan bulat 0 atau lebih';
  if (imageCount === 0) errors.images = 'Produk harus memiliki minimal 1 foto';
  else if (imageCount > MAX_IMAGES) errors.images = `Maksimal ${MAX_IMAGES} foto produk`;
  return errors;
}

/** Pratinjau file lokal; object URL dibuat saat tampil dan dilepas saat dihapus. */
function FilePreview({ file, alt }) {
  const [url, setUrl] = useState('');
  useEffect(() => {
    const objectUrl = URL.createObjectURL(file);
    setUrl(objectUrl);
    return () => URL.revokeObjectURL(objectUrl);
  }, [file]);
  return url ? <img src={url} alt={alt} className="h-full w-full object-cover" /> : null;
}

function ImageTile({ label, badge, onRemove, children }) {
  return (
    <li className="relative aspect-square overflow-hidden rounded-lg border border-gray-200 bg-gray-100">
      {children}
      {badge && <span className="absolute bottom-1 left-1 rounded bg-black/50 px-1.5 py-0.5 text-xs text-white">{badge}</span>}
      <button
        type="button"
        onClick={onRemove}
        aria-label={label}
        className="absolute right-1 top-1 flex h-7 w-7 items-center justify-center rounded-full bg-black/50 text-white hover:bg-black/70"
      >
        <span aria-hidden="true">×</span>
      </button>
    </li>
  );
}

function FieldError({ id, message }) {
  return message ? <p id={id} className="mt-1 text-sm text-brand-700">{message}</p> : null;
}

/**
 * Form tambah/ubah produk. Dipasang saat dibuka (state awal dari `product`) dan dilepas saat ditutup, sehingga
 * render ulang induk tidak menghapus isian. Gambar dikirim sebagai file multipart bersama `productData`; saat
 * mengubah, `existingImageUrls` berisi gambar lama yang dipertahankan (yang lain dihapus server).
 */
export default function ProductFormModal({ product, storeId, categories, onClose, onSaved, onCategoryCreated }) {
  const isEdit = Boolean(product?.productId);
  const [form, setForm] = useState(() => toForm(product));
  const [keptImages, setKeptImages] = useState(() => product?.imageUrls ?? []);
  const [newImages, setNewImages] = useState([]);
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [saving, setSaving] = useState(false);
  const [newCategory, setNewCategory] = useState(null); // null = isian kategori baru tersembunyi
  const [categoryError, setCategoryError] = useState('');
  const [addingCategory, setAddingCategory] = useState(false);
  // Stok saat form dibuka; server menolak (409) bila stok sudah berubah (checkout) sejak itu.
  const [originalStock, setOriginalStock] = useState(() => product?.stock ?? null);
  const [staleStock, setStaleStock] = useState(false);
  const [reloadingStock, setReloadingStock] = useState(false);
  const nextImageId = useRef(0);

  const generalCategories = useCategoryStore((s) => s.generalCategories);
  const fetchGeneralCategories = useCategoryStore((s) => s.fetchGeneralCategories);
  useEffect(() => {
    fetchGeneralCategories();
  }, [fetchGeneralCategories]);
  const generalOptions = generalCategories.length
    ? generalCategories
    : [{ value: form.generalCategory, displayName: form.generalCategory === 'LAINNYA' ? 'Lainnya' : form.generalCategory }];

  const imageCount = keptImages.length + newImages.length;

  const handleChange = (event) => {
    const { name, value, type, checked } = event.target;
    setForm((prev) => ({ ...prev, [name]: type === 'checkbox' ? checked : value }));
    setErrors((prev) => (prev[name] ? { ...prev, [name]: undefined } : prev));
  };

  const handleFiles = (event) => {
    const files = Array.from(event.target.files ?? []);
    event.target.value = '';
    const problems = [];
    const accepted = [];
    for (const file of files) {
      if (!ACCEPTED_TYPES.includes(file.type)) problems.push(`File harus berupa gambar JPG, PNG, WEBP, atau GIF: ${file.name}`);
      else if (file.size > MAX_IMAGE_BYTES) problems.push(`Ukuran file maksimal 5MB per gambar: ${file.name}`);
      else accepted.push(file);
    }
    const room = Math.max(0, MAX_IMAGES - imageCount);
    if (accepted.length > room) problems.push(`Maksimal ${MAX_IMAGES} foto produk`);
    const added = accepted.slice(0, room).map((file) => ({ id: nextImageId.current++, file }));
    setNewImages((prev) => [...prev, ...added]);
    setErrors((prev) => ({ ...prev, images: problems.join('. ') || undefined }));
  };

  const addCategory = async () => {
    const name = (newCategory ?? '').trim();
    if (!name) {
      setCategoryError('Nama kategori wajib diisi');
      return;
    }
    setAddingCategory(true);
    setCategoryError('');
    try {
      const created = unwrap(await categoryAPI.create({ namaCategory: name, idToko: storeId }));
      onCategoryCreated?.(created);
      setForm((prev) => ({ ...prev, idCategory: String(created.idCategory) }));
      setNewCategory(null);
    } catch (err) {
      setCategoryError(getErrorMessage(err, 'Kategori belum bisa ditambahkan.'));
    } finally {
      setAddingCategory(false);
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    const found = validate(form, imageCount);
    setErrors(found);
    setSubmitError('');
    if (Object.keys(found).length > 0) return;

    const data = {
      productName: form.productName.trim(),
      description: form.description.trim(),
      price: Number(form.price),
      stock: Number(form.stock),
      idCategory: form.idCategory ? Number(form.idCategory) : null,
      generalCategory: form.generalCategory,
      isActive: form.isActive,
      ...(isEdit ? { existingImageUrls: keptImages, originalStock } : { idToko: storeId }),
    };
    const formData = new FormData();
    formData.append('productData', JSON.stringify(data));
    newImages.forEach(({ file }) => formData.append('images', file));

    setSaving(true);
    try {
      const saved = unwrap(isEdit ? await productAPI.update(product.productId, formData) : await productAPI.create(formData));
      onSaved(saved);
    } catch (err) {
      const { imageUrls, existingImageUrls, ...fields } = getFieldErrors(err);
      setErrors({ ...fields, images: imageUrls || existingImageUrls });
      const message = getErrorMessage(err, 'Produk belum bisa disimpan. Silakan coba lagi.');
      setSubmitError(message);
      setStaleStock(isEdit && err?.response?.status === 409 && /stok berubah/i.test(message));
      setSaving(false);
    }
  };

  // Ambil stok terbaru tanpa membuang isian lain, lalu jadikan nilai awal yang baru.
  const reloadStock = async () => {
    setReloadingStock(true);
    try {
      const fresh = unwrap(await productAPI.getById(product.productId));
      const stock = fresh?.stock ?? 0;
      setOriginalStock(stock);
      setForm((prev) => ({ ...prev, stock: String(stock) }));
      setStaleStock(false);
      setSubmitError('');
    } catch (err) {
      setSubmitError(getErrorMessage(err, 'Stok terbaru belum bisa dimuat. Silakan coba lagi.'));
    } finally {
      setReloadingStock(false);
    }
  };

  const describedBy = (name) => (errors[name] ? `product-${name}-error` : undefined);

  return (
    <Modal
      open
      onClose={saving ? undefined : onClose}
      title={isEdit ? 'Ubah Produk' : 'Tambah Produk'}
      size="lg"
      footer={
        <>
          <Button variant="secondary" onClick={onClose} disabled={saving}>Batal</Button>
          <Button type="submit" form="product-form" loading={saving}>Simpan Produk</Button>
        </>
      }
    >
      <form id="product-form" onSubmit={handleSubmit} noValidate className="space-y-5">
        {submitError && (
          <div role="alert" className="rounded-lg border border-brand-200 bg-brand-50 p-3 text-sm text-brand-800">
            <p>{submitError}</p>
            {staleStock && (
              <Button size="sm" variant="secondary" className="mt-2" onClick={reloadStock} loading={reloadingStock}>
                Muat ulang stok
              </Button>
            )}
          </div>
        )}

        <div>
          <label htmlFor="product-name" className={LABEL}>Nama Produk <span aria-hidden="true">*</span></label>
          <input id="product-name" name="productName" value={form.productName} onChange={handleChange} maxLength={255}
            required aria-invalid={Boolean(errors.productName)} aria-describedby={describedBy('productName')} className={FIELD} />
          <FieldError id="product-productName-error" message={errors.productName} />
        </div>

        <div>
          <label htmlFor="product-description" className={LABEL}>Deskripsi</label>
          <textarea id="product-description" name="description" rows={4} value={form.description} onChange={handleChange}
            maxLength={MAX_DESCRIPTION} aria-describedby="product-description-hint" className={FIELD}
            placeholder="Bahan, ukuran, warna, cara perawatan, dan keunggulan produk" />
          <p id="product-description-hint" className="mt-1 text-xs text-gray-500">{form.description.length}/{MAX_DESCRIPTION} karakter</p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="product-price" className={LABEL}>Harga (Rp) <span aria-hidden="true">*</span></label>
            <input id="product-price" name="price" type="number" inputMode="numeric" min="1" step="any" value={form.price}
              onChange={handleChange} required aria-invalid={Boolean(errors.price)} aria-describedby={describedBy('price')} className={FIELD} />
            <FieldError id="product-price-error" message={errors.price} />
          </div>
          <div>
            <label htmlFor="product-stock" className={LABEL}>Stok <span aria-hidden="true">*</span></label>
            <input id="product-stock" name="stock" type="number" inputMode="numeric" min="0" step="1" value={form.stock}
              onChange={handleChange} required aria-invalid={Boolean(errors.stock)} aria-describedby={describedBy('stock')} className={FIELD} />
            <FieldError id="product-stock-error" message={errors.stock} />
          </div>
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="product-category" className={LABEL}>Kategori Toko</label>
            <select id="product-category" name="idCategory" value={form.idCategory} onChange={handleChange} className={FIELD}>
              <option value="">Tanpa kategori</option>
              {categories.map((c) => <option key={c.idCategory} value={String(c.idCategory)}>{c.namaCategory}</option>)}
            </select>
            {newCategory === null ? (
              <button type="button" onClick={() => setNewCategory('')} className="mt-1 text-sm font-medium text-brand-700 hover:underline">
                + Kategori baru
              </button>
            ) : (
              <div className="mt-2">
                <div className="flex gap-2">
                  <input aria-label="Nama kategori baru" value={newCategory} onChange={(e) => setNewCategory(e.target.value)}
                    onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); addCategory(); } }} className={FIELD} />
                  <Button size="sm" onClick={addCategory} loading={addingCategory}>Tambah</Button>
                  <Button size="sm" variant="ghost" aria-label="Batal menambah kategori"
                    onClick={() => { setNewCategory(null); setCategoryError(''); }}>×</Button>
                </div>
                <FieldError id="product-new-category-error" message={categoryError} />
              </div>
            )}
          </div>
          <div>
            <label htmlFor="product-general" className={LABEL}>Kategori Umum <span aria-hidden="true">*</span></label>
            <select id="product-general" name="generalCategory" value={form.generalCategory} onChange={handleChange} className={FIELD}>
              {generalOptions.map((g) => <option key={g.value} value={g.value}>{g.displayName}</option>)}
            </select>
          </div>
        </div>

        <div className="flex items-start gap-3">
          <input id="product-active" name="isActive" type="checkbox" checked={form.isActive} onChange={handleChange}
            className="mt-0.5 h-5 w-5 rounded border-gray-300 accent-brand-600" />
          <label htmlFor="product-active" className="text-sm text-gray-800">
            Tampilkan di katalog (produk aktif)
            <span className="block text-xs text-gray-500">Produk nonaktif tidak terlihat dan tidak bisa dibeli pembeli.</span>
          </label>
        </div>

        <fieldset aria-describedby="product-images-hint">
          <legend className={LABEL}>Foto Produk <span aria-hidden="true">*</span></legend>
          <p id="product-images-hint" className="mb-2 text-xs text-gray-500">
            {imageCount}/{MAX_IMAGES} foto · JPG, PNG, WEBP, atau GIF · maks. 5MB per foto
          </p>
          {imageCount > 0 && (
            <ul className="mb-3 grid grid-cols-3 gap-3 sm:grid-cols-5">
              {keptImages.map((url, i) => (
                <ImageTile key={url} label={`Hapus gambar ${i + 1}`}
                  onRemove={() => setKeptImages((prev) => prev.filter((u) => u !== url))}>
                  <img src={assetUrl(url)} alt={`Foto produk ${i + 1}`} loading="lazy" className="h-full w-full object-cover" />
                </ImageTile>
              ))}
              {newImages.map((img, i) => (
                <ImageTile key={img.id} label={`Hapus gambar baru ${i + 1}`} badge="Baru"
                  onRemove={() => setNewImages((prev) => prev.filter((x) => x.id !== img.id))}>
                  <FilePreview file={img.file} alt={`Foto baru ${i + 1}`} />
                </ImageTile>
              ))}
            </ul>
          )}
          <label htmlFor="product-images" className="mb-1 block text-sm text-gray-700">Tambah foto</label>
          <input id="product-images" type="file" multiple accept={ACCEPTED_TYPES.join(',')} onChange={handleFiles}
            disabled={imageCount >= MAX_IMAGES} aria-describedby={describedBy('images')}
            className="block w-full text-sm text-gray-700 file:mr-3 file:rounded-lg file:border-0 file:bg-brand-50 file:px-4 file:py-2 file:font-medium file:text-brand-700 hover:file:bg-brand-100 disabled:opacity-50" />
          <FieldError id="product-images-error" message={errors.images} />
        </fieldset>
      </form>
    </Modal>
  );
}
