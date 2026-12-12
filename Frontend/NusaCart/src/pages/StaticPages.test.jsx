import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, fireEvent } from '@testing-library/react';
import { MemoryRouter, createMemoryRouter, RouterProvider } from 'react-router-dom';
import api from '../services/api';
import PromoListPage from './PromoListPage';
import ErrorPage from './ErrorPage';
import Kontak from './kontak';
import FAQ from './FAQ';
import Footer from '../components/footer';
import { CONTACT } from '../config';

vi.mock('../services/api', () => ({ default: { get: vi.fn() } }));

const day = 24 * 60 * 60 * 1000;
const iso = (offset) => new Date(Date.now() + offset).toISOString();

describe('PromoListPage', () => {
  beforeEach(() => {
    api.get.mockResolvedValue({
      data: {
        data: [
          { promoCode: 'JAUH', description: 'jauh', discountPercentage: 10, validUntil: iso(30 * day), valid: true },
          { promoCode: 'LEWAT', description: 'lewat', discountPercentage: 5, validUntil: iso(-day), valid: true },
          { promoCode: 'NONAKTIF', description: 'nonaktif', discountPercentage: 5, validUntil: iso(5 * day), valid: false },
          { promoCode: 'DEKAT', description: 'dekat', discountPercentage: 20, validUntil: iso(2 * day), valid: true },
        ],
      },
    });
  });

  it('hanya menampilkan promo aktif, berakhir paling dekat lebih dulu', async () => {
    render(<MemoryRouter><PromoListPage /></MemoryRouter>);
    await waitFor(() => expect(screen.getByText('DEKAT')).toBeInTheDocument());
    const codes = screen.getAllByText(/^(JAUH|DEKAT|LEWAT|NONAKTIF)$/).map((el) => el.textContent);
    expect(codes).toEqual(['DEKAT', 'JAUH']);
  });

  it('menyalin kode ke papan klip lewat tombol berlabel', async () => {
    const writeText = vi.fn().mockResolvedValue();
    Object.defineProperty(navigator, 'clipboard', { value: { writeText }, configurable: true });
    render(<MemoryRouter><PromoListPage /></MemoryRouter>);
    fireEvent.click(await screen.findByRole('button', { name: 'Salin kode DEKAT' }));
    await waitFor(() => expect(writeText).toHaveBeenCalledWith('DEKAT'));
  });
});

describe('ErrorPage', () => {
  const renderAt = (routes, path) => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    return render(<RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />);
  };

  it('menampilkan 404 untuk alamat yang tidak dikenal', () => {
    renderAt([{ path: '/', element: <div />, errorElement: <ErrorPage /> }], '/tidak-ada');
    expect(screen.getByRole('heading', { name: /404/ })).toBeInTheDocument();
  });

  it('menampilkan galat umum (bukan 404) untuk galat lain', () => {
    const Boom = () => { throw new Error('rusak'); };
    renderAt([{ path: '/', element: <Boom />, errorElement: <ErrorPage /> }], '/');
    expect(screen.getByRole('heading', { name: 'Terjadi Kesalahan' })).toBeInTheDocument();
    expect(screen.queryByText(/404/)).toBeNull();
  });
});

describe('Kontak dan footer', () => {
  it('Kontak memakai tautan mailto dan WhatsApp, tanpa formulir pura-pura kirim', () => {
    render(<MemoryRouter><Kontak /></MemoryRouter>);
    expect(screen.getByRole('link', { name: /kirim email/i }).getAttribute('href')).toMatch(new RegExp(`^mailto:${CONTACT.email}`));
    expect(screen.getByRole('link', { name: /whatsapp/i }).getAttribute('href')).toMatch(new RegExp(`^https://wa.me/${CONTACT.phoneDigits}`));
    expect(document.querySelector('form')).toBeNull();
  });

  it('footer menautkan Toko ke /products dan memakai kontak yang sama', () => {
    render(<MemoryRouter><Footer /></MemoryRouter>);
    expect(screen.getByRole('link', { name: 'Toko' })).toHaveAttribute('href', '/products');
    expect(screen.getByText(CONTACT.phoneDisplay)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: CONTACT.email })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Instagram NusaCart' })).toBeInTheDocument();
  });
});

describe('FAQ', () => {
  it('accordion memakai aria-expanded dan aria-controls', () => {
    render(<MemoryRouter><FAQ /></MemoryRouter>);
    const q = screen.getByRole('button', { name: /bagaimana cara membayar/i });
    expect(q).toHaveAttribute('aria-expanded', 'false');
    fireEvent.click(q);
    expect(q).toHaveAttribute('aria-expanded', 'true');
    expect(document.getElementById(q.getAttribute('aria-controls'))).toHaveTextContent(/Saya Sudah Bayar/);
    expect(document.body.textContent).not.toMatch(/gratis ongkir untuk|kartu kredit\/debit|COD\)?\./);
  });
});
