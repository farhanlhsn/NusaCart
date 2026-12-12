import { useRef, useState } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen } from '@testing-library/react';
import Modal from './Modal';

describe('Modal', () => {
  it('berperan sebagai dialog modal dengan judul sebagai nama aksesibel', () => {
    render(
      <Modal open onClose={() => {}} title="Ubah Alamat">
        <p>Isi</p>
      </Modal>,
    );
    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog).toHaveAccessibleName('Ubah Alamat');
  });

  it('Escape memanggil onClose', () => {
    const onClose = vi.fn();
    render(<Modal open onClose={onClose} title="Judul">Isi</Modal>);
    fireEvent.keyDown(document, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('klik backdrop menutup, klik di dalam panel tidak', () => {
    const onClose = vi.fn();
    render(<Modal open onClose={onClose} title="Judul"><button type="button">Di dalam</button></Modal>);
    fireEvent.mouseDown(screen.getByText('Di dalam'));
    expect(onClose).not.toHaveBeenCalled();
    fireEvent.mouseDown(document.querySelector('[data-modal-backdrop]'));
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('tidak merender apa pun saat tertutup', () => {
    render(<Modal open={false} onClose={() => {}} title="Judul">Isi</Modal>);
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('memfokuskan initialFocusRef, menjebak Tab, dan mengembalikan fokus saat ditutup', () => {
    function Harness() {
      const [open, setOpen] = useState(false);
      const inputRef = useRef(null);
      return (
        <>
          <button type="button" onClick={() => setOpen(true)}>Buka</button>
          <Modal open={open} onClose={() => setOpen(false)} title="Form" initialFocusRef={inputRef}>
            <input ref={inputRef} aria-label="Nama" />
            <button type="button">Simpan</button>
          </Modal>
        </>
      );
    }
    render(<Harness />);
    const opener = screen.getByText('Buka');
    opener.focus();
    fireEvent.click(opener);

    expect(screen.getByLabelText('Nama')).toHaveFocus();

    // Tab dari elemen terakhir kembali ke elemen pertama di dalam dialog
    const focusables = screen.getByRole('dialog').querySelectorAll('button, input');
    const last = focusables[focusables.length - 1];
    last.focus();
    fireEvent.keyDown(last, { key: 'Tab' });
    expect(focusables[0]).toHaveFocus();

    // Shift+Tab dari elemen pertama ke elemen terakhir
    fireEvent.keyDown(focusables[0], { key: 'Tab', shiftKey: true });
    expect(last).toHaveFocus();

    fireEvent.keyDown(document, { key: 'Escape' });
    expect(screen.queryByRole('dialog')).toBeNull();
    expect(opener).toHaveFocus();
  });
});
