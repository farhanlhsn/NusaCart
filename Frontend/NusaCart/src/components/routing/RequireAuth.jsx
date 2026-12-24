import { Navigate, Outlet, useLocation } from 'react-router-dom';
import useAuthStore from '../../stores/authStore';

/**
 * Penjaga route privat. Tamu → /login?redirect=<halaman asal>; pengguna tanpa salah satu `roles` → beranda.
 * Dipakai membungkus elemen (`children`) atau sebagai elemen route induk (merender `<Outlet/>`).
 */
export default function RequireAuth({ roles, children }) {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated);
  const userRoles = useAuthStore((state) => state.user?.roles);
  const location = useLocation();

  if (!isAuthenticated) {
    const from = location.pathname + location.search + location.hash;
    return <Navigate to={`/login?redirect=${encodeURIComponent(from)}`} replace />;
  }
  if (roles?.length && !roles.some((role) => userRoles?.includes(role))) {
    return <Navigate to="/" replace />;
  }
  return children ?? <Outlet />;
}
