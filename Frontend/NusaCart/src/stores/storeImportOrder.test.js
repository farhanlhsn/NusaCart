import { describe, expect, it } from 'vitest';
// Urutan impor disengaja: chatStore → authStore → resetUserScopedStores → chatStore (impor melingkar).
import useChatStore from './chatStore';
import resetUserScopedStores from './resetUserScopedStores';

describe('impor melingkar store', () => {
  it('reset tetap bekerja bila chatStore dimuat lebih dulu daripada authStore', () => {
    useChatStore.setState({ messages: { 3: [{ message: 'halo' }] } });
    resetUserScopedStores();
    expect(useChatStore.getState().messages).toEqual({});
  });
});
