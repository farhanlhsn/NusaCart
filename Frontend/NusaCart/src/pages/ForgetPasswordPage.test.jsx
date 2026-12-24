import { beforeEach, describe, expect, it, vi } from 'vitest';
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    authAPI: {
      forgotPassword: vi.fn(),
      verifyResetOtp: vi.fn(),
      resetPassword: vi.fn(),
      confirmForgotPassword: vi.fn(),
    },
  };
});

import { authAPI } from '../services/api';
import ForgetPasswordPage from './ForgetPasswordPage';

const renderPage = () =>
  render(
    <MemoryRouter>
      <ForgetPasswordPage />
    </MemoryRouter>,
  );

beforeEach(() => {
  vi.clearAllMocks();
});

describe('ForgetPasswordPage', () => {
  it('berjalan tiga langkah: email → OTP → password baru memakai resetToken', async () => {
    authAPI.forgotPassword.mockResolvedValue({ data: { message: 'ok' } });
    authAPI.verifyResetOtp.mockResolvedValue({ data: { resetToken: 'tok-123' } });
    authAPI.resetPassword.mockResolvedValue({ data: { message: 'ok' } });
    renderPage();

    // Langkah 2 belum tampil sebelum forgotPassword sukses
    expect(screen.queryByLabelText('Kode Verifikasi')).not.toBeInTheDocument();
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'sari@contoh.id' } });
    fireEvent.click(screen.getByRole('button', { name: 'Kirim Kode' }));
    expect(authAPI.forgotPassword).toHaveBeenCalledWith({ email: 'sari@contoh.id' });

    const otpInput = await screen.findByLabelText('Kode Verifikasi');
    expect(otpInput).toHaveAttribute('inputmode', 'numeric');
    expect(otpInput).toHaveAttribute('type', 'text');
    expect(otpInput).toHaveAttribute('maxlength', '6');
    fireEvent.change(otpInput, { target: { value: '012345' } });
    fireEvent.click(screen.getByRole('button', { name: 'Verifikasi' }));
    expect(authAPI.verifyResetOtp).toHaveBeenCalledWith({ email: 'sari@contoh.id', otp: '012345' });

    fireEvent.change(await screen.findByLabelText('Password Baru'), { target: { value: 'rahasia123' } });
    fireEvent.change(screen.getByLabelText('Konfirmasi Password'), { target: { value: 'rahasia123' } });
    fireEvent.click(screen.getByRole('button', { name: 'Ubah Password' }));
    await waitFor(() =>
      expect(authAPI.resetPassword).toHaveBeenCalledWith({ resetToken: 'tok-123', newPassword: 'rahasia123' }),
    );
    expect(await screen.findByText(/Berhasil Mengubah Password/)).toBeInTheDocument();
    expect(authAPI.confirmForgotPassword).not.toHaveBeenCalled();
  });

  it('tetap di langkah 2 dan menampilkan pesan backend bila OTP salah', async () => {
    authAPI.forgotPassword.mockResolvedValue({ data: {} });
    authAPI.verifyResetOtp.mockRejectedValue({ response: { status: 429, data: { message: 'Terlalu banyak percobaan' } } });
    renderPage();
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'sari@contoh.id' } });
    fireEvent.click(screen.getByRole('button', { name: 'Kirim Kode' }));
    fireEvent.change(await screen.findByLabelText('Kode Verifikasi'), { target: { value: '111111' } });
    fireEvent.click(screen.getByRole('button', { name: 'Verifikasi' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Terlalu banyak percobaan');
    expect(screen.getByLabelText('Kode Verifikasi')).toBeInTheDocument();
  });

  it('langkah 2: kirim ulang kode terkunci selama jeda, lalu meminta kode baru untuk email yang sama', async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    try {
      authAPI.forgotPassword.mockResolvedValue({ data: {} });
      renderPage();
      fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'sari@contoh.id' } });
      fireEvent.click(screen.getByRole('button', { name: 'Kirim Kode' }));

      const waiting = await screen.findByRole('button', { name: /Kirim ulang dalam \d+ detik/ });
      expect(waiting).toBeDisabled();
      fireEvent.change(screen.getByLabelText('Kode Verifikasi'), { target: { value: '123' } });

      for (let i = 0; i < 60; i += 1) {
        await act(async () => { vi.advanceTimersByTime(1000); });
      }
      const resend = screen.getByRole('button', { name: 'Kirim ulang kode' });
      expect(resend).toBeEnabled();
      fireEvent.click(resend);

      await waitFor(() => expect(authAPI.forgotPassword).toHaveBeenCalledTimes(2));
      expect(authAPI.forgotPassword).toHaveBeenLastCalledWith({ email: 'sari@contoh.id' });
      expect(await screen.findByText(/kode verifikasi baru telah dikirim/)).toBeInTheDocument();
      expect(screen.getByLabelText('Kode Verifikasi')).toHaveValue('');
      expect(screen.getByRole('button', { name: /Kirim ulang dalam \d+ detik/ })).toBeDisabled();
    } finally {
      vi.useRealTimers();
    }
  });

  it('menolak konfirmasi password yang tidak sama tanpa memanggil API', async () => {
    authAPI.forgotPassword.mockResolvedValue({ data: {} });
    authAPI.verifyResetOtp.mockResolvedValue({ data: { resetToken: 't' } });
    renderPage();
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'a@b.co' } });
    fireEvent.click(screen.getByRole('button', { name: 'Kirim Kode' }));
    fireEvent.change(await screen.findByLabelText('Kode Verifikasi'), { target: { value: '123456' } });
    fireEvent.click(screen.getByRole('button', { name: 'Verifikasi' }));
    fireEvent.change(await screen.findByLabelText('Password Baru'), { target: { value: 'rahasia123' } });
    fireEvent.change(screen.getByLabelText('Konfirmasi Password'), { target: { value: 'berbeda123' } });
    fireEvent.click(screen.getByRole('button', { name: 'Ubah Password' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('tidak sama');
    expect(authAPI.resetPassword).not.toHaveBeenCalled();
  });
});
