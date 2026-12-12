import { describe, expect, it } from 'vitest';
import { buildContact } from './config';

describe('buildContact (VITE_CONTACT_*)', () => {
  it('membaca kontak dari env; WhatsApp hanya digit, tampilan telepon jatuh ke nomor WhatsApp', () => {
    const contact = buildContact({
      VITE_CONTACT_EMAIL: ' halo@toko.test ',
      VITE_CONTACT_WHATSAPP: '+62 812-0000-1111',
      VITE_CONTACT_ADDRESS: 'Bandung',
    });
    expect(contact).toEqual({
      email: 'halo@toko.test',
      whatsapp: '6281200001111',
      phoneDisplay: '+6281200001111',
      address: 'Bandung',
      configured: true,
    });
  });

  it('tanpa env: semua saluran kosong dan configured=false', () => {
    expect(buildContact({})).toEqual({ email: '', whatsapp: '', phoneDisplay: '', address: '', configured: false });
  });

  it('tampilan telepon dari VITE_CONTACT_PHONE_DISPLAY bila diisi', () => {
    expect(buildContact({ VITE_CONTACT_WHATSAPP: '6281200001111', VITE_CONTACT_PHONE_DISPLAY: '+62 812 0000 1111' }).phoneDisplay)
      .toBe('+62 812 0000 1111');
  });
});
