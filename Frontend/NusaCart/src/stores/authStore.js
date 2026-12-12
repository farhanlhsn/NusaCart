import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import { authAPI, configureAuthHandlers, markSessionFresh, refreshSession, userAPI } from '../services/api';
import { notify } from '../lib/notify';
import resetUserScopedStores from './resetUserScopedStores';

/** Peran dari backend (`role` berupa Set → array) dinormalkan menjadi array string. */
function normalizeRoles(roles) {
  if (Array.isArray(roles)) return roles;
  if (typeof roles === 'string') return [roles];
  return [];
}

/** User di memori: profil lengkap dari backend + `roles` (diturunkan dari `role` bila ada, karena itu yang terbaru). */
function toSessionUser(dto) {
  if (!dto) return null;
  return { ...dto, roles: normalizeRoles(dto.role ?? dto.roles) };
}

/** Hanya data ini yang disimpan di localStorage (tanpa email, nomor HP, dsb.). */
function toPersistedUser(user) {
  if (!user) return null;
  return {
    userId: user.userId,
    name: user.name,
    roles: normalizeRoles(user.roles ?? user.role),
    profilePicture: user.profilePicture ?? null,
  };
}

const sameUser = (a, b) => JSON.stringify(a) === JSON.stringify(b);

const useAuthStore = create(
  persist(
    (set, get) => ({
      user: null,
      isAuthenticated: false,
      loading: false,
      error: null,

      login: async (credentials) => {
        set({ loading: true, error: null });
        try {
          const response = await authAPI.login(credentials);
          const data = response.data;
          // Akun belum terverifikasi: tidak ada cookie sesi, data dipakai halaman verifikasi.
          if (data?.user?.verified) {
            resetUserScopedStores();
            markSessionFresh();
            set({ user: toSessionUser(data.user), isAuthenticated: true, loading: false });
          } else {
            set({ user: null, isAuthenticated: false, loading: false });
          }
          return data;
        } catch (error) {
          // Sesi yang sedang aktif (bila ada) tidak disentuh oleh percobaan login yang gagal.
          set({ error: error.response?.data?.message || 'Login gagal', loading: false });
          throw error;
        }
      },

      register: async (userData) => {
        set({ loading: true, error: null });
        try {
          const response = await authAPI.register(userData);
          set({ loading: false });
          return response.data;
        } catch (error) {
          set({ error: error.response?.data?.message || 'Registrasi gagal', loading: false });
          throw error;
        }
      },

      logout: async () => {
        set({ loading: true });
        try {
          await authAPI.logout();
        } catch {
          // Backend selalu menghapus cookie; kegagalan jaringan tidak menghalangi logout lokal.
        } finally {
          get().clearSession();
        }
      },

      /** Bersihkan sesi lokal: state auth, timer, dan semua data milik pengguna. */
      clearSession: () => {
        stopSessionTimers();
        resetUserScopedStores();
        set({ user: null, isAuthenticated: false, loading: false, error: null });
      },

      /** Sesi dipastikan berakhir (refresh gagal): keluar dan beri tahu pengguna sekali. */
      expireSession: ({ silent = false } = {}) => {
        if (!get().isAuthenticated) return;
        get().clearSession();
        if (!silent) {
          notify.error('Sesi Anda telah berakhir. Silakan masuk kembali.', { id: 'session-expired' });
        }
      },

      /** Muat ulang profil lengkap dari backend. Objek `user` hanya diganti bila isinya berubah. */
      refreshProfile: async (config) => {
        const response = await userAPI.getProfile(config);
        const user = toSessionUser(response.data);
        if (!sameUser(user, get().user)) set({ user });
      },

      clearError: () => set({ error: null }),

      /** Gabungkan perubahan profil (mis. setelah update nama/foto). */
      updateUser: (userData) => {
        const { isAuthenticated, user } = get();
        if (isAuthenticated) set({ user: toSessionUser({ ...user, ...userData }) });
      },
    }),
    {
      name: 'userLoginStatus',
      version: 1,
      partialize: (state) => ({
        isAuthenticated: state.isAuthenticated,
        user: toPersistedUser(state.user),
      }),
      // Versi 0 menyimpan `isLoggedIn` dan profil lengkap (termasuk email/HP).
      migrate: (persistedState, version) => {
        if (version === 0) {
          return {
            isAuthenticated: Boolean(persistedState?.isLoggedIn),
            user: toPersistedUser(persistedState?.user),
          };
        }
        return persistedState;
      },
    },
  ),
);

configureAuthHandlers({
  isAuthenticated: () => useAuthStore.getState().isAuthenticated,
  onSessionExpired: () => useAuthStore.getState().expireSession(),
});

// ========================
// TIMER SESI
// ========================

// Access token berlaku 15 menit: perbarui setelah 10 menit agar request tidak sempat kena 401.
const REFRESH_AFTER_MS = 10 * 60 * 1000;
const TICK_MS = 60 * 1000;
let sessionTimer = null;

function refreshIfStale() {
  if (!useAuthStore.getState().isAuthenticated || document.visibilityState === 'hidden') return;
  // Kunci lintas tab di refreshSession memastikan hanya satu tab yang benar-benar me-refresh,
  // termasuk saat semua tab bangun bersamaan setelah perangkat tidur.
  refreshSession({ ifOlderThan: REFRESH_AFTER_MS }).catch(() => {
    // Gagal di latar belakang: request berikutnya yang kena 401 akan menangani sesi.
  });
}

/**
 * Mulai pemeliharaan sesi (dipanggil layout saat pengguna login): validasi sesi + muat profil lengkap sekali,
 * lalu refresh token proaktif. Aman dipanggil berulang.
 */
export function startSessionTimers() {
  if (sessionTimer) return;
  sessionTimer = setInterval(refreshIfStale, TICK_MS);
  document.addEventListener('visibilitychange', refreshIfStale);
  useAuthStore
    .getState()
    .refreshProfile({ skipAuthRedirect: true })
    .catch((error) => {
      if (error.response?.status === 401) useAuthStore.getState().expireSession({ silent: true });
    });
}

export function stopSessionTimers() {
  if (!sessionTimer) return;
  clearInterval(sessionTimer);
  sessionTimer = null;
  document.removeEventListener('visibilitychange', refreshIfStale);
}

export default useAuthStore;
