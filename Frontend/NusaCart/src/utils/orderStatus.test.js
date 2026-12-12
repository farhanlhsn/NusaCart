import { describe, expect, it } from 'vitest';
import { ORDER_STATUS_LABEL, PAYMENT_STATUS_LABEL, statusBadgeClass } from './orderStatus';

const ORDER_STATUSES = ['PENDING_PAYMENT', 'PAID', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED'];
const PAYMENT_STATUSES = ['UNPAID', 'WAITING_CONFIRMATION', 'PAID', 'REFUND_REQUIRED', 'CANCELLED'];

describe('ORDER_STATUS_LABEL', () => {
  it('setiap OrderStatus punya label Indonesia', () => {
    for (const status of ORDER_STATUSES) {
      expect(ORDER_STATUS_LABEL[status], status).toBeTruthy();
    }
    expect(ORDER_STATUS_LABEL).toEqual({
      PENDING_PAYMENT: 'Menunggu Pembayaran',
      PAID: 'Dibayar',
      PROCESSING: 'Diproses',
      SHIPPED: 'Dikirim',
      DELIVERED: 'Sampai Tujuan',
      COMPLETED: 'Selesai',
      CANCELLED: 'Dibatalkan',
    });
  });
});

describe('PAYMENT_STATUS_LABEL', () => {
  it('sesuai kontrak PaymentStatus', () => {
    expect(Object.keys(PAYMENT_STATUS_LABEL).sort()).toEqual([...PAYMENT_STATUSES].sort());
    expect(PAYMENT_STATUS_LABEL).toEqual({
      UNPAID: 'Belum Dibayar',
      WAITING_CONFIRMATION: 'Menunggu Konfirmasi Seller',
      PAID: 'Lunas',
      REFUND_REQUIRED: 'Perlu Pengembalian Dana',
      CANCELLED: 'Dibatalkan',
    });
  });
});

describe('statusBadgeClass', () => {
  it('memberi kelas badge untuk setiap status pesanan dan pembayaran', () => {
    for (const status of [...ORDER_STATUSES, ...PAYMENT_STATUSES]) {
      expect(statusBadgeClass(status), status).toMatch(/bg-\S+/);
    }
  });

  it('status yang berbeda makna punya warna berbeda', () => {
    expect(statusBadgeClass('COMPLETED')).not.toBe(statusBadgeClass('CANCELLED'));
    expect(statusBadgeClass('PENDING_PAYMENT')).not.toBe(statusBadgeClass('COMPLETED'));
  });

  it('status tak dikenal memakai warna netral', () => {
    expect(statusBadgeClass('ENTAH')).toBe(statusBadgeClass(undefined));
    expect(statusBadgeClass('ENTAH')).toContain('bg-gray-100');
  });
});
