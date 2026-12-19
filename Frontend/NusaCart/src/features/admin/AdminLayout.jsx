import { NavLink, Outlet } from 'react-router-dom';

const TABS = [
  { to: '/admin/promos', label: 'Promo' },
  { to: '/admin/chat-reports', label: 'Laporan Chat' },
];

const tabClass = ({ isActive }) =>
  `border-b-2 px-1 pb-2 text-sm font-medium transition-colors ${
    isActive ? 'border-brand-600 text-brand-700' : 'border-transparent text-gray-600 hover:text-gray-900'
  }`;

/** Kerangka halaman admin: tab antarhalaman admin di atas isi halaman. */
export default function AdminLayout() {
  return (
    <div>
      <nav aria-label="Menu admin" className="mx-auto flex max-w-6xl gap-6 border-b border-gray-200 px-4 pt-4 sm:px-6">
        {TABS.map((tab) => (
          <NavLink key={tab.to} to={tab.to} className={tabClass}>{tab.label}</NavLink>
        ))}
      </nav>
      <Outlet />
    </div>
  );
}
