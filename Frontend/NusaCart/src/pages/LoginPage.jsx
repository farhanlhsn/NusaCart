import React, { useEffect, useState } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "react-router-dom";
import logo from "../assets/Logo.png";
import asset from "../assets/loginNregister.png";
import AuthBanner from "../components/auth/AuthBanner";
import useAuthStore from "../stores/authStore";
import { saveRegistration } from "../stores/registerStore";
import { getErrorMessage } from "../services/api";

const INPUT_CLASS =
  "w-full px-4 md:px-6 py-2 md:py-3 rounded-2xl bg-white text-black focus:outline-none focus:ring-2 focus:ring-white/60 text-sm md:text-base";

/** Hanya path internal yang boleh jadi tujuan redirect (mencegah open redirect ke situs lain). */
function safeRedirect(value) {
  return typeof value === "string" && value.startsWith("/") && !value.startsWith("//") && !value.startsWith("/\\")
    ? value
    : "/home";
}

export default function LoginPage() {
  const isLoggedIn = useAuthStore((state) => state.isAuthenticated);
  const login = useAuthStore((state) => state.login);
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();
  const redirectTo = safeRedirect(searchParams.get("redirect"));
  const [formData, setFormData] = useState({ email: "", password: "" });
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [isLoading, setIsLoading] = useState(false);

  useEffect(() => {
    if (isLoggedIn) navigate(redirectTo, { replace: true });
  }, [isLoggedIn, navigate, redirectTo]);

  // Pesan dari halaman lain (mis. "akun sudah terverifikasi"), ditampilkan sekali.
  useEffect(() => {
    if (location.state?.message) {
      if (location.state.type === "info") setInfo(location.state.message);
      else setError(location.state.message);
      navigate(`${location.pathname}${location.search}`, { replace: true, state: null });
    }
  }, [location.state, location.pathname, location.search, navigate]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    // Error tetap tampil sampai pengguna mengubah isian.
    setError("");
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setInfo("");
    setIsLoading(true);
    try {
      const result = await login(formData);
      if (!result?.user?.verified) {
        // Akun belum terverifikasi: lanjutkan verifikasi dengan token dari backend.
        saveRegistration({ email: formData.email, registrationToken: result?.registrationToken, startedAt: null });
        navigate(`/verify-registration?email=${encodeURIComponent(formData.email)}`);
      }
      // Login berhasil: efek di atas mengarahkan ke tujuan begitu status auth berubah.
    } catch (err) {
      setError(getErrorMessage(err, "Login gagal"));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-4 bg-white px-4 md:gap-[72px]">
      <AuthBanner info={info} onDismiss={() => setInfo("")} />

      <Link to="/">
        <img src={logo} alt="NusaCart Logo" className="w-40 md:w-80" />
      </Link>
      <div className="flex w-full max-w-[1200px] flex-col items-center justify-center rounded-3xl bg-white md:h-[600px] md:flex-row md:gap-[87px]">
        <div className="mb-8 flex flex-col items-center justify-center bg-white md:mb-0">
          <img src={asset} alt="" className="mb-6 w-[280px] sm:w-[400px] md:mb-10 md:w-[500px]" />
        </div>
        <div className="flex h-auto w-full max-w-[500px] flex-col items-center justify-center rounded-3xl bg-brand-600 px-4 py-6 shadow-xl sm:px-6 md:h-[500px] md:py-8">
          <h1 className="mb-5 text-2xl font-bold text-white md:mb-7 md:text-3xl">Masuk</h1>
          {error && (
            <div className="mb-4 w-full rounded-lg border border-brand-400 bg-brand-100 px-4 py-3 font-medium text-brand-700" role="alert">
              {error}
            </div>
          )}
          <form className="w-full max-w-md space-y-3 md:space-y-4" onSubmit={handleSubmit}>
            <div>
              <label htmlFor="login-email" className="mb-2 block text-left text-sm text-white">Email</label>
              <input id="login-email" type="email" name="email" autoComplete="email" value={formData.email} onChange={handleChange}
                className={INPUT_CLASS} placeholder="nama@email.com" required disabled={isLoading} />
            </div>
            <div>
              <label htmlFor="login-password" className="mb-2 block text-left text-sm text-white">Password</label>
              <input id="login-password" type="password" name="password" autoComplete="current-password" value={formData.password}
                onChange={handleChange} className={INPUT_CLASS} placeholder="Password Anda" required disabled={isLoading} />
            </div>
            <div className="flex justify-end">
              <Link to="/forgot" className="text-xs text-[#FFCE86] md:text-sm">Lupa password?</Link>
            </div>
            <button
              type="submit"
              className="w-full rounded-2xl bg-[#3E3E3E] py-2 text-base font-bold text-white disabled:opacity-50 md:py-3 md:text-lg"
              disabled={isLoading}
            >
              {isLoading ? "Masuk..." : "Masuk"}
            </button>
            <div className="text-center text-xs text-white md:text-sm">
              Belum punya akun? <Link to="/register" className="font-bold text-[#FFCE86]">Daftar</Link>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
