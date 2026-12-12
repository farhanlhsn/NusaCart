import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    authAPI: {
      login: vi.fn(),
      register: vi.fn(),
      verifyRegistration: vi.fn(),
      resendRegistrationOTP: vi.fn(),
      updatePhoneRegistration: vi.fn(),
      updateEmailRegistration: vi.fn(),
      getRegistrationInfo: vi.fn(),
      logout: vi.fn(),
    },
  };
});

import { authAPI } from '../services/api';
import useAuthStore from '../stores/authStore';
import { loadRegistration, saveRegistration } from '../stores/registerStore';
import LoginPage from './LoginPage';
import UserRegisterPage from './UserRegisterPage';
import VerifyRegistrationPage from './VerifyRegistrationPage';

const Where = () => {
  const location = useLocation();
  return <div data-testid="where">{location.pathname + location.search}</div>;
};

const renderAt = (path) =>
  render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<UserRegisterPage />} />
        <Route path="/verify-registration" element={<VerifyRegistrationPage />} />
        <Route path="*" element={<Where />} />
      </Routes>
    </MemoryRouter>,
  );

const change = (label, value) => fireEvent.change(screen.getByLabelText(label), { target: { value } });

beforeEach(() => {
  vi.clearAllMocks();
  useAuthStore.setState({ isAuthenticated: false, user: null, loading: false, error: null });
});

describe('LoginPage', () => {
  it('login sukses mengarahkan ke tujuan ?redirect=', async () => {
    authAPI.login.mockResolvedValue({ data: { user: { userId: 1, name: 'Sari', role: ['USER'], verified: true } } });
    renderAt('/login?redirect=%2Forders');
    change('Email', 'sari@contoh.id');
    change('Password', 'rahasia123');
    fireEvent.click(screen.getByRole('button', { name: 'Masuk' }));
    expect(await screen.findByTestId('where')).toHaveTextContent('/orders');
  });

  it('tidak mengikuti redirect ke situs lain', async () => {
    authAPI.login.mockResolvedValue({ data: { user: { userId: 1, name: 'Sari', role: ['USER'], verified: true } } });
    renderAt('/login?redirect=%2F%2Fjahat.example');
    change('Email', 'sari@contoh.id');
    change('Password', 'rahasia123');
    fireEvent.click(screen.getByRole('button', { name: 'Masuk' }));
    expect(await screen.findByTestId('where')).toHaveTextContent('/home');
  });

  it('error tetap tampil sampai input berubah', async () => {
    authAPI.login.mockRejectedValue({ response: { status: 401, data: { message: 'Email atau password salah' } } });
    renderAt('/login');
    change('Email', 'sari@contoh.id');
    change('Password', 'salah');
    fireEvent.click(screen.getByRole('button', { name: 'Masuk' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Email atau password salah');
    await new Promise((resolve) => setTimeout(resolve, 50));
    expect(screen.getByRole('alert')).toBeInTheDocument();
    change('Password', 'salah2');
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('akun belum terverifikasi: menyimpan registrationToken dan membuka halaman verifikasi', async () => {
    authAPI.login.mockResolvedValue({ data: { user: { email: 'baru@contoh.id', verified: false }, registrationToken: 'tok-9' } });
    authAPI.getRegistrationInfo.mockResolvedValue({ data: { maskedPhone: '0812****7890' } });
    renderAt('/login');
    change('Email', 'baru@contoh.id');
    change('Password', 'rahasia123');
    fireEvent.click(screen.getByRole('button', { name: 'Masuk' }));
    await waitFor(() =>
      expect(authAPI.getRegistrationInfo).toHaveBeenCalledWith({ email: 'baru@contoh.id', registrationToken: 'tok-9' }),
    );
    expect(await screen.findByText(/0812\*\*\*\*7890/)).toBeInTheDocument();
  });
});

describe('registrasi dan verifikasi', () => {
  it('register menyimpan registrationToken di sessionStorage lalu membuka verifikasi', async () => {
    authAPI.register.mockResolvedValue({ data: { status: 'verification_sent', email: 'baru@contoh.id', registrationToken: 'tok-1' } });
    authAPI.getRegistrationInfo.mockResolvedValue({ data: { maskedPhone: '0812****7890' } });
    renderAt('/register');
    change('Nama', 'Baru');
    change('Email', 'baru@contoh.id');
    change('Password', 'rahasia123');
    change('Nomor Telepon', '081234567890');
    fireEvent.click(screen.getByRole('button', { name: 'Daftar' }));
    expect(await screen.findByLabelText('Kode Verifikasi')).toBeInTheDocument();
    expect(loadRegistration('baru@contoh.id').registrationToken).toBe('tok-1');
  });

  it('verifikasi mengirim kode 6 digit sebagai string (nol di depan utuh); kirim ulang membawa token dan jeda 60 detik', async () => {
    saveRegistration({ email: 'baru@contoh.id', registrationToken: 'tok-1', startedAt: null });
    authAPI.getRegistrationInfo.mockResolvedValue({ data: { maskedPhone: '0812****7890' } });
    authAPI.verifyRegistration.mockResolvedValue({ data: { message: 'ok' } });
    authAPI.resendRegistrationOTP.mockResolvedValue({ data: { maskedPhone: '0812****7890' } });
    renderAt('/verify-registration?email=baru%40contoh.id');

    fireEvent.click(await screen.findByRole('button', { name: 'Kirim ulang kode' }));
    await waitFor(() =>
      expect(authAPI.resendRegistrationOTP).toHaveBeenCalledWith({ email: 'baru@contoh.id', registrationToken: 'tok-1' }),
    );
    expect(await screen.findByRole('button', { name: /Kirim ulang dalam 60 detik/ })).toBeDisabled();

    change('Kode Verifikasi', '001234');
    fireEvent.click(screen.getByRole('button', { name: 'Verifikasi Akun' }));
    await waitFor(() =>
      expect(authAPI.verifyRegistration).toHaveBeenCalledWith({ email: 'baru@contoh.id', verificationCode: '001234' }),
    );
    expect(await screen.findByText(/Berhasil Diverifikasi/)).toBeInTheDocument();
    expect(loadRegistration('baru@contoh.id')).toBeNull();
  });
});
