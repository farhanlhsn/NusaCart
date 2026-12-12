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

  it('halaman privat mengarahkan tamu ke login dengan redirect', async () => {
    useAuthStore.setState({ isAuthenticated: false, user: null });
    const router = renderAt('/orders');
    await vi.waitFor(() => expect(router.state.location.pathname).toBe('/login'));
    expect(router.state.location.search).toBe(`?redirect=${encodeURIComponent('/orders')}`);
  });
});
