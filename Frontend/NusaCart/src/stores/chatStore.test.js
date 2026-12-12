import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    chatAPI: { conversations: vi.fn(), history: vi.fn(), send: vi.fn(), report: vi.fn() },
    tokoAPI: { getById: vi.fn() },
  };
});

import { chatAPI, tokoAPI } from '../services/api';
import useChatStore from './chatStore';
import useAuthStore from './authStore';
import resetUserScopedStores from './resetUserScopedStores';

const conv = (over = {}) => ({
  partnerId: 5,
  partnerName: 'Budi',
  partnerAvatar: null,
  tokoId: 7,
  tokoName: 'Toko Kopi',
  lastMessage: 'Halo',
  lastMessageAt: '2026-12-10T10:00:00',
  ...over,
});
const msg = (id, over = {}) => ({ chatId: id, senderId: 1, receiverId: 5, message: `pesan ${id}`, createdAt: '2026-12-10T10:00:00', ...over });
const setVisibility = (state) => {
  Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => state });
  document.dispatchEvent(new Event('visibilitychange'));
};

beforeEach(() => {
  vi.clearAllMocks();
  useChatStore.setState(useChatStore.getInitialState(), true);
  useAuthStore.setState({ user: { userId: 1, name: 'Ani' }, isAuthenticated: true });
  chatAPI.conversations.mockResolvedValue({ data: [conv()] });
  chatAPI.history.mockResolvedValue({ data: [msg(1)] });
});

afterEach(() => {
  useChatStore.getState().stopPolling();
  vi.useRealTimers();
  setVisibility('visible');
});

describe('chatStore data', () => {
  it('memuat percakapan nyata dari chatAPI.conversations tanpa data palsu', async () => {
    await useChatStore.getState().fetchConversations();
    const [c] = useChatStore.getState().conversations;
    expect(c).toMatchObject({ id: 5, partnerId: 5, tokoId: 7, name: 'Toko Kopi', lastMessage: 'Halo' });
    expect(tokoAPI.getById).not.toHaveBeenCalled();
  });

  it('permintaan daftar tidak ditumpuk saat masih berjalan', async () => {
    let resolve;
    chatAPI.conversations.mockReturnValue(new Promise((r) => { resolve = r; }));
    const a = useChatStore.getState().fetchConversations({ silent: true });
    const b = useChatStore.getState().fetchConversations({ silent: true });
    resolve({ data: [conv()] });
    await Promise.all([a, b]);
    expect(chatAPI.conversations).toHaveBeenCalledTimes(1);
  });

  it('daftar kosong tetap kosong', async () => {
    chatAPI.conversations.mockResolvedValue({ data: [] });
    await useChatStore.getState().fetchConversations();
    expect(useChatStore.getState().conversations).toEqual([]);
  });

  it('riwayat dimuat ulang setiap kali (tanpa cache permanen)', async () => {
    await useChatStore.getState().fetchHistory(5);
    chatAPI.history.mockResolvedValue({ data: [msg(1), msg(2, { senderId: 5 })] });
    await useChatStore.getState().fetchHistory(5);
    expect(chatAPI.history).toHaveBeenCalledTimes(2);
    expect(useChatStore.getState().messages[5]).toHaveLength(2);
  });

  it('tidak ada pesan sambutan palsu saat riwayat kosong', async () => {
    chatAPI.history.mockResolvedValue({ data: [] });
    await useChatStore.getState().fetchHistory(5);
    expect(useChatStore.getState().messages[5]).toEqual([]);
  });

  it('menolak kirim pesan bila penerima belum diketahui', async () => {
    await expect(useChatStore.getState().sendMessage(undefined, { text: 'hai' })).rejects.toThrow();
    expect(chatAPI.send).not.toHaveBeenCalled();
  });

  it('mengirim pesan dengan receiverId, lampiran, lalu menambahkannya ke riwayat', async () => {
    chatAPI.send.mockResolvedValue({ data: msg(9, { message: 'hai', orderId: 3 }) });
    chatAPI.conversations.mockResolvedValue({ data: [conv({ lastMessage: 'hai' })] });
    await useChatStore.getState().sendMessage(5, { text: 'hai', orderId: 3 });
    expect(chatAPI.send).toHaveBeenCalledWith({ receiverId: 5, message: 'hai', productId: null, orderId: 3 });
    expect(useChatStore.getState().messages[5].at(-1)).toMatchObject({ id: 9, text: 'hai', senderType: 'user', orderId: 3 });
  });

  it('gagal kirim melempar galat tanpa menambah pesan palsu', async () => {
    chatAPI.send.mockRejectedValue(Object.assign(new Error('x'), { response: { data: { message: 'Pesan terlalu panjang' } } }));
    await expect(useChatStore.getState().sendMessage(5, { text: 'hai' })).rejects.toThrow();
    expect(useChatStore.getState().messages[5] ?? []).toEqual([]);
  });

  it('openTokoConversation memakai idSeller dari toko dan membuka percakapan yang ada', async () => {
    tokoAPI.getById.mockResolvedValue({ data: { idToko: 7, namaToko: 'Toko Kopi', idSeller: 5, sellerName: 'Budi' } });
    await useChatStore.getState().fetchConversations();
    const result = await useChatStore.getState().openTokoConversation(7);
    expect(tokoAPI.getById).toHaveBeenCalledWith(7);
    expect(result.status).toBe('ok');
    expect(useChatStore.getState().currentConversation).toMatchObject({ id: 5, tokoId: 7 });
  });

  it('openTokoConversation membuat percakapan sementara bila belum ada', async () => {
    chatAPI.conversations.mockResolvedValue({ data: [] });
    tokoAPI.getById.mockResolvedValue({ data: { idToko: 8, namaToko: 'Toko Baru', idSeller: 6, sellerName: 'Sari' } });
    await useChatStore.getState().openTokoConversation(8);
    expect(useChatStore.getState().currentConversation).toMatchObject({ id: 6, tokoId: 8, name: 'Toko Baru' });
  });

  it('openTokoConversation tidak membuka chat dengan diri sendiri', async () => {
    tokoAPI.getById.mockResolvedValue({ data: { idToko: 9, namaToko: 'Tokoku', idSeller: 1 } });
    const result = await useChatStore.getState().openTokoConversation(9);
    expect(result.status).toBe('self');
    expect(useChatStore.getState().currentConversation).toBeNull();
  });

  it('openTokoConversation melaporkan galat bila toko tidak ditemukan', async () => {
    tokoAPI.getById.mockRejectedValue(Object.assign(new Error('x'), { response: { data: { message: 'Toko tidak ditemukan' } } }));
    const result = await useChatStore.getState().openTokoConversation(99);
    expect(result).toMatchObject({ status: 'error', message: 'Toko tidak ditemukan' });
  });

  it('respons terlambat setelah reset sesi tidak mengisi ulang store', async () => {
    let resolve;
    chatAPI.conversations.mockReturnValue(new Promise((r) => { resolve = r; }));
    const pending = useChatStore.getState().fetchConversations();
    resetUserScopedStores();
    resolve({ data: [conv()] });
    await pending;
    expect(useChatStore.getState().conversations).toEqual([]);
  });
});

