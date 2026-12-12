import { useState, useCallback, useRef, useEffect } from 'react';
import { Send, Paperclip, Smile, Package, ShoppingCart, X, Tag, Receipt } from 'lucide-react';
import { orderAPI, productAPI, unwrap, getErrorMessage } from '../services/api';
import { assetUrl } from '../config';
import { formatRupiah } from '../utils/format';
import { notify } from '../lib/notify';
import placeholder from '../assets/product-placeholder.svg';

const MAX_LENGTH = 2000;

const commonEmojis = [
  '😀', '😃', '😄', '😁', '😆', '😅', '😂', '🤣',
  '😊', '😇', '🙂', '🙃', '😉', '😌', '😍', '🥰',
  '😘', '😗', '😙', '😚', '😋', '😛', '😝', '😜',
  '🤪', '🤨', '🧐', '🤓', '😎', '🤩', '🥳', '😏',
  '😒', '😞', '😔', '😟', '😕', '🙁', '☹️', '😣',
  '😖', '😫', '😩', '🥺', '😢', '😭', '😤', '😠',
  '😡', '🤬', '🤯', '😳', '🥵', '🥶', '😱', '😨',
  '😰', '😥', '😓', '🤗', '🤔', '🤭', '🤫', '🤥',
  '😶', '😐', '😑', '😬', '🙄', '😯', '😦', '😧',
  '😮', '😲', '🥱', '😴', '🤤', '😪', '😵', '🤐',
  '🥴', '🤢', '🤮', '🤧', '😷', '🤒', '🤕', '🤑',
  '🤠', '😈', '👿', '👹', '👺', '🤡', '💩', '👻',
  '💀', '☠️', '👽', '👾', '🤖', '🎃', '😺', '😸',
  '😹', '😻', '😼', '😽', '🙀', '😿', '😾', '👋',
  '🤚', '🖐️', '✋', '🖖', '👌', '🤌', '🤏', '✌️',
  '🤞', '🤟', '🤘', '🤙', '👈', '👉', '👆', '🖕',
  '👇', '☝️', '👍', '👎', '👊', '✊', '🤛', '🤜',
  '👏', '🙌', '👐', '🤲', '🤝', '🙏', '✍️', '💅'
];

const STATUS_COLORS = {
  PENDING_PAYMENT: 'text-yellow-700 bg-yellow-50',
  PROCESSING: 'text-blue-700 bg-blue-50',
  SHIPPED: 'text-purple-700 bg-purple-50',
  DELIVERED: 'text-green-700 bg-green-50',
  COMPLETED: 'text-green-700 bg-green-50',
  CANCELLED: 'text-brand-700 bg-brand-50',
};
const statusColor = (status) => STATUS_COLORS[String(status ?? '').toUpperCase()] ?? 'text-gray-600 bg-gray-50';

const productImage = (product) => {
  const first = product.imageUrls?.[0] ?? product.imageUrl ?? product.images?.[0];
  return first ? assetUrl(first) : placeholder;
};

const belongsToToko = (order, tokoId) =>
  order.storeId === tokoId || order.items?.some((item) => item.storeId === tokoId);

