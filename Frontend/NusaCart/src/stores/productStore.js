import { create } from 'zustand';
import { productAPI, unwrap, getErrorMessage } from '../services/api';
import { readPage } from '../utils/page';

// Penghitung permintaan: hanya respons permintaan terbaru yang boleh mengisi state.
let listRequestId = 0;
let detailRequestId = 0;

const useProductStore = create((set, get) => ({
  // State
  products: [],
  myProducts: [],
  activeProducts: [],
  currentProduct: null,
  loading: false,
  error: null,
  pagination: {
    currentPage: 0,
    totalPages: 0,
    totalElements: 0,
    size: 12
  },
  creating: false,
  updating: false,
  deleting: false,

  // Actions
  setLoading: (loading) => set({ loading }),
  setCreating: (creating) => set({ creating }),
  setUpdating: (updating) => set({ updating }),
  setDeleting: (deleting) => set({ deleting }),
  setError: (error) => set({ error }),
  clearError: () => set({ error: null }),

  // Fetch all products with pagination
  fetchProducts: (page = 0, size = 12) => get().fetchProductsWithFilters(page, size, {}),

  // Fetch products with filters. Permintaan terbaru menang: respons yang terlambat diabaikan.
  fetchProductsWithFilters: async (page = 0, size = 12, filters = {}) => {
    const validPage = Number.isInteger(page) ? page : 0;
    const validSize = Number.isInteger(size) ? size : 12;
    const requestId = ++listRequestId;

    set({ loading: true, error: null });
    try {
      const response = await productAPI.list({ ...filters, page: validPage, size: validSize });
      if (requestId !== listRequestId) return;
      const { items, pagination } = readPage(response, { page: validPage, size: validSize });
      set({ products: items, pagination, loading: false });
    } catch (error) {
      if (requestId !== listRequestId) return;
      set({ error: getErrorMessage(error, 'Produk belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'), loading: false });
    }
  },

  // Fetch product by ID
  fetchProductById: async (id) => {
    if (!id || isNaN(parseInt(id))) {
      const error = 'Produk tidak ditemukan.';
      set({ error, loading: false, currentProduct: null });
      throw new Error(error);
    }

    const requestId = ++detailRequestId;
    set({ loading: true, error: null, currentProduct: null });
    try {
      const response = await productAPI.getById(id);
      const product = unwrap(response);
      if (requestId === detailRequestId) set({ currentProduct: product, loading: false });
      return product;
    } catch (error) {
      if (requestId === detailRequestId) {
        set({
          error: getErrorMessage(error, 'Produk belum bisa dimuat. Periksa koneksi Anda lalu coba lagi.'),
          loading: false,
          currentProduct: null,
        });
      }
      throw error;
    }
  },

  // Fetch products by toko ID
  fetchProductsByTokoId: (tokoId, page = 0, size = 12, filters = {}) =>
    get().fetchProductsWithFilters(page, size, { ...filters, tokoId }),

  // Ubah sebagian field satu produk yang sudah dimuat (mis. isWishlisted setelah toggle).
  patchProduct: (productId, patch) =>
    set((state) => ({
      products: state.products.map((p) => (p.productId === productId ? { ...p, ...patch } : p)),
      currentProduct:
        state.currentProduct?.productId === productId ? { ...state.currentProduct, ...patch } : state.currentProduct,
    })),

  // Create new product
  createProduct: async (productData) => {
    set({ creating: true, error: null });
    try {
      if (!(productData instanceof FormData)) {
        throw new Error('Pembuatan produk hanya bisa dengan FormData (dengan gambar).');
      }
      const response = await productAPI.create(productData);
      const newProduct = response.data;
      set(state => ({
        myProducts: [newProduct, ...state.myProducts],
        creating: false
      }));
      return newProduct;
    } catch (error) {
      set({ 
        error: error.response?.data?.message || error.message || 'Failed to create product',
        creating: false 
      });
      throw error;
    }
  },

  // Update product with images
  updateProduct: async (id, productData) => {
    set({ updating: true, error: null });
    try {
      const response = await productAPI.update(id, productData);
      const updatedProduct = response.data;
      set(state => ({
        myProducts: state.myProducts.map(product => 
          product.productId === id ? updatedProduct : product
        ),
        products: state.products.map(product => 
          product.productId === id ? updatedProduct : product
        ),
        currentProduct: state.currentProduct?.productId === id ? updatedProduct : state.currentProduct,
        updating: false
      }));
      return updatedProduct;
    } catch (error) {
      set({ 
        error: error.response?.data?.message || error.message || 'Failed to update product',
        updating: false 
      });
      throw error;
    }
  },

  // Delete product
  deleteProduct: async (id) => {
    set({ deleting: true, error: null });
    try {
      await productAPI.delete(id);
      
      set(state => ({
        myProducts: state.myProducts.filter(product => product.productId !== id),
        products: state.products.filter(product => product.productId !== id),
        activeProducts: state.activeProducts.filter(product => product.productId !== id),
        currentProduct: state.currentProduct?.productId === id ? null : state.currentProduct,
        deleting: false
      }));
      
      return true;
    } catch (error) {
      set({ 
        error: error.response?.data?.message || 'Failed to delete product',
        deleting: false 
      });
      throw error;
    }
  },

  // Search products
  searchProducts: (query) => {
    const { products, activeProducts } = get();
    const searchIn = activeProducts.length > 0 ? activeProducts : products;
    
    if (!query.trim()) return searchIn;
    
    const lowercaseQuery = query.toLowerCase();
    return searchIn.filter(product =>
      product.productName.toLowerCase().includes(lowercaseQuery) ||
      product.description?.toLowerCase().includes(lowercaseQuery) ||
      product.categoryName?.toLowerCase().includes(lowercaseQuery) ||
      product.tokoName?.toLowerCase().includes(lowercaseQuery)
    );
  },

  // Filter products by category
  filterByCategory: (categoryId) => {
    const { products, activeProducts } = get();
    const searchIn = activeProducts.length > 0 ? activeProducts : products;
    
    if (!categoryId) return searchIn;
    
    return searchIn.filter(product => product.idCategory === categoryId);
  },

  // Filter products by price range
  filterByPriceRange: (minPrice, maxPrice) => {
    const { products, activeProducts } = get();
    const searchIn = activeProducts.length > 0 ? activeProducts : products;
    
    return searchIn.filter(product => {
      const price = product.price;
      return price >= minPrice && price <= maxPrice;
    });
  },

  // Sort products
  sortProducts: (products, sortBy = 'name', order = 'asc') => {
    return [...products].sort((a, b) => {
      let aValue, bValue;
      
      switch (sortBy) {
        case 'name':
          aValue = a.productName.toLowerCase();
          bValue = b.productName.toLowerCase();
          break;
        case 'price':
          aValue = a.price;
          bValue = b.price;
          break;
        case 'created':
          aValue = new Date(a.createdAt);
          bValue = new Date(b.createdAt);
          break;
        default:
          aValue = a.productName.toLowerCase();
          bValue = b.productName.toLowerCase();
      }
      
      if (order === 'desc') {
        return aValue < bValue ? 1 : aValue > bValue ? -1 : 0;
      } else {
        return aValue > bValue ? 1 : aValue < bValue ? -1 : 0;
      }
    });
  },

  // Set current product
  setCurrentProduct: (product) => set({ currentProduct: product }),

  // Clear current product
  clearCurrentProduct: () => set({ currentProduct: null }),

  // Reset store
  resetStore: () => set({
    products: [],
    myProducts: [],
    activeProducts: [],
    currentProduct: null,
    loading: false,
    error: null,
    pagination: {
      currentPage: 0,
      totalPages: 0,
      totalElements: 0,
      size: 12
    },
    creating: false,
    updating: false,
    deleting: false
  })
}));

export default useProductStore;