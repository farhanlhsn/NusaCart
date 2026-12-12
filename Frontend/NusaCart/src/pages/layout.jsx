import { Suspense, useEffect } from "react";
import { Outlet, ScrollRestoration } from "react-router-dom";
import { Toaster } from "react-hot-toast";
import Footer from "../components/footer";
import Navbar from "../components/navbar";
import ConfirmProvider from "../components/ui/ConfirmProvider";
import { PageSpinner } from "../components/ui/Spinner";
import useAuthStore, { startSessionTimers, stopSessionTimers } from "../stores/authStore";

/** Pembungkus semua route: notifikasi, dialog konfirmasi, pemulihan scroll, dan timer sesi. */
export function AppShell() {
  const isAuthenticated = useAuthStore((state) => state.isAuthenticated);

  useEffect(() => {
    if (!isAuthenticated) return undefined;
    startSessionTimers();
    return stopSessionTimers;
  }, [isAuthenticated]);

  return (
    <ConfirmProvider>
      <Suspense fallback={<PageSpinner />}>
        <Outlet />
      </Suspense>
      <Toaster position="top-right" />
      <ScrollRestoration />
    </ConfirmProvider>
  );
}

/** Tata letak halaman dengan navbar dan footer. */
export default function Layout() {
  return (
    <div className="min-h-screen flex flex-col">
      <Navbar />
      <main className="main-content flex-grow">
        <Suspense fallback={<PageSpinner />}>
          <Outlet />
        </Suspense>
      </main>
      <Footer />
    </div>
  );
}
