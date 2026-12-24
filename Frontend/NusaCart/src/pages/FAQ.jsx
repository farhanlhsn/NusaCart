import React, { useState } from 'react';
import { LuUser, LuShoppingBag, LuHeart, LuSendHorizontal, LuShield } from 'react-icons/lu';
import { useNavigate } from 'react-router-dom';

const FAQ = () => {
    const navigate = useNavigate();
    const [openIndex, setOpenIndex] = useState(null);

    const toggleFAQ = (index) => {
        setOpenIndex(openIndex === index ? null : index);
    };

    const faqData = [
        {
            category: "Umum",
            icon: <LuUser className="w-5 h-5" />,
            questions: [
                {
                    question: "Apa itu NusaCart?",
                    answer: "NusaCart adalah marketplace yang mempertemukan pembeli dengan toko-toko lokal. Anda bisa menelusuri produk, berbelanja dari beberapa toko sekaligus, dan mengobrol dengan penjual."
                },
                {
                    question: "Bagaimana cara mendaftar di NusaCart?",
                    answer: "Klik 'Masuk / Daftar', lalu isi formulir pendaftaran. Kami mengirim kode verifikasi 6 digit ke nomor WhatsApp Anda; masukkan kode itu untuk mengaktifkan akun."
                },
                {
                    question: "Apakah gratis untuk berbelanja di NusaCart?",
                    answer: "Mendaftar dan menelusuri produk gratis. Anda hanya membayar harga produk sesuai pesanan. Biaya pengiriman tidak dihitung oleh platform, jadi tanyakan kepada penjual melalui chat sebelum membayar."
                }
            ]
        },
        {
            category: "Pemesanan & Pembayaran",
            icon: <LuShoppingBag className="w-5 h-5" />,
            questions: [
                {
                    question: "Bagaimana cara membayar?",
                    answer: "Pembayaran lewat transfer bank manual. Setelah checkout, transfer sesuai jumlah dan rekening yang tertera di halaman pembayaran, lalu tekan 'Saya Sudah Bayar'. Penjual akan memeriksa dan mengonfirmasi pembayaran Anda. Kami tidak menyediakan bayar di tempat (COD), kartu kredit, atau e-wallet."
                },
                {
                    question: "Berapa lama batas waktu pembayaran?",
                    answer: "Pesanan yang belum dibayar otomatis dibatalkan setelah 24 jam, dan stok dikembalikan. Batas waktunya tertera di halaman pembayaran dan riwayat pesanan."
                },
                {
                    question: "Bagaimana cara membatalkan pesanan?",
                    answer: "Dari halaman 'Pesanan Saya', Anda dapat membatalkan pesanan yang belum Anda tandai sudah dibayar. Jika pembayaran sudah ditandai atau dikonfirmasi, hubungi penjual melalui chat; pembatalan dilakukan oleh penjual, dan pengembalian dana dilakukan langsung oleh penjual."
                },
                {
                    question: "Apakah ada minimum pembelian?",
                    answer: "NusaCart tidak menetapkan minimum pembelian. Beberapa kode promo punya syarat minimal belanja yang tertera pada detail promo."
                }
            ]
        },
        {
            category: "Pengiriman",
            icon: <LuSendHorizontal className="w-5 h-5" />,
            questions: [
                {
                    question: "Berapa ongkos kirimnya?",
                    answer: "Platform tidak menghitung ongkos kirim dan tidak ada program gratis ongkir. Sepakati biaya dan kurir dengan penjual melalui chat sebelum membayar."
                },
                {
                    question: "Bagaimana cara melacak pesanan?",
                    answer: "Setelah penjual mengirim pesanan, kurir dan nomor resi muncul di halaman 'Pesanan Saya' beserta riwayat status pesanan. Anda dapat memakai nomor resi di situs kurir terkait."
                },
                {
                    question: "Bagaimana setelah barang sampai?",
                    answer: "Setelah status pesanan Dikirim atau Sampai Tujuan, tekan 'Pesanan Diterima' untuk menyelesaikan pesanan. Ulasan produk hanya dapat ditulis setelah pesanan selesai."
                }
            ]
        },
        {
            category: "Chat, Ulasan & Promo",
            icon: <LuHeart className="w-5 h-5" />,
            questions: [
                {
                    question: "Apakah chat dengan penjual berlangsung real-time?",
                    answer: "Chat dimuat ulang secara berkala, bukan real-time, sehingga balasan bisa muncul dengan jeda beberapa detik."
                },
                {
                    question: "Bagaimana memakai kode promo?",
                    answer: "Lihat kode yang berlaku di halaman Promo, salin, lalu masukkan saat checkout. Kode punya masa berlaku, kuota, dan bisa punya syarat minimal belanja."
                },
                {
                    question: "Bagaimana jika produk tidak sesuai?",
                    answer: "Hubungi penjual melalui chat dan jelaskan masalahnya. NusaCart belum menyediakan fitur pengajuan pengembalian barang di dalam aplikasi, jadi penyelesaiannya dilakukan bersama penjual. Jika buntu, hubungi kami lewat halaman Kontak."
                }
            ]
        }
    ];

    return (
        <div className="min-h-screen bg-gray-50 py-8">
            <div className="max-w-4xl mx-auto px-4">
                {/* Header */}
                <div className="text-center mb-12">
                    <div className="inline-flex items-center justify-center w-16 h-16 bg-brand-100 rounded-full mb-4">
                        <LuUser className="w-8 h-8 text-brand-600" />
                    </div>
                    <h1 className="text-4xl font-bold text-gray-900 mb-4">Pertanyaan yang Sering Diajukan</h1>
                    <p className="text-xl text-gray-600 max-w-2xl mx-auto">
                        Temukan jawaban untuk pertanyaan yang sering diajukan tentang NusaCart
                    </p>
                </div>

                {/* Contact CTA */}
                <div className="bg-gradient-to-r from-brand-600 to-brand-700 rounded-2xl p-6 mb-12 text-white">
                    <div className="flex flex-col md:flex-row items-center justify-between">
                        <div>
                            <h3 className="text-xl font-semibold mb-2">Tidak menemukan jawaban yang dicari?</h3>
                            <p className="text-white">Hubungi kami lewat email atau WhatsApp.</p>
                        </div>
                        <button 
                            onClick={() => navigate('/kontak')}
                            className="mt-4 md:mt-0 bg-white text-brand-600 px-6 py-3 rounded-xl font-semibold hover:bg-gray-100 transition-colors"
                        >
                            Hubungi Kami
                        </button>
                    </div>
                </div>

                {/* FAQ Categories */}
                <div className="space-y-8">
                    {faqData.map((category, categoryIndex) => (
                        <div key={categoryIndex} className="bg-white rounded-2xl shadow-sm border border-gray-200 overflow-hidden">
                            <div className="bg-gray-50 px-6 py-4 border-b border-gray-200">
                                <div className="flex items-center gap-3">
                                    <div className="w-10 h-10 bg-brand-100 rounded-full flex items-center justify-center">
                                        {category.icon}
                                    </div>
                                    <h2 className="text-xl font-semibold text-gray-900">{category.category}</h2>
                                </div>
                            </div>
                            
                            <div className="divide-y divide-gray-200">
                                {category.questions.map((item, questionIndex) => {
                                    const globalIndex = categoryIndex * 100 + questionIndex;
                                    const isOpen = openIndex === globalIndex;
                                    
                                    return (
                                        <div key={questionIndex}>
                                            <button
                                                type="button"
                                                id={`faq-button-${globalIndex}`}
                                                aria-expanded={isOpen}
                                                aria-controls={`faq-panel-${globalIndex}`}
                                                onClick={() => toggleFAQ(globalIndex)}
                                                className="w-full px-6 py-5 text-left hover:bg-gray-50 transition-colors focus:bg-gray-50"
                                            >
                                                <div className="flex items-center justify-between">
                                                    <span className="block text-lg font-medium text-gray-900 pr-4">
                                                        {item.question}
                                                    </span>
                                                    <div className="flex-shrink-0">
                                                        <span aria-hidden="true" className="text-gray-500 text-xl">
                                                            {isOpen ? "▲" : "▼"}
                                                        </span>
                                                    </div>
                                                </div>
                                            </button>
                                            
                                            {isOpen && (
                                                <div id={`faq-panel-${globalIndex}`} role="region" aria-labelledby={`faq-button-${globalIndex}`} className="px-6 pb-5">
                                                    <div className="border-l-4 border-brand-200 pl-4">
                                                        <p className="text-gray-700 leading-relaxed">
                                                            {item.answer}
                                                        </p>
                                                    </div>
                                                </div>
                                            )}
                                        </div>
                                    );
                                })}
                            </div>
                        </div>
                    ))}
                </div>

                {/* Still need help section */}
                <div className="mt-12 text-center bg-white rounded-2xl p-8 shadow-sm border border-gray-200">
                    <h3 className="text-2xl font-semibold text-gray-900 mb-4">Masih butuh bantuan?</h3>
                    <p className="text-gray-600 mb-6">
                        Kirim email atau chat WhatsApp, dan kami akan membantu secepatnya.
                    </p>
                    <div className="flex flex-col sm:flex-row gap-4 justify-center">
                        <button 
                            onClick={() => navigate('/kontak')}
                            className="bg-brand-600 text-white px-6 py-3 rounded-xl font-semibold hover:bg-brand-700 transition-colors"
                        >
                            Hubungi Kami
                        </button>
                        <button 
                            onClick={() => navigate('/')}
                            className="border border-gray-300 text-gray-700 px-6 py-3 rounded-xl font-semibold hover:bg-gray-50 transition-colors"
                        >
                            Kembali ke Beranda
                        </button>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default FAQ; 