import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, orderAPI: { getAll: vi.fn() }, productAPI: { list: vi.fn() } };
});

import { orderAPI, productAPI } from '../services/api';
import AttachmentCard from './AttachmentCard';
import ChatInput from './ChatInput';

describe('AttachmentCard pesanan', () => {
  it('pengirim (pembeli) diarahkan ke riwayat pesanannya', () => {
    render(<MemoryRouter><AttachmentCard type="order" orderId={12} mine /></MemoryRouter>);
    expect(screen.getByRole('link', { name: /lihat detail/i })).toHaveAttribute('href', '/orders?highlight=12');
  });

  it('penerima (penjual) diarahkan ke daftar pesanan seller', () => {
    render(<MemoryRouter><AttachmentCard type="order" orderId={12} mine={false} /></MemoryRouter>);
    expect(screen.getByRole('link', { name: /lihat detail/i })).toHaveAttribute('href', '/seller/orders');
  });
});

describe('ChatInput lampiran pesanan', () => {
  it('status pesanan ditampilkan dengan label Indonesia', async () => {
    orderAPI.getAll.mockResolvedValue({ data: [{ id: 3, storeId: 7, orderStatus: 'PENDING_PAYMENT', total: 10000, items: [] }] });
    productAPI.list.mockResolvedValue({ data: { content: [] } });
    render(<ChatInput onSendMessage={vi.fn()} currentConversation={{ tokoId: 7 }} />);

    fireEvent.click(screen.getByRole('button', { name: 'Lampirkan pesanan atau produk' }));

    expect(await screen.findByText('Menunggu Pembayaran')).toBeInTheDocument();
    expect(screen.queryByText('PENDING_PAYMENT')).not.toBeInTheDocument();
  });
});
