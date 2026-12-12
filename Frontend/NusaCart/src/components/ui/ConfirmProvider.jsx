import { useCallback, useEffect, useRef, useState } from 'react';
import { ConfirmContext } from '../../hooks/useConfirm';
import ConfirmDialog from './ConfirmDialog';

/** Menyediakan `useConfirm()` untuk seluruh aplikasi; satu dialog konfirmasi aktif pada satu waktu. */
export default function ConfirmProvider({ children }) {
  const [options, setOptions] = useState(null);
  const resolveRef = useRef(null);

  const settle = useCallback((value) => {
    resolveRef.current?.(value);
    resolveRef.current = null;
    setOptions(null);
  }, []);

  const confirm = useCallback(
    (nextOptions = {}) =>
      new Promise((resolve) => {
        // Konfirmasi baru menggantikan yang belum dijawab; yang lama dianggap batal.
        resolveRef.current?.(false);
        resolveRef.current = resolve;
        setOptions(nextOptions);
      }),
    [],
  );

  useEffect(() => () => resolveRef.current?.(false), []);

  return (
    <ConfirmContext.Provider value={confirm}>
      {children}
      <ConfirmDialog
        open={options !== null}
        {...options}
        onConfirm={() => settle(true)}
        onCancel={() => settle(false)}
      />
    </ConfirmContext.Provider>
  );
}
