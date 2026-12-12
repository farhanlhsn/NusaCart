import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, act } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    chatAPI: { conversations: vi.fn(), history: vi.fn(), send: vi.fn(), report: vi.fn() },
    tokoAPI: { getById: vi.fn() },
    orderAPI: { getAll: vi.fn() },
    productAPI: { list: vi.fn() },
  };
});

import { chatAPI, tokoAPI } from '../services/api';
import useChatStore from '../stores/chatStore';
import useAuthStore from '../stores/authStore';
import ChatPage from './ChatPage';

const conv = (over = {}) => ({
  partnerId: 5,
  partnerName: 'Budi',
  partnerAvatar: null,
  tokoId: 7,
  tokoName: 'Toko Kopi',
  lastMessage: 'Halo kak',
  lastMessageAt: '2026-12-10T10:00:00',
  ...over,
});

const renderPage = (url = '/chat') => {
  const router = createMemoryRouter([{ path: '/chat', element: <ChatPage /> }], { initialEntries: [url] });
  return render(<RouterProvider router={router} />);
};

beforeEach(() => {
  vi.clearAllMocks();
  useChatStore.getState().stopPolling();
  useChatStore.setState(useChatStore.getInitialState(), true);
  useAuthStore.setState({ user: { userId: 1, name: 'Ani' }, isAuthenticated: true });
  chatAPI.conversations.mockResolvedValue({ data: [conv()] });
  chatAPI.history.mockResolvedValue({ data: [] });
});

describe('ChatPage', () => {
  it('menampilkan EmptyState tanpa teks palsu saat belum ada percakapan', async () => {
    chatAPI.conversations.mockResolvedValue({ data: [] });
    renderPage();
    expect(await screen.findByText('Belum ada percakapan')).toBeInTheDocument();
    expect(screen.queryByText(/Pesan terakhir/)).not.toBeInTheDocument();
  });

  it('saat muat pertama menampilkan spinner, bukan keadaan kosong', async () => {
    let resolve;
    chatAPI.conversations.mockReturnValue(new Promise((r) => { resolve = r; }));
    renderPage();
    expect(await screen.findByText('Memuat percakapan')).toBeInTheDocument();
    expect(screen.queryByText('Belum ada percakapan')).not.toBeInTheDocument();
    await act(async () => resolve({ data: [] }));
  });

  it('galat muat pertama menampilkan ErrorState dan Coba lagi memuat ulang', async () => {
    chatAPI.conversations.mockRejectedValueOnce(Object.assign(new Error('x'), { response: { data: { message: 'Server sedang bermasalah' } } }));
    renderPage();
    expect(await screen.findByText('Server sedang bermasalah')).toBeInTheDocument();
    expect(screen.queryByText('Belum ada percakapan')).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Coba lagi' }));
    expect(await screen.findByText('Halo kak')).toBeInTheDocument();
    expect(chatAPI.conversations).toHaveBeenCalledTimes(2);
  });

  it('menampilkan percakapan nyata dari API', async () => {
    renderPage();
    expect(await screen.findByText('Halo kak')).toBeInTheDocument();
    expect(screen.getByText('Toko Kopi')).toBeInTheDocument();
  });

  it('input pesan tidak kosong saat store diperbarui (re-render)', async () => {
    renderPage();
    fireEvent.click(await screen.findByText('Halo kak'));
    const input = await screen.findByPlaceholderText('Ketik pesan...');
    fireEvent.change(input, { target: { value: 'masih ada stok?' } });
    act(() => {
      useChatStore.setState({ loading: true });
    });
    act(() => {
      useChatStore.setState({ loading: false, conversations: [{ id: 5, partnerId: 5, name: 'Toko Kopi', tokoId: 7, lastMessage: 'Baru' }] });
    });
    expect(screen.getByPlaceholderText('Ketik pesan...')).toHaveValue('masih ada stok?');
  });

  it('/chat?toko=7 membuka percakapan dengan seller toko itu', async () => {
    tokoAPI.getById.mockResolvedValue({ data: { idToko: 7, namaToko: 'Toko Kopi', idSeller: 5, sellerName: 'Budi' } });
    renderPage('/chat?toko=7');
    await waitFor(() => expect(tokoAPI.getById).toHaveBeenCalledWith(7));
    await waitFor(() => expect(chatAPI.history).toHaveBeenCalledWith(5));
    expect(await screen.findByPlaceholderText('Ketik pesan...')).toBeInTheDocument();
  });

  it('/chat?toko=<tokoku> menampilkan pesan ramah, bukan chat dengan diri sendiri', async () => {
    tokoAPI.getById.mockResolvedValue({ data: { idToko: 9, namaToko: 'Tokoku', idSeller: 1 } });
    renderPage('/chat?toko=9');
    expect(await screen.findByRole('heading', { name: /toko Anda sendiri/i })).toBeInTheDocument();
    expect(screen.queryByPlaceholderText('Ketik pesan...')).not.toBeInTheDocument();
    expect(chatAPI.history).not.toHaveBeenCalled();
  });

  it('mengirim pesan lewat chatAPI.send ke partner percakapan', async () => {
    chatAPI.send.mockResolvedValue({ data: { chatId: 3, senderId: 1, receiverId: 5, message: 'hai', createdAt: '2026-12-10T10:05:00' } });
    renderPage();
    fireEvent.click(await screen.findByText('Halo kak'));
    const input = await screen.findByPlaceholderText('Ketik pesan...');
    fireEvent.change(input, { target: { value: 'hai' } });
    fireEvent.click(screen.getByRole('button', { name: 'Kirim pesan' }));
    await waitFor(() => expect(chatAPI.send).toHaveBeenCalledWith({ receiverId: 5, message: 'hai', productId: null, orderId: null }));
    await waitFor(() => expect(screen.getByPlaceholderText('Ketik pesan...')).toHaveValue(''));
  });
});
