import React from "react";
import { Link } from "react-router-dom";
import { CONTACT } from "../config";
import logo from "../assets/Logo.png";

export default function Tentang() {
    const teamMembers = [
        { name: "Athallah Zacky Maulana", position: "Full Stack Developer" },
        { name: "Muhammad Farhan Al Hasan", position: "Full Stack Developer" },
        { name: "Akbar Maulana Perdana", position: "Back End Developer" },
        { name: "Fikri Anwar", position: "UI/UX Designer & Back End Developer" },
        { name: "Adi Bintang Syahputra", position: "UI/UX Designer & Back End Developer" },
        { name: "Ali Hizqil Syauqani", position: "UI/UX Designer & Back End Developer" },
    ];
    const initials = (name) => name.split(" ").filter(Boolean).slice(0, 2).map((w) => w[0]).join("").toUpperCase();

    return (
        <div className="min-h-screen bg-gray-50 p-4">
            <div className="max-w-7xl mx-auto bg-white rounded-2xl shadow-xl overflow-hidden">
                <nav aria-label="Breadcrumb" className="px-6 py-4 border-b border-gray-200">
                    <div className="flex items-center space-x-2 text-sm text-gray-600">
                        <Link to="/" className="hover:text-brand-600 transition-colors">Beranda</Link>
                        <span aria-hidden="true">|</span>
                        <span aria-current="page" className="text-brand-600 font-medium">Tentang</span>
                    </div>
                </nav>

                {/* Main Content */}
                <div className="p-6">
                    {/* About Section */}
                    <div className="grid grid-cols-1 lg:grid-cols-2 gap-8 mb-12">
                        {/* Description */}
                        <div className="flex flex-col justify-center">
                            <h1 className="text-4xl font-bold text-gray-800 mb-6">Tentang NusaCart</h1>
                            <p className="text-gray-600 text-lg leading-relaxed mb-6">
                                NusaCart adalah marketplace yang mempertemukan pembeli dengan toko-toko lokal.
                                Pembeli bisa menelusuri produk, menyimpan wishlist, berbelanja dari beberapa toko sekaligus, dan
                                mengobrol langsung dengan penjual.
                            </p>
                            <p className="text-gray-600 text-lg leading-relaxed">
                                Pembayaran memakai transfer bank manual yang dikonfirmasi oleh penjual, dan ulasan hanya bisa
                                ditulis setelah pesanan selesai.
                            </p>
                        </div>

                        {/* Main Logo */}
                        <div className="flex items-center justify-center">
                            <div className="bg-gradient-to-br from-brand-50 to-brand-100 p-8 rounded-2xl">
                                <img
                                    src={logo}
                                    alt="NusaCart Logo"
                                    className="w-full max-w-md h-auto"
                                />
                            </div>
                        </div>
                    </div>

                    {/* Vision & Mission */}
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-8 mb-12">
                        <div className="bg-gradient-to-br from-blue-50 to-blue-100 p-6 rounded-2xl">
                            <h3 className="text-2xl font-bold text-blue-800 mb-4">Visi Kami</h3>
                            <p className="text-blue-700 leading-relaxed">
                                Menjadi platform e-commerce terdepan yang menghubungkan seluruh Nusantara 
                                dalam satu ekosistem digital yang inklusif dan berkelanjutan.
                            </p>
                        </div>
                        <div className="bg-gradient-to-br from-green-50 to-green-100 p-6 rounded-2xl">
                            <h3 className="text-2xl font-bold text-green-800 mb-4">Misi Kami</h3>
                            <p className="text-green-700 leading-relaxed">
                                Memberdayakan UMKM Indonesia dengan teknologi digital, menciptakan lapangan kerja, 
                                dan meningkatkan kesejahteraan masyarakat melalui perdagangan elektronik.
                            </p>
                        </div>
                    </div>

                    {/* Team Section */}
                    <div className="text-center mb-8">
                        <h2 className="text-3xl font-bold text-gray-800 mb-4">Tim Kami</h2>
                        <p className="text-gray-600 text-lg max-w-2xl mx-auto">
                            Dibangun oleh tim pengembang NusaCart.
                        </p>
                    </div>

                    {/* Team Grid */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-6">
                        {teamMembers.map((member, index) => (
                            <div key={index} className="bg-white border border-gray-200 rounded-2xl p-6 text-center hover:shadow-lg transition-shadow duration-300">
                                <div aria-hidden="true" className="w-20 h-20 mx-auto mb-4 rounded-full border-2 border-brand-200 bg-brand-100 flex items-center justify-center text-2xl font-bold text-brand-700">
                                    {initials(member.name)}
                                </div>
                                <h4 className="font-semibold text-gray-800 mb-1">{member.name}</h4>
                                <p className="text-sm text-gray-500">{member.position}</p>
                            </div>
                        ))}
                    </div>

                    {/* Contact Section */}
                    <div className="mt-12 bg-gradient-to-r from-brand-600 to-brand-600 rounded-2xl p-8 text-center text-white">
                        <h3 className="text-2xl font-bold mb-4">Hubungi Kami</h3>
                        <p className="text-white mb-6">
                            Punya pertanyaan atau ingin bergabung dengan NusaCart? 
                            Jangan ragu untuk menghubungi tim kami.
                        </p>
                        <div className="flex flex-wrap justify-center gap-4">
                            {CONTACT.email && (
                                <a href={`mailto:${CONTACT.email}`} className="bg-white text-brand-600 px-6 py-3 rounded-lg font-semibold hover:bg-brand-50 transition-colors">
                                    Email Kami
                                </a>
                            )}
                            {CONTACT.whatsapp && (
                                <a href={`https://wa.me/${CONTACT.whatsapp}`} target="_blank" rel="noopener noreferrer" className="border-2 border-white text-white px-6 py-3 rounded-lg font-semibold hover:bg-white hover:text-brand-600 transition-colors">
                                    WhatsApp
                                </a>
                            )}
                            {!CONTACT.email && !CONTACT.whatsapp && (
                                <Link to="/kontak" className="bg-white text-brand-600 px-6 py-3 rounded-lg font-semibold hover:bg-brand-50 transition-colors">
                                    Halaman Kontak
                                </Link>
                            )}
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
}
