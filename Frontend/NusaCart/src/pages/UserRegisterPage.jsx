import React, { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ArrowLeft } from "lucide-react";
import logo from "../assets/Logo.png";
import asset from "../assets/loginNregister.png";
import AuthBanner from "../components/auth/AuthBanner";
import { saveRegistration } from "../stores/registerStore";
import { authAPI, getErrorMessage } from "../services/api";

const INPUT_CLASS =
  "w-full px-4 md:px-6 py-2 md:py-3 rounded-2xl bg-white text-black focus:outline-none focus:ring-2 focus:ring-white/60 text-sm md:text-base";
const LABEL_CLASS = "block text-white text-sm mb-2 text-left";

export default function UserRegisterPage() {
  const navigate = useNavigate();
  const [formData, setFormData] = useState({ name: "", email: "", password: "", phoneNumber: "" });
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setIsLoading(true);
    try {
      const response = await authAPI.register(formData);
      const { email, registrationToken } = response.data;
      // Token dipakai halaman verifikasi untuk kirim ulang kode / ganti kontak (diblokir 60 dtk setelah ini).
      saveRegistration({ email: email || formData.email, registrationToken, startedAt: Date.now() });
      navigate(`/verify-registration?email=${encodeURIComponent(email || formData.email)}`);
    } catch (err) {
      setError(getErrorMessage(err, "Terjadi kesalahan saat mendaftar."));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center gap-4 bg-white px-4 md:gap-[10px]">
      <AuthBanner error={error} onDismiss={() => setError("")} />

      <Link to="/">
        <img src={logo} alt="NusaCart Logo" className="mb-8 w-40 md:w-80" />
      </Link>
      <div className="flex w-full max-w-[1200px] flex-col items-center justify-center rounded-3xl bg-white md:flex-row md:gap-[87px]">
        <div className="mb-8 flex flex-col items-center justify-center bg-white md:mb-0">
          <img src={asset} alt="" className="mb-6 w-[280px] sm:w-[400px] md:mb-10 md:w-[500px]" />
        </div>

        <div className="relative flex min-h-[400px] w-full max-w-[500px] flex-col items-center justify-center rounded-3xl bg-[#E64646] px-6 py-8 shadow-xl sm:px-8 md:py-10">
          <button
            type="button"
            onClick={() => navigate(-1)}
            aria-label="Kembali"
            className="absolute left-4 top-6 text-white transition-colors hover:text-white/80"
          >
            <ArrowLeft size={24} />
          </button>
          <h1 className="mb-3 text-center text-xl font-bold text-white md:mb-4 md:text-2xl lg:text-3xl">Daftar Sekarang</h1>
          <p className="mb-4 text-center text-sm text-white/80 md:mb-6 md:text-base">Lengkapi data diri Anda untuk membuat akun</p>

          <form className="w-full max-w-md space-y-3 md:space-y-4" onSubmit={handleSubmit}>
            <div>
              <label htmlFor="register-name" className={LABEL_CLASS}>Nama</label>
              <input id="register-name" type="text" name="name" autoComplete="name" value={formData.name} onChange={handleChange}
                className={INPUT_CLASS} placeholder="Nama lengkap Anda" required disabled={isLoading} />
            </div>
            <div>
              <label htmlFor="register-email" className={LABEL_CLASS}>Email</label>
              <input id="register-email" type="email" name="email" autoComplete="email" value={formData.email} onChange={handleChange}
                className={INPUT_CLASS} placeholder="nama@email.com" required disabled={isLoading} />
            </div>
            <div>
              <label htmlFor="register-password" className={LABEL_CLASS}>Password</label>
              <input id="register-password" type="password" name="password" autoComplete="new-password" value={formData.password}
                onChange={handleChange} className={INPUT_CLASS} placeholder="Minimal 8 karakter" required minLength={8} disabled={isLoading} />
            </div>
            <div>
              <label htmlFor="register-phone" className={LABEL_CLASS}>Nomor Telepon</label>
              <input id="register-phone" type="tel" name="phoneNumber" autoComplete="tel" value={formData.phoneNumber} onChange={handleChange}
                className={INPUT_CLASS} placeholder="08123456789 atau 6281234567890" required disabled={isLoading} />
              <p className="mt-1 text-left text-xs text-white/70">Format: 08xxxxxxxxx atau 62xxxxxxxxx. Kode verifikasi dikirim lewat WhatsApp.</p>
            </div>
            <button
              type="submit"
              className="w-full rounded-2xl bg-[#3E3E3E] py-2 text-base font-bold text-white transition-colors hover:bg-[#2a2a2a] disabled:cursor-not-allowed disabled:opacity-50 md:py-3 md:text-lg"
              disabled={isLoading}
            >
              {isLoading ? "Mendaftar..." : "Daftar"}
            </button>
            <div className="text-center text-xs text-white/70 md:text-sm">
              Sudah punya akun? <Link to="/login" className="font-bold text-[#FFCE86]">Masuk</Link>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
