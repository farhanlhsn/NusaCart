import { useCallback, useEffect } from "react";
import { Link, useParams } from "react-router-dom";
import useProductStore from "../stores/productStore";
import useCategoryStore from "../stores/categoryStore";
import ProductCard from "../components/ProductCard";
import Pagination from "../components/ui/Pagination";
import ErrorState from "../components/ui/ErrorState";
import { categoryStyle } from "../utils/catalog";

const PAGE_SIZE = 12;

export default function CategoryPage() {
    const { categoryValue } = useParams();
    const { products, loading, error, fetchProductsWithFilters, pagination } = useProductStore();
    const { generalCategories, generalLoaded, generalLoading, generalError, fetchGeneralCategories } = useCategoryStore();

    const load = useCallback(
        (page) => fetchProductsWithFilters(page, PAGE_SIZE, { generalCategory: categoryValue }),
        [fetchProductsWithFilters, categoryValue]
    );

    useEffect(() => {
        fetchGeneralCategories();
    }, [fetchGeneralCategories]);

    useEffect(() => {
        if (categoryValue) load(0);
    }, [categoryValue, load]);

    const category = generalCategories.find(cat => cat.value === categoryValue);
    const { icon, color } = categoryStyle(categoryValue);
    const currentPage = pagination.currentPage || 0;

    if (generalLoading || (!generalLoaded && !generalError)) {
        return (
            <div className="min-h-screen flex items-center justify-center bg-gray-50" role="status">
                <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-indigo-500"></div>
                <span className="ml-4 text-gray-600 text-lg">Memuat kategori...</span>
            </div>
        );
    }

    if (generalError) {
        return (
            <div className="min-h-screen bg-gray-50 py-8 px-4">
                <ErrorState className="max-w-xl mx-auto" message={generalError} onRetry={() => fetchGeneralCategories({ force: true })} />
            </div>
        );
    }

    if (!category) {
        return (
            <div className="min-h-screen flex flex-col items-center justify-center bg-gray-50">
                <h2 className="text-2xl font-bold text-gray-800 mb-4">Kategori tidak ditemukan</h2>
                <Link to="/categories" className="px-6 py-3 bg-indigo-600 text-white rounded-xl hover:bg-indigo-700 transition-colors font-semibold shadow-md">
                    Kembali ke Daftar Kategori
                </Link>
            </div>
        );
    }

    return (
        <div className="min-h-screen bg-gray-50 py-8 px-4">
            <div className="max-w-7xl mx-auto">
                <nav aria-label="Breadcrumb" className="flex items-center space-x-2 text-sm text-gray-600 mb-6">
                    <Link to="/" className="hover:text-brand-600 transition-colors">Beranda</Link>
                    <span aria-hidden="true">|</span>
                    <Link to="/categories" className="hover:text-brand-600 transition-colors">Kategori</Link>
                    <span aria-hidden="true">|</span>
                    <span className="text-brand-600 font-medium">{category.displayName}</span>
                </nav>
                <div className="flex items-center gap-4 mb-8">
                    <div className={`w-16 h-16 rounded-full ${color} flex items-center justify-center text-3xl text-white`} aria-hidden="true">
                        {icon}
                    </div>
                    <div>
                        <h1 className="text-3xl font-extrabold text-gray-900">{category.displayName}</h1>
                        <p className="text-gray-600">Lihat produk-produk terbaik di kategori {category.displayName}.</p>
                    </div>
                </div>
                {loading ? (
                    <div className="flex justify-center items-center py-20" role="status">
                        <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-indigo-500"></div>
                        <span className="ml-4 text-gray-600 text-lg">Memuat produk...</span>
                    </div>
                ) : error ? (
                    <ErrorState message={error} onRetry={() => load(currentPage)} />
                ) : products.length === 0 ? (
                    <div className="text-center py-20 bg-white border border-gray-200 rounded-2xl shadow-sm">
                        <h3 className="text-2xl font-bold text-gray-800">Belum Ada Produk di Kategori Ini</h3>
                        <p className="mt-2 text-gray-600 max-w-md mx-auto">Saat ini belum ada produk di kategori {category.displayName}. Silakan cek kembali nanti.</p>
                        <Link to="/products" className="inline-block mt-8 px-6 py-3 bg-indigo-600 text-white rounded-xl hover:bg-indigo-700 transition-colors font-semibold shadow-md">
                            Lihat Semua Produk
                        </Link>
                    </div>
                ) : (
                    <>
                        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-6">
                            {products.map(product => (
                                <ProductCard key={product.productId} product={product} />
                            ))}
                        </div>
                        <Pagination
                            className="mt-8"
                            page={currentPage}
                            totalPages={pagination.totalPages}
                            onPageChange={(page) => {
                                load(page);
                                window.scrollTo({ top: 0, behavior: 'smooth' });
                            }}
                        />
                    </>
                )}
            </div>
        </div>
    );
}
