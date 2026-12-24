/** Urutan status pesanan sesuai siklus (kontrak OrderStatus). */
export const ORDER_STATUSES = ['PENDING_PAYMENT', 'PAID', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'COMPLETED', 'CANCELLED'];

export const ORDER_STATUS_LABEL = {
  PENDING_PAYMENT: 'Menunggu Pembayaran',
  PAID: 'Dibayar',
  PROCESSING: 'Diproses',
  SHIPPED: 'Dikirim',
  DELIVERED: 'Sampai Tujuan',
  COMPLETED: 'Selesai',
  CANCELLED: 'Dibatalkan',
};

export const PAYMENT_STATUS_LABEL = {
  UNPAID: 'Belum Dibayar',
  WAITING_CONFIRMATION: 'Menunggu Konfirmasi Seller',
  PAID: 'Lunas',
  REFUND_REQUIRED: 'Perlu Pengembalian Dana',
  CANCELLED: 'Dibatalkan',
};

const BADGE_BASE = 'inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium';

const BADGE_COLOR = {
  PENDING_PAYMENT: 'bg-amber-100 text-amber-800',
  UNPAID: 'bg-amber-100 text-amber-800',
  WAITING_CONFIRMATION: 'bg-orange-100 text-orange-800',
  PAID: 'bg-blue-100 text-blue-800',
  PROCESSING: 'bg-indigo-100 text-indigo-800',
  SHIPPED: 'bg-purple-100 text-purple-800',
  DELIVERED: 'bg-teal-100 text-teal-800',
  COMPLETED: 'bg-green-100 text-green-800',
  CANCELLED: 'bg-gray-200 text-gray-700',
  REFUND_REQUIRED: 'bg-brand-100 text-brand-800',
};

const NEUTRAL = 'bg-gray-100 text-gray-700';

/** Kelas Tailwind badge untuk status pesanan maupun pembayaran. */
export function statusBadgeClass(status) {
  return `${BADGE_BASE} ${BADGE_COLOR[status] ?? NEUTRAL}`;
}

/** Panduan untuk pesanan yang dibatalkan setelah (mungkin) dibayar: pengembalian dana dilakukan penjual. */
export const REFUND_NOTE = 'Dana Anda akan dikembalikan oleh penjual; hubungi penjual lewat chat.';

/** Tautan chat ke toko penjual pesanan; null bila pesanan tidak membawa id toko. */
export const sellerChatPath = (order) => (order?.storeId != null ? `/chat?toko=${encodeURIComponent(order.storeId)}` : null);
