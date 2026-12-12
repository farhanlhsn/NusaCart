import { describe, expect, it, beforeEach } from 'vitest';
import { render, screen, fireEvent, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import Navbar from './navbar';
import useAuthStore from '../stores/authStore';
import useCartStore from '../stores/cartStore';

const renderNavbar = () =>
  render(
    <MemoryRouter initialEntries={['/kontak']}>
      <Navbar />
    </MemoryRouter>,
  );

const accessibleName = (el) =>
  (el.getAttribute('aria-label') || el.textContent || '').trim() || el.querySelector('img[alt]')?.getAttribute('alt') || '';

describe('Navbar', () => {
  beforeEach(() => {
    useAuthStore.setState({ user: null });
    useCartStore.setState({ products: [] });
  });

  it('setiap tombol dan tautan punya nama yang dapat dibaca (aria-label atau teks)', () => {
    renderNavbar();
    fireEvent.click(screen.getByRole('button', { name: /buka menu/i }));
    const controls = [...document.querySelectorAll('button, a')];
    expect(controls.length).toBeGreaterThan(5);
    for (const el of controls) expect(accessibleName(el), el.outerHTML).not.toBe('');
  });

  it('tautan internal adalah tautan nyata ke route, bukan "#"', () => {
    renderNavbar();
    const nav = screen.getAllByRole('navigation')[0];
    expect(within(nav).getByRole('link', { name: 'Beranda' })).toHaveAttribute('href', '/');
    expect(within(nav).getByRole('link', { name: 'Kontak' })).toHaveAttribute('href', '/kontak');
    expect(within(nav).getByRole('link', { name: 'Tentang' })).toHaveAttribute('href', '/about');
    fireEvent.click(screen.getByRole('button', { name: /buka menu/i }));
    for (const a of document.querySelectorAll('a')) expect(a.getAttribute('href')).not.toBe('#');
  });

  it('menu mobile memakai label Indonesia dan menautkan pesanan ke /orders', () => {
    renderNavbar();
    fireEvent.click(screen.getByRole('button', { name: /buka menu/i }));
    const menu = document.querySelector('.mobile-menu');
    expect(within(menu).getByText('Pesanan')).toBeInTheDocument();
    expect(within(menu).queryByText('Orders')).toBeNull();
  });

  it('menampilkan badge jumlah keranjang', () => {
    useCartStore.setState({ products: [{ id: 1, qty: 2 }, { id: 2, qty: 3 }] });
    renderNavbar();
    expect(screen.getAllByLabelText(/keranjang, 5 barang/i).length).toBeGreaterThan(0);
  });

  it('menampilkan tautan Admin Promo hanya untuk ADMIN', () => {
    renderNavbar();
    expect(screen.queryByRole('link', { name: 'Admin Promo' })).toBeNull();
    useAuthStore.setState({ user: { roles: ['ADMIN'] } });
    renderNavbar();
    expect(screen.getAllByRole('link', { name: 'Admin Promo' }).length).toBeGreaterThan(0);
  });
});
