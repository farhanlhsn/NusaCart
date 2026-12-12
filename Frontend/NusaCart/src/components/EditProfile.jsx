import { useCallback, useEffect, useRef, useState } from 'react';
import useAuthStore from '../stores/authStore';
import { getErrorMessage, getFieldErrors, userAPI } from '../services/api';
import { notify } from '../lib/notify';
import Modal from './ui/Modal';
import Button from './ui/Button';
import ImageUpload from './ImageUpload';

const OTP_COOLDOWN_SECONDS = 60;
const INPUT_CLASS = 'w-full rounded-2xl bg-white px-4 py-3 text-black focus:outline-none focus:ring-2 focus:ring-white/60 disabled:opacity-70';
const LABEL_CLASS = 'mb-2 block text-sm text-white';

const OTP_TARGET = {
  PHONE: 'ke nomor WhatsApp baru Anda',
  EMAIL: 'ke nomor WhatsApp yang terdaftar di akun Anda',
  PASSWORD: 'ke nomor WhatsApp yang terdaftar di akun Anda',
};

const emptyPasswords = { currentPassword: '', newPassword: '', confirmPassword: '' };
const pick = (user) => ({ name: user?.name || '', email: user?.email || '', phoneNumber: user?.phoneNumber || '' });

/**
 * Edit profil. Nilai awal (dan nilai tombol Batal) selalu dari profil segar `GET /api/user/profile`, bukan dari
 * data persist yang tidak memuat email/nomor HP. Hanya nama yang langsung tersimpan; email, nomor HP, dan password
 * diubah lewat kode OTP WhatsApp (`changeType` PHONE | EMAIL | PASSWORD).
 */
