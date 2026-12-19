import { lazy } from "react";
import { createBrowserRouter, Navigate } from "react-router-dom";
import Layout, { AppShell } from "./layout";
import ErrorPage from "./ErrorPage";
import RequireAuth from "../components/routing/RequireAuth";

const LoginPage = lazy(() => import("./LoginPage"));
const UserRegisterPage = lazy(() => import("./UserRegisterPage"));
const VerifyRegistrationPage = lazy(() => import("./VerifyRegistrationPage"));
const ForgetPasswordPage = lazy(() => import("./ForgetPasswordPage"));
const HomePage = lazy(() => import("./HomePage"));
const Profile = lazy(() => import("./profile"));
const Tentang = lazy(() => import("./tentang"));
const Kontak = lazy(() => import("./kontak"));
const CartPage = lazy(() => import("./CartPage"));
const CheckoutPage = lazy(() => import("./CheckoutPage"));
const WishlistPage = lazy(() => import("./WishlistPage"));
const ChatPage = lazy(() => import("./ChatPage"));
const FAQ = lazy(() => import("./FAQ"));
const Terms = lazy(() => import("./Terms"));
const Privacy = lazy(() => import("./Privacy"));
const SearchPage = lazy(() => import("./SearchPage"));
const ProductsPage = lazy(() => import("./ProductsPage"));
const OrderHistoryPage = lazy(() => import("./OrderHistoryPage"));
const ProductDetail = lazy(() => import("../components/ProductDetail"));
const PaymentPage = lazy(() => import("./PaymentPage"));
const PromoListPage = lazy(() => import("./PromoListPage"));
const CategoryPage = lazy(() => import("./CategoryPage"));
const CategoriesListPage = lazy(() => import("./CategoriesListPage"));
const TokoPage = lazy(() => import("./TokoPage"));
const SellerLayout = lazy(() => import("../features/seller/SellerLayout"));
const SellerOverview = lazy(() => import("../features/seller/SellerOverview"));
const OrdersTab = lazy(() => import("../features/seller/OrdersTab"));
const ProductsTab = lazy(() => import("../features/seller/ProductsTab"));
const CategoriesTab = lazy(() => import("../features/seller/CategoriesTab"));
const AnalyticsTab = lazy(() => import("../features/seller/AnalyticsTab"));
const StoreSettings = lazy(() => import("../features/seller/StoreSettings"));
const AdminLayout = lazy(() => import("../features/admin/AdminLayout"));
const PromoAdminPage = lazy(() => import("./admin/PromoAdminPage"));
const ChatReportsAdminPage = lazy(() => import("./admin/ChatReportsAdminPage"));

export const routes = [
  {
    element: <AppShell />,
    errorElement: <ErrorPage />,
    children: [
      { path: "/login", element: <LoginPage /> },
      { path: "/register", element: <UserRegisterPage /> },
      { path: "/verify-registration", element: <VerifyRegistrationPage /> },
      { path: "/forgot", element: <ForgetPasswordPage /> },
      {
        path: "/",
        element: <Layout />,
        children: [
          {
            // Galat di halaman tampil di dalam Layout (navbar dan footer tetap ada).
            errorElement: <ErrorPage />,
            children: [
              { index: true, element: <HomePage /> },
              { path: "home", element: <HomePage /> },
              { path: "about", element: <Tentang /> },
              { path: "tentang", element: <Navigate to="/about" replace /> },
              { path: "kontak", element: <Kontak /> },
              { path: "faq", element: <FAQ /> },
              { path: "terms", element: <Terms /> },
              { path: "privacy", element: <Privacy /> },
              { path: "search", element: <SearchPage /> },
              { path: "products", element: <ProductsPage /> },
              { path: "product/:id", element: <ProductDetail /> },
              { path: "promo", element: <PromoListPage /> },
              { path: "categories", element: <CategoriesListPage /> },
              { path: "categories/:categoryValue", element: <CategoryPage /> },
              { path: "toko/:id", element: <TokoPage /> },
              {
                element: <RequireAuth />,
                children: [
                  { path: "profile", element: <Profile /> },
                  { path: "cart", element: <CartPage /> },
                  { path: "checkout", element: <CheckoutPage /> },
                  { path: "wishlist", element: <WishlistPage /> },
                  { path: "chat", element: <ChatPage /> },
                  { path: "orders", element: <OrderHistoryPage /> },
                  { path: "payment/:checkoutId", element: <PaymentPage /> },
                ],
              },
              {
                path: "seller",
                element: <RequireAuth roles={["SELLER"]}><SellerLayout /></RequireAuth>,
                children: [
                  { index: true, element: <SellerOverview /> },
                  { path: "orders", element: <OrdersTab /> },
                  { path: "products", element: <ProductsTab /> },
                  { path: "categories", element: <CategoriesTab /> },
                  { path: "analytics", element: <AnalyticsTab /> },
                  { path: "store", element: <StoreSettings /> },
                  { path: "*", element: <Navigate to="/seller" replace /> },
                ],
              },
              {
                path: "admin",
                element: <RequireAuth roles={["ADMIN"]}><AdminLayout /></RequireAuth>,
                children: [
                  { index: true, element: <Navigate to="/admin/promos" replace /> },
                  { path: "promos", element: <PromoAdminPage /> },
                  { path: "chat-reports", element: <ChatReportsAdminPage /> },
                ],
              },
              { path: "*", element: <ErrorPage /> },
            ],
          },
        ],
      },
    ],
  },
];

export const router = createBrowserRouter(routes);
