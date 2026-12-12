import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import useCategoryStore from '../stores/categoryStore';
import ErrorState from '../components/ui/ErrorState';
import { categoryStyle } from '../utils/catalog';

export default function CategoriesListPage() {
    const { generalCategories, generalLoading, generalError, fetchGeneralCategories } = useCategoryStore();

    useEffect(() => {
        fetchGeneralCategories();
    }, [fetchGeneralCategories]);

    return (
        <div className="min-h-screen bg-gray-50 py-8 px-4">
            <div className="max-w-7xl mx-auto">
                <nav className="flex items-center text-sm text-gray-500 mb-6" aria-label="Breadcrumb">
                    <Link to="/" className="hover:underline text-indigo-600 font-medium">Beranda</Link>
                    <span className="mx-2" aria-hidden="true">|</span>
                    <span className="text-gray-800 font-semibold">Kategori</span>
                </nav>
                <h1 className="text-3xl font-extrabold text-gray-900 mb-2">Semua Kategori</h1>
                <p className="text-gray-600 mb-8">Jelajahi berbagai kategori produk yang tersedia di NusaCart.</p>

                {generalLoading ? (
                    <div className="flex justify-center items-center py-20" role="status">
                        <div className="animate-spin rounded-full h-10 w-10 border-b-2 border-indigo-500"></div>
                        <span className="ml-4 text-gray-600 text-lg">Memuat kategori...</span>
                    </div>
                ) : generalError ? (
                    <ErrorState message={generalError} onRetry={() => fetchGeneralCategories({ force: true })} />
                ) : (
                    <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6 gap-6">
                        {generalCategories.map(category => {
                            const { icon, color } = categoryStyle(category.value);
                            return (
                                <div key={category.value} className="bg-white rounded-2xl shadow-md p-6 flex flex-col items-center text-center hover:shadow-lg transition-all">
                                    <div className={`w-16 h-16 rounded-full ${color} flex items-center justify-center text-3xl mb-4 text-white`} aria-hidden="true">
                                        {icon}
                                    </div>
                                    <div className="font-bold text-lg mb-2 text-gray-900">{category.displayName}</div>
                                    <Link
                                        to={`/categories/${category.value}`}
                                        className="mt-2 px-4 py-2 bg-indigo-600 text-white rounded-lg font-semibold hover:bg-indigo-700 transition-colors shadow"
                                    >
                                        Lihat Produk
                                    </Link>
                                </div>
                            );
                        })}
                    </div>
                )}
            </div>
        </div>
    );
}
