import React, { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { ArrowLeft, Edit3, Phone, RefreshCw } from "lucide-react";
import logo from "../assets/Logo.png";
import asset from "../assets/loginNregister.png";
import successIconSvg from "../assets/successIcon.svg";
import AuthBanner from "../components/auth/AuthBanner";
import {
  RESEND_COOLDOWN_SECONDS,
  clearRegistration,
  loadRegistration,
  remainingCooldown,
  saveRegistration,
} from "../stores/registerStore";
import { authAPI, getErrorMessage } from "../services/api";

const SECONDARY_BUTTON =
  "flex-1 rounded-lg bg-white/20 px-3 py-2 text-sm font-medium text-white transition-colors hover:bg-white/30";
const PRIMARY_BUTTON =
  "flex-1 rounded-lg bg-[#3E3E3E] px-3 py-2 text-sm font-medium text-white transition-colors hover:bg-[#2a2a2a] disabled:cursor-not-allowed disabled:opacity-50";
const LINK_BUTTON =
  "mx-auto flex items-center justify-center text-sm font-medium text-[#FFCE86] hover:text-[#FFD700] disabled:cursor-not-allowed disabled:opacity-50";

export default function VerifyRegistrationPage() {
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const email = searchParams.get("email");
  // Dibaca sekali per email: token dari /register atau dari login akun belum terverifikasi.
  const registration = useMemo(() => (email ? loadRegistration(email) : null), [email]);
  const registrationToken = registration?.registrationToken ?? null;

  const [step, setStep] = useState(1);
  const [verificationCode, setVerificationCode] = useState("");
  const [maskedPhone, setMaskedPhone] = useState("");
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [busy, setBusy] = useState(""); // "verify" | "resend" | "phone" | "email"
  const [countdown, setCountdown] = useState(() => remainingCooldown(registration));
  const [editing, setEditing] = useState(""); // "" | "phone" | "email"
  const [newPhoneNumber, setNewPhoneNumber] = useState("");
  const [newEmail, setNewEmail] = useState("");

  useEffect(() => {
    if (!email) navigate("/register", { replace: true });
  }, [email, navigate]);

  // Info registrasi (nomor tersamar) sekali per email/token.
  useEffect(() => {
    if (!email || !registrationToken) return undefined;
    let cancelled = false;
    authAPI
      .getRegistrationInfo({ email, registrationToken })
      .then((response) => {
        if (!cancelled) setMaskedPhone(response.data?.maskedPhone || "");
      })
      .catch((err) => {
        if (!cancelled) setError(getErrorMessage(err, "Data registrasi tidak ditemukan. Silakan daftar ulang."));
      });
    return () => {
      cancelled = true;
    };
  }, [email, registrationToken]);

  useEffect(() => {
    if (countdown <= 0) return undefined;
    const timer = setTimeout(() => setCountdown((value) => value - 1), 1000);
    return () => clearTimeout(timer);
  }, [countdown]);

  if (!email) return null;

  const begin = (kind) => {
    setError("");
    setInfo("");
    setBusy(kind);
  };

  const handleVerify = async (e) => {
    e.preventDefault();
    if (!/^\d{6}$/.test(verificationCode)) {
      setError("Kode verifikasi harus 6 digit angka.");
      return;
    }
    begin("verify");
    try {
      // String, bukan angka: kode berawalan nol harus tetap utuh.
      await authAPI.verifyRegistration({ email, verificationCode });
      clearRegistration();
      setStep(2);
    } catch (err) {
      setError(getErrorMessage(err, "Kode verifikasi tidak valid."));
    } finally {
      setBusy("");
    }
  };

  const handleResend = async () => {
    begin("resend");
    try {
      const response = await authAPI.resendRegistrationOTP({ email, registrationToken });
      if (response.data?.maskedPhone) setMaskedPhone(response.data.maskedPhone);
      setInfo("Kode verifikasi baru telah dikirim ke WhatsApp Anda.");
      setCountdown(RESEND_COOLDOWN_SECONDS);
    } catch (err) {
      setError(getErrorMessage(err, "Gagal mengirim ulang kode verifikasi."));
      if (err.response?.status === 429) setCountdown(RESEND_COOLDOWN_SECONDS);
    } finally {
      setBusy("");
    }
  };

  const handleUpdatePhone = async (e) => {
    e.preventDefault();
    if (!newPhoneNumber.trim()) {
      setError("Nomor telepon tidak boleh kosong.");
      return;
    }
    begin("phone");
    try {
      const response = await authAPI.updatePhoneRegistration({ email, registrationToken, newPhoneNumber: newPhoneNumber.trim() });
      if (response.data?.maskedPhone) setMaskedPhone(response.data.maskedPhone);
      setInfo(response.data?.message || "Nomor telepon diperbarui. Kode baru dikirim ke nomor tersebut.");
      setEditing("");
      setNewPhoneNumber("");
      setCountdown(RESEND_COOLDOWN_SECONDS);
    } catch (err) {
      setError(getErrorMessage(err, "Gagal memperbarui nomor telepon."));
    } finally {
      setBusy("");
    }
  };

  const handleUpdateEmail = async (e) => {
    e.preventDefault();
    const value = newEmail.trim();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)) {
      setError("Format email tidak valid.");
      return;
    }
    begin("email");
    try {
      const response = await authAPI.updateEmailRegistration({ oldEmail: email, newEmail: value, registrationToken });
      const updatedEmail = response.data?.email || value;
      saveRegistration({ email: updatedEmail, registrationToken, startedAt: null });
      setEditing("");
      setNewEmail("");
      navigate(`/verify-registration?email=${encodeURIComponent(updatedEmail)}`, { replace: true });
    } catch (err) {
      setError(getErrorMessage(err, "Gagal memperbarui email."));
    } finally {
      setBusy("");
    }
  };

  const goBack = () => navigate("/register");

  const renderEditForm = () => {
    if (editing === "phone") {
      return (
        <div className="mt-6 rounded-2xl bg-white/10 p-4">
          <h2 className="mb-3 flex items-center text-sm font-medium text-white"><Phone className="mr-2 h-4 w-4" />Ganti Nomor Telepon</h2>
          <form onSubmit={handleUpdatePhone} className="space-y-3">
            <label htmlFor="verify-new-phone" className="sr-only">Nomor telepon baru</label>
            <input id="verify-new-phone" type="tel" value={newPhoneNumber} onChange={(e) => setNewPhoneNumber(e.target.value)}
              className="w-full rounded-lg bg-white px-3 py-2 text-sm text-black focus:outline-none" placeholder="08123456789 atau 6281234567890"
              required disabled={busy === "phone"} />
            <div className="flex gap-2">
              <button type="submit" disabled={busy === "phone"} className={PRIMARY_BUTTON}>{busy === "phone" ? "Memperbarui..." : "Perbarui"}</button>
              <button type="button" onClick={() => setEditing("")} className={SECONDARY_BUTTON}>Batal</button>
            </div>
          </form>
        </div>
      );
    }
    if (editing === "email") {
      return (
        <div className="mt-6 rounded-2xl bg-white/10 p-4">
          <h2 className="mb-3 flex items-center text-sm font-medium text-white"><Edit3 className="mr-2 h-4 w-4" />Ganti Email</h2>
          <form onSubmit={handleUpdateEmail} className="space-y-3">
            <label htmlFor="verify-new-email" className="sr-only">Email baru</label>
            <input id="verify-new-email" type="email" value={newEmail} onChange={(e) => setNewEmail(e.target.value)}
              className="w-full rounded-lg bg-white px-3 py-2 text-sm text-black focus:outline-none" placeholder="email@contoh.com"
              required disabled={busy === "email"} />
            {maskedPhone && <p className="text-xs text-white/70">Nomor telepon tetap sama: {maskedPhone}</p>}
            <div className="flex gap-2">
              <button type="submit" disabled={busy === "email"} className={PRIMARY_BUTTON}>{busy === "email" ? "Memperbarui..." : "Perbarui Email"}</button>
              <button type="button" onClick={() => setEditing("")} className={SECONDARY_BUTTON}>Batal</button>
            </div>
          </form>
        </div>
      );
    }
    return null;
  };

  const renderVerification = () => {
    if (!registrationToken) {
      return (
        <div className="w-full max-w-md space-y-4 text-center text-white">
          <p>Sesi verifikasi untuk {email} tidak ditemukan di perangkat ini.</p>
          <p className="text-sm text-white/80">Masuk dengan akun Anda untuk melanjutkan verifikasi, atau daftar ulang.</p>
          <div className="flex justify-center gap-4 font-bold text-[#FFCE86]">
            <Link to="/login">Masuk</Link>
            <Link to="/register">Daftar Ulang</Link>
          </div>
        </div>
      );
    }
    return (
      <div className="w-full max-w-md space-y-4 md:space-y-6">
        <p className="mb-4 text-center text-sm text-white/80">Email: <span className="font-medium">{email}</span></p>
        <form onSubmit={handleVerify} className="space-y-6">
          <div>
            <label htmlFor="verify-code" className="mb-2 block text-left text-sm text-white">Kode Verifikasi</label>
            <input
              id="verify-code"
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              value={verificationCode}
              onChange={(e) => setVerificationCode(e.target.value.replace(/\D/g, ""))}
              className="w-full rounded-2xl bg-white px-4 py-2 text-center text-sm tracking-widest text-black focus:outline-none md:px-6 md:py-3 md:text-base"
              placeholder="Masukkan 6 digit kode"
              maxLength={6}
              required
              disabled={busy === "verify"}
            />
          </div>
          <button
            type="submit"
            disabled={busy === "verify" || verificationCode.length !== 6}
            className="w-full rounded-2xl bg-[#3E3E3E] py-2 text-base font-bold text-white transition-colors hover:bg-[#2a2a2a] disabled:cursor-not-allowed disabled:opacity-50 md:py-3 md:text-lg"
          >
            {busy === "verify" ? "Memverifikasi..." : "Verifikasi Akun"}
          </button>
        </form>

        {renderEditForm()}

        <div className="mt-6 space-y-3 text-center">
          <p className="text-sm text-white/70">Tidak menerima kode?</p>
          <button type="button" onClick={handleResend} disabled={busy === "resend" || countdown > 0} className={LINK_BUTTON}>
            <RefreshCw className={`mr-1 h-4 w-4 ${busy === "resend" ? "animate-spin" : ""}`} />
            {countdown > 0 ? `Kirim ulang dalam ${countdown} detik` : busy === "resend" ? "Mengirim..." : "Kirim ulang kode"}
          </button>
          <button type="button" onClick={() => setEditing(editing === "phone" ? "" : "phone")} className={LINK_BUTTON}>
            <Edit3 className="mr-1 h-4 w-4" />{editing === "phone" ? "Tutup" : "Ganti Nomor Telepon"}
          </button>
          <button type="button" onClick={() => setEditing(editing === "email" ? "" : "email")} className={LINK_BUTTON}>
            <Edit3 className="mr-1 h-4 w-4" />{editing === "email" ? "Tutup" : "Ganti Email"}
          </button>
        </div>
        <p className="mt-4 text-center text-xs text-white/70 md:text-sm">
          Ingin daftar ulang? <Link to="/register" className="font-bold text-[#FFCE86]">Daftar Ulang</Link>
        </p>
      </div>
    );
  };

  return (
    <div className="relative flex min-h-screen flex-col items-center justify-center gap-4 bg-white px-4 md:gap-[10px]">
      <AuthBanner error={error} info={info} onDismiss={() => { setError(""); setInfo(""); }} />

      <Link to="/">
        <img src={logo} alt="NusaCart Logo" className="mb-8 w-40 md:w-80" />
      </Link>
      <div className="flex w-full max-w-[1200px] flex-col items-center justify-center rounded-3xl bg-white md:flex-row md:gap-[87px]">
        {step === 1 && (
          <div className="mb-8 flex flex-col items-center justify-center bg-white md:mb-0">
            <img src={asset} alt="" className="mb-6 w-[280px] sm:w-[400px] md:mb-10 md:w-[500px]" />
          </div>
        )}
        <div className="relative flex min-h-[400px] w-full max-w-[500px] flex-col items-center justify-center rounded-3xl bg-brand-500 px-6 py-8 shadow-xl sm:px-8 md:py-10">
          {step === 1 ? (
            <>
              <button type="button" onClick={goBack} aria-label="Kembali" className="absolute left-4 top-6 text-white hover:text-white/80">
                <ArrowLeft size={24} />
              </button>
              <h1 className="mb-3 text-center text-xl font-bold text-white md:mb-4 md:text-2xl lg:text-3xl">Verifikasi Akun</h1>
              <p className="mb-4 text-center text-sm text-white/80 md:mb-6 md:text-base">
                Masukkan kode verifikasi yang dikirim ke WhatsApp Anda{maskedPhone ? `: ${maskedPhone}` : ""}
              </p>
              {renderVerification()}
            </>
          ) : (
            <div className="w-full max-w-md text-center">
              <div className="mb-6 flex justify-center">
                <img src={successIconSvg} alt="Berhasil" className="h-20 w-20 md:h-24 md:w-24" />
              </div>
              <h1 className="mb-3 text-xl font-bold text-white md:mb-4 md:text-2xl lg:text-3xl">Selamat! Akun Anda Berhasil Diverifikasi</h1>
              <p className="mb-6 text-sm text-white/80 md:text-base">Silakan masuk untuk mengakses NusaCart</p>
              <button
                type="button"
                onClick={() => navigate("/login")}
                className="w-full rounded-2xl bg-[#3E3E3E] py-2 text-base font-bold text-white transition-colors hover:bg-[#2a2a2a] md:py-3 md:text-lg"
              >
                Masuk
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
