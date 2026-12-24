import { create } from 'zustand';

const useRegisterStore = create((set) => ({
  isSuccess: false,
  setSuccess: (val) => set({ isSuccess: val }),
  reset: () => set({ isSuccess: false }),
}));

// ========================
// SESI REGISTRASI (sessionStorage)
// ========================
// `registrationToken` dari /register (atau dari login akun belum terverifikasi) dibutuhkan untuk kirim ulang kode,
// ganti nomor/email, dan info registrasi. Disimpan per tab, hilang saat tab ditutup.

const REGISTRATION_KEY = 'nusacart:registration';
/** Backend memblokir kirim ulang/ganti kontak selama 60 detik setelah /register. */
export const RESEND_COOLDOWN_SECONDS = 60;

/** Simpan sesi registrasi `{email, registrationToken}`; `startedAt` hanya diisi bila ini registrasi baru. */
export function saveRegistration({ email, registrationToken, startedAt }) {
  try {
    sessionStorage.setItem(
      REGISTRATION_KEY,
      JSON.stringify({ email, registrationToken, startedAt: startedAt ?? null }),
    );
  } catch {
    // sessionStorage tidak tersedia: pengguna harus mendaftar ulang bila halaman dimuat ulang
  }
}

/** Sesi registrasi untuk `email` (atau null bila tidak ada / milik email lain). */
export function loadRegistration(email) {
  try {
    const saved = JSON.parse(sessionStorage.getItem(REGISTRATION_KEY));
    if (saved?.registrationToken && (!email || saved.email === email)) return saved;
  } catch {
    // data rusak dianggap tidak ada
  }
  return null;
}

export function clearRegistration() {
  try {
    sessionStorage.removeItem(REGISTRATION_KEY);
  } catch {
    // diabaikan
  }
}

/** Sisa detik jeda kirim ulang sejak registrasi baru (0 bila sudah lewat atau bukan registrasi baru). */
export function remainingCooldown(registration, now = Date.now()) {
  if (!registration?.startedAt) return 0;
  return Math.max(0, RESEND_COOLDOWN_SECONDS - Math.floor((now - registration.startedAt) / 1000));
}

export default useRegisterStore;
