import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    productAPI: { list: vi.fn(), search: vi.fn() },
    tokoAPI: { search: vi.fn() },
    wishlistAPI: { getAll: vi.fn(), addProduct: vi.fn(), removeProduct: vi.fn() },
    reviewAPI: { getByProduct: vi.fn(), create: vi.fn(), update: vi.fn(), delete: vi.fn() },
  };
});

import { productAPI, tokoAPI, wishlistAPI, reviewAPI } from '../services/api';
import useSearchStore from './searchStore';
import useWishlistStore from './wishlistStore';
import useReviewStore from './reviewStore';
import useProductStore from './productStore';

const page = (content, extra = {}) => ({ data: { content, page: 0, size: 12, totalElements: content.length, totalPages: 1, ...extra } });
const deferred = () => {
  let resolve;
  const promise = new Promise((r) => (resolve = r));
  return { promise, resolve };
};

beforeEach(() => {
  vi.clearAllMocks();
  useSearchStore.getState().reset();
  useWishlistStore.getState().clearWishlist();
  useReviewStore.getState().resetStore();
  useProductStore.getState().resetStore();
});

describe('productStore', () => {
  it('membaca objek halaman backend (totalElements, bukan totalItems)', async () => {
    productAPI.list.mockResolvedValue(page([{ productId: 1 }], { page: 2, totalElements: 41, totalPages: 4 }));
    await useProductStore.getState().fetchProducts(2, 12);
    const { products, pagination } = useProductStore.getState();
    expect(products).toEqual([{ productId: 1 }]);
    expect(pagination).toMatchObject({ currentPage: 2, totalElements: 41, totalPages: 4 });
  });

  it('respons yang terlambat tidak menimpa permintaan yang lebih baru', async () => {
    const slow = deferred();
    productAPI.list.mockReturnValueOnce(slow.promise).mockResolvedValueOnce(page([{ productId: 2 }]));
    const first = useProductStore.getState().fetchProducts(0, 12);
    await useProductStore.getState().fetchProducts(1, 12);
    slow.resolve(page([{ productId: 1 }]));
    await first;
    expect(useProductStore.getState().products).toEqual([{ productId: 2 }]);
  });
});

describe('searchStore', () => {
  it('hasil pencarian terbaru selalu menang atas respons lama', async () => {
    const slow = deferred();
    productAPI.search.mockReturnValueOnce(slow.promise).mockResolvedValueOnce(page([{ productId: 9 }]));
    tokoAPI.search.mockResolvedValue(page([]));
    const first = useSearchStore.getState().fetchSearchResults('baju');
    await useSearchStore.getState().fetchSearchResults('celana');
    slow.resolve(page([{ productId: 1 }]));
    await first;
    expect(useSearchStore.getState().results).toEqual([{ productId: 9 }]);
    expect(productAPI.search).toHaveBeenLastCalledWith(expect.objectContaining({ name: 'celana' }));
  });

  it('memakai daftar produk berfilter bila ada filter, dan search bila tidak', async () => {
    productAPI.list.mockResolvedValue(page([]));
    productAPI.search.mockResolvedValue(page([]));
    tokoAPI.search.mockResolvedValue(page([]));
    await useSearchStore.getState().fetchSearchResults('baju', { minPrice: '1000' });
    expect(productAPI.list).toHaveBeenCalledWith(expect.objectContaining({ productName: 'baju', minPrice: '1000' }));
    await useSearchStore.getState().fetchSearchResults('baju');
    expect(productAPI.search).toHaveBeenCalledWith(expect.objectContaining({ name: 'baju' }));
  });
});

describe('wishlistStore', () => {
  it('membuka amplop respons dan tidak membuat produk palsu saat gagal', async () => {
    wishlistAPI.getAll.mockResolvedValueOnce({
      data: { status: 'success', message: 'ok', data: { wishlistId: 1, products: [{ productId: 7 }] } },
    });
    await useWishlistStore.getState().fetchWishlist();
    expect(useWishlistStore.getState().wishlistItems).toEqual([{ productId: 7 }]);

    wishlistAPI.addProduct.mockRejectedValueOnce({ response: { status: 500, data: { message: 'Gangguan' } } });
    await expect(useWishlistStore.getState().addToWishlist(8)).rejects.toBeTruthy();
    expect(useWishlistStore.getState().wishlistItems).toEqual([{ productId: 7 }]);
    expect(useWishlistStore.getState().pendingIds).toEqual([]);
  });

  it('menyimpan pesan galat saat daftar gagal dimuat dan tetap kosong', async () => {
    wishlistAPI.getAll.mockRejectedValueOnce(new Error('putus'));
    await useWishlistStore.getState().fetchWishlist();
    const state = useWishlistStore.getState();
    expect(state.error).toMatch(/belum bisa dimuat/);
    expect(state.wishlistItems).toEqual([]);
  });
});

describe('reviewStore', () => {
  it('meneruskan pesan 409/422 backend dan membersihkan status mengirim', async () => {
    reviewAPI.create.mockRejectedValueOnce({
      response: { status: 409, data: { status: 'error', code: 'CONFLICT', message: 'Anda sudah mengulas produk ini' } },
    });
    await expect(useReviewStore.getState().createReview({ productId: 3, rating: 5, comment: 'Bagus' })).rejects.toBeTruthy();
    expect(useReviewStore.getState().error).toBe('Anda sudah mengulas produk ini');
    expect(useReviewStore.getState().submitting).toBe(false);
  });

  it('menghapus ulasan lalu memuat ulang daftar', async () => {
    reviewAPI.delete.mockResolvedValueOnce({ status: 204, data: '' });
    reviewAPI.getByProduct.mockResolvedValueOnce({ data: [] });
    await useReviewStore.getState().deleteReview(11, 3);
    expect(reviewAPI.delete).toHaveBeenCalledWith(11);
    expect(reviewAPI.getByProduct).toHaveBeenCalledWith(3);
    expect(useReviewStore.getState().getReviewsByProduct(3)).toEqual([]);
  });
});
