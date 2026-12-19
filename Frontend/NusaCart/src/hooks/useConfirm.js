import { createContext, useContext } from 'react';

export const ConfirmContext = createContext(null);

/**
 * Dialog konfirmasi berbasis promise:
 * `const confirm = useConfirm(); if (await confirm({ title, message, danger: true })) { ... }`.
 * Opsi: title, message, confirmText ("Ya"), cancelText ("Batal"), danger.
 */
export function useConfirm() {
  const confirm = useContext(ConfirmContext);
  if (!confirm) throw new Error('useConfirm harus dipakai di dalam <ConfirmProvider>.');
  return confirm;
}

export default useConfirm;
