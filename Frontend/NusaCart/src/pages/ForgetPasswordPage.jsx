import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ArrowLeft } from "lucide-react";
import logo from "../assets/Logo.png";
import successIconSvg from "../assets/successIcon.svg";
import AuthBanner from "../components/auth/AuthBanner";
import useAuthStore from "../stores/authStore";
import { authAPI, getErrorMessage } from "../services/api";

const CheckIcon = ({ className }) => <img src={successIconSvg} alt="Berhasil" className={className} />;

const INPUT_CLASS =
  "w-full px-4 md:px-5 py-3 rounded-2xl bg-white text-black focus:outline-none focus:ring-2 focus:ring-white/50 text-sm md:text-base";
const LABEL_CLASS = "block text-white text-sm md:text-base font-medium mb-2 text-left";
const SUBMIT_CLASS =
  "w-full py-3 rounded-2xl bg-[#3E3E3E] text-white font-bold text-base md:text-lg disabled:opacity-50 hover:bg-[#2E2E2E] transition-colors";

const LINK_BUTTON =
  "mx-auto flex items-center justify-center text-sm font-medium text-[#FFCE86] hover:text-[#FFD700] disabled:cursor-not-allowed disabled:opacity-50";
/** Jeda kirim ulang; sama dengan batas server (satu kode per 60 detik per nomor). */
const RESEND_COOLDOWN_SECONDS = 60;

const STEP_TITLES = {
  1: "Lupa Password?",
  2: "Verifikasi Kode",
  3: "Buat Password Baru",
  4: "Selamat Anda Berhasil Mengubah Password!",
};
const STEP_SUBTITLES = {
  1: "Masukkan email yang terdaftar",
  2: "Masukkan 6 digit kode verifikasi yang dikirim ke WhatsApp Anda",
  3: "Pilih password baru untuk akun Anda",
  4: "Silakan masuk kembali menggunakan password baru Anda.",
};

