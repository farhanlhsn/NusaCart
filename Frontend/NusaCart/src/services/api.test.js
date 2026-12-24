import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { AxiosError } from 'axios';

vi.mock('../lib/notify', () => {
  const notify = { success: vi.fn(), error: vi.fn(), info: vi.fn() };
  return { notify, default: notify };
});

import api, {
  configureAuthHandlers,
  getErrorMessage,
  getFieldErrors,
  markSessionFresh,
  refreshSession,
  unwrap,
} from './api';
import { notify } from '../lib/notify';

/** Server palsu: handler(config, attempt) mengembalikan [status, body]. Mencatat setiap request. */
function fakeServer(handler) {
  const calls = [];
  api.defaults.adapter = async (config) => {
    const key = `${config.method.toUpperCase()} ${config.url}`;
    calls.push(key);
    const attempt = calls.filter((c) => c === key).length;
    const [status, data = {}] = await handler(config, attempt);
    const response = { data, status, statusText: String(status), headers: {}, config, request: {} };
    if (status >= 200 && status < 300) return response;
    throw new AxiosError(`Request failed with status code ${status}`, AxiosError.ERR_BAD_REQUEST, config, {}, response);
  };
  return calls;
}

const unauthorized = [401, { status: 'error', message: 'Sesi tidak valid', code: 'UNAUTHORIZED' }];
const originalAdapter = api.defaults.adapter;
let onSessionExpired;

beforeEach(() => {
  onSessionExpired = vi.fn();
  configureAuthHandlers({ isAuthenticated: () => true, onSessionExpired });
  vi.clearAllMocks();
});

afterEach(() => {
  api.defaults.adapter = originalAdapter;
  delete navigator.locks;
});

describe('getErrorMessage', () => {
  it('membaca message dari body error backend', () => {
    expect(getErrorMessage({ response: { data: { message: 'X' } } }, 'F')).toBe('X');
  });

  it('tanpa respons memakai fallback', () => {
    expect(getErrorMessage({}, 'F')).toBe('F');
    expect(getErrorMessage(new Error('Network Error'), 'F')).toBe('F');
    expect(getErrorMessage(undefined, 'F')).toBe('F');
  });

  it('menampilkan pesan per field untuk error validasi', () => {
    const err = {
      response: {
        data: {
          message: 'Validasi gagal',
          code: 'VALIDATION_ERROR',
          fieldErrors: { email: 'Email tidak valid', name: 'Nama wajib diisi' },
        },
      },
    };
    expect(getErrorMessage(err, 'F')).toBe('Validasi gagal: Email tidak valid; Nama wajib diisi');
    expect(getFieldErrors(err)).toEqual({ email: 'Email tidak valid', name: 'Nama wajib diisi' });
    expect(getFieldErrors({})).toEqual({});
  });

  it('mengabaikan body yang bukan JSON error', () => {
    expect(getErrorMessage({ response: { data: '<html>502</html>' } }, 'F')).toBe('F');
  });
});

describe('unwrap', () => {
  it('mengembalikan body respons', () => {
    expect(unwrap({ data: { content: [1], totalElements: 1 } })).toEqual({ content: [1], totalElements: 1 });
  });

  it('membuka amplop {status:"success", data}', () => {
    expect(unwrap({ data: { status: 'success', message: 'ok', data: [{ id: 1 }] } })).toEqual([{ id: 1 }]);
  });
});

