import { memo } from 'react';
import Avatar from './chat/Avatar';
import { formatDate } from '../utils/format';

/** Satu baris percakapan di daftar. */
const ChatItem = memo(function ChatItem({ chat, isSelected, onSelect }) {
  const time = chat.lastMessageAt ? formatDate(chat.lastMessageAt, { withTime: true }) : '';
  return (
    <button
      type="button"
      onClick={() => onSelect(chat)}
      aria-current={isSelected ? 'true' : undefined}
      className={`flex w-full items-center gap-3 rounded-2xl p-3 text-left transition-colors hover:bg-gray-50 ${
        isSelected ? 'border border-brand-100 bg-brand-50' : 'border border-transparent'
      }`}
    >
      <Avatar src={chat.avatar} name={chat.name} className="h-12 w-12" />
      <span className="min-w-0 flex-1">
        <span className="flex items-center gap-2">
          <span className={`truncate font-semibold ${isSelected ? 'text-brand-600' : 'text-gray-900'}`}>{chat.name}</span>
          {chat.tokoId && (
            <span className="rounded-full bg-green-100 px-2 py-0.5 text-xs font-medium text-green-700">Toko</span>
          )}
        </span>
        <span className="block truncate text-sm text-gray-600">{chat.lastMessage || 'Belum ada pesan'}</span>
        {time && <span className="block text-xs text-gray-400">{time}</span>}
      </span>
    </button>
  );
});

export default ChatItem;
