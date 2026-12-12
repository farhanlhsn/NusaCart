import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import EditProfile from "../components/EditProfile";
import useAuthStore from "../stores/authStore";
import AddressList from "../components/AddressList";
import SellerRegistrationModal from "../components/SellerRegistrationModal";
import { useConfirm } from "../hooks/useConfirm";
import Button from "../components/ui/Button";

const TABS = [
  { id: "profile", label: "Profil Saya" },
  { id: "address", label: "Daftar Alamat" },
];
const LINKS = [
  { to: "/cart", label: "Keranjang Saya" },
  { to: "/wishlist", label: "Wishlist Saya" },
  { to: "/orders", label: "Pesanan Saya" },
];

const tabClass = (active) =>
  `whitespace-nowrap rounded px-4 py-2 text-left ${active ? "font-semibold text-brand-600" : "text-gray-500 hover:text-gray-800"}`;

export default function Profile() {
  const navigate = useNavigate();
  const confirm = useConfirm();
  const user = useAuthStore((state) => state.user);
  const logout = useAuthStore((state) => state.logout);
  const [activeMenu, setActiveMenu] = useState("profile");
  const [isLoggingOut, setIsLoggingOut] = useState(false);
  const [showSellerModal, setShowSellerModal] = useState(false);

  const hasSellerRole = user?.roles?.includes("SELLER");
  const activeLabel = TABS.find((tab) => tab.id === activeMenu)?.label;

  const handleLogout = async () => {
    const ok = await confirm({
      title: "Keluar dari akun?",
      message: "Anda perlu masuk kembali untuk berbelanja.",
      confirmText: "Keluar",
    });
    if (!ok) return;
    setIsLoggingOut(true);
    try {
      await logout();
      navigate("/login");
    } finally {
      setIsLoggingOut(false);
    }
  };

  const sellerButton = hasSellerRole ? (
    <Button size="lg" onClick={() => navigate("/seller")} className="w-full">Pergi ke Toko</Button>
  ) : (
    <Button size="lg" onClick={() => setShowSellerModal(true)} className="w-full">Buat Toko</Button>
  );

  return (
    <div className="min-h-screen bg-gray-50 p-4">
      <div className="overflow-hidden rounded-2xl bg-white shadow-xl">
        <div className="mx-4 mt-3 flex flex-wrap items-center justify-between gap-2 text-sm sm:mx-6">
          <nav aria-label="Breadcrumb" className="flex items-center space-x-2 text-gray-600">
            <Link to="/" className="transition-colors hover:text-brand-600">Beranda</Link>
            <span aria-hidden="true">|</span>
            <span>Akun Saya</span>
            <span aria-hidden="true">|</span>
            <span className="text-black">{activeLabel}</span>
          </nav>
          <div className="text-black">
            Selamat Datang! <span className="text-brand-600">{user?.name || "Pengguna"}</span>
          </div>
        </div>

        <div className="flex flex-col lg:flex-row">
          {/* Tab horizontal di bawah lg */}
          <nav aria-label="Menu akun" className="flex gap-1 overflow-x-auto border-b border-gray-200 px-4 py-2 lg:hidden">
            {TABS.map((tab) => (
              <button key={tab.id} type="button" onClick={() => setActiveMenu(tab.id)}
                aria-current={activeMenu === tab.id ? "page" : undefined} className={tabClass(activeMenu === tab.id)}>
                {tab.label}
              </button>
            ))}
            {LINKS.map((link) => (
              <Link key={link.to} to={link.to} className={tabClass(false)}>{link.label}</Link>
            ))}
          </nav>

          {/* Sidebar di lg ke atas */}
          <aside className="hidden w-80 shrink-0 bg-white p-6 lg:block">
            <h3 className="mb-1 text-lg font-semibold">Kelola Akun Saya</h3>
            <ul className="mb-2 space-y-3">
              {TABS.map((tab) => (
                <li key={tab.id}>
                  <button type="button" onClick={() => setActiveMenu(tab.id)} aria-current={activeMenu === tab.id ? "page" : undefined}
                    className={`w-full px-8 text-left ${activeMenu === tab.id ? "font-semibold text-brand-600" : "text-gray-600 hover:text-gray-900"}`}>
                    {tab.label}
                  </button>
                </li>
              ))}
            </ul>
            <h3 className="mb-1 text-lg font-semibold">Belanja Saya</h3>
            <ul className="mb-3 space-y-3">
              {LINKS.map((link) => (
                <li key={link.to}>
                  <Link to={link.to} className="block w-full px-8 text-left text-gray-600 hover:text-gray-900">{link.label}</Link>
                </li>
              ))}
            </ul>
            <div className="space-y-3">
              {sellerButton}
              <Button size="lg" variant="secondary" onClick={handleLogout} loading={isLoggingOut} className="w-full">
                {isLoggingOut ? "Keluar..." : "Keluar"}
              </Button>
            </div>
          </aside>

          <main className="flex-1 bg-gray-50 p-4 sm:p-6">
            {activeMenu === "address" ? <AddressList /> : <EditProfile />}
            {/* Aksi akun untuk layar kecil (di lg ada di sidebar) */}
            <div className="mt-6 flex flex-col gap-3 sm:flex-row lg:hidden">
              {sellerButton}
              <Button size="lg" variant="secondary" onClick={handleLogout} loading={isLoggingOut} className="w-full">
                {isLoggingOut ? "Keluar..." : "Keluar"}
              </Button>
            </div>
          </main>
        </div>
      </div>

      <SellerRegistrationModal show={showSellerModal} onClose={() => setShowSellerModal(false)} />
    </div>
  );
}
