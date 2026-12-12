import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AxiosError } from 'axios';

vi.mock('../lib/notify', () => {
  const notify = { success: vi.fn(), error: vi.fn(), info: vi.fn() };
  return { notify, default: notify };
});

import api from '../services/api';
import useAuthStore, { startSessionTimers, stopSessionTimers } from './authStore';
import useCartStore from './cartStore';
import { notify } from '../lib/notify';

const profile = {
  userId: 7,
  name: 'Sari',
  email: 'sari@contoh.id',
  phoneNumber: '6281234567890',
  role: ['USER', 'SELLER'],
  profilePicture: '/uploads/profiles/sari.webp',
  verified: true,
};

function fakeServer(handler) {
  const calls = [];
  api.defaults.adapter = async (config) => {
    const key = `${config.method.toUpperCase()} ${config.url}`;
    calls.push(key);
    const [status, data = {}] = await handler(config, calls.filter((c) => c === key).length);
    const response = { data, status, statusText: String(status), headers: {}, config, request: {} };
    if (status >= 200 && status < 300) return response;
    throw new AxiosError(`Request failed with status code ${status}`, AxiosError.ERR_BAD_REQUEST, config, {}, response);
  };
  return calls;
}

const persisted = () => JSON.parse(localStorage.getItem('userLoginStatus'));
const originalAdapter = api.defaults.adapter;

beforeEach(() => {
  vi.clearAllMocks();
  useAuthStore.setState({ isAuthenticated: false, user: null, loading: false, error: null });
});

afterEach(() => {
  stopSessionTimers();
  vi.useRealTimers();
  api.defaults.adapter = originalAdapter;
});

