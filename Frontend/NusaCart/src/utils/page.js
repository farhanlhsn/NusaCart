import { unwrap } from '../services/api';

/**
 * Baca respons halaman backend `{content, page, size, totalElements, totalPages}` menjadi
 * `{ items, pagination }`. Respons berupa array biasa dianggap satu halaman penuh.
 */
export function readPage(response, fallback = {}) {
  const body = unwrap(response);
  if (Array.isArray(body)) {
    return {
      items: body,
      pagination: { currentPage: 0, totalPages: 1, totalElements: body.length, size: body.length || fallback.size || 0 },
    };
  }
  const items = Array.isArray(body?.content) ? body.content : [];
  return {
    items,
    pagination: {
      currentPage: body?.page ?? fallback.page ?? 0,
      totalPages: body?.totalPages ?? 0,
      totalElements: body?.totalElements ?? items.length,
      size: body?.size ?? fallback.size ?? items.length,
    },
  };
}
