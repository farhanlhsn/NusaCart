import { useMemo, useState } from 'react';
import { MessageSquare, Search } from 'lucide-react';
import ChatItem from '../ChatItem';
import EmptyState from '../ui/EmptyState';
import ErrorState from '../ui/ErrorState';
import { Spinner } from '../ui/Spinner';

/** Daftar percakapan dengan pencarian. `className` mengatur visibilitas (mobile: daftar ↔ percakapan). */
export default function ConversationList({ conversations, loading, error, selectedId, onSelect, onRetry, className = '' }) {
  const [query, setQuery] = useState('');
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return conversations;
    return conversations.filter((c) => `${c.name} ${c.partnerName ?? ''}`.toLowerCase().includes(q));
  }, [conversations, query]);

  return (
    <section aria-label="Daftar percakapan" className={`w-full flex-col border-r border-gray-200 bg-white md:w-80 md:shrink-0 ${className}`}>
      <div className="border-b border-gray-200 bg-gradient-to-r from-brand-50 to-pink-50 p-4">
        <h1 className="mb-3 text-2xl font-bold text-gray-900">Pesan</h1>
        <div className="relative">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-gray-400" aria-hidden="true" />
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Cari percakapan..."
            aria-label="Cari percakapan"
            className="w-full rounded-xl border border-gray-200 bg-white py-2 pl-9 pr-3 focus:outline-none focus:ring-2 focus:ring-brand-600"
          />
        </div>
      </div>
      <div className="flex-1 space-y-1 overflow-y-auto p-2">
        {loading && conversations.length === 0 ? (
          <div className="flex justify-center p-8 text-brand-600"><Spinner className="h-8 w-8" label="Memuat percakapan" /></div>
        ) : error && conversations.length === 0 ? (
          <ErrorState message={error} onRetry={onRetry} />
        ) : conversations.length === 0 ? (
          <EmptyState
            icon={<MessageSquare className="h-12 w-12" />}
            title="Belum ada percakapan"
            description="Mulai chat dari halaman toko atau produk untuk bertanya langsung kepada penjual."
          />
        ) : filtered.length === 0 ? (
          <p className="p-6 text-center text-sm text-gray-500">Tidak ada percakapan yang cocok.</p>
        ) : (
          filtered.map((chat) => <ChatItem key={chat.id} chat={chat} isSelected={selectedId === chat.id} onSelect={onSelect} />)
        )}
      </div>
    </section>
  );
}
