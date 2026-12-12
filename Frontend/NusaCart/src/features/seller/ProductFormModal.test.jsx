import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    productAPI: { create: vi.fn(), update: vi.fn(), getById: vi.fn() },
    categoryAPI: { create: vi.fn() },
    generalCategoryAPI: { getAll: vi.fn() },
  };
});

import { categoryAPI, generalCategoryAPI, productAPI } from '../../services/api';
import useCategoryStore from '../../stores/categoryStore';
import ProductFormModal from './ProductFormModal';

const GENERAL = [
  { value: 'MAKANAN_MINUMAN', displayName: 'Makanan & Minuman' },
  { value: 'LAINNYA', displayName: 'Lainnya' },
];

const imageFile = (name = 'kopi.jpg', size = 1024) => {
  const file = new File(['x'], name, { type: 'image/jpeg' });
  Object.defineProperty(file, 'size', { value: size });
  return file;
};

const sentProduct = (formData) => JSON.parse(formData.get('productData'));

const originalCreate = URL.createObjectURL;
const originalRevoke = URL.revokeObjectURL;

beforeEach(() => {
  vi.clearAllMocks();
  URL.createObjectURL = vi.fn(() => 'blob:preview');
  URL.revokeObjectURL = vi.fn();
  useCategoryStore.getState().resetStore();
  generalCategoryAPI.getAll.mockResolvedValue({ data: GENERAL });
});

afterEach(() => {
  // Lepas komponen (dan object URL-nya) sebelum fungsi URL asli dipulihkan.
  cleanup();
  URL.createObjectURL = originalCreate;
  URL.revokeObjectURL = originalRevoke;
});

const baseProps = (over = {}) => ({
  product: null,
  storeId: 3,
  categories: [{ idCategory: 7, namaCategory: 'Kopi' }],
  onClose: vi.fn(),
  onSaved: vi.fn(),
  onCategoryCreated: vi.fn(),
  ...over,
});

