import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, fireEvent } from '@testing-library/react';
import { MemoryRouter, createMemoryRouter, RouterProvider } from 'react-router-dom';
// Kontak diatur lewat env (VITE_CONTACT_*); tes mengganti isinya per kasus.
const contact = vi.hoisted(() => ({ email: '', whatsapp: '', phoneDisplay: '', address: '', configured: false }));
// Media sosial juga dari env (VITE_SOCIAL_*); array yang sama diisi ulang per kasus.
const socials = vi.hoisted(() => []);
vi.mock('../config', async (importOriginal) => ({ ...(await importOriginal()), CONTACT: contact, SOCIALS: socials }));
vi.mock('../services/api', async (importOriginal) => ({ ...(await importOriginal()), discountAPI: { list: vi.fn() } }));

import { discountAPI } from '../services/api';
import useAuthStore from '../stores/authStore';
import PromoListPage from './PromoListPage';
import ErrorPage from './ErrorPage';
import Kontak from './kontak';
import FAQ from './FAQ';
import Privacy from './Privacy';
import Footer from '../components/footer';

const setContact = (values) =>
  Object.assign(contact, { email: '', whatsapp: '', phoneDisplay: '', address: '', configured: false }, values);
const setSocials = (values) => socials.splice(0, socials.length, ...values);
const FULL_CONTACT = {
  email: 'halo@toko.test', whatsapp: '6281200001111', phoneDisplay: '+62 812 0000 1111', address: 'Bandung', configured: true,
};

const day = 24 * 60 * 60 * 1000;
const iso = (offset) => new Date(Date.now() + offset).toISOString();

describe('PromoListPage', () => {
  beforeEach(() => {
    // GET /api/discounts mengembalikan array biasa (tanpa amplop {status, data}).
    discountAPI.list.mockResolvedValue({
      data: [
        { promoCode: 'JAUH', description: 'jauh', discountPercentage: 10, validUntil: iso(30 * day), valid: true },
        { promoCode: 'LEWAT', description: 'lewat', discountPercentage: 5, validUntil: iso(-day), valid: true },
        { promoCode: 'NONAKTIF', description: 'nonaktif', discountPercentage: 5, validUntil: iso(5 * day), valid: false },
        { promoCode: 'DEKAT', description: 'dekat', discountPercentage: 20, validUntil: iso(2 * day), valid: true },
      ],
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

  it('gagal memuat: pesan galat dari server', async () => {
    discountAPI.list.mockRejectedValueOnce(Object.assign(new Error('x'), { response: { status: 500, data: { message: 'Server sibuk' } } }));
    render(<MemoryRouter><PromoListPage /></MemoryRouter>);
    expect(await screen.findByText(/Server sibuk/)).toBeInTheDocument();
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
  beforeEach(() => {
    setContact(FULL_CONTACT);
    useAuthStore.setState({ isAuthenticated: false, user: null });
  });

  it('Kontak memakai tautan mailto dan WhatsApp dari env, tanpa formulir pura-pura kirim', () => {
    render(<MemoryRouter><Kontak /></MemoryRouter>);
    expect(screen.getByRole('link', { name: /kirim email/i }).getAttribute('href')).toMatch(/^mailto:halo@toko\.test/);
    expect(screen.getByRole('link', { name: /whatsapp/i }).getAttribute('href')).toMatch(/^https:\/\/wa\.me\/6281200001111/);
    expect(screen.getByText('+62 812 0000 1111')).toBeInTheDocument();
    expect(screen.getByText('Bandung')).toBeInTheDocument();
    expect(document.querySelector('form')).toBeNull();
  });

  it('saluran yang tidak diatur tidak ditampilkan', () => {
    setContact({ email: 'halo@toko.test', configured: true });
    render(<MemoryRouter><Kontak /></MemoryRouter>);
    expect(screen.getByRole('link', { name: /kirim email/i })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: /whatsapp/i })).not.toBeInTheDocument();
    expect(screen.queryByText(/Telepon/)).not.toBeInTheDocument();
    expect(screen.queryByText('Lokasi')).not.toBeInTheDocument();
  });

  it('tanpa kontak sama sekali: catatan belum dikonfigurasi, tanpa tautan mailto/wa.me/tel', () => {
    setContact({});
    render(<MemoryRouter><Kontak /></MemoryRouter>);
    expect(screen.getByText(/Kontak belum dikonfigurasi/)).toBeInTheDocument();
    expect(document.querySelector('a[href^="mailto:"], a[href*="wa.me"], a[href^="tel:"]')).toBeNull();
  });

  it('footer menautkan Toko ke /products dan memakai kontak yang sama', () => {
    setSocials([{ key: 'instagram', label: 'Instagram NusaCart', href: 'https://instagram.com/toko' }]);
    render(<MemoryRouter><Footer /></MemoryRouter>);
    expect(screen.getByRole('link', { name: 'Toko' })).toHaveAttribute('href', '/products');
    expect(screen.getByText('+62 812 0000 1111')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'halo@toko.test' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Instagram NusaCart' })).toHaveAttribute('href', 'https://instagram.com/toko');
    expect(screen.getByRole('link', { name: 'Masuk / Daftar' })).toHaveAttribute('href', '/login');
  });

  it('footer tanpa media sosial yang dikonfigurasi tidak menampilkan "Ikuti kami"', () => {
    setSocials([]);
    render(<MemoryRouter><Footer /></MemoryRouter>);
    expect(screen.queryByText('Ikuti kami:')).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Instagram NusaCart' })).not.toBeInTheDocument();
  });

  it('footer tanpa kontak tidak menampilkan email/telepon, dan tanpa "Masuk / Daftar" bila sudah login', () => {
    setContact({});
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 1, name: 'Budi', roles: ['USER'] } });
    render(<MemoryRouter><Footer /></MemoryRouter>);
    expect(document.querySelector('a[href^="mailto:"], a[href^="tel:"]')).toBeNull();
    expect(screen.queryByRole('link', { name: 'Masuk / Daftar' })).not.toBeInTheDocument();
  });

  it('Kebijakan Privasi memakai email kontak yang sama, bukan alamat yang ditanam', () => {
    render(<MemoryRouter><Privacy /></MemoryRouter>);
    expect(screen.getByRole('link', { name: 'halo@toko.test' })).toHaveAttribute('href', 'mailto:halo@toko.test');
    expect(document.body.textContent).not.toMatch(/privacy@nusacart/);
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
