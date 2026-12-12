import { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';

const SIZES = { sm: 'max-w-sm', md: 'max-w-lg', lg: 'max-w-3xl' };

const FOCUSABLE = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled]):not([type="hidden"])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(',');

// Modal yang sedang terbuka; yang terakhir paling atas (mis. dialog konfirmasi di atas form).
const openStack = [];

const focusablesIn = (element) => Array.from(element.querySelectorAll(FOCUSABLE));

function trapTab(event, panel) {
  const items = focusablesIn(panel);
  if (items.length === 0) {
    event.preventDefault();
    panel.focus();
    return;
  }
  const first = items[0];
  const last = items[items.length - 1];
  const active = document.activeElement;
  if (event.shiftKey && (active === first || !panel.contains(active))) {
    event.preventDefault();
    last.focus();
  } else if (!event.shiftKey && (active === last || !panel.contains(active))) {
    event.preventDefault();
    first.focus();
  }
}

function ModalPanel({ onClose, title, size, initialFocusRef, footer, children }) {
  const titleId = useId();
  const panelRef = useRef(null);
  const onCloseRef = useRef(onClose);

  useEffect(() => {
    onCloseRef.current = onClose;
  });

  useEffect(() => {
    const panel = panelRef.current;
    const previouslyFocused = document.activeElement;
    const previousOverflow = document.body.style.overflow;
    openStack.push(panel);
    document.body.style.overflow = 'hidden';

    const initial =
      initialFocusRef?.current ?? focusablesIn(panel).find((el) => !el.hasAttribute('data-modal-close')) ?? panel;
    initial.focus();

    function onKeyDown(event) {
      if (openStack[openStack.length - 1] !== panel) return;
      if (event.key === 'Escape') {
        event.preventDefault();
        onCloseRef.current?.();
      } else if (event.key === 'Tab') {
        trapTab(event, panel);
      }
    }
    document.addEventListener('keydown', onKeyDown);

    return () => {
      document.removeEventListener('keydown', onKeyDown);
      openStack.splice(openStack.indexOf(panel), 1);
      document.body.style.overflow = previousOverflow;
      if (previouslyFocused instanceof HTMLElement && document.contains(previouslyFocused)) {
        previouslyFocused.focus();
      }
    };
  }, [initialFocusRef]);

  return (
    <div
      data-modal-backdrop
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4"
      onMouseDown={(event) => {
        if (event.target === event.currentTarget) onClose?.();
      }}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        className={`flex max-h-[90dvh] w-full ${SIZES[size] ?? SIZES.md} flex-col rounded-xl bg-white shadow-xl focus:outline-none`}
      >
        <div className="flex items-start justify-between gap-4 border-b border-gray-200 px-5 py-4">
          <h2 id={titleId} className="text-lg font-semibold text-gray-900">{title}</h2>
          <button
            type="button"
            data-modal-close
            onClick={() => onClose?.()}
            aria-label="Tutup"
            className="-m-1 rounded-md p-1 text-gray-500 hover:bg-gray-100 hover:text-gray-700"
          >
            <svg className="h-5 w-5" viewBox="0 0 20 20" fill="currentColor" aria-hidden="true">
              <path d="M6.28 5.22a.75.75 0 00-1.06 1.06L8.94 10l-3.72 3.72a.75.75 0 101.06 1.06L10 11.06l3.72 3.72a.75.75 0 101.06-1.06L11.06 10l3.72-3.72a.75.75 0 00-1.06-1.06L10 8.94 6.28 5.22z" />
            </svg>
          </button>
        </div>
        <div className="overflow-y-auto px-5 py-4">{children}</div>
        {footer && <div className="flex flex-wrap justify-end gap-2 border-t border-gray-200 px-5 py-3">{footer}</div>}
      </div>
    </div>
  );
}

/**
 * Dialog modal yang aksesibel: role="dialog", aria-modal, judul sebagai label, tutup dengan Escape atau klik
 * backdrop, fokus terjebak di dalam dan dikembalikan ke elemen pemicu saat ditutup.
 * size: "sm" | "md" | "lg". `footer` opsional untuk tombol aksi.
 */
export default function Modal({ open, onClose, title, size = 'md', initialFocusRef, footer, children }) {
  if (!open) return null;
  return createPortal(
    <ModalPanel onClose={onClose} title={title} size={size} initialFocusRef={initialFocusRef} footer={footer}>
      {children}
    </ModalPanel>,
    document.body,
  );
}