describe('ProductFormModal', () => {
  it('stok 0 valid untuk produk baru dan data dikirim sebagai multipart', async () => {
    productAPI.create.mockResolvedValue({ data: { productId: 11 } });
    const props = baseProps();
    render(<ProductFormModal {...props} />);

    fireEvent.change(screen.getByLabelText(/Nama Produk/), { target: { value: 'Kopi Gayo' } });
    fireEvent.change(screen.getByLabelText(/Harga/), { target: { value: '25000' } });
    fireEvent.change(screen.getByLabelText(/Stok/), { target: { value: '0' } });
    fireEvent.change(screen.getByLabelText(/Kategori Toko/), { target: { value: '7' } });
    fireEvent.change(screen.getByLabelText(/Tambah foto/), { target: { files: [imageFile()] } });
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Produk' }));

    await waitFor(() => expect(productAPI.create).toHaveBeenCalledTimes(1));
    const formData = productAPI.create.mock.calls[0][0];
    expect(sentProduct(formData)).toEqual({
      productName: 'Kopi Gayo',
      description: '',
      price: 25000,
      stock: 0,
      idCategory: 7,
      generalCategory: 'LAINNYA',
      isActive: true,
      idToko: 3,
    });
    expect(formData.getAll('images')).toHaveLength(1);
    await waitFor(() => expect(props.onSaved).toHaveBeenCalled());
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('ubah produk berstok 0 mengirim existingImageUrls berisi gambar yang dipertahankan', async () => {
    productAPI.update.mockResolvedValue({ data: { productId: 5 } });
    const product = {
      productId: 5,
      productName: 'Teh Hijau',
      description: 'Segar',
      price: 15000,
      stock: 0,
      idCategory: null,
      generalCategory: 'MAKANAN_MINUMAN',
      isActive: true,
      imageUrls: ['/uploads/products/a.jpg', '/uploads/products/b.jpg'],
    };
    const props = baseProps({ product });
    render(<ProductFormModal {...props} />);

    expect(screen.getByLabelText(/Stok/)).toHaveValue(0);
    fireEvent.click(screen.getByRole('button', { name: 'Hapus gambar 1' }));
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Produk' }));

    await waitFor(() => expect(productAPI.update).toHaveBeenCalledTimes(1));
    const [id, formData] = productAPI.update.mock.calls[0];
    expect(id).toBe(5);
    expect(sentProduct(formData)).toMatchObject({
      productName: 'Teh Hijau',
      stock: 0,
      price: 15000,
      generalCategory: 'MAKANAN_MINUMAN',
      existingImageUrls: ['/uploads/products/b.jpg'],
      originalStock: 0,
    });
    expect(formData.getAll('images')).toHaveLength(0);
  });

  it('stok berubah sejak form dibuka (409): pesan server, muat ulang stok terbaru, lalu simpan dengan stok awal baru', async () => {
    const conflict = Object.assign(new Error('x'), {
      response: { status: 409, data: { status: 'error', code: 'CONFLICT', message: 'Stok berubah sejak formulir dibuka. Muat ulang lalu coba lagi.' } },
    });
    productAPI.update.mockRejectedValueOnce(conflict).mockResolvedValueOnce({ data: { productId: 5 } });
    productAPI.getById.mockResolvedValue({ data: { productId: 5, stock: 7 } });
    const product = {
      productId: 5, productName: 'Teh Hijau', description: '', price: 15000, stock: 10, idCategory: null,
      generalCategory: 'LAINNYA', isActive: true, imageUrls: ['/uploads/products/a.jpg'],
    };
    const props = baseProps({ product });
    render(<ProductFormModal {...props} />);

    fireEvent.change(screen.getByLabelText(/Stok/), { target: { value: '20' } });
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Produk' }));
    expect(await screen.findByText('Stok berubah sejak formulir dibuka. Muat ulang lalu coba lagi.')).toBeInTheDocument();
    expect(sentProduct(productAPI.update.mock.calls[0][1])).toMatchObject({ stock: 20, originalStock: 10 });

    fireEvent.click(screen.getByRole('button', { name: 'Muat ulang stok' }));
    await waitFor(() => expect(screen.getByLabelText(/Stok/)).toHaveValue(7));
    expect(productAPI.getById).toHaveBeenCalledWith(5);

    fireEvent.click(screen.getByRole('button', { name: 'Simpan Produk' }));
    await waitFor(() => expect(props.onSaved).toHaveBeenCalled());
    expect(sentProduct(productAPI.update.mock.calls[1][1])).toMatchObject({ stock: 7, originalStock: 7 });
  });

  it('mengetik di input nama tidak me-remount input (fokus tetap) walau induk dirender ulang', () => {
    const props = baseProps();
    const { rerender } = render(<ProductFormModal {...props} />);

    const input = screen.getByLabelText(/Nama Produk/);
    input.focus();
    fireEvent.change(input, { target: { value: 'K' } });
    fireEvent.change(input, { target: { value: 'Kopi' } });
    // Induk dirender ulang dengan props baru (mis. daftar kategori diperbarui).
    rerender(<ProductFormModal {...props} categories={[...props.categories, { idCategory: 8, namaCategory: 'Teh' }]} />);

    const after = screen.getByLabelText(/Nama Produk/);
    expect(after).toBe(input);
    expect(after).toHaveFocus();
    expect(after).toHaveValue('Kopi');
  });

  it('stok kosong/negatif dan file > 5MB ditolak dengan pesan yang benar tanpa memanggil API', async () => {
    render(<ProductFormModal {...baseProps()} />);

    fireEvent.change(screen.getByLabelText(/Tambah foto/), { target: { files: [imageFile('besar.jpg', 6 * 1024 * 1024)] } });
    expect(await screen.findByText('Ukuran file maksimal 5MB per gambar: besar.jpg')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Nama Produk/), { target: { value: 'Kopi' } });
    fireEvent.change(screen.getByLabelText(/Harga/), { target: { value: '1000' } });
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Produk' }));
    expect(await screen.findByText('Stok wajib diisi (boleh 0)')).toBeInTheDocument();
    expect(screen.getByText('Produk harus memiliki minimal 1 foto')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Stok/), { target: { value: '-1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Produk' }));
    expect(await screen.findByText('Stok harus bilangan bulat 0 atau lebih')).toBeInTheDocument();
    expect(productAPI.create).not.toHaveBeenCalled();
  });

  it('kategori baru dari dalam form langsung terpilih tanpa kehilangan isian', async () => {
    categoryAPI.create.mockResolvedValue({ data: { idCategory: 9, namaCategory: 'Gula Aren' } });
    const props = baseProps();
    const { rerender } = render(<ProductFormModal {...props} />);
    fireEvent.change(screen.getByLabelText(/Nama Produk/), { target: { value: 'Gula Semut' } });

    fireEvent.click(screen.getByRole('button', { name: '+ Kategori baru' }));
    fireEvent.change(screen.getByLabelText('Nama kategori baru'), { target: { value: 'Gula Aren' } });
    fireEvent.click(screen.getByRole('button', { name: 'Tambah' }));

    await waitFor(() => expect(categoryAPI.create).toHaveBeenCalledWith({ namaCategory: 'Gula Aren', idToko: 3 }));
    expect(props.onCategoryCreated).toHaveBeenCalledWith({ idCategory: 9, namaCategory: 'Gula Aren' });
    rerender(<ProductFormModal {...props} categories={[...props.categories, { idCategory: 9, namaCategory: 'Gula Aren' }]} />);

    expect(screen.getByLabelText(/Kategori Toko/)).toHaveValue('9');
    expect(screen.getByLabelText(/Nama Produk/)).toHaveValue('Gula Semut');
  });
});