const EditProfile = () => {
  const refreshProfile = useAuthStore((state) => state.refreshProfile);
  const updateUser = useAuthStore((state) => state.updateUser);
  const profilePicture = useAuthStore((state) => state.user?.profilePicture);

  const [status, setStatus] = useState('loading'); // loading | ready | failed
  const [loadError, setLoadError] = useState('');
  const [initial, setInitial] = useState(pick(null));
  const [formData, setFormData] = useState({ ...pick(null), ...emptyPasswords });
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [isLoading, setIsLoading] = useState(false);

  // Modal OTP
  const [otp, setOtp] = useState(null); // { changeType, newPhoneNumber?, newEmail?, updateData? } selagi modal terbuka
  const [otpCode, setOtpCode] = useState('');
  const [otpError, setOtpError] = useState('');
  const [otpBusy, setOtpBusy] = useState(false);
  const [otpCountdown, setOtpCountdown] = useState(0);
  const otpInputRef = useRef(null);

  const loadFresh = useCallback(async () => {
    setStatus('loading');
    setLoadError('');
    try {
      await refreshProfile();
      const fresh = pick(useAuthStore.getState().user);
      setInitial(fresh);
      setFormData({ ...fresh, ...emptyPasswords });
      setStatus('ready');
    } catch (err) {
      setLoadError(getErrorMessage(err, 'Gagal memuat profil.'));
      setStatus('failed');
    }
  }, [refreshProfile]);

  useEffect(() => {
    loadFresh();
  }, [loadFresh]);

  useEffect(() => {
    if (otpCountdown <= 0) return undefined;
    const timer = setTimeout(() => setOtpCountdown((value) => value - 1), 1000);
    return () => clearTimeout(timer);
  }, [otpCountdown]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    setError('');
    setFieldErrors((prev) => ({ ...prev, [name]: undefined }));
  };

  const handleReset = () => {
    setFormData({ ...initial, ...emptyPasswords });
    setError('');
    setFieldErrors({});
  };

  const handleImageUpdate = (newImageUrl) => {
    updateUser({ profilePicture: newImageUrl });
    notify.success('Foto profil berhasil diperbarui.');
  };

  const requestOtp = async (request) => {
    const body = { changeType: request.changeType, currentPassword: request.currentPassword };
    if (request.newPhoneNumber) body.newPhoneNumber = request.newPhoneNumber;
    if (request.newEmail) body.newEmail = request.newEmail;
    await userAPI.requestProfileOtp(body);
    setOtpCountdown(OTP_COOLDOWN_SECONDS);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});

    const name = formData.name.trim();
    const email = formData.email.trim();
    const phoneNumber = formData.phoneNumber.trim();
    const nameChanged = name !== initial.name;
    const sensitive = [];
    if (phoneNumber !== initial.phoneNumber) sensitive.push('PHONE');
    if (email !== initial.email) sensitive.push('EMAIL');
    if (formData.newPassword) sensitive.push('PASSWORD');

    if (!nameChanged && sensitive.length === 0) {
      notify.info('Tidak ada perubahan untuk disimpan.');
      return;
    }
    if (sensitive.length > 1) {
      setError('Ubah satu data sensitif (email, nomor telepon, atau password) dalam satu waktu.');
      return;
    }
    const [changeType] = sensitive;
    if (changeType === 'PASSWORD' && formData.newPassword !== formData.confirmPassword) {
      setError('Password baru dan konfirmasi password tidak cocok.');
      return;
    }
    if (changeType && !formData.currentPassword) {
      setError('Password saat ini diperlukan untuk mengubah email, nomor telepon, atau password.');
      return;
    }

    setIsLoading(true);
    try {
      if (nameChanged) {
        await userAPI.updateProfile({ name });
        updateUser({ name });
        setInitial((prev) => ({ ...prev, name }));
        notify.success('Nama berhasil diperbarui.');
      }
      if (changeType) {
        const request = {
          changeType,
          currentPassword: formData.currentPassword,
          ...(changeType === 'PHONE' && { newPhoneNumber: phoneNumber }),
          ...(changeType === 'EMAIL' && { newEmail: email }),
        };
        await requestOtp(request);
        setOtp({
          ...request,
          ...(changeType === 'PASSWORD' && {
            updateData: { newPassword: formData.newPassword, confirmPassword: formData.confirmPassword },
          }),
        });
        setOtpCode('');
        setOtpError('');
      }
    } catch (err) {
      setFieldErrors(getFieldErrors(err));
      setError(getErrorMessage(err, 'Terjadi kesalahan saat memperbarui profil.'));
    } finally {
      setIsLoading(false);
    }
  };

  const closeOtp = () => {
    setOtp(null);
    setOtpCode('');
    setOtpError('');
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    if (!/^\d{6}$/.test(otpCode)) {
      setOtpError('Masukkan kode verifikasi 6 digit.');
      return;
    }
    setOtpBusy(true);
    setOtpError('');
    try {
      // Kode dikirim sebagai string agar angka 0 di depan tidak hilang.
      await userAPI.verifyProfileOtp({
        changeType: otp.changeType,
        verificationCode: otpCode,
        ...(otp.updateData && { updateData: otp.updateData }),
      });
      closeOtp();
      notify.success('Profil berhasil diperbarui.');
      // Backend menerbitkan cookie baru dan mencabut sesi lain; muat ulang profil sebagai nilai awal baru.
      await loadFresh();
    } catch (err) {
      setOtpError(getErrorMessage(err, 'Kode verifikasi tidak valid.'));
    } finally {
      setOtpBusy(false);
    }
  };

  const handleResendOtp = async () => {
    setOtpBusy(true);
    setOtpError('');
    try {
      await requestOtp(otp);
      notify.success('Kode verifikasi baru telah dikirim.');
    } catch (err) {
      setOtpError(getErrorMessage(err, 'Gagal mengirim ulang kode verifikasi.'));
    } finally {
      setOtpBusy(false);
    }
  };

  if (status === 'loading') {
    return (
      <div className="mx-auto max-w-3xl rounded-3xl bg-brand-600 p-6 text-center text-white shadow-xl" role="status">
        Memuat profil...
      </div>
    );
  }
  if (status === 'failed') {
    return (
      <div className="mx-auto max-w-3xl rounded-3xl bg-brand-600 p-6 text-center text-white shadow-xl">
        <p role="alert" className="mb-4">{loadError}</p>
        <button type="button" onClick={loadFresh} className="rounded-2xl bg-[#3E3E3E] px-6 py-3 font-bold">Coba Lagi</button>
      </div>
    );
  }

  const fieldError = (name) =>
    fieldErrors[name] ? <p className="mt-1 text-sm text-yellow-100">{fieldErrors[name]}</p> : null;

  return (
    <div className="mx-auto max-w-3xl rounded-3xl bg-brand-500 p-4 shadow-xl sm:p-6">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-2xl font-bold text-white">Edit Profil</h2>
        <ImageUpload
          currentImageUrl={profilePicture}
          onImageUpdate={handleImageUpdate}
          imageType="profile"
          size="medium"
          label="Ganti Foto Profil"
          labelClassName="text-white"
          className="flex-row-reverse gap-2"
        />
      </div>

      {error && (
        <div className="mb-4 w-full rounded border border-brand-400 bg-brand-100 px-4 py-3 text-brand-700" role="alert">{error}</div>
      )}

      <form onSubmit={handleSubmit}>
        <div className="mb-4">
          <label htmlFor="profile-name" className={LABEL_CLASS}>Nama</label>
          <input id="profile-name" type="text" name="name" value={formData.name} onChange={handleChange}
            className={INPUT_CLASS} required disabled={isLoading} />
          {fieldError('name')}
        </div>
        <div className="mb-4">
          <label htmlFor="profile-email" className={LABEL_CLASS}>Email</label>
          <input id="profile-email" type="email" name="email" autoComplete="email" value={formData.email} onChange={handleChange}
            className={INPUT_CLASS} required disabled={isLoading} />
          {fieldError('newEmail')}
        </div>
        <div className="mb-4">
          <label htmlFor="profile-phone" className={LABEL_CLASS}>Nomor Telepon</label>
          <input id="profile-phone" type="tel" name="phoneNumber" autoComplete="tel" value={formData.phoneNumber} onChange={handleChange}
            className={INPUT_CLASS} placeholder="08123456789" disabled={isLoading} />
          {fieldError('newPhoneNumber')}
          <p className="mt-1 text-xs text-white/80">Mengubah email, nomor telepon, atau password memerlukan password saat ini dan kode verifikasi WhatsApp.</p>
        </div>

        <fieldset className="mb-4">
          <legend className={LABEL_CLASS}>Ubah Password</legend>
          <label htmlFor="profile-current-password" className="sr-only">Password saat ini</label>
          <input id="profile-current-password" type="password" name="currentPassword" autoComplete="current-password"
            value={formData.currentPassword} onChange={handleChange} className={`${INPUT_CLASS} mb-3`}
            placeholder="Password saat ini" disabled={isLoading} />
          {fieldError('currentPassword')}
          <label htmlFor="profile-new-password" className="sr-only">Password baru</label>
          <input id="profile-new-password" type="password" name="newPassword" autoComplete="new-password"
            value={formData.newPassword} onChange={handleChange} className={`${INPUT_CLASS} mb-3`}
            placeholder="Password baru (kosongkan bila tidak diubah)" disabled={isLoading} />
          <label htmlFor="profile-confirm-password" className="sr-only">Konfirmasi password baru</label>
          <input id="profile-confirm-password" type="password" name="confirmPassword" autoComplete="new-password"
            value={formData.confirmPassword} onChange={handleChange} className={INPUT_CLASS}
            placeholder="Konfirmasi password baru" disabled={isLoading} />
        </fieldset>

        <div className="mt-6 flex justify-end gap-4">
          <button type="button" onClick={handleReset} className="rounded-2xl px-6 py-3 font-bold text-white" disabled={isLoading}>
            Batal
          </button>
          <button type="submit" className="rounded-2xl bg-[#3E3E3E] px-6 py-3 font-bold text-white disabled:opacity-50" disabled={isLoading}>
            {isLoading ? 'Menyimpan...' : 'Simpan Perubahan'}
          </button>
        </div>
      </form>

      <Modal
        open={Boolean(otp)}
        onClose={closeOtp}
        title="Verifikasi Perubahan"
        size="sm"
        initialFocusRef={otpInputRef}
        footer={
          <>
            <Button variant="secondary" onClick={closeOtp} disabled={otpBusy}>Batal</Button>
            <Button type="submit" form="profile-otp-form" loading={otpBusy}>Verifikasi</Button>
          </>
        }
      >
        {otp && (
          <form id="profile-otp-form" onSubmit={handleVerifyOtp}>
            <p className="mb-4 text-sm text-gray-600">Kode verifikasi 6 digit telah dikirim {OTP_TARGET[otp.changeType]}.</p>
            {otpError && <p role="alert" className="mb-3 rounded bg-brand-50 px-3 py-2 text-sm text-brand-700">{otpError}</p>}
            <label htmlFor="profile-otp-code" className="mb-2 block text-sm text-gray-700">Kode Verifikasi</label>
            <input
              id="profile-otp-code"
              ref={otpInputRef}
              type="text"
              inputMode="numeric"
              autoComplete="one-time-code"
              maxLength={6}
              value={otpCode}
              onChange={(e) => setOtpCode(e.target.value.replace(/\D/g, ''))}
              className="w-full rounded-lg border border-gray-300 px-4 py-3 text-center tracking-widest focus:border-brand-600 focus:outline-none"
              placeholder="123456"
              disabled={otpBusy}
            />
            <button
              type="button"
              onClick={handleResendOtp}
              disabled={otpBusy || otpCountdown > 0}
              className="mt-3 text-sm font-medium text-brand-600 hover:text-brand-700 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {otpCountdown > 0 ? `Kirim ulang dalam ${otpCountdown} detik` : 'Kirim ulang kode'}
            </button>
          </form>
        )}
      </Modal>
    </div>
  );
};

export default EditProfile;
