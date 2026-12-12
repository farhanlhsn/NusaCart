import { useEffect, useRef } from 'react';
import { MessageSquare } from 'lucide-react';
import ChatHeader from './ChatHeader';
import MessageBubble from './MessageBubble';
import ChatInput from '../ChatInput';
import EmptyState from '../ui/EmptyState';
import { Spinner } from '../ui/Spinner';

/** Panel percakapan. `notice` ({title, description}) menggantikan percakapan, mis. saat membuka toko sendiri. */
export default function ChatArea({ conversation, messages, loading, notice, onBack, onSend, onReport, className = '' }) {
  const scrollRef = useRef(null);
  const lastId = messages.at(-1)?.id;

  useEffect(() => {
    const el = scrollRef.current;
    if (el) el.scrollTop = el.scrollHeight;
  }, [conversation?.id, lastId]);

  if (!conversation) {
    return (
      <section className={`min-w-0 flex-1 flex-col bg-gray-50 ${className}`}>
        <EmptyState
          className="my-auto"
          icon={<MessageSquare className="h-14 w-14" />}
          title={notice?.title ?? 'Pilih percakapan untuk memulai'}
          description={notice?.description ?? 'Pilih percakapan dari daftar untuk mulai mengobrol.'}
          action={
            notice && (
              <button type="button" onClick={onBack} className="rounded-lg border border-gray-300 px-4 py-2 text-sm md:hidden">
                Kembali ke daftar
              </button>
            )
          }
        />
      </section>
    );
  }

  return (
    <section aria-label={`Percakapan dengan ${conversation.name}`} className={`min-w-0 flex-1 flex-col bg-gray-50 ${className}`}>
      <ChatHeader conversation={conversation} onBack={onBack} onReport={onReport} />
      <div ref={scrollRef} className="flex-1 space-y-3 overflow-y-auto p-4">
        {loading && messages.length === 0 ? (
          <div className="flex justify-center p-8 text-brand-600"><Spinner className="h-8 w-8" label="Memuat pesan" /></div>
        ) : messages.length === 0 ? (
          <p className="p-8 text-center text-sm text-gray-500">Belum ada pesan. Tulis pesan pertama Anda di bawah.</p>
        ) : (
          messages.map((msg) => <MessageBubble key={msg.id} message={msg} />)
        )}
      </div>
      <ChatInput key={conversation.id} onSendMessage={onSend} currentConversation={conversation} />
    </section>
  );
}
