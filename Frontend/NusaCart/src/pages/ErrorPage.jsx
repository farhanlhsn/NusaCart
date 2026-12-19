import React from "react";
import { Link, isRouteErrorResponse, useRouteError } from "react-router-dom";
import error from "../assets/404.png";

/** Halaman galat rute: 404 untuk halaman yang tidak ada, pesan umum untuk galat lain. */
export default function ErrorPage() {
    const routeError = useRouteError();
    // Tanpa galat rute berarti dirender oleh rute "*" (alamat tidak dikenal).
    const notFound = !routeError || (isRouteErrorResponse(routeError) && routeError.status === 404);

    return (
        <div role={notFound ? undefined : "alert"} className="flex flex-col items-center justify-center bg-white h-full py-12 md:py-20 px-4">
            <img src={error} alt="" className="w-[200px] md:w-[300px] object-contain" />
            <div className="flex flex-col gap-[16px] items-center justify-center pb-[16px]">
                <h1 className="text-2xl md:text-4xl font-bold text-gray-800 text-center pb-[16px]">
                    {notFound ? (
                        <>404 <br /> Halaman Tidak Ditemukan</>
                    ) : (
                        "Terjadi Kesalahan"
                    )}
                </h1>
                <p className="text-sm md:text-base text-gray-600 text-center">
                    {notFound
                        ? "Maaf, halaman yang Anda cari tidak ada."
                        : "Maaf, terjadi kesalahan saat memuat halaman ini. Coba muat ulang halaman atau kembali ke beranda."}
                </p>
            </div>
            <div className="flex flex-wrap justify-center gap-3">
                {!notFound && (
                    <button type="button" onClick={() => window.location.reload()} className="px-4 md:px-6 py-2 md:py-3 border border-brand-600 text-brand-600 rounded-lg hover:bg-brand-50 transition-colors text-sm md:text-base">
                        Muat Ulang
                    </button>
                )}
                <Link to="/" className="px-4 md:px-6 py-2 md:py-3 bg-brand-600 text-white rounded-lg hover:bg-brand-700 transition-colors text-sm md:text-base">
                    Kembali ke Beranda
                </Link>
            </div>
        </div>
    )
}
