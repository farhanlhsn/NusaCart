import React from 'react';
import { MessageCircle } from 'lucide-react';
import { useNavigate } from 'react-router-dom';
import useAuthStore from '../stores/authStore';
import { notify } from '../lib/notify';
import { loginRedirect } from '../utils/catalog';

/** Membuka halaman chat dengan penjual toko `storeId` (`/chat?toko=<id>`). */
const ChatButton = ({
  storeId,
  className = "",
  size = "default",
  variant = "primary",
  children
}) => {
  const navigate = useNavigate();

  const handleStartChat = (e) => {
    e.preventDefault();
    e.stopPropagation();

    const target = `?toko=${storeId}`;
    if (!useAuthStore.getState().isAuthenticated) {
      notify.info('Silakan masuk terlebih dahulu.', { id: 'login-required' });
      navigate(loginRedirect('/chat', target));
      return;
    }
    navigate(`/chat${target}`);
  };

  const sizeClasses = {
    small: "px-3 py-2 text-sm",
    default: "px-4 py-2",
    large: "px-6 py-3 text-lg"
  };

  const variantClasses = {
    primary: "bg-blue-500 hover:bg-blue-600 text-white",
    secondary: "bg-gray-200 hover:bg-gray-300 text-gray-800",
    outline: "border border-blue-500 text-blue-500 hover:bg-blue-50",
    ghost: "text-blue-500 hover:bg-blue-50"
  };

  return (
    <button
      onClick={handleStartChat}
      className={`
        ${sizeClasses[size]}
        ${variantClasses[variant]}
        ${className}
        flex items-center gap-2 rounded-lg font-medium transition-all duration-200 
        focus:outline-none focus:ring-2 focus:ring-blue-500 focus:ring-offset-2
        disabled:opacity-50 disabled:cursor-not-allowed
      `}
    >
      <MessageCircle className="w-4 h-4" />
      {children || 'Chat Penjual'}
    </button>
  );
};

export default ChatButton; 