import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import ConversationList from '../components/chat/ConversationList';
import ChatArea from '../components/chat/ChatArea';
import ReportChat from '../components/ReportChat';
import useChatStore from '../stores/chatStore';
import useAuthStore from '../stores/authStore';
import { notify } from '../lib/notify';

const NO_MESSAGES = [];

/** Halaman chat: daftar percakapan ↔ percakapan (di mobile satu panel sekaligus). `?toko=<id>` membuka chat dengan penjual toko. */
export default function ChatPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const tokoParam = searchParams.get('toko');
  const [notice, setNotice] = useState(null);
  const [reportOpen, setReportOpen] = useState(false);

  const userId = useAuthStore((s) => s.user?.userId);
  const conversations = useChatStore((s) => s.conversations);
  const current = useChatStore((s) => s.currentConversation);
  const loading = useChatStore((s) => s.loading);
  const historyLoading = useChatStore((s) => s.historyLoading);
  const error = useChatStore((s) => s.error);
  const currentMessages = useChatStore((s) => (s.currentConversation ? s.messages[s.currentConversation.id] : null)) ?? NO_MESSAGES;
  const currentId = current?.id;

  // Polling hanya selama halaman terbuka (dan tab terlihat — diatur store).
  useEffect(() => {
    if (!userId) return undefined;
    const { startPolling, stopPolling, setCurrentConversation } = useChatStore.getState();
    startPolling();
    return () => {
      stopPolling();
      setCurrentConversation(null);
    };
  }, [userId]);

  // Buka percakapan dengan seller dari `?toko=<id>`.
  useEffect(() => {
    if (!userId || !tokoParam) return undefined;
    const tokoId = Number(tokoParam);
    let cancelled = false;
    const clearParam = () => setSearchParams({}, { replace: true });
    if (!Number.isInteger(tokoId) || tokoId <= 0) {
      setNotice({ title: 'Toko tidak ditemukan', description: 'Tautan chat toko tidak valid.' });
      clearParam();
      return undefined;
    }
    useChatStore.getState().openTokoConversation(tokoId).then((result) => {
      if (cancelled) return;
      if (result.status === 'self') {
        setNotice({
          title: 'Ini toko Anda sendiri',
          description: 'Anda tidak bisa mengobrol dengan toko Anda sendiri. Pesan dari pembeli muncul di daftar percakapan.',
        });
      } else if (result.status === 'error') {
        setNotice({ title: 'Chat belum bisa dibuka', description: result.message });
        notify.error(result.message, { id: 'chat-open' });
      } else {
        setNotice(null);
      }
      clearParam();
    });
    return () => {
      cancelled = true;
    };
  }, [userId, tokoParam, setSearchParams]);

  // Riwayat dimuat setiap kali percakapan aktif berganti (selanjutnya oleh polling).
  useEffect(() => {
    if (currentId) useChatStore.getState().fetchHistory(currentId);
  }, [currentId]);

  const handleSelect = useCallback((chat) => {
    setNotice(null);
    useChatStore.getState().setCurrentConversation(chat);
  }, []);

  const handleBack = useCallback(() => {
    setNotice(null);
    useChatStore.getState().setCurrentConversation(null);
  }, []);

  const handleSend = useCallback(async ({ text, attachment }) => {
    const partnerId = useChatStore.getState().currentConversation?.id;
    try {
      await useChatStore.getState().sendMessage(partnerId, {
        text,
        orderId: attachment?.type === 'order' ? attachment.id : null,
        productId: attachment?.type === 'product' ? attachment.id : null,
      });
    } catch (err) {
      notify.error(err.message, { id: 'chat-send' });
      throw err;
    }
  }, []);

  const showArea = Boolean(current) || Boolean(notice);

  return (
    <div className="flex h-[calc(100dvh-var(--navbar-h,4rem))] justify-center bg-gray-100 p-0 md:p-4">
      <div className="flex h-full w-full max-w-6xl overflow-hidden bg-white shadow-xl md:rounded-3xl">
        <ConversationList
          conversations={conversations}
          loading={loading}
          error={error}
          selectedId={currentId}
          onSelect={handleSelect}
          onRetry={() => useChatStore.getState().fetchConversations()}
          className={showArea ? 'hidden md:flex' : 'flex'}
        />
        <ChatArea
          conversation={current}
          messages={currentMessages}
          loading={historyLoading}
          notice={notice}
          onBack={handleBack}
          onSend={handleSend}
          onReport={() => setReportOpen(true)}
          className={showArea ? 'flex' : 'hidden md:flex'}
        />
      </div>
      <ReportChat isOpen={reportOpen} onClose={() => setReportOpen(false)} reportedUserId={currentId} />
    </div>
  );
}