describe('interceptor sesi', () => {
  it('401 dari endpoint /api/auth/* tidak memicu refresh (login salah)', async () => {
    const calls = fakeServer(() => unauthorized);
    await expect(api.post('/api/auth/login', { email: 'a@b.c', password: 'x' })).rejects.toMatchObject({
      response: { status: 401 },
    });
    expect(calls).toEqual(['POST /api/auth/login']);
    expect(onSessionExpired).not.toHaveBeenCalled();
  });

  it('pengguna anonim yang kena 401 tidak me-refresh dan tidak diberi tahu sesi berakhir', async () => {
    configureAuthHandlers({ isAuthenticated: () => false, onSessionExpired });
    const calls = fakeServer(() => unauthorized);
    await expect(api.get('/api/cart')).rejects.toMatchObject({ response: { status: 401 } });
    expect(calls).toEqual(['GET /api/cart']);
    expect(onSessionExpired).not.toHaveBeenCalled();
    expect(notify.error).not.toHaveBeenCalled();
  });

  it('401 saat login: refresh sekali lalu mengulang request asli', async () => {
    const calls = fakeServer((config, attempt) => {
      if (config.url === '/api/auth/refresh') return [200, { status: 'success' }];
      return attempt === 1 ? unauthorized : [200, [{ id: 1 }]];
    });
    const res = await api.get('/api/cart');
    expect(res.data).toEqual([{ id: 1 }]);
    expect(calls).toEqual(['GET /api/cart', 'POST /api/auth/refresh', 'GET /api/cart']);
  });

  it('beberapa 401 bersamaan memakai satu refresh yang sama', async () => {
    let releaseRefresh;
    const refreshGate = new Promise((resolve) => { releaseRefresh = resolve; });
    const calls = fakeServer(async (config, attempt) => {
      if (config.url === '/api/auth/refresh') {
        await refreshGate;
        return [200, {}];
      }
      return attempt === 1 ? unauthorized : [200, { url: config.url }];
    });
    const pending = Promise.all([api.get('/api/cart'), api.get('/api/orders'), api.get('/api/wishlist')]);
    await vi.waitFor(() => expect(calls).toContain('POST /api/auth/refresh'));
    releaseRefresh();
    const results = await pending;
    expect(results.map((r) => r.data.url)).toEqual(['/api/cart', '/api/orders', '/api/wishlist']);
    expect(calls.filter((c) => c === 'POST /api/auth/refresh')).toHaveLength(1);
  });

  it('refresh 401 (tab lain sudah merotasi cookie): request asli diulang sekali dan berhasil', async () => {
    const calls = fakeServer((config, attempt) => {
      if (config.url === '/api/auth/refresh') return unauthorized;
      return attempt === 1 ? unauthorized : [200, { ok: true }];
    });
    await expect(api.get('/api/orders')).resolves.toMatchObject({ data: { ok: true } });
    expect(calls).toEqual(['GET /api/orders', 'POST /api/auth/refresh', 'GET /api/orders']);
    expect(onSessionExpired).not.toHaveBeenCalled();
  });

  it('refresh 401 dan ulangan tetap 401: sesi berakhir, request ditolak, tidak berulang tanpa henti', async () => {
    const calls = fakeServer(() => unauthorized);
    await expect(api.get('/api/orders')).rejects.toMatchObject({ response: { status: 401 } });
    expect(calls).toEqual(['GET /api/orders', 'POST /api/auth/refresh', 'GET /api/orders']);
    expect(onSessionExpired).toHaveBeenCalledTimes(1);
  });

  it('antrean ditolak bila refresh gagal karena jaringan; sesi tidak dianggap berakhir', async () => {
    fakeServer((config) => {
      if (config.url === '/api/auth/refresh') throw new AxiosError('Network Error', AxiosError.ERR_NETWORK, config);
      return unauthorized;
    });
    const results = await Promise.allSettled([api.get('/api/cart'), api.get('/api/orders')]);
    expect(results.map((r) => r.status)).toEqual(['rejected', 'rejected']);
    expect(onSessionExpired).not.toHaveBeenCalled();
  });

  it('request bertanda skipAuthRedirect tidak memicu penanganan sesi berakhir', async () => {
    fakeServer(() => unauthorized);
    await expect(api.get('/api/user/profile', { skipAuthRedirect: true })).rejects.toBeTruthy();
    expect(onSessionExpired).not.toHaveBeenCalled();
  });

  it('403 memakai notify.error, bukan alert()', async () => {
    const alertSpy = vi.spyOn(window, 'alert').mockImplementation(() => {});
    fakeServer(() => [403, { status: 'error', message: 'Akses ditolak', code: 'FORBIDDEN' }]);
    await expect(api.put('/api/products/1', {})).rejects.toMatchObject({ response: { status: 403 } });
    expect(notify.error).toHaveBeenCalledWith('Akses ditolak', expect.objectContaining({ id: 'forbidden' }));
    expect(alertSpy).not.toHaveBeenCalled();
  });
});

describe('refreshSession lintas tab', () => {
  function installFakeLocks(beforeGrant) {
    let chain = Promise.resolve();
    const request = vi.fn((name, callback) => {
      const run = chain.then(() => beforeGrant?.()).then(() => callback());
      chain = run.catch(() => {});
      return run;
    });
    Object.defineProperty(navigator, 'locks', { value: { request }, configurable: true });
    return request;
  }

  it('memakai Web Locks "nusacart-refresh" dan melewati refresh bila tab lain baru saja me-refresh', async () => {
    // Tab lain menyelesaikan refresh selama tab ini menunggu kunci.
    const request = installFakeLocks(() => markSessionFresh());
    const calls = fakeServer((config, attempt) => {
      if (config.url === '/api/auth/refresh') return [200, {}];
      return attempt === 1 ? unauthorized : [200, { ok: true }];
    });
    await expect(api.get('/api/orders')).resolves.toMatchObject({ data: { ok: true } });
    expect(request).toHaveBeenCalledWith('nusacart-refresh', expect.any(Function));
    expect(calls).toEqual(['GET /api/orders', 'GET /api/orders']);
  });

  it('refresh proaktif hanya berjalan bila sesi sudah cukup lama', async () => {
    vi.useFakeTimers({ toFake: ['Date'] });
    try {
      installFakeLocks();
      const calls = fakeServer(() => [200, {}]);
      markSessionFresh();
      await refreshSession({ ifOlderThan: 10 * 60 * 1000 });
      expect(calls).toEqual([]);

      vi.setSystemTime(Date.now() + 11 * 60 * 1000);
      await refreshSession({ ifOlderThan: 10 * 60 * 1000 });
      expect(calls).toEqual(['POST /api/auth/refresh']);
    } finally {
      vi.useRealTimers();
    }
  });

  it('401 yang datang saat refresh proaktif memutuskan "sesi masih baru" tetap memicu refresh sungguhan', async () => {
    let releaseLock;
    const lockGate = new Promise((resolve) => { releaseLock = resolve; });
    installFakeLocks(() => lockGate);
    markSessionFresh();
    const calls = fakeServer((config, attempt) => {
      if (config.url === '/api/auth/refresh') return [200, {}];
      return attempt === 1 ? unauthorized : [200, { ok: true }];
    });

    const proactive = refreshSession({ ifOlderThan: 10 * 60 * 1000 });
    const request = api.get('/api/orders');
    await vi.waitFor(() => expect(navigator.locks.request).toHaveBeenCalledTimes(2));
    releaseLock();

    await proactive;
    await expect(request).resolves.toMatchObject({ data: { ok: true } });
    expect(calls).toEqual(['GET /api/orders', 'POST /api/auth/refresh', 'GET /api/orders']);
  });
});
