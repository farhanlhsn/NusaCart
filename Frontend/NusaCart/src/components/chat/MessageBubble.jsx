import AttachmentCard from '../AttachmentCard';
import { formatDate } from '../../utils/format';

/** Waktu pesan; pesan lama hanya punya jam "HH:mm", tampilkan apa adanya. */
const messageTime = (msg) => (msg.createdAt ? formatDate(msg.createdAt, { withTime: true }) : msg.timestamp || '');

export default function MessageBubble({ message }) {
  const mine = message.senderType === 'user';
  const hasAttachment = message.orderId || message.productId;
  return (
    <div className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
      <div className={`flex max-w-[85%] flex-col sm:max-w-md ${mine ? 'items-end' : 'items-start'}`}>
        {message.text && (
          <div
            className={`rounded-2xl px-4 py-2 shadow-sm ${
              mine ? 'bg-gradient-to-r from-brand-600 to-brand-600 text-white' : 'border border-gray-200 bg-white text-gray-900'
            }`}
          >
            <p className="whitespace-pre-wrap break-words text-sm leading-relaxed">{message.text}</p>
          </div>
        )}
        {hasAttachment && (
          <AttachmentCard type={message.orderId ? 'order' : 'product'} orderId={message.orderId} productId={message.productId} mine={mine} />
        )}
        <span className="mt-1 text-xs text-gray-500">{messageTime(message)}</span>
      </div>
    </div>
  );
}
