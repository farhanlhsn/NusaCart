import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Flag, MoreVertical, Store } from 'lucide-react';
import Avatar from './Avatar';

/** Kepala percakapan: tombol kembali (mobile), identitas lawan bicara, dan menu Lihat Toko / Laporkan. */
export default function ChatHeader({ conversation, onBack, onReport }) {
  const [open, setOpen] = useState(false);
  const ref = useRef(null);

  useEffect(() => {
    if (!open) return undefined;
    const close = (e) => {
      if (ref.current && !ref.current.contains(e.target)) setOpen(false);
    };
    const onKey = (e) => e.key === 'Escape' && setOpen(false);
    document.addEventListener('mousedown', close);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', close);
      document.removeEventListener('keydown', onKey);
    };
  }, [open]);

  return (
    <header className="flex items-center justify-between gap-2 border-b border-gray-200 bg-white p-3 shadow-sm">
      <div className="flex min-w-0 items-center gap-3">
        <button
          type="button"
          onClick={onBack}
          aria-label="Kembali ke daftar percakapan"
          className="rounded-xl p-2 text-gray-600 hover:bg-gray-100 md:hidden"
        >
          <ArrowLeft className="h-5 w-5" />
        </button>
        <Avatar src={conversation.avatar} name={conversation.name} className="h-10 w-10" />
        <div className="min-w-0">
          <h2 className="flex items-center gap-2 font-semibold text-gray-900">
            <span className="truncate">{conversation.name}</span>
            {conversation.tokoId && (
              <span className="rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-700">Toko</span>
            )}
          </h2>
        </div>
      </div>

      <div className="relative" ref={ref}>
        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          aria-label="Menu percakapan"
          aria-haspopup="menu"
          aria-expanded={open}
          className="rounded-xl p-2 text-gray-600 hover:bg-gray-100"
        >
          <MoreVertical className="h-5 w-5" />
        </button>
        {open && (
          <div role="menu" className="absolute right-0 top-11 z-40 w-52 rounded-xl border border-gray-200 bg-white py-2 shadow-lg">
            {conversation.tokoId && (
              <Link
                role="menuitem"
                to={`/toko/${conversation.tokoId}`}
                className="flex items-center gap-3 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50"
              >
                <Store className="h-4 w-4 text-gray-500" aria-hidden="true" /> Lihat Toko
              </Link>
            )}
            <button
              type="button"
              role="menuitem"
              onClick={() => {
                setOpen(false);
                onReport();
              }}
              className="flex w-full items-center gap-3 px-4 py-2 text-left text-sm text-brand-600 hover:bg-brand-50"
            >
              <Flag className="h-4 w-4" aria-hidden="true" /> Laporkan Pengguna
            </button>
          </div>
        )}
      </div>
    </header>
  );
}
