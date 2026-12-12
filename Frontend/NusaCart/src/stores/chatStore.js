import { create } from 'zustand';
import { chatAPI, tokoAPI, unwrap, getErrorMessage } from '../services/api';
import useAuthStore from './authStore';
import { assetUrl } from '../config';
import { getSessionGeneration } from './sessionGeneration';

export const ACTIVE_POLL_MS = 5000;
export const LIST_POLL_MS = 20000;
const LIST_EVERY_N_TICKS = LIST_POLL_MS / ACTIVE_POLL_MS;
const ATTACHMENT_LABEL = { order: 'Lampiran Pesanan', product: 'Lampiran Produk' };

/** ConversationDTO → bentuk yang dipakai UI. `id` = id user lawan bicara (kunci riwayat). */
const toConversation = (dto) => ({
  id: dto.partnerId,
  partnerId: dto.partnerId,
  partnerName: dto.partnerName,
  name: dto.tokoName || dto.partnerName || 'Pengguna',
  avatar: dto.partnerAvatar ? assetUrl(dto.partnerAvatar) : null,
  tokoId: dto.tokoId ?? null,
  tokoName: dto.tokoName ?? null,
  lastMessage: dto.lastMessage ?? '',
  lastMessageAt: dto.lastMessageAt ?? null,
});

/** BuyerSellerChatDTO → pesan UI. Pesan lama hanya punya `timestamp` "HH:mm". */
const toMessage = (dto, userId) => ({
  id: dto.chatId,
  text: dto.message,
  senderId: dto.senderId,
  senderType: dto.senderId === userId ? 'user' : 'partner',
  createdAt: dto.createdAt ?? null,
  timestamp: dto.timestamp ?? null,
  productId: dto.productId ?? null,
  orderId: dto.orderId ?? null,
});

const preview = (text) => (text.length > 80 ? `${text.slice(0, 80)}...` : text);

// Penjadwal polling (di luar state: bukan bagian dari data yang dirender).
let intervalId = null;
let polling = false;
let tick = 0;
const inFlightHistory = new Set();
let listRequest = null; // { generation, promise } permintaan daftar yang sedang berjalan

const isVisible = () => typeof document === 'undefined' || document.visibilityState !== 'hidden';
const clearTimer = () => {
  if (intervalId !== null) clearInterval(intervalId);
  intervalId = null;
};

