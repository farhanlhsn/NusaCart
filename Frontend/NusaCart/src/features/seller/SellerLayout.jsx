import { Suspense, useEffect } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { BarChart3, ClipboardList, ExternalLink, FolderKanban, HelpCircle, Home, MessageSquare, Package, Store } from 'lucide-react';
import useAuthStore from '../../stores/authStore';
import useSellerStore from '../../stores/sellerStore';
import { assetUrl } from '../../config';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import { PageSpinner } from '../../components/ui/Spinner';

const NAV_ITEMS = [
  { to: '/seller', label: 'Ringkasan', icon: Home, end: true },
  { to: '/seller/orders', label: 'Pesanan', icon: ClipboardList },
  { to: '/seller/products', label: 'Produk', icon: Package },
  { to: '/seller/categories', label: 'Kategori', icon: FolderKanban },
  { to: '/seller/analytics', label: 'Analitik', icon: BarChart3 },
  { to: '/seller/store', label: 'Toko', icon: Store },
];

// Ruang di bawah halaman untuk navigasi bawah (mobile) agar footer tidak tertutup.
const BODY_PADDING = ['pb-16', 'lg:pb-0'];

function StoreAvatar({ store, size = 'h-12 w-12' }) {
  return (
    <span className={`${size} flex flex-shrink-0 items-center justify-center overflow-hidden rounded-full border border-gray-200 bg-brand-50`}>
      {store.profilePictureToko ? (
        <img src={assetUrl(store.profilePictureToko)} alt="" className="h-full w-full object-cover" />
      ) : (
        <Store className="h-5 w-5 text-brand-600" aria-hidden="true" />
      )}
    </span>
  );
}

function ShortcutLinks({ store, className = '' }) {
  const linkClass = 'inline-flex items-center gap-2 rounded-lg px-3 py-2 text-sm text-gray-700 hover:bg-gray-100';
  return (
    <div className={className}>
      <Link to={`/toko/${store.idToko}`} className={linkClass}>
        <ExternalLink className="h-4 w-4" aria-hidden="true" /> Lihat halaman toko
      </Link>
      <Link to="/chat" className={linkClass}>
        <MessageSquare className="h-4 w-4" aria-hidden="true" /> Chat pembeli
      </Link>
      <Link to="/faq" className={linkClass}>
        <HelpCircle className="h-4 w-4" aria-hidden="true" /> Pusat bantuan
      </Link>
    </div>
  );
}

const sideLinkClass = ({ isActive }) =>
  `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
    isActive ? 'bg-brand-600 text-white' : 'text-gray-700 hover:bg-gray-100'
  }`;

const bottomLinkClass = ({ isActive }) =>
  `flex flex-1 flex-col items-center gap-0.5 px-1 py-2 text-[11px] font-medium ${isActive ? 'text-brand-700' : 'text-gray-600'}`;

/**
 * Kerangka dashboard seller (`/seller/*`): sidebar di layar besar, navigasi bawah di mobile, dan isi menu lewat
 * nested route sehingga setiap menu punya URL sendiri.
 */
export default function SellerLayout() {
  const userId = useAuthStore((s) => s.user?.userId);
  const store = useSellerStore((s) => s.store);
  const storeStatus = useSellerStore((s) => s.storeStatus);
  const storeError = useSellerStore((s) => s.storeError);
  const fetchStore = useSellerStore((s) => s.fetchStore);

  useEffect(() => {
    fetchStore();
  }, [fetchStore, userId]);

  useEffect(() => {
    document.body.classList.add(...BODY_PADDING);
    return () => document.body.classList.remove(...BODY_PADDING);
  }, []);

  if (!store) {
    if (storeStatus === 'missing') {
      return (
        <EmptyState
          title="Anda belum memiliki toko"
          description="Daftarkan toko lewat halaman profil untuk mulai berjualan."
          action={<Link to="/profile" className="font-medium text-brand-700 hover:underline">Buka profil</Link>}
        />
      );
    }
    if (storeStatus === 'error') {
      return <ErrorState className="mx-auto my-8 max-w-lg" message={storeError} onRetry={fetchStore} />;
    }
    return <PageSpinner />;
  }

  return (
    <>
      <div className="mx-auto flex w-full max-w-7xl gap-6 px-4 pb-8 sm:px-6">
        <aside className="hidden w-60 flex-shrink-0 lg:block">
          <div className="sticky top-36 space-y-4">
            <div className="flex items-center gap-3">
              <StoreAvatar store={store} />
              <div className="min-w-0">
                <p className="truncate font-semibold text-gray-900">{store.namaToko}</p>
                <p className="text-xs text-gray-500">Dashboard seller</p>
              </div>
            </div>
            <nav aria-label="Menu seller">
              <ul className="space-y-1">
                {NAV_ITEMS.map((item) => (
                  <li key={item.to}>
                    <NavLink to={item.to} end={item.end} className={sideLinkClass}>
                      <item.icon className="h-5 w-5" aria-hidden="true" /> {item.label}
                    </NavLink>
                  </li>
                ))}
              </ul>
            </nav>
            <ShortcutLinks store={store} className="flex flex-col border-t border-gray-200 pt-3" />
          </div>
        </aside>

        <div className="min-w-0 flex-1">
          <div className="mb-4 flex items-center gap-3 lg:hidden">
            <StoreAvatar store={store} size="h-10 w-10" />
            <p className="min-w-0 flex-1 truncate font-semibold text-gray-900">{store.namaToko}</p>
          </div>
          <Suspense fallback={<PageSpinner />}>
            <Outlet />
          </Suspense>
          <ShortcutLinks store={store} className="mt-6 flex flex-wrap border-t border-gray-200 pt-3 lg:hidden" />
        </div>
      </div>

      <nav
        aria-label="Menu seller"
        className="fixed inset-x-0 bottom-0 z-40 border-t border-gray-200 bg-white pb-[env(safe-area-inset-bottom)] lg:hidden"
      >
        <ul className="flex">
          {NAV_ITEMS.map((item) => (
            <li key={item.to} className="flex flex-1">
              <NavLink to={item.to} end={item.end} className={bottomLinkClass}>
                <item.icon className="h-5 w-5" aria-hidden="true" />
                {item.label}
              </NavLink>
            </li>
          ))}
        </ul>
      </nav>
    </>
  );
}
