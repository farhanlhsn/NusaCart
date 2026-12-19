import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    sellerOrderAPI: { list: vi.fn(), process: vi.fn() },
    productAPI: { my: vi.fn() },
  };
});

import { productAPI, sellerOrderAPI } from '../services/api';
import useSellerStore from './sellerStore';

const pageOf = (content, { page = 0, totalPages = 1 } = {}) => ({
  data: { content, page, size: 10, totalElements: content.length, totalPages },
});

const deferred = () => {
  let resolve;
  const promise = new Promise((r) => {
    resolve = r;
  });
  return { promise, resolve };
};

beforeEach(() => {
  // reset (bukan clear): antrean mockResolvedValueOnce yang belum terpakai tidak bocor ke tes berikutnya.
  vi.resetAllMocks();
  useSellerStore.setState(useSellerStore.getInitialState(), true);
});

describe('sellerStore: pesanan', () => {
  it('fetchOrders menyimpan halaman beserta query-nya; respons lama yang datang belakangan diabaikan', async () => {
    const slow = deferred();
    sellerOrderAPI.list
      .mockImplementationOnce(() => slow.promise)
      .mockResolvedValueOnce(pageOf([{ id: 2 }], { page: 1, totalPages: 2 }));

    const first = useSellerStore.getState().fetchOrders({ status: 'PAID', page: 0 });
    await useSellerStore.getState().fetchOrders({ status: 'PAID', page: 1 });
    slow.resolve(pageOf([{ id: 1 }]));
    await first;

    const state = useSellerStore.getState();
    expect(state.orders).toEqual([{ id: 2 }]);
    expect(state.ordersQuery).toEqual({ status: 'PAID', page: 1 });
    expect(state.orderPage).toMatchObject({ currentPage: 1, totalPages: 2 });
    expect(state.ordersLoading).toBe(false);
    expect(sellerOrderAPI.list).toHaveBeenLastCalledWith({ status: 'PAID', page: 1, size: 10 });
  });

  it('runOrderAction mengganti pesanan di tempat lalu memuat ulang halaman yang sama dari server', async () => {
    sellerOrderAPI.list.mockResolvedValueOnce(pageOf([{ id: 5, orderStatus: 'PAID' }, { id: 6, orderStatus: 'PAID' }]));
    await useSellerStore.getState().fetchOrders({ status: 'PAID', page: 0 });

    const refetch = deferred();
    sellerOrderAPI.list.mockImplementationOnce(() => refetch.promise);
    sellerOrderAPI.process.mockResolvedValue({ data: { id: 5, orderStatus: 'PROCESSING' } });

    const updated = await useSellerStore.getState().runOrderAction(5, 'process');

    expect(updated).toEqual({ id: 5, orderStatus: 'PROCESSING' });
    expect(sellerOrderAPI.process).toHaveBeenCalledWith(5);
    // Umpan balik langsung sebelum halaman dimuat ulang
    expect(useSellerStore.getState().orders[0]).toEqual({ id: 5, orderStatus: 'PROCESSING' });
    expect(useSellerStore.getState().busyOrderId).toBeNull();
    expect(sellerOrderAPI.list).toHaveBeenCalledTimes(2);
    expect(sellerOrderAPI.list).toHaveBeenLastCalledWith({ status: 'PAID', page: 0, size: 10 });

    refetch.resolve(pageOf([{ id: 6, orderStatus: 'PAID' }]));
    await vi.waitFor(() => expect(useSellerStore.getState().orders).toEqual([{ id: 6, orderStatus: 'PAID' }]));
  });

  it('aksi yang gagal melempar error, tidak memuat ulang, dan melepas busyOrderId', async () => {
    sellerOrderAPI.list.mockResolvedValueOnce(pageOf([{ id: 5, orderStatus: 'PAID' }]));
    await useSellerStore.getState().fetchOrders({ status: '', page: 0 });
    const failure = { response: { status: 409, data: { message: 'Pesanan sedang diproses, silakan coba lagi.' } } };
    sellerOrderAPI.process.mockRejectedValue(failure);

    await expect(useSellerStore.getState().runOrderAction(5, 'process')).rejects.toBe(failure);

    expect(sellerOrderAPI.list).toHaveBeenCalledTimes(1);
    expect(useSellerStore.getState().orders).toEqual([{ id: 5, orderStatus: 'PAID' }]);
    expect(useSellerStore.getState().busyOrderId).toBeNull();
  });
});

describe('sellerStore: produk', () => {
  it('fetchProducts memakai productAPI.my dengan pencarian dan paginasi server', async () => {
    productAPI.my.mockResolvedValue({ data: { content: [{ productId: 1 }], page: 2, size: 10, totalElements: 21, totalPages: 3 } });
    await useSellerStore.getState().fetchProducts({ search: 'kopi', page: 2 });

    expect(productAPI.my).toHaveBeenCalledWith({ search: 'kopi', page: 2, size: 10 });
    expect(useSellerStore.getState().products).toEqual([{ productId: 1 }]);
    expect(useSellerStore.getState().productPage).toMatchObject({ currentPage: 2, totalElements: 21, totalPages: 3 });
  });
});