describe('authStore', () => {
  it('login menyimpan profil lengkap di memori tetapi hanya data minimal di localStorage', async () => {
    fakeServer(() => [200, { status: 'success', message: 'Login berhasil', user: profile }]);

    await useAuthStore.getState().login({ email: profile.email, password: 'rahasia' });

    const { isAuthenticated, user } = useAuthStore.getState();
    expect(isAuthenticated).toBe(true);
    expect(user).toMatchObject({ email: profile.email, roles: ['USER', 'SELLER'] });
    expect(persisted().state).toEqual({
      isAuthenticated: true,
      user: { userId: 7, name: 'Sari', roles: ['USER', 'SELLER'], profilePicture: '/uploads/profiles/sari.webp' },
    });
    expect(localStorage.getItem('userLoginStatus')).not.toContain('sari@contoh.id');
    expect(localStorage.getItem('userLoginStatus')).not.toContain('6281234567890');
  });

  it('login akun belum terverifikasi tidak menandai sesi aktif', async () => {
    fakeServer(() => [200, { status: 'success', user: { ...profile, verified: false }, registrationToken: 'tok' }]);
    const data = await useAuthStore.getState().login({ email: profile.email, password: 'rahasia' });
    expect(data.registrationToken).toBe('tok');
    expect(useAuthStore.getState().isAuthenticated).toBe(false);
  });

  it('login gagal (401) melempar error tanpa mengubah sesi yang sedang aktif', async () => {
    const calls = fakeServer(() => [401, { status: 'error', message: 'Email atau password salah', code: 'UNAUTHORIZED' }]);
    const session = { userId: 7, name: 'Sari', roles: ['USER'] };
    useAuthStore.setState({ isAuthenticated: true, user: session });

    await expect(useAuthStore.getState().login({ email: 'x@y.z', password: 'salah' })).rejects.toBeTruthy();

    expect(calls).toEqual(['POST /api/auth/login']);
    expect(useAuthStore.getState()).toMatchObject({ isAuthenticated: true, user: session, error: 'Email atau password salah' });
  });

  it('updateUser memakai peran terbaru dari data backend', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });
    useAuthStore.getState().updateUser({ role: ['USER', 'SELLER'] });
    expect(useAuthStore.getState().user.roles).toEqual(['USER', 'SELLER']);
  });

  it('logout memanggil API, menghapus sesi, dan mereset store milik pengguna', async () => {
    const calls = fakeServer(() => [200, {}]);
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });
    useCartStore.setState({ products: [{ id: 1 }] });

    await useAuthStore.getState().logout();

    expect(calls).toContain('POST /api/auth/logout');
    expect(useAuthStore.getState()).toMatchObject({ isAuthenticated: false, user: null });
    expect(useCartStore.getState().products).toEqual([]);
    expect(persisted().state).toEqual({ isAuthenticated: false, user: null });
  });

  it('sesi yang berakhir saat request (refresh gagal) membersihkan state dan memberi satu notifikasi', async () => {
    fakeServer(() => [401, { status: 'error', message: 'Sesi tidak valid', code: 'UNAUTHORIZED' }]);
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });
    useCartStore.setState({ products: [{ id: 1 }] });

    await Promise.allSettled([api.get('/api/cart'), api.get('/api/orders')]);

    expect(useAuthStore.getState().isAuthenticated).toBe(false);
    expect(useCartStore.getState().products).toEqual([]);
    expect(notify.error).toHaveBeenCalledTimes(1);
  });

  it('refresh proaktif berjalan dari timer sesi hanya saat sesi sudah lama, dan berhenti setelah stop', async () => {
    vi.useFakeTimers();
    const calls = fakeServer(() => [200, profile]);
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });

    startSessionTimers();
    await vi.advanceTimersByTimeAsync(0);
    // Saat mulai, profil lengkap dimuat sekali untuk memvalidasi sesi, lalu keranjang (badge navbar)
    expect(calls).toEqual(['GET /api/user/profile', 'GET /api/cart']);
    expect(useAuthStore.getState().user.email).toBe(profile.email);

    // Belum ada catatan refresh: tick pertama me-refresh
    await vi.advanceTimersByTimeAsync(60_000);
    expect(calls.filter((c) => c === 'POST /api/auth/refresh')).toHaveLength(1);

    // Baru saja di-refresh: tick berikutnya tidak me-refresh lagi
    await vi.advanceTimersByTimeAsync(60_000);
    expect(calls.filter((c) => c === 'POST /api/auth/refresh')).toHaveLength(1);

    // Setelah 10 menit sejak refresh terakhir, refresh lagi
    await vi.advanceTimersByTimeAsync(10 * 60_000);
    expect(calls.filter((c) => c === 'POST /api/auth/refresh')).toHaveLength(2);

    stopSessionTimers();
    await vi.advanceTimersByTimeAsync(30 * 60_000);
    expect(calls.filter((c) => c === 'POST /api/auth/refresh')).toHaveLength(2);
  });
});

describe('keranjang saat sesi dimulai', () => {
  it('setelah sesi tervalidasi, keranjang dimuat sehingga badge terisi tanpa membuka /cart', async () => {
    fakeServer((config) => (config.url === '/api/cart'
      ? [200, [{ cartItemId: 1, productId: 5, productName: 'Batik', price: 1000, quantity: 2, storeId: 1 }]]
      : [200, profile]));
    useCartStore.setState(useCartStore.getInitialState(), true);
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });

    startSessionTimers();

    await vi.waitFor(() => expect(useCartStore.getState().products).toHaveLength(1));
    expect(useCartStore.getState().products[0]).toMatchObject({ name: 'Batik', qty: 2 });
  });

  it('sesi tidak sah (401 saat validasi): keranjang tidak dimuat', async () => {
    const calls = fakeServer((config) => (config.url === '/api/user/profile'
      ? [401, { status: 'error', message: 'Sesi tidak valid', code: 'UNAUTHORIZED' }]
      : [200, []]));
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });

    startSessionTimers();

    await vi.waitFor(() => expect(useAuthStore.getState().isAuthenticated).toBe(false));
    expect(calls).not.toContain('GET /api/cart');
  });
});

