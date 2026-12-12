import React from "react";
import { Link } from "react-router-dom";
import { FaEnvelope, FaPhone, FaWhatsapp, FaMapMarkerAlt } from "react-icons/fa";
import { CONTACT } from "../config";

const WHATSAPP_TEXT = "Halo NusaCart, saya ingin bertanya tentang...";
const MAIL_SUBJECT = "Pertanyaan untuk NusaCart";
const MAIL_BODY = "Halo NusaCart,\n\nSaya ingin bertanya tentang...\n";

const emailHref = `mailto:${CONTACT.email}?subject=${encodeURIComponent(MAIL_SUBJECT)}&body=${encodeURIComponent(MAIL_BODY)}`;
const whatsappHref = `https://wa.me/${CONTACT.phoneDigits}?text=${encodeURIComponent(WHATSAPP_TEXT)}`;

const BUTTON = "inline-flex items-center justify-center gap-2 rounded-lg px-6 py-3 font-semibold transition-colors";

export default function Kontak() {
    return (
        <div className="min-h-screen bg-gray-50 p-4">
            <div className="mx-auto max-w-4xl overflow-hidden rounded-2xl bg-white shadow-xl">
                <nav aria-label="Breadcrumb" className="border-b border-gray-200 px-6 py-4">
                    <div className="flex items-center space-x-2 text-sm text-gray-600">
                        <Link to="/" className="transition-colors hover:text-brand-600">Beranda</Link>
                        <span aria-hidden="true">|</span>
                        <span aria-current="page" className="font-medium text-brand-600">Kontak</span>
                    </div>
                </nav>

                <div className="p-6 md:p-10">
                    <header className="mb-8 text-center">
                        <h1 className="mb-3 text-3xl font-bold text-gray-800 md:text-4xl">Hubungi Kami</h1>
                        <p className="mx-auto max-w-2xl text-gray-600">
                            Punya pertanyaan, kendala pesanan, atau saran? Kirim email atau chat WhatsApp, pesan awalnya sudah kami siapkan.
                            Untuk pertanyaan tentang produk atau pesanan tertentu, chat langsung penjual dari halaman produk atau{" "}
                            <Link to="/chat" className="font-medium text-brand-600 underline">halaman Chat</Link>.
                        </p>
                    </header>

                    <div className="mb-10 flex flex-col justify-center gap-4 sm:flex-row">
                        <a href={emailHref} className={`${BUTTON} bg-brand-600 text-white hover:bg-brand-700`}>
                            <FaEnvelope className="h-5 w-5" aria-hidden="true" />
                            Kirim Email
                        </a>
                        <a href={whatsappHref} target="_blank" rel="noopener noreferrer" className={`${BUTTON} border-2 border-brand-600 text-brand-600 hover:bg-brand-50`}>
                            <FaWhatsapp className="h-5 w-5" aria-hidden="true" />
                            Chat WhatsApp
                        </a>
                    </div>

                    <dl className="grid grid-cols-1 gap-6 md:grid-cols-3">
                        <div className="rounded-xl border border-gray-200 p-6 text-center">
                            <FaEnvelope className="mx-auto mb-3 h-7 w-7 text-brand-600" aria-hidden="true" />
                            <dt className="mb-1 font-semibold text-gray-800">Email</dt>
                            <dd><a href={`mailto:${CONTACT.email}`} className="break-all text-gray-700 hover:text-brand-600">{CONTACT.email}</a></dd>
                        </div>
                        <div className="rounded-xl border border-gray-200 p-6 text-center">
                            <FaPhone className="mx-auto mb-3 h-7 w-7 text-brand-600" aria-hidden="true" />
                            <dt className="mb-1 font-semibold text-gray-800">Telepon / WhatsApp</dt>
                            <dd><a href={`tel:+${CONTACT.phoneDigits}`} className="text-gray-700 hover:text-brand-600">{CONTACT.phoneDisplay}</a></dd>
                        </div>
                        <div className="rounded-xl border border-gray-200 p-6 text-center">
                            <FaMapMarkerAlt className="mx-auto mb-3 h-7 w-7 text-brand-600" aria-hidden="true" />
                            <dt className="mb-1 font-semibold text-gray-800">Lokasi</dt>
                            <dd className="text-gray-700">{CONTACT.address}</dd>
                        </div>
                    </dl>

                    <p className="mt-10 text-center text-sm text-gray-600">
                        Cari jawaban cepat? Lihat <Link to="/faq" className="font-medium text-brand-600 underline">FAQ</Link>.
                    </p>
                </div>
            </div>
        </div>
    );
}