/** Kotak input pesan dengan lampiran pesanan/produk toko lawan bicara dan pemilih emoji. */
export default function ChatInput({ onSendMessage, disabled = false, currentConversation }) {
  const [message, setMessage] = useState('');
  const [sending, setSending] = useState(false);
  const [showEmojiPicker, setShowEmojiPicker] = useState(false);
  const [showAttachmentMenu, setShowAttachmentMenu] = useState(false);
  const [attachmentData, setAttachmentData] = useState(null);
  const [loadingAttachment, setLoadingAttachment] = useState(false);
  const [selectedAttachment, setSelectedAttachment] = useState(null);
  const emojiPickerRef = useRef(null);
  const attachmentMenuRef = useRef(null);

  const tokoId = currentConversation?.tokoId ?? null;

  // Pesanan dan produk dimuat lokal (tidak menimpa productStore global).
  const fetchAttachmentData = useCallback(async () => {
    setLoadingAttachment(true);
    try {
      const [ordersRes, productsRes] = await Promise.all([
        orderAPI.getAll(),
        productAPI.list({ tokoId, page: 0, size: 15 }),
      ]);
      const orders = (unwrap(ordersRes) ?? []).filter((order) => belongsToToko(order, tokoId)).slice(0, 10);
      const productsPage = unwrap(productsRes);
      const products = Array.isArray(productsPage) ? productsPage : productsPage?.content ?? [];
      setAttachmentData({ orders, products: products.slice(0, 15) });
    } catch (error) {
      setAttachmentData(null);
      setShowAttachmentMenu(false);
      notify.error(getErrorMessage(error, 'Lampiran belum bisa dimuat. Silakan coba lagi.'), { id: 'chat-attachment' });
    } finally {
      setLoadingAttachment(false);
    }
  }, [tokoId]);

  const handleSubmit = useCallback(
    async (e) => {
      e.preventDefault();
      if ((!message.trim() && !selectedAttachment) || disabled || sending) return;
      setSending(true);
      try {
        await onSendMessage({ text: message.trim(), attachment: selectedAttachment });
        setMessage('');
        setSelectedAttachment(null);
        setShowEmojiPicker(false);
        setShowAttachmentMenu(false);
      } catch {
        // Isi input dipertahankan agar bisa dikirim ulang; galat sudah ditampilkan pemanggil.
      } finally {
        setSending(false);
      }
    },
    [message, selectedAttachment, disabled, sending, onSendMessage],
  );

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) handleSubmit(e);
  };

  const toggleAttachmentMenu = () => {
    const next = !showAttachmentMenu;
    setShowAttachmentMenu(next);
    if (next && !attachmentData) fetchAttachmentData();
  };

  const selectOrder = (order) => {
    setSelectedAttachment({ type: 'order', id: order.id, data: order });
    setShowAttachmentMenu(false);
  };
  const selectProduct = (product) => {
    setSelectedAttachment({ type: 'product', id: product.productId, data: product });
    setShowAttachmentMenu(false);
  };

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (emojiPickerRef.current && !emojiPickerRef.current.contains(event.target)) setShowEmojiPicker(false);
      if (attachmentMenuRef.current && !attachmentMenuRef.current.contains(event.target)) setShowAttachmentMenu(false);
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  const canSend = (message.trim() || selectedAttachment) && !disabled && !sending;
  const orders = attachmentData?.orders ?? [];
  const products = attachmentData?.products ?? [];

  return (
    <div className="border-t border-gray-200 bg-white p-3 shadow-lg">
      {selectedAttachment && (
        <div className="mb-3 rounded-lg border border-gray-200 bg-gray-50 p-3">
          <div className="mb-2 flex items-center justify-between">
            <span className="text-sm font-medium text-gray-700">
              {selectedAttachment.type === 'order' ? 'Lampiran Pesanan' : 'Lampiran Produk'}
            </span>
            <button
              type="button"
              onClick={() => setSelectedAttachment(null)}
              aria-label="Hapus lampiran"
              className="rounded-full p-1 hover:bg-gray-200"
            >
              <X className="h-4 w-4 text-gray-500" />
            </button>
          </div>
          {selectedAttachment.type === 'order' ? (
            <div className="flex items-center rounded border bg-white p-2">
              <div className="mr-3 flex h-10 w-10 items-center justify-center rounded-lg bg-green-100">
                <ShoppingCart className="h-5 w-5 text-green-600" />
              </div>
              <div className="min-w-0 flex-1">
                <div className="font-medium text-gray-900">Pesanan #{selectedAttachment.data.id}</div>
                <div className="text-sm text-gray-500">
                  {selectedAttachment.data.items?.length || 0} item • {formatRupiah(selectedAttachment.data.total)}
                </div>
              </div>
            </div>
          ) : (
            <div className="flex items-center rounded border bg-white p-2">
              <img
                loading="lazy"
                src={productImage(selectedAttachment.data)}
                alt={selectedAttachment.data.productName}
                className="mr-3 h-10 w-10 rounded-lg object-cover"
              />
              <div className="min-w-0 flex-1">
                <div className="truncate font-medium text-gray-900">{selectedAttachment.data.productName}</div>
                <div className="text-sm text-gray-500">
                  {formatRupiah(selectedAttachment.data.price)} • Stok: {selectedAttachment.data.stock}
                </div>
              </div>
            </div>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} className="flex items-end gap-2">
        {tokoId && (
          <div className="relative" ref={attachmentMenuRef}>
            <button
              type="button"
              onClick={toggleAttachmentMenu}
              aria-label="Lampirkan pesanan atau produk"
              aria-expanded={showAttachmentMenu}
              className={`rounded-xl p-3 hover:bg-gray-100 ${selectedAttachment ? 'bg-brand-50 text-brand-600' : ''}`}
            >
              <Paperclip className="h-5 w-5 text-gray-600" />
            </button>

            {showAttachmentMenu && (
              <div className="absolute bottom-full left-0 z-50 mb-2 max-h-96 w-[min(24rem,90vw)] overflow-y-auto rounded-xl border border-gray-200 bg-white py-3 shadow-lg">
                {loadingAttachment ? (
                  <div className="flex items-center justify-center p-4">
                    <div className="h-6 w-6 animate-spin rounded-full border-b-2 border-brand-600" />
                    <span className="ml-2 text-sm text-gray-600">Memuat data...</span>
                  </div>
                ) : (
                  <>
                    <div className="border-b border-gray-100 px-4 pb-3">
                      <h3 className="text-sm font-semibold text-gray-800">Lampirkan ke Pesan</h3>
                      <p className="mt-1 text-xs text-gray-500">Pilih pesanan atau produk untuk dilampirkan</p>
                    </div>

                    {orders.length > 0 && (
                      <div className="px-4 py-3">
                        <h4 className="mb-3 flex items-center text-xs font-semibold uppercase tracking-wide text-gray-600">
                          <Receipt className="mr-2 h-4 w-4 text-blue-600" aria-hidden="true" />
                          Pesanan Anda ({orders.length})
                        </h4>
                        <div className="space-y-2">
                          {orders.map((order) => (
                            <button
                              key={order.id}
                              type="button"
                              onClick={() => selectOrder(order)}
                              className="flex w-full items-center justify-between gap-2 rounded-lg border border-gray-100 p-3 text-left text-sm hover:border-blue-200 hover:bg-blue-50"
                            >
                              <span className="min-w-0">
                                <span className="block font-medium text-gray-900">Pesanan #{order.id}</span>
                                <span className="block text-xs text-gray-500">
                                  {order.items?.length || 0} item • {formatRupiah(order.total)}
                                </span>
                              </span>
                              <span className={`rounded-full px-2 py-1 text-xs font-medium ${statusColor(order.orderStatus)}`}>
                                {order.orderStatus}
                              </span>
                            </button>
                          ))}
                        </div>
                      </div>
                    )}

                    {products.length > 0 && (
                      <div className="border-t border-gray-100 px-4 py-3">
                        <h4 className="mb-3 flex items-center text-xs font-semibold uppercase tracking-wide text-gray-600">
                          <Tag className="mr-2 h-4 w-4 text-green-600" aria-hidden="true" />
                          Produk Toko ({products.length})
                        </h4>
                        <div className="space-y-2">
                          {products.map((product) => (
                            <button
                              key={product.productId}
                              type="button"
                              onClick={() => selectProduct(product)}
                              className="flex w-full items-center gap-3 rounded-lg border border-gray-100 p-3 text-left text-sm hover:border-green-200 hover:bg-green-50"
                            >
                              <img
                                loading="lazy"
                                src={productImage(product)}
                                alt=""
                                className="h-12 w-12 rounded-lg border border-gray-200 object-cover"
                              />
                              <span className="min-w-0 flex-1">
                                <span className="block truncate font-medium text-gray-900">{product.productName}</span>
                                <span className="block text-xs text-gray-500">
                                  {formatRupiah(product.price)} • Stok: {product.stock}
                                </span>
                              </span>
                            </button>
                          ))}
                        </div>
                      </div>
                    )}

                    {orders.length === 0 && products.length === 0 && (
                      <div className="px-4 py-8 text-center text-gray-500">
                        <Package className="mx-auto mb-3 h-8 w-8 text-gray-300" aria-hidden="true" />
                        <p className="text-sm font-medium text-gray-600">Tidak ada data ditemukan</p>
                        <p className="mt-1 text-xs text-gray-500">Belum ada pesanan atau produk dari toko ini</p>
                      </div>
                    )}
                  </>
                )}
              </div>
            )}
          </div>
        )}

        <textarea
          value={message}
          onChange={(e) => setMessage(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={selectedAttachment ? 'Tambahkan pesan (opsional)...' : 'Ketik pesan...'}
          aria-label="Pesan"
          maxLength={MAX_LENGTH}
          className="max-h-32 min-h-[48px] min-w-0 flex-1 resize-none rounded-2xl border border-gray-300 px-4 py-3 shadow-sm focus:border-transparent focus:outline-none focus:ring-2 focus:ring-brand-600"
          rows={1}
          autoComplete="off"
          spellCheck="false"
          disabled={disabled}
        />

        <div className="relative" ref={emojiPickerRef}>
          <button
            type="button"
            aria-label="Pilih emoji"
            className="rounded-xl p-3 hover:bg-gray-100"
            onClick={() => setShowEmojiPicker((v) => !v)}
          >
            <Smile className="h-5 w-5 text-gray-600" />
          </button>
          {showEmojiPicker && (
            <div className="absolute bottom-full right-0 z-50 mb-2 w-[min(20rem,90vw)] rounded-xl border border-gray-200 bg-white p-4 shadow-lg">
              <div className="mb-3 flex items-center justify-between">
                <h3 className="text-sm font-medium text-gray-700">Pilih Emoji</h3>
                <button
                  type="button"
                  onClick={() => setShowEmojiPicker(false)}
                  aria-label="Tutup pemilih emoji"
                  className="rounded-lg p-1 hover:bg-gray-100"
                >
                  <X className="h-4 w-4 text-gray-500" />
                </button>
              </div>
              <div className="grid max-h-48 grid-cols-8 gap-2 overflow-y-auto">
                {commonEmojis.map((emoji) => (
                  <button
                    key={emoji}
                    type="button"
                    onClick={() => setMessage((prev) => (prev + emoji).slice(0, MAX_LENGTH))}
                    className="rounded-lg p-2 text-lg hover:bg-gray-100"
                  >
                    {emoji}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>

        <button
          type="submit"
          aria-label="Kirim pesan"
          disabled={!canSend}
          className={`rounded-full p-3 shadow-lg transition-colors ${
            canSend ? 'bg-brand-600 text-white hover:bg-brand-700' : 'cursor-not-allowed bg-gray-200 text-gray-400'
          }`}
        >
          <Send className="h-5 w-5" />
        </button>
      </form>
    </div>
  );
}
