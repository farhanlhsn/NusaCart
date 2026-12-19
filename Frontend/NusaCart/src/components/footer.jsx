import React from "react";
import { Link } from "react-router-dom";
import { FaInstagram, FaTwitter, FaFacebook, FaYoutube, FaEnvelope, FaPhone, FaMapMarkerAlt } from "react-icons/fa";
import { LuShoppingBag, LuHeart, LuUser } from "react-icons/lu";
import NusaCartLogo from "../assets/NusaCartLogo.svg";
import NusaCartTitle from "../assets/NusaCartTitle.svg";
import { CONTACT, SOCIALS, phoneHref } from "../config";
import useAuthStore from "../stores/authStore";

const LINK_CLASS = "flex w-full items-center gap-3 text-left text-white/90 transition-all duration-200 hover:translate-x-1 hover:text-white";
const SOCIAL_CLASS = "flex h-10 w-10 items-center justify-center rounded-full bg-white/20 backdrop-blur-sm transition-all duration-200 hover:scale-110 hover:bg-white/30";

const SOCIAL_ICONS = { instagram: FaInstagram, twitter: FaTwitter, facebook: FaFacebook, youtube: FaYoutube };

export default function Footer() {
    const isAuthenticated = useAuthStore((state) => state.isAuthenticated);
    const telHref = phoneHref(CONTACT);
    return (
        <footer className="relative overflow-hidden bg-gradient-to-br from-brand-600 via-brand-700 to-brand-800 text-white">
            <div className="absolute inset-0 opacity-10" aria-hidden="true">
                <div className="absolute left-0 top-0 h-96 w-96 -translate-x-1/2 -translate-y-1/2 rounded-full bg-white blur-3xl"></div>
                <div className="absolute bottom-0 right-0 h-80 w-80 translate-x-1/2 translate-y-1/2 rounded-full bg-white blur-3xl"></div>
            </div>

            <div className="relative z-10 mx-auto max-w-7xl px-4 py-12 md:py-16">
                <div className="grid grid-cols-1 gap-8 md:grid-cols-2 md:gap-12 lg:grid-cols-4">
                    {/* Tentang singkat */}
                    <div className="lg:col-span-2">
                        <div className="rounded-2xl border border-white/20 bg-white/10 p-6 backdrop-blur-sm">
                            <img src={NusaCartTitle} alt="NusaCart" className="mb-4 h-6 w-auto brightness-0 invert" />
                            <h2 className="mb-2 text-lg font-semibold">Belanja dari toko-toko di seluruh Indonesia</h2>
                            <p className="mb-4 text-sm text-white/90">
                                Pembayaran lewat transfer bank dan dikonfirmasi langsung oleh penjual. Ada pertanyaan sebelum membeli? Chat penjual atau hubungi kami.
                            </p>
                            {CONTACT.email && (
                                <a href={`mailto:${CONTACT.email}`} className="inline-flex items-center gap-2 rounded-xl bg-white/20 px-4 py-2 text-sm font-medium hover:bg-white/30">
                                    <FaEnvelope className="h-4 w-4" aria-hidden="true" />
                                    {CONTACT.email}
                                </a>
                            )}
                        </div>
                    </div>

                    {/* Tautan cepat */}
                    <nav aria-label="Tautan cepat">
                        <h2 className="mb-6 flex items-center gap-2 text-xl font-bold">
                            <span className="h-6 w-1 rounded-full bg-white" aria-hidden="true"></span>
                            Tautan Cepat
                        </h2>
                        <ul className="space-y-3">
                            <li><Link to="/products" className={LINK_CLASS}><LuShoppingBag className="h-4 w-4" aria-hidden="true" /><span>Toko</span></Link></li>
                            <li><Link to="/wishlist" className={LINK_CLASS}><LuHeart className="h-4 w-4" aria-hidden="true" /><span>Wishlist</span></Link></li>
                            <li><Link to="/profile" className={LINK_CLASS}><LuUser className="h-4 w-4" aria-hidden="true" /><span>Akun Saya</span></Link></li>
                            <li><Link to="/cart" className={LINK_CLASS}><span>Keranjang</span></Link></li>
                            {!isAuthenticated && (
                                <li><Link to="/login" className={LINK_CLASS}><span>Masuk / Daftar</span></Link></li>
                            )}
                        </ul>
                    </nav>

                    {/* Bantuan & kontak */}
                    <div>
                        <nav aria-label="Bantuan">
                            <h2 className="mb-6 flex items-center gap-2 text-xl font-bold">
                                <span className="h-6 w-1 rounded-full bg-white" aria-hidden="true"></span>
                                Bantuan
                            </h2>
                            <ul className="space-y-3">
                                <li><Link to="/faq" className={LINK_CLASS}><span>FAQ</span></Link></li>
                                <li><Link to="/kontak" className={LINK_CLASS}><span>Hubungi Kami</span></Link></li>
                                <li><Link to="/terms" className={LINK_CLASS}><span>Syarat dan Ketentuan</span></Link></li>
                                <li><Link to="/privacy" className={LINK_CLASS}><span>Kebijakan Privasi</span></Link></li>
                            </ul>
                        </nav>

                        {(CONTACT.phoneDisplay || CONTACT.address) && (
                            <div className="mt-8 space-y-2 text-sm text-white/90">
                                {CONTACT.phoneDisplay && (telHref ? (
                                    <a href={telHref} className="flex items-center gap-3 hover:text-white">
                                        <FaPhone className="h-4 w-4" aria-hidden="true" />
                                        <span>{CONTACT.phoneDisplay}</span>
                                    </a>
                                ) : (
                                    <div className="flex items-center gap-3">
                                        <FaPhone className="h-4 w-4" aria-hidden="true" />
                                        <span>{CONTACT.phoneDisplay}</span>
                                    </div>
                                ))}
                                {CONTACT.address && (
                                    <div className="flex items-center gap-3">
                                        <FaMapMarkerAlt className="h-4 w-4" aria-hidden="true" />
                                        <span>{CONTACT.address}</span>
                                    </div>
                                )}
                            </div>
                        )}
                    </div>
                </div>

                <div className="mt-12 border-t border-white/20 pt-8">
                    <div className="flex flex-col items-center justify-between gap-6 md:flex-row">
                        <div className="flex items-center gap-4">
                            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-white/60 backdrop-blur-sm">
                                <img loading="lazy" src={NusaCartLogo} alt="" className="h-8 w-8" />
                            </div>
                            <div>
                                <img loading="lazy" src={NusaCartTitle} alt="NusaCart" className="h-6 w-auto brightness-0 invert" />
                                <p className="text-sm text-white/90">Marketplace tepercaya</p>
                            </div>
                        </div>

                        {SOCIALS.length > 0 && (
                            <div className="flex items-center gap-4">
                                <span className="mr-2 text-sm text-white/90">Ikuti kami:</span>
                                {SOCIALS.map((social) => {
                                    const Icon = SOCIAL_ICONS[social.key];
                                    return (
                                        <a key={social.key} href={social.href} target="_blank" rel="noopener noreferrer" aria-label={social.label} className={SOCIAL_CLASS}>
                                            <Icon className="h-5 w-5" aria-hidden="true" />
                                        </a>
                                    );
                                })}
                            </div>
                        )}

                        <div className="text-center md:text-right">
                            <p className="text-sm text-white/90">© {new Date().getFullYear()} NusaCart. Hak cipta dilindungi.</p>
                        </div>
                    </div>
                </div>
            </div>
        </footer>
    )
}
