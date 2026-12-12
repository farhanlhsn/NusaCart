import React, { useState, useEffect, useRef } from "react";
import logo from "../assets/Logo.png";
import {
  HeartIcon,
  ShoppingCartIcon,
  ChatBubbleLeftRightIcon,
  ClipboardDocumentListIcon,
  UserIcon,
  MagnifyingGlassIcon,
  Bars3Icon,
  XMarkIcon
} from "@heroicons/react/24/outline";
import "./navbar.css";
import useAuthStore from "../stores/authStore";
import useCartStore from "../stores/cartStore";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { assetUrl } from '../config';

const MENU_LINKS = [
  { to: "/", label: "Beranda", end: true },
  { to: "/kontak", label: "Kontak" },
  { to: "/about", label: "Tentang" },
];

const menuClass = (base) => ({ isActive }) => `${base}${isActive ? " active" : ""}`;

function CartBadge({ count }) {
  if (count <= 0) return null;
  return (
    <span className="notification-badge" aria-hidden="true">
      {count > 99 ? "99+" : count}
    </span>
  );
}

export default function Navbar() {
  const user = useAuthStore((state) => state.user);
  const cartCount = useCartStore((state) => state.products.reduce((sum, p) => sum + (p.qty || 0), 0));
  const [isMenuOpen, setIsMenuOpen] = useState(false);
  const [isScrolled, setIsScrolled] = useState(false);
  const [searchQuery, setSearchQuery] = useState("");
  const navigate = useNavigate();
  const containerRef = useRef(null);
  const isAdmin = Boolean(user?.roles?.includes("ADMIN"));
  const cartLabel = cartCount > 0 ? `Keranjang, ${cartCount} barang` : "Keranjang";

  useEffect(() => {
    const handleScroll = () => setIsScrolled(window.scrollY > 0);
    window.addEventListener('scroll', handleScroll);
    return () => window.removeEventListener('scroll', handleScroll);
  }, []);

  // Selaraskan --navbar-h dengan tinggi navbar sebenarnya (bar merah + navigasi, tanpa menu mobile).
  useEffect(() => {
    const el = containerRef.current;
    if (!el) return undefined;
    const bar = el.querySelector('.top-bar');
    const nav = el.querySelector('.main-nav');
    const update = () => {
      const height = (bar?.offsetHeight || 0) + (nav?.offsetHeight || 0);
      if (height > 0) document.documentElement.style.setProperty('--navbar-h', `${height}px`);
    };
    update();
    if (typeof ResizeObserver === 'undefined') return undefined;
    const observer = new ResizeObserver(update);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const profileImageUrl = user && user.profilePicture
        ? assetUrl(user.profilePicture)
        : null;

  const submitSearch = (e) => {
    e.preventDefault();
    if (searchQuery.trim()) {
      navigate(`/search?name=${encodeURIComponent(searchQuery.trim())}`);
      setIsMenuOpen(false);
    }
  };

  const closeMenu = () => setIsMenuOpen(false);

  return (
    <div ref={containerRef} className={`navbar-container ${isScrolled ? 'shadow-lg' : ''}`}>
      <div className="top-bar" />

      <nav className="main-nav" aria-label="Navigasi utama">
        <div className="nav-content">
          <div className="nav-left">
            <Link to="/" aria-label="NusaCart, ke beranda"><img src={logo} alt="" className="logo" /></Link>
            <div className="desktop-menu">
              {MENU_LINKS.map((item) => (
                <NavLink key={item.to} to={item.to} end={item.end} className={menuClass("menu-item")}>{item.label}</NavLink>
              ))}
              {user && <NavLink to="/orders" className={menuClass("menu-item")}>Pesanan</NavLink>}
              {isAdmin && <NavLink to="/admin/promos" className={menuClass("menu-item")}>Admin Promo</NavLink>}
            </div>
          </div>

          <div className="search-container">
            <form className="search-box" role="search" onSubmit={submitSearch}>
              <input
                type="text"
                aria-label="Cari produk atau toko"
                placeholder="Cari produk atau toko..."
                className="search-input"
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
              />
              <button type="submit" className="search-icon-button" aria-label="Cari">
                <MagnifyingGlassIcon className="search-icon icon" />
              </button>
            </form>
          </div>

          <div className="nav-right">
            <div className="desktop-icons">
              <Link to="/wishlist" className="icon-button" aria-label="Wishlist">
                <HeartIcon className="icon" />
              </Link>
              <Link to="/cart" className="icon-button" aria-label={cartLabel}>
                <ShoppingCartIcon className="icon" />
                <CartBadge count={cartCount} />
              </Link>
              <Link to="/chat" className="icon-button" aria-label="Chat">
                <ChatBubbleLeftRightIcon className="icon" />
              </Link>
              <Link to="/profile" className="icon-button" aria-label="Profil saya">
                {profileImageUrl ? (
                    <img src={profileImageUrl} alt="" className="object-cover w-10 h-10 rounded-full ring-1 ring-black/50" />
                ) : (
                    <UserIcon className="icon" />
                )}
              </Link>
            </div>
            <button
              type="button"
              className="mobile-menu-button"
              aria-label={isMenuOpen ? "Tutup menu" : "Buka menu"}
              aria-expanded={isMenuOpen}
              aria-controls="mobile-menu"
              onClick={() => setIsMenuOpen(!isMenuOpen)}
            >
              {isMenuOpen ? <XMarkIcon className="icon" /> : <Bars3Icon className="icon" />}
            </button>
          </div>
        </div>
      </nav>

      {isMenuOpen && (
        <div className="mobile-menu" id="mobile-menu">
          <div className="mobile-menu-content">
            <form className="mobile-search-box" role="search" onSubmit={submitSearch}>
              <input
                type="text"
                aria-label="Cari produk atau toko"
                placeholder="Cari produk atau toko..."
                className="mobile-search-input"
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
              />
              <button type="submit" className="search-icon-button" aria-label="Cari">
                <MagnifyingGlassIcon className="search-icon icon" />
              </button>
            </form>
            <div className="mobile-menu-items">
              {MENU_LINKS.map((item) => (
                <NavLink key={item.to} to={item.to} end={item.end} className={menuClass("mobile-menu-item")} onClick={closeMenu}>{item.label}</NavLink>
              ))}
              {isAdmin && (
                <NavLink to="/admin/promos" className={menuClass("mobile-menu-item")} onClick={closeMenu}>Admin Promo</NavLink>
              )}
            </div>
            <div className="mobile-icons-grid">
              <Link to="/wishlist" className="mobile-icon-button" onClick={closeMenu}>
                <div className="icon-container"><HeartIcon className="icon" /></div>
                <span className="icon-label">Wishlist</span>
              </Link>
              <Link to="/orders" className="mobile-icon-button" onClick={closeMenu}>
                <div className="icon-container"><ClipboardDocumentListIcon className="icon" /></div>
                <span className="icon-label">Pesanan</span>
              </Link>
              <Link to="/cart" className="mobile-icon-button" aria-label={cartLabel} onClick={closeMenu}>
                <div className="icon-container">
                  <ShoppingCartIcon className="icon" />
                  <CartBadge count={cartCount} />
                </div>
                <span className="icon-label">Keranjang</span>
              </Link>
              <Link to="/chat" className="mobile-icon-button" onClick={closeMenu}>
                <div className="icon-container"><ChatBubbleLeftRightIcon className="icon" /></div>
                <span className="icon-label">Chat</span>
              </Link>
              <Link to="/profile" className="mobile-icon-button" onClick={closeMenu}>
                <div className="icon-container"><UserIcon className="icon" /></div>
                <span className="icon-label">Akun</span>
              </Link>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
