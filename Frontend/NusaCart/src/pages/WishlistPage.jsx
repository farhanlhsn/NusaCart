import { useCallback, useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { Heart, ShoppingCart, Trash2, Grid3X3, List, Search, Check } from "lucide-react";
import useWishlistStore from "../stores/wishlistStore";
import useShopActions from "../hooks/useShopActions";
import StarRating from "../components/StarRating";
import ErrorState from "../components/ui/ErrorState";
import EmptyState from "../components/ui/EmptyState";
import { assetUrl } from "../config";
import { formatRupiah } from "../utils/format";
import { getErrorMessage } from "../services/api";
import { notify } from "../lib/notify";
import placeholder from "../assets/product-placeholder.svg";

const SORT_OPTIONS = [
    { value: "newest", label: "Terbaru" },
    { value: "oldest", label: "Terlama" },
    { value: "price-low", label: "Harga Terendah" },
    { value: "price-high", label: "Harga Tertinggi" },
    { value: "rating", label: "Rating Tertinggi" },
    { value: "name", label: "Nama A-Z" },
];

const compare = {
    newest: (a, b) => new Date(b.createdAt || 0) - new Date(a.createdAt || 0),
    oldest: (a, b) => new Date(a.createdAt || 0) - new Date(b.createdAt || 0),
    "price-low": (a, b) => (a.price || 0) - (b.price || 0),
    "price-high": (a, b) => (b.price || 0) - (a.price || 0),
    rating: (a, b) => (b.ratingAvg || 0) - (a.ratingAvg || 0),
    name: (a, b) => (a.productName || "").localeCompare(b.productName || "", "id"),
};

/** Kartu/baris produk wishlist. Didefinisikan di luar halaman agar tidak dibuat ulang setiap render. */
function WishlistItem({ item, layout, selected, busy, onSelect, onRemove, onAddToCart }) {
    const active = item.isActive !== false;
    const inStock = (item.stock || 0) > 0;
    const canBuy = active && inStock;
    const hasRating = item.ratingAvg !== null && item.ratingAvg !== undefined && item.ratingCount > 0;
    const image = item.imageUrls?.[0] ? assetUrl(item.imageUrls[0]) : placeholder;
    const isList = layout === "list";

    return (
        <article
            className={`relative bg-white rounded-2xl shadow-lg border-2 transition-shadow hover:shadow-xl ${
                isList ? "flex flex-wrap sm:flex-nowrap items-center gap-4 p-4" : "flex flex-col"
            } ${selected ? "border-brand-600 ring-2 ring-brand-200" : "border-gray-100"} ${active ? "" : "opacity-80"}`}
        >
            <label className={`absolute z-10 ${isList ? "top-3 left-3" : "top-4 left-4"} cursor-pointer`}>
                <input
                    type="checkbox"
                    checked={selected}
                    onChange={() => onSelect(item.productId)}
                    className="sr-only peer"
                    aria-label={`Pilih ${item.productName}`}
                />
                <span className="w-6 h-6 rounded-lg border-2 flex items-center justify-center bg-white border-gray-300 shadow-sm peer-checked:bg-brand-600 peer-checked:border-brand-600 peer-checked:text-white peer-focus-visible:ring-2 peer-focus-visible:ring-brand-400 text-transparent">
                    <Check className="w-4 h-4" />
                </span>
            </label>

            <Link
                to={`/product/${item.productId}`}
                className={isList ? "flex-shrink-0" : "block overflow-hidden rounded-t-2xl bg-gray-100"}
                aria-label={`Lihat ${item.productName}`}
            >
                <img
                    loading="lazy"
                    src={image}
                    alt=""
                    className={isList ? "w-24 h-24 object-cover rounded-xl ml-8" : "w-full aspect-square object-cover"}
                    onError={(e) => {
                        if (!e.currentTarget.src.endsWith(placeholder)) e.currentTarget.src = placeholder;
                    }}
                />
            </Link>

            <div className={`${isList ? "flex-1 min-w-0 basis-48" : "p-5 flex flex-col flex-1"}`}>
                <h3 className="font-bold text-lg text-gray-900 line-clamp-2">
                    <Link to={`/product/${item.productId}`} className="hover:text-brand-600 transition-colors">
                        {item.productName}
                    </Link>
                </h3>
                {item.namaToko && <p className="text-sm text-gray-600 truncate">{item.namaToko}</p>}

                <div className="flex items-center gap-1 my-2">
                    {hasRating ? (
                        <>
                            <StarRating rating={item.ratingAvg} size="sm" />
                            <span className="text-sm text-gray-500">({item.ratingCount})</span>
                        </>
                    ) : (
                        <span className="text-sm text-gray-500">Belum ada ulasan</span>
                    )}
                </div>

                <div className="flex items-center justify-between gap-2 mb-3">
                    <span className="text-xl font-bold text-brand-600">{formatRupiah(item.price)}</span>
                    <span className={`px-3 py-1 rounded-full text-sm font-medium ${canBuy ? "bg-green-100 text-green-700" : "bg-brand-100 text-brand-700"}`}>
                        {!active ? "Tidak tersedia" : inStock ? "Tersedia" : "Habis"}
                    </span>
                </div>

                {!isList && (
                    <AddButton canBuy={canBuy} active={active} busy={busy} onClick={() => onAddToCart(item)} className="mt-auto w-full" />
                )}
            </div>

            <div className={`flex items-center gap-2 ${isList ? "" : "absolute top-4 right-4"}`}>
                {isList && <AddButton canBuy={canBuy} active={active} busy={busy} onClick={() => onAddToCart(item)} />}
                <button
                    type="button"
                    onClick={() => onRemove(item.productId)}
                    disabled={busy}
                    aria-label={`Hapus ${item.productName} dari wishlist`}
                    className="w-9 h-9 bg-white rounded-full shadow-md hover:bg-brand-50 flex items-center justify-center transition-colors disabled:opacity-50"
                >
                    <Trash2 className="w-4 h-4 text-gray-600" />
                </button>
            </div>
        </article>
    );
}

function AddButton({ canBuy, active, busy, onClick, className = "" }) {
    return (
        <button
            type="button"
            onClick={onClick}
            disabled={!canBuy || busy}
            className={`bg-brand-600 text-white py-2.5 px-4 rounded-xl font-semibold hover:bg-brand-700 disabled:bg-gray-300 disabled:text-gray-600 disabled:cursor-not-allowed transition-colors flex items-center justify-center gap-2 ${className}`}
        >
            <ShoppingCart className="w-4 h-4" />
            {!active ? "Tidak Tersedia" : canBuy ? "Tambah ke Keranjang" : "Stok Habis"}
        </button>
    );
}

export default function WishlistPage() {
    const { wishlistItems, loading, error, pendingIds, fetchWishlist, removeFromWishlist } = useWishlistStore();
    const { addToCart, addManyToCart, busyId } = useShopActions();

    const [searchQuery, setSearchQuery] = useState("");
    const [sortBy, setSortBy] = useState("newest");
    const [selectedItems, setSelectedItems] = useState([]);
    const [viewMode, setViewMode] = useState("grid");

    useEffect(() => {
        fetchWishlist();
    }, [fetchWishlist]);

    const items = useMemo(() => {
        const query = searchQuery.trim().toLowerCase();
        return wishlistItems
            .filter((item) => !query || (item.productName || "").toLowerCase().includes(query))
            .sort(compare[sortBy] || compare.newest);
    }, [wishlistItems, searchQuery, sortBy]);

    const selectedProducts = items.filter((item) => selectedItems.includes(item.productId));
    const allSelected = items.length > 0 && selectedProducts.length === items.length;

    const toggleSelect = useCallback(
        (productId) =>
            setSelectedItems((prev) => (prev.includes(productId) ? prev.filter((id) => id !== productId) : [...prev, productId])),
        []
    );

    const remove = useCallback(
        async (productId) => {
            try {
                await removeFromWishlist(productId);
                setSelectedItems((prev) => prev.filter((id) => id !== productId));
                notify.success("Dihapus dari wishlist.");
                return true;
            } catch (err) {
                notify.error(getErrorMessage(err, "Wishlist belum bisa diubah. Silakan coba lagi."));
                return false;
            }
        },
        [removeFromWishlist]
    );

    const handleRemoveSelected = async () => {
        for (const item of selectedProducts) {
            if (!(await remove(item.productId))) break;
        }
    };

    if (loading && wishlistItems.length === 0) {
        return (
            <div className="min-h-screen flex items-center justify-center" role="status">
                <div className="text-center">
                    <div className="animate-spin rounded-full h-16 w-16 border-b-2 border-brand-600 mx-auto mb-4"></div>
                    <p className="text-gray-600">Memuat wishlist...</p>
                </div>
            </div>
        );
    }

    if (error && wishlistItems.length === 0) {
        return (
            <div className="min-h-screen flex items-center justify-center px-4">
                <ErrorState title="Wishlist belum bisa dimuat" message={error} onRetry={() => fetchWishlist()} />
            </div>
        );
    }

    const buyable = items.filter((item) => item.isActive !== false && (item.stock || 0) > 0);

    return (
        <div className="min-h-screen bg-gradient-to-br from-gray-50 via-white to-gray-100">
            <div className="container mx-auto px-4 py-8">
                <div className="max-w-7xl mx-auto">
                    <div className="mb-8 flex flex-wrap items-center justify-between gap-4">
                        <div className="flex items-center gap-3">
                            <div className="w-10 h-10 bg-brand-600 rounded-xl flex items-center justify-center shadow-lg">
                                <Heart className="w-6 h-6 text-white" />
                            </div>
                            <h1 className="text-3xl sm:text-4xl font-bold text-gray-900">Wishlist</h1>
                            <span className="bg-brand-100 text-brand-700 px-4 py-2 rounded-full text-sm font-bold">
                                {items.length} produk
                            </span>
                        </div>
                        {buyable.length > 0 && (
                            <button
                                type="button"
                                onClick={() => addManyToCart(buyable)}
                                className="bg-green-600 text-white px-6 py-2 rounded-xl hover:bg-green-700 transition-colors font-medium shadow flex items-center gap-2"
                            >
                                <ShoppingCart className="w-4 h-4" />
                                Tambah Semua ke Keranjang
                            </button>
                        )}
                    </div>

                    {wishlistItems.length === 0 ? (
                        <EmptyState
                            icon={<Heart className="w-16 h-16" />}
                            title="Wishlist Kosong"
                            description="Belum ada produk yang ditambahkan ke wishlist."
                            action={
                                <Link to="/products" className="inline-block bg-brand-600 text-white px-8 py-3 rounded-xl font-semibold hover:bg-brand-700 transition-colors">
                                    Mulai Belanja
                                </Link>
                            }
                        />
                    ) : (
                        <>
                            <div className="bg-white rounded-2xl shadow-lg p-4 sm:p-6 mb-8">
                                <div className="flex flex-wrap items-center gap-4">
                                    <div className="relative flex-1 min-w-[200px] max-w-md">
                                        <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 w-5 h-5" />
                                        <input
                                            type="search"
                                            placeholder="Cari produk..."
                                            aria-label="Cari produk di wishlist"
                                            value={searchQuery}
                                            onChange={(e) => setSearchQuery(e.target.value)}
                                            className="w-full pl-10 pr-4 py-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-brand-600 focus:border-transparent"
                                        />
                                    </div>

                                    <select
                                        value={sortBy}
                                        onChange={(e) => setSortBy(e.target.value)}
                                        aria-label="Urutkan wishlist"
                                        className="px-4 py-3 border border-gray-200 rounded-xl focus:ring-2 focus:ring-brand-600 bg-white"
                                    >
                                        {SORT_OPTIONS.map((option) => (
                                            <option key={option.value} value={option.value}>
                                                {option.label}
                                            </option>
                                        ))}
                                    </select>

                                    <button
                                        type="button"
                                        onClick={() => setSelectedItems(allSelected ? [] : items.map((item) => item.productId))}
                                        className="text-brand-600 hover:text-brand-700 font-medium"
                                    >
                                        {allSelected ? "Batal Pilih Semua" : "Pilih Semua"}
                                    </button>

                                    <div className="flex bg-white border border-gray-200 rounded-lg p-1" role="group" aria-label="Tampilan wishlist">
                                        <button
                                            type="button"
                                            onClick={() => setViewMode("grid")}
                                            aria-label="Tampilan kisi"
                                            aria-pressed={viewMode === "grid"}
                                            className={`p-2 rounded-md ${viewMode === "grid" ? "bg-brand-600 text-white" : "text-gray-600 hover:bg-gray-100"}`}
                                        >
                                            <Grid3X3 className="w-5 h-5" />
                                        </button>
                                        <button
                                            type="button"
                                            onClick={() => setViewMode("list")}
                                            aria-label="Tampilan daftar"
                                            aria-pressed={viewMode === "list"}
                                            className={`p-2 rounded-md ${viewMode === "list" ? "bg-brand-600 text-white" : "text-gray-600 hover:bg-gray-100"}`}
                                        >
                                            <List className="w-5 h-5" />
                                        </button>
                                    </div>
                                </div>

                                {selectedProducts.length > 0 && (
                                    <div className="mt-4 flex flex-wrap items-center gap-3 border-t pt-4">
                                        <span className="text-sm text-gray-600">{selectedProducts.length} dipilih</span>
                                        <button
                                            type="button"
                                            onClick={() => addManyToCart(selectedProducts.filter((p) => p.isActive !== false && (p.stock || 0) > 0))}
                                            className="bg-green-600 text-white px-4 py-2 rounded-lg hover:bg-green-700 transition-colors flex items-center gap-2"
                                        >
                                            <ShoppingCart className="w-4 h-4" />
                                            Tambah ke Keranjang
                                        </button>
                                        <button
                                            type="button"
                                            onClick={handleRemoveSelected}
                                            className="bg-brand-600 text-white px-4 py-2 rounded-lg hover:bg-brand-700 transition-colors flex items-center gap-2"
                                        >
                                            <Trash2 className="w-4 h-4" />
                                            Hapus Dipilih
                                        </button>
                                    </div>
                                )}
                            </div>

                            {items.length === 0 ? (
                                <EmptyState title="Produk tidak ditemukan" description="Tidak ada produk di wishlist yang cocok dengan pencarian Anda." />
                            ) : (
                                <div className={viewMode === "grid" ? "grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-6" : "space-y-4"}>
                                    {items.map((item) => (
                                        <WishlistItem
                                            key={item.productId}
                                            item={item}
                                            layout={viewMode}
                                            selected={selectedItems.includes(item.productId)}
                                            busy={busyId === item.productId || pendingIds.includes(item.productId)}
                                            onSelect={toggleSelect}
                                            onRemove={remove}
                                            onAddToCart={addToCart}
                                        />
                                    ))}
                                </div>
                            )}
                        </>
                    )}
                </div>
            </div>
        </div>
    );
}
