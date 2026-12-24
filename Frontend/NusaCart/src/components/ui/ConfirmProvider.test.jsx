import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import ConfirmProvider from './ConfirmProvider';
import { useConfirm } from '../../hooks/useConfirm';

function Harness({ onResult }) {
  const confirm = useConfirm();
  const ask = async () => {
    onResult(await confirm({ title: 'Hapus produk?', message: 'Produk akan dinonaktifkan.', confirmText: 'Hapus', danger: true }));
  };
  return <button type="button" onClick={ask}>Tanya</button>;
}

describe('useConfirm', () => {
  it('resolve true saat tombol konfirmasi diklik dan false saat dibatalkan', async () => {
    const onResult = vi.fn();
    render(<ConfirmProvider><Harness onResult={onResult} /></ConfirmProvider>);

    fireEvent.click(screen.getByText('Tanya'));
    expect(screen.getByRole('dialog')).toHaveAccessibleName('Hapus produk?');
    expect(screen.getByText('Produk akan dinonaktifkan.')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Hapus' }));
    await vi.waitFor(() => expect(onResult).toHaveBeenLastCalledWith(true));
    expect(screen.queryByRole('dialog')).toBeNull();

    fireEvent.click(screen.getByText('Tanya'));
    fireEvent.click(screen.getByRole('button', { name: 'Batal' }));
    await vi.waitFor(() => expect(onResult).toHaveBeenLastCalledWith(false));

    fireEvent.click(screen.getByText('Tanya'));
    fireEvent.keyDown(document, { key: 'Escape' });
    await vi.waitFor(() => expect(onResult).toHaveBeenCalledTimes(3));
    expect(onResult).toHaveBeenLastCalledWith(false);
  });

  it('melempar error yang jelas bila dipakai tanpa ConfirmProvider', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {});
    expect(() => render(<Harness onResult={() => {}} />)).toThrow(/ConfirmProvider/);
  });
});
