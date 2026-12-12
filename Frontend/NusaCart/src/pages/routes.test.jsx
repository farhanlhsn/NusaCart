import { describe, expect, it, vi } from 'vitest';
import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider } from 'react-router-dom';
import { routes } from './routes';
import useAuthStore from '../stores/authStore';

function renderAt(path) {
  const router = createMemoryRouter(routes, { initialEntries: [path] });
  render(<RouterProvider router={router} />);
  return router;
}

describe('routes', () => {
  it('halaman dimuat secara lazy di dalam layout', async () => {
    renderAt('/about');
    expect(await screen.findByRole('heading', { name: 'Tentang NusaCart' })).toBeInTheDocument();
    // Navbar dari Layout ikut tampil
    expect(screen.getAllByRole('link', { name: 'Kontak' }).length).toBeGreaterThan(0);
  });

  it('/tentang dialihkan ke /about', async () => {
    const router = renderAt('/tentang');
    expect(await screen.findByRole('heading', { name: 'Tentang NusaCart' })).toBeInTheDocument();
    expect(router.state.location.pathname).toBe('/about');
  });

  it('tautan Admin Promo di navbar hanya untuk peran ADMIN', async () => {
    // Pengguna login memicu muat ulang profil; tanpa backend, cukup diganti no-op.
    const { refreshProfile } = useAuthStore.getState();
    useAuthStore.setState({
      refreshProfile: () => Promise.resolve(),
      isAuthenticated: true,
      user: { userId: 1, name: 'Budi', roles: ['USER'] },
    });
    try {
      const { unmount } = render(<RouterProvider router={createMemoryRouter(routes, { initialEntries: ['/about'] })} />);
      expect(await screen.findByRole('heading', { name: 'Tentang NusaCart' })).toBeInTheDocument();
      expect(screen.queryByRole('link', { name: 'Admin Promo' })).not.toBeInTheDocument();
      unmount();

      useAuthStore.setState({ user: { userId: 2, name: 'Admin', roles: ['USER', 'ADMIN'] } });
      renderAt('/about');
      expect(await screen.findByRole('heading', { name: 'Tentang NusaCart' })).toBeInTheDocument();
      expect(screen.getByRole('link', { name: 'Admin Promo' })).toHaveAttribute('href', '/admin/promos');
    } finally {
      useAuthStore.setState({ isAuthenticated: false, user: null, refreshProfile });
    }
  });

  it('halaman privat mengarahkan tamu ke login dengan redirect', async () => {
    useAuthStore.setState({ isAuthenticated: false, user: null });
    const router = renderAt('/orders');
    await vi.waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(router.state.location.search).toBe(`?redirect=${encodeURIComponent('/orders')}`);
  });
});
