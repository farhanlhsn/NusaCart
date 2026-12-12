import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor } from '@testing-library/react';

vi.mock('../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, imageAPI: { uploadProfile: vi.fn(), uploadStore: vi.fn(), uploadProduct: vi.fn() } };
});

import { imageAPI } from '../services/api';
import ImageUpload from './ImageUpload';

const fileInput = (container) => container.querySelector('input[type="file"]');

beforeEach(() => {
  vi.clearAllMocks();
});

describe('ImageUpload', () => {
  it('pemicu unggah berupa tombol yang bisa difokus dan berlabel', () => {
    render(<ImageUpload imageType="store" label="Ganti foto toko" currentImageUrl="/uploads/stores/a.jpg" />);
    const trigger = screen.getByRole('button', { name: 'Ganti foto toko' });
    trigger.focus();
    expect(trigger).toHaveFocus();
  });

  it('hanya mengirim file baru (tanpa oldImageUrl) lalu meneruskan URL ke induk', async () => {
    imageAPI.uploadStore.mockResolvedValue({ data: { status: 'success', imageUrl: '/uploads/stores/baru.jpg' } });
    const onImageUpdate = vi.fn();
    const { container } = render(
      <ImageUpload imageType="store" currentImageUrl="/uploads/stores/lama.jpg" onImageUpdate={onImageUpdate} />,
    );
    const file = new File(['x'], 'toko.png', { type: 'image/png' });
    fireEvent.change(fileInput(container), { target: { files: [file] } });

    await waitFor(() => expect(onImageUpdate).toHaveBeenCalledWith('/uploads/stores/baru.jpg', expect.anything()));
    expect(imageAPI.uploadStore).toHaveBeenCalledTimes(1);
    expect(imageAPI.uploadStore.mock.calls[0]).toEqual([file]);
    expect(screen.getByRole('status')).toHaveTextContent('Foto berhasil diunggah.');
  });

  it('file lebih dari 5MB ditolak dengan pesan yang terbaca', () => {
    const { container } = render(<ImageUpload imageType="profile" />);
    const big = new File(['x'], 'besar.jpg', { type: 'image/jpeg' });
    Object.defineProperty(big, 'size', { value: 6 * 1024 * 1024 });
    fireEvent.change(fileInput(container), { target: { files: [big] } });

    expect(screen.getByRole('alert')).toHaveTextContent('Ukuran file maksimal 5MB.');
    expect(screen.getByRole('alert')).toHaveClass('bg-white/90', 'text-brand-700');
    expect(imageAPI.uploadProfile).not.toHaveBeenCalled();
  });
});
