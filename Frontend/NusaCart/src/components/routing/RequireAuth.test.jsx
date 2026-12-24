import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { createMemoryRouter, RouterProvider, useLocation } from 'react-router-dom';
import RequireAuth from './RequireAuth';
import useAuthStore from '../../stores/authStore';

function Where() {
  const location = useLocation();
  return <p>di {location.pathname + location.search}</p>;
}

function renderAt(path) {
  const router = createMemoryRouter(
    [
      { path: '/', element: <Where /> },
      { path: '/login', element: <Where /> },
      { path: '/cart', element: <RequireAuth><p>Keranjang</p></RequireAuth> },
      { path: '/seller/*', element: <RequireAuth roles={['SELLER']}><p>Dasbor Seller</p></RequireAuth> },
    ],
    { initialEntries: [path] },
  );
  render(<RouterProvider router={router} />);
}

describe('RequireAuth', () => {
  it('tamu diarahkan ke /login dengan redirect ke halaman asal', () => {
    useAuthStore.setState({ isAuthenticated: false, user: null });
    renderAt('/cart?pilih=3');
    expect(screen.getByText(`di /login?redirect=${encodeURIComponent('/cart?pilih=3')}`)).toBeInTheDocument();
  });

  it('pengguna login tanpa peran yang dibutuhkan diarahkan ke beranda', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 1, name: 'Sari', roles: ['USER'] } });
    renderAt('/seller/orders');
    expect(screen.getByText('di /')).toBeInTheDocument();
  });

  it('pengguna dengan peran yang benar melihat halaman', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 1, name: 'Sari', roles: ['USER', 'SELLER'] } });
    renderAt('/seller');
    expect(screen.getByText('Dasbor Seller')).toBeInTheDocument();
  });
});