const useChatStore = create((set, get) => {
  const pollActive = () => {
    const id = get().currentConversation?.id;
    if (id) get().fetchHistory(id, { silent: true });
  };

  // Muat pertama kali (`silent: false`) menampilkan spinner/galat; muat ulang dan polling selalu senyap.
  const armTimer = ({ silent = true } = {}) => {
    clearTimer();
    tick = 0;
    get().fetchConversations({ silent });
    pollActive();
    intervalId = setInterval(() => {
      tick += 1;
      pollActive();
      if (tick % LIST_EVERY_N_TICKS === 0) get().fetchConversations({ silent: true });
    }, ACTIVE_POLL_MS);
  };

  const onVisibilityChange = () => {
    if (!polling) return;
    if (isVisible()) armTimer();
    else clearTimer();
  };

  return {
    conversations: [],
    currentConversation: null,
    messages: {},
    loading: false,
    historyLoading: false,
    error: null,

    clearError: () => set({ error: null }),

    /** Daftar percakapan nyata. `silent` (polling) tidak menyalakan spinner dan tidak menampilkan galat. */
    fetchConversations: ({ silent = false } = {}) => {
      const generation = getSessionGeneration();
      // Permintaan daftar tidak ditumpuk: pemanggil memakai permintaan yang sedang berjalan.
      if (listRequest && listRequest.generation === generation) {
        if (!silent) set({ loading: true, error: null });
        return listRequest.promise;
      }
      if (!silent) set({ loading: true, error: null });
      const promise = (async () => {
        try {
          const list = (unwrap(await chatAPI.conversations()) ?? []).map(toConversation);
          if (generation !== getSessionGeneration()) return [];
          set((state) => {
            const current = state.currentConversation;
            const fresh = current ? list.find((c) => c.id === current.id) : null;
            return { conversations: list, loading: false, error: null, currentConversation: fresh ?? current };
          });
          return list;
        } catch (error) {
          if (generation !== getSessionGeneration()) return [];
          if (silent && !get().loading) return get().conversations;
          set({ error: getErrorMessage(error, 'Percakapan belum bisa dimuat. Silakan coba lagi.'), loading: false });
          return [];
        } finally {
          if (listRequest?.promise === promise) listRequest = null;
        }
      })();
      listRequest = { generation, promise };
      return promise;
    },

    /** Riwayat dengan satu lawan bicara; selalu diambil dari server (tidak ada cache permanen). */
    fetchHistory: async (partnerId, { silent = false } = {}) => {
      if (!partnerId || inFlightHistory.has(partnerId)) return get().messages[partnerId] ?? [];
      const generation = getSessionGeneration();
      inFlightHistory.add(partnerId);
      if (!silent) set({ historyLoading: true });
      try {
        const userId = useAuthStore.getState().user?.userId;
        const items = (unwrap(await chatAPI.history(partnerId)) ?? []).map((dto) => toMessage(dto, userId));
        if (generation !== getSessionGeneration()) return [];
        set((state) => ({ messages: { ...state.messages, [partnerId]: items }, historyLoading: false }));
        return items;
      } catch (error) {
        if (generation !== getSessionGeneration()) return [];
        set({ historyLoading: false });
        if (!silent) set({ error: getErrorMessage(error, 'Riwayat pesan belum bisa dimuat. Silakan coba lagi.') });
        return get().messages[partnerId] ?? [];
      } finally {
        inFlightHistory.delete(partnerId);
      }
    },

    /**
     * Kirim pesan ke `partnerId` (id user). Menolak bila penerima belum diketahui; melempar galat
     * (pesan dari server ada di `error.message`) sehingga UI bisa menampilkannya dan mempertahankan isi input.
     */
    sendMessage: async (partnerId, { text = '', orderId = null, productId = null } = {}) => {
      if (!partnerId) throw new Error('Penerima pesan belum diketahui.');
      const body = text.trim() || (orderId ? ATTACHMENT_LABEL.order : productId ? ATTACHMENT_LABEL.product : '');
      if (!body) throw new Error('Pesan tidak boleh kosong.');

      const generation = getSessionGeneration();
      let saved;
      try {
        saved = unwrap(await chatAPI.send({ receiverId: partnerId, message: body, productId, orderId }));
      } catch (error) {
        throw new Error(getErrorMessage(error, 'Pesan belum terkirim. Silakan coba lagi.'));
      }
      if (generation !== getSessionGeneration()) return null;

      const message = toMessage(saved, useAuthStore.getState().user?.userId);
      set((state) => ({
        messages: { ...state.messages, [partnerId]: [...(state.messages[partnerId] ?? []), message] },
        conversations: state.conversations.map((c) =>
          c.id === partnerId ? { ...c, lastMessage: preview(body), lastMessageAt: message.createdAt } : c,
        ),
      }));
      if (!get().conversations.some((c) => c.id === partnerId)) get().fetchConversations({ silent: true });
      return message;
    },

    /**
     * Buka percakapan dengan seller toko `tokoId` (dari `/chat?toko=`). Hasil: `{status:'ok', conversation}`,
     * `{status:'self'}` bila toko milik user sendiri, atau `{status:'error', message}`.
     */
    openTokoConversation: async (tokoId) => {
      const generation = getSessionGeneration();
      try {
        const toko = unwrap(await tokoAPI.getById(tokoId));
        if (generation !== getSessionGeneration()) return { status: 'error', message: '' };
        const sellerId = toko?.idSeller;
        if (!sellerId) return { status: 'error', message: 'Penjual toko ini tidak ditemukan.' };
        if (sellerId === useAuthStore.getState().user?.userId) return { status: 'self' };

        let conversation = get().conversations.find((c) => c.id === sellerId);
        if (!conversation) {
          // Belum ada riwayat: percakapan sementara sampai pesan pertama terkirim.
          conversation = toConversation({
            partnerId: sellerId,
            partnerName: toko.sellerName,
            partnerAvatar: toko.profilePictureToko,
            tokoId: toko.idToko ?? tokoId,
            tokoName: toko.namaToko,
            lastMessage: '',
          });
        }
        set({ currentConversation: conversation });
        return { status: 'ok', conversation };
      } catch (error) {
        return { status: 'error', message: getErrorMessage(error, 'Toko tidak ditemukan atau belum bisa dibuka.') };
      }
    },

    setCurrentConversation: (conversation) => set({ currentConversation: conversation }),

    /** Mulai polling: percakapan aktif tiap 5 detik, daftar tiap 20 detik; berhenti selama tab tersembunyi. */
    startPolling: () => {
      if (polling) return;
      polling = true;
      document.addEventListener('visibilitychange', onVisibilityChange);
      if (isVisible()) armTimer({ silent: false });
    },

    stopPolling: () => {
      polling = false;
      clearTimer();
      document.removeEventListener('visibilitychange', onVisibilityChange);
    },

    clearChatData: () => set({ conversations: [], currentConversation: null, messages: {}, error: null }),
  };
});

export default useChatStore;