describe('migrasi state persist lama', () => {
  it('membaca bentuk lama {isLoggedIn, user lengkap} sebagai sesi aktif dengan data minimal', async () => {
    localStorage.setItem('userLoginStatus', JSON.stringify({
      state: { isLoggedIn: true, user: profile },
      version: 0,
    }));
    vi.resetModules();
    const { default: freshStore } = await import('./authStore');

    expect(freshStore.getState().isAuthenticated).toBe(true);
    expect(freshStore.getState().user).toEqual({
      userId: 7, name: 'Sari', roles: ['USER', 'SELLER'], profilePicture: '/uploads/profiles/sari.webp',
    });
    expect(localStorage.getItem('userLoginStatus')).not.toContain('sari@contoh.id');
  });
});

describe('sinkronisasi antar tab', () => {
  const emitStorage = (state) =>
    window.dispatchEvent(
      new StorageEvent('storage', { key: 'userLoginStatus', newValue: state ? JSON.stringify({ state, version: 1 }) : null }),
    );

  it('logout di tab lain membersihkan sesi di tab ini tanpa notifikasi', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });
    useCartStore.setState({ products: [{ id: 1 }] });

    emitStorage({ isAuthenticated: false, user: null });

    expect(useAuthStore.getState()).toMatchObject({ isAuthenticated: false, user: null });
    expect(useCartStore.getState().products).toEqual([]);
    expect(notify.error).not.toHaveBeenCalled();
  });

  it('login di tab lain diikuti di tab ini, dan ganti akun membuang data akun sebelumnya', () => {
    emitStorage({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'], profilePicture: null } });
    expect(useAuthStore.getState()).toMatchObject({ isAuthenticated: true, user: { userId: 7, name: 'Sari' } });

    useCartStore.setState({ products: [{ id: 1 }] });
    emitStorage({ isAuthenticated: true, user: { userId: 8, name: 'Budi', roles: ['USER'], profilePicture: null } });
    expect(useAuthStore.getState().user.userId).toBe(8);
    expect(useCartStore.getState().products).toEqual([]);
  });

  it('perubahan nama dari tab lain digabung tanpa menghilangkan email di memori', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', email: 'sari@contoh.id', roles: ['USER'] } });
    emitStorage({ isAuthenticated: true, user: { userId: 7, name: 'Sari Baru', roles: ['USER'], profilePicture: null } });
    expect(useAuthStore.getState().user).toMatchObject({ name: 'Sari Baru', email: 'sari@contoh.id' });
  });

  it('mengabaikan kunci lain dan nilai rusak', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });
    window.dispatchEvent(new StorageEvent('storage', { key: 'cart-storage', newValue: null }));
    window.dispatchEvent(new StorageEvent('storage', { key: 'userLoginStatus', newValue: '{rusak' }));
    expect(useAuthStore.getState().isAuthenticated).toBe(true);
  });

  it('peran dari tab lain menang atas `role` lama di memori', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', email: 'sari@contoh.id', role: ['USER'], roles: ['USER'] } });
    emitStorage({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER', 'SELLER'], profilePicture: null } });
    expect(useAuthStore.getState().user.roles).toEqual(['USER', 'SELLER']);
    expect(useAuthStore.getState().user.email).toBe('sari@contoh.id');
  });

  it('tab usang yang memanggil updateUser tidak menulis balik peran lama', () => {
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', role: ['USER'], roles: ['USER'] } });
    emitStorage({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER', 'SELLER'], profilePicture: null } });
    useAuthStore.getState().updateUser({ name: 'Sari Baru' });
    expect(persisted().state.user.roles).toEqual(['USER', 'SELLER']);
    expect(persisted().state.user.name).toBe('Sari Baru');
  });
});

describe('refreshProfile saat sesi berubah', () => {
  it('respons profil yang tiba setelah logout tidak mengisi ulang akun lama', async () => {
    let release;
    const gate = new Promise((resolve) => { release = resolve; });
    api.defaults.adapter = async (config) => {
      await gate;
      return { data: profile, status: 200, statusText: 'OK', headers: {}, config, request: {} };
    };
    useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'] } });
    const pending = useAuthStore.getState().refreshProfile();
    useAuthStore.getState().clearSession();
    release();
    await pending;
    expect(useAuthStore.getState()).toMatchObject({ isAuthenticated: false, user: null });
    expect(persisted().state.user).toBeNull();
  });
});
