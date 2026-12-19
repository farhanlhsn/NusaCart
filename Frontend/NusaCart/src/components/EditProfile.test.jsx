import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

vi.mock('../lib/notify', () => {
  const notify = { success: vi.fn(), error: vi.fn(), info: vi.fn() };
  return { notify, default: notify };
});
vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return {
    ...actual,
    userAPI: {
      getProfile: vi.fn(),
      updateProfile: vi.fn(),
      requestProfileOtp: vi.fn(),
      verifyProfileOtp: vi.fn(),
    },
  };
});
vi.mock('./ImageUpload', () => ({ default: () => null }));

import { userAPI } from '../services/api';
import useAuthStore from '../stores/authStore';
import EditProfile from './EditProfile';

const fresh = { userId: 7, name: 'Sari', email: 'sari@contoh.id', phoneNumber: '6281234567890', role: ['USER'], verified: true };
const change = (label, value) => fireEvent.change(screen.getByLabelText(label), { target: { value } });

beforeEach(() => {
  vi.clearAllMocks();
  // Setelah reload hanya data persist (tanpa email/HP) yang ada di memori.
  useAuthStore.setState({ isAuthenticated: true, user: { userId: 7, name: 'Sari', roles: ['USER'], profilePicture: null } });
  userAPI.getProfile.mockResolvedValue({ data: fresh });
  userAPI.updateProfile.mockResolvedValue({ data: { name: 'Sari Baru' } });
});

describe('EditProfile', () => {
  it('mengisi form dari profil segar (bukan data persist) dan Batal mengembalikan nilai itu', async () => {
    render(<EditProfile />);
    expect(screen.queryByLabelText('Email')).not.toBeInTheDocument();
    expect(await screen.findByLabelText('Email')).toHaveValue('sari@contoh.id');
    expect(screen.getByLabelText('Nomor Telepon')).toHaveValue('6281234567890');

    change('Email', 'lain@contoh.id');
    change('Nomor Telepon', '0899');
    fireEvent.click(screen.getByRole('button', { name: 'Batal' }));

    expect(screen.getByLabelText('Email')).toHaveValue('sari@contoh.id');
    expect(screen.getByLabelText('Nomor Telepon')).toHaveValue('6281234567890');
  });

  it('simpan nama saja setelah reload memanggil updateProfile, bukan requestProfileOtp', async () => {
    render(<EditProfile />);
    await screen.findByLabelText('Email');
    change('Nama', 'Sari Baru');
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Perubahan' }));

    await waitFor(() => expect(userAPI.updateProfile).toHaveBeenCalledWith({ name: 'Sari Baru' }));
    expect(userAPI.requestProfileOtp).not.toHaveBeenCalled();
    expect(useAuthStore.getState().user.name).toBe('Sari Baru');
  });

  it('ganti nomor HP meminta OTP PHONE dengan password saat ini, lalu verifikasi mengirim kode sebagai string', async () => {
    userAPI.requestProfileOtp.mockResolvedValue({ data: { message: 'ok' } });
    userAPI.verifyProfileOtp.mockResolvedValue({ data: fresh });
    render(<EditProfile />);
    await screen.findByLabelText('Email');
    change('Nomor Telepon', '081111111111');
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Perubahan' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Password saat ini diperlukan');
    expect(userAPI.requestProfileOtp).not.toHaveBeenCalled();

    change('Password saat ini', 'rahasia123');
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Perubahan' }));
    await waitFor(() =>
      expect(userAPI.requestProfileOtp).toHaveBeenCalledWith({
        changeType: 'PHONE',
        currentPassword: 'rahasia123',
        newPhoneNumber: '081111111111',
      }),
    );
    expect(userAPI.updateProfile).not.toHaveBeenCalled();

    fireEvent.change(await screen.findByLabelText('Kode Verifikasi'), { target: { value: '012345' } });
    fireEvent.click(screen.getByRole('button', { name: 'Verifikasi' }));
    await waitFor(() =>
      expect(userAPI.verifyProfileOtp).toHaveBeenCalledWith({ changeType: 'PHONE', verificationCode: '012345' }),
    );
  });

  it('ganti password mengirim updateData pada verifikasi', async () => {
    userAPI.requestProfileOtp.mockResolvedValue({ data: {} });
    userAPI.verifyProfileOtp.mockResolvedValue({ data: fresh });
    render(<EditProfile />);
    await screen.findByLabelText('Email');
    change('Password saat ini', 'lama12345');
    change('Password baru', 'baru12345');
    change('Konfirmasi password baru', 'baru12345');
    fireEvent.click(screen.getByRole('button', { name: 'Simpan Perubahan' }));
    await waitFor(() =>
      expect(userAPI.requestProfileOtp).toHaveBeenCalledWith({ changeType: 'PASSWORD', currentPassword: 'lama12345' }),
    );
    fireEvent.change(await screen.findByLabelText('Kode Verifikasi'), { target: { value: '123456' } });
    fireEvent.click(screen.getByRole('button', { name: 'Verifikasi' }));
    await waitFor(() =>
      expect(userAPI.verifyProfileOtp).toHaveBeenCalledWith({
        changeType: 'PASSWORD',
        verificationCode: '123456',
        updateData: { newPassword: 'baru12345', confirmPassword: 'baru12345' },
      }),
    );
  });
});