describe('chatStore polling', () => {
  const start = async () => {
    vi.useFakeTimers();
    useChatStore.setState({ currentConversation: { id: 5, partnerId: 5 } });
    useChatStore.getState().startPolling();
    await vi.advanceTimersByTimeAsync(0);
    chatAPI.conversations.mockClear();
    chatAPI.history.mockClear();
  };

  it('polling percakapan aktif tiap 5 detik dan daftar tiap 20 detik', async () => {
    await start();
    await vi.advanceTimersByTimeAsync(5000);
    expect(chatAPI.history).toHaveBeenCalledTimes(1);
    expect(chatAPI.conversations).toHaveBeenCalledTimes(0);
    await vi.advanceTimersByTimeAsync(15000);
    expect(chatAPI.history).toHaveBeenCalledTimes(4);
    expect(chatAPI.conversations).toHaveBeenCalledTimes(1);
  });

  it('berhenti saat tab tersembunyi dan lanjut (dengan muat langsung) saat terlihat lagi', async () => {
    await start();
    setVisibility('hidden');
    await vi.advanceTimersByTimeAsync(30000);
    expect(chatAPI.history).not.toHaveBeenCalled();
    setVisibility('visible');
    await vi.advanceTimersByTimeAsync(0);
    expect(chatAPI.history).toHaveBeenCalledTimes(1);
    expect(chatAPI.conversations).toHaveBeenCalledTimes(1);
    await vi.advanceTimersByTimeAsync(5000);
    expect(chatAPI.history).toHaveBeenCalledTimes(2);
  });

  it('stopPolling menghentikan timer dan listener visibilitas', async () => {
    await start();
    useChatStore.getState().stopPolling();
    await vi.advanceTimersByTimeAsync(60000);
    setVisibility('visible');
    await vi.advanceTimersByTimeAsync(0);
    expect(chatAPI.history).not.toHaveBeenCalled();
    expect(chatAPI.conversations).not.toHaveBeenCalled();
  });

  it('startPolling dua kali tidak menggandakan timer', async () => {
    await start();
    useChatStore.getState().startPolling();
    await vi.advanceTimersByTimeAsync(5000);
    expect(chatAPI.history).toHaveBeenCalledTimes(1);
  });
});