/** Lupa password 3 langkah: email → kode OTP 6 digit → password baru (memakai `resetToken` dari langkah 2). */
export default function ForgetPasswordPage() {
  const isLoggedIn = useAuthStore((state) => state.isAuthenticated);
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState("");
  const [otp, setOtp] = useState("");
  const [resetToken, setResetToken] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const [countdown, setCountdown] = useState(0);

  useEffect(() => {
    if (countdown <= 0) return undefined;
    const timer = setTimeout(() => setCountdown((value) => value - 1), 1000);
    return () => clearTimeout(timer);
  }, [countdown]);

  useEffect(() => {
    if (isLoggedIn) navigate("/home");
  }, [isLoggedIn, navigate]);

  const run = async (task, fallback) => {
    setError("");
    setInfo("");
    setIsLoading(true);
    try {
      await task();
    } catch (err) {
      setError(getErrorMessage(err, fallback));
    } finally {
      setIsLoading(false);
    }
  };

  const handleRequestCode = (e) => {
    e.preventDefault();
    return run(async () => {
      await authAPI.forgotPassword({ email: email.trim() });
      // Respons selalu generik: tidak membocorkan apakah email terdaftar.
      setInfo("Jika email terdaftar, kode verifikasi telah dikirim ke WhatsApp Anda.");
      setCountdown(RESEND_COOLDOWN_SECONDS);
      setStep(2);
    }, "Terjadi kesalahan saat mengirim kode verifikasi.");
  };

  /** Meminta kode baru tanpa kembali ke langkah 1; kode lama tidak berlaku lagi. */
  const handleResendCode = async () => {
    setError("");
    setInfo("");
    setIsLoading(true);
    try {
      await authAPI.forgotPassword({ email: email.trim() });
      setOtp("");
      setInfo("Jika email terdaftar, kode verifikasi baru telah dikirim ke WhatsApp Anda.");
      setCountdown(RESEND_COOLDOWN_SECONDS);
    } catch (err) {
      // 429: server masih menahan pengiriman; tahan tombol agar tidak ditekan berulang.
      if (err.response?.status === 429) setCountdown(RESEND_COOLDOWN_SECONDS);
      setError(getErrorMessage(err, "Terjadi kesalahan saat mengirim kode verifikasi."));
    } finally {
      setIsLoading(false);
    }
  };

  const handleVerifyOtp = (e) => {
    e.preventDefault();
    if (!/^\d{6}$/.test(otp)) {
      setError("Kode verifikasi harus 6 digit angka.");
      return;
    }
    return run(async () => {
      const response = await authAPI.verifyResetOtp({ email: email.trim(), otp });
      setResetToken(response.data.resetToken);
      setStep(3);
    }, "Kode verifikasi tidak valid atau sudah kedaluwarsa.");
  };

  const handleResetPassword = (e) => {
    e.preventDefault();
    if (newPassword.length < 8) {
      setError("Password minimal 8 karakter.");
      return;
    }
    if (newPassword !== confirmPassword) {
      setError("Password dan konfirmasi password tidak sama.");
      return;
    }
    return run(async () => {
      await authAPI.resetPassword({ resetToken, newPassword });
      setStep(4);
    }, "Gagal mengubah password. Silakan ulangi dari awal.");
  };

  const goBack = () => {
    setError("");
    setInfo("");
    if (step === 3) {
      // Token reset hanya berlaku sekali; mundur berarti memulai verifikasi lagi.
      setResetToken("");
      setOtp("");
      setStep(1);
    } else if (step > 1) {
      setStep(step - 1);
    } else {
      navigate(-1);
    }
  };

  const renderStep = () => {
    if (step === 1) {
      return (
        <form className="w-full max-w-md space-y-4 md:space-y-5" onSubmit={handleRequestCode}>
          <div>
            <label htmlFor="reset-email" className={LABEL_CLASS}>Email</label>
            <input
              id="reset-email"
              type="email"
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className={INPUT_CLASS}
              placeholder="nama@email.com"
              required
              disabled={isLoading}
            />
          </div>
          <button type="submit" className={SUBMIT_CLASS} disabled={isLoading}>
            {isLoading ? "Mengirim..." : "Kirim Kode"}
          </button>
        </form>
      );
    }
    if (step === 2) {
      return (
        <form className="w-full max-w-md space-y-5" onSubmit={handleVerifyOtp}>
          <div>
            <label htmlFor="reset-otp" className={LABEL_CLASS}>Kode Verifikasi</label>
            <input
              id="reset-otp"
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              maxLength={6}
              value={otp}
              onChange={(e) => setOtp(e.target.value.replace(/\D/g, ""))}
              className={`${INPUT_CLASS} text-lg md:text-xl text-center font-mono tracking-widest`}
              placeholder="123456"
              required
              disabled={isLoading}
            />
          </div>
          <button type="submit" className={SUBMIT_CLASS} disabled={isLoading}>
            {isLoading ? "Memverifikasi..." : "Verifikasi"}
          </button>
          <div className="space-y-2 text-center">
            <p className="text-sm text-white">Tidak menerima kode?</p>
            <button type="button" onClick={handleResendCode} disabled={isLoading || countdown > 0} className={LINK_BUTTON}>
              {countdown > 0 ? `Kirim ulang dalam ${countdown} detik` : "Kirim ulang kode"}
            </button>
          </div>
        </form>
      );
    }
    if (step === 3) {
      return (
        <form className="w-full max-w-md space-y-4 md:space-y-5" onSubmit={handleResetPassword}>
          <div>
            <label htmlFor="reset-new-password" className={LABEL_CLASS}>Password Baru</label>
            <input
              id="reset-new-password"
              type="password"
              autoComplete="new-password"
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              className={INPUT_CLASS}
              placeholder="Minimal 8 karakter"
              required
              minLength={8}
              disabled={isLoading}
            />
          </div>
          <div>
            <label htmlFor="reset-confirm-password" className={LABEL_CLASS}>Konfirmasi Password</label>
            <input
              id="reset-confirm-password"
              type="password"
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              className={INPUT_CLASS}
              placeholder="Ulangi password baru"
              required
              minLength={8}
              disabled={isLoading}
            />
          </div>
          <button type="submit" className={SUBMIT_CLASS} disabled={isLoading}>
            {isLoading ? "Menyimpan..." : "Ubah Password"}
          </button>
        </form>
      );
    }
    return (
      <div className="w-full max-w-md text-center">
        <div className="mb-6 flex justify-center">
          <CheckIcon className="h-20 w-20 md:h-24 md:w-24" />
        </div>
        <h2 className="mb-3 text-xl font-bold text-white md:mb-4 md:text-2xl lg:text-3xl">{STEP_TITLES[4]}</h2>
        <p className="mb-6 text-sm text-white md:text-base">{STEP_SUBTITLES[4]}</p>
        <button onClick={() => navigate("/login")} className={SUBMIT_CLASS}>Masuk</button>
      </div>
    );
  };

  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center gap-4 bg-white md:gap-[10px]">
      <AuthBanner error={error} info={info} onDismiss={() => { setError(""); setInfo(""); }} />

      <img src={logo} alt="NusaCart Logo" className="mb-[62px] w-40 md:w-80" />
      <div className="flex w-full max-w-[1200px] flex-col items-center justify-center rounded-3xl bg-white md:flex-row md:gap-[87px]">
        <div className="relative flex min-h-[400px] w-full max-w-[500px] flex-col items-center justify-center rounded-3xl bg-brand-600 px-6 py-8 shadow-xl sm:px-8 md:py-10">
          {step !== 4 && (
            <>
              <button
                type="button"
                onClick={goBack}
                aria-label="Kembali"
                className="absolute left-4 top-6 text-white transition-colors hover:text-white/80"
              >
                <ArrowLeft size={24} />
              </button>
              <div className="mb-4 flex items-center justify-center md:mb-6" aria-label={`Langkah ${step} dari 3`}>
                {[1, 2, 3].map((n) => (
                  <React.Fragment key={n}>
                    <div
                      className={`flex h-8 w-8 items-center justify-center rounded-full text-sm font-bold ${
                        n <= step ? "bg-white text-brand-600" : "bg-white/30 text-white/60"
                      }`}
                    >
                      {n < step ? <CheckIcon className="h-4 w-4" /> : n}
                    </div>
                    {n < 3 && <div className={`mx-2 h-1 w-12 ${n < step ? "bg-white" : "bg-white/30"}`} />}
                  </React.Fragment>
                ))}
              </div>
              <h1 className="mb-3 text-center text-xl font-bold text-white md:mb-4 md:text-2xl lg:text-3xl">{STEP_TITLES[step]}</h1>
              <p className="mb-4 text-center text-sm text-white md:mb-6 md:text-base">{STEP_SUBTITLES[step]}</p>
            </>
          )}
          {renderStep()}
        </div>
      </div>
    </div>
  );
}
