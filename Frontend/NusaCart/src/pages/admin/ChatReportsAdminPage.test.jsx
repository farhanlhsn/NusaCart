import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, adminChatReportAPI: { list: vi.fn(), resolve: vi.fn(), reopen: vi.fn() } };
});

import { adminChatReportAPI } from '../../services/api';
import ConfirmProvider from '../../components/ui/ConfirmProvider';
import ChatReportsAdminPage from './ChatReportsAdminPage';

const report = (over = {}) => ({
  reportId: 7,
  reporter: { userId: 1, name: 'Sari', email: 'sari@contoh.id' },
  reportedUser: { userId: 2, name: 'Toko Nakal', email: 'nakal@contoh.id' },
  reason: 'Penipuan',
  description: 'Meminta transfer di luar aplikasi',
  createdAt: '2026-12-19T21:52:21',
  legacyTime: null,
  status: 'OPEN',
  handledAt: null,
  handledBy: null,
  reportedUserReportCount: 3,
  ...over,
});
const pageOf = (content, over = {}) => ({ data: { content, page: 0, size: 20, totalElements: content.length, totalPages: 1, ...over } });

const renderPage = (url = '/admin/chat-reports') =>
  render(
    <MemoryRouter initialEntries={[url]}>
      <ConfirmProvider>
        <ChatReportsAdminPage />
      </ConfirmProvider>
    </MemoryRouter>,
  );

beforeEach(() => {
  vi.clearAllMocks();
});

describe('ChatReportsAdminPage', () => {
  it('memuat laporan yang belum ditangani dan menampilkan pihak, alasan, serta jumlah laporan berulang', async () => {
    adminChatReportAPI.list.mockResolvedValue(pageOf([report()]));
    renderPage();

    const card = await screen.findByRole('article', { name: 'Laporan #7' });
    expect(adminChatReportAPI.list).toHaveBeenCalledWith({ status: 'OPEN', page: 0, size: 20 });
    expect(within(card).getByText('Sari')).toBeInTheDocument();
    expect(within(card).getByText('nakal@contoh.id')).toBeInTheDocument();
    expect(within(card).getByText('Penipuan')).toBeInTheDocument();
    expect(within(card).getByText('Meminta transfer di luar aplikasi')).toBeInTheDocument();
    expect(within(card).getByText('Pengguna ini sudah dilaporkan 3 kali.')).toBeInTheDocument();
    expect(within(card).getByRole('button', { name: 'Tandai Selesai' })).toBeInTheDocument();
  });

  it('menandai selesai setelah konfirmasi lalu memuat ulang daftar', async () => {
    adminChatReportAPI.list.mockResolvedValueOnce(pageOf([report()])).mockResolvedValueOnce(pageOf([]));
    adminChatReportAPI.resolve.mockResolvedValue({ data: report({ status: 'RESOLVED' }) });
    renderPage();

    fireEvent.click(await screen.findByRole('button', { name: 'Tandai Selesai' }));
    expect(adminChatReportAPI.resolve).not.toHaveBeenCalled();
    fireEvent.click(await screen.findByRole('button', { name: 'Ya, Tandai Selesai' }));

    await waitFor(() => expect(adminChatReportAPI.resolve).toHaveBeenCalledWith(7));
    expect(await screen.findByText('Tidak ada laporan yang menunggu')).toBeInTheDocument();
    expect(adminChatReportAPI.list).toHaveBeenCalledTimes(2);
  });

  it('tab Selesai memakai status RESOLVED dan menawarkan Buka Kembali', async () => {
    adminChatReportAPI.list.mockResolvedValue(pageOf([report()]));
    adminChatReportAPI.reopen.mockResolvedValue({ data: report() });
    renderPage();
    await screen.findByRole('article', { name: 'Laporan #7' });

    adminChatReportAPI.list.mockResolvedValue(pageOf([
      report({ status: 'RESOLVED', handledAt: '2026-12-20T08:00:00', handledBy: { userId: 9, name: 'Admin Rina', email: 'a@b.id' } }),
    ]));
    fireEvent.click(screen.getByRole('button', { name: 'Selesai' }));

    await waitFor(() => expect(adminChatReportAPI.list).toHaveBeenLastCalledWith({ status: 'RESOLVED', page: 0, size: 20 }));
    expect(await screen.findByText(/oleh Admin Rina/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Buka Kembali' }));
    await waitFor(() => expect(adminChatReportAPI.reopen).toHaveBeenCalledWith(7));
  });

  it('tab Semua tidak mengirim filter status; akun terhapus dan laporan lama tetap tampil', async () => {
    adminChatReportAPI.list.mockResolvedValue(pageOf([
      report({ reporter: { userId: 5, name: null, email: null }, createdAt: null, legacyTime: '10:15', description: null, reportedUserReportCount: 1 }),
    ]));
    renderPage('/admin/chat-reports?status=ALL');

    const card = await screen.findByRole('article', { name: 'Laporan #7' });
    expect(adminChatReportAPI.list).toHaveBeenCalledWith({ status: undefined, page: 0, size: 20 });
    expect(within(card).getByText('Akun sudah tidak ada')).toBeInTheDocument();
    expect(within(card).getByText('Laporan lama, pukul 10:15')).toBeInTheDocument();
    expect(within(card).getByText('Tanpa deskripsi tambahan.')).toBeInTheDocument();
    expect(within(card).queryByText(/sudah dilaporkan/)).not.toBeInTheDocument();
  });

  it('gagal memuat: menampilkan pesan backend dan tombol coba lagi', async () => {
    adminChatReportAPI.list.mockRejectedValueOnce({ response: { status: 500, data: { message: 'Server sedang sibuk' } } });
    renderPage();
    expect(await screen.findByText('Server sedang sibuk')).toBeInTheDocument();

    adminChatReportAPI.list.mockResolvedValue(pageOf([report()]));
    fireEvent.click(screen.getByRole('button', { name: /Coba lagi/i }));
    expect(await screen.findByRole('article', { name: 'Laporan #7' })).toBeInTheDocument();
  });
});
