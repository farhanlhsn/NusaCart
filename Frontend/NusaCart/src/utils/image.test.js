import { describe, expect, it } from 'vitest';
import { fallbackImage } from './image';

describe('fallbackImage', () => {
  it('mengganti src ke gambar pengganti sekali saja', () => {
    const img = document.createElement('img');
    img.src = 'http://localhost/uploads/hilang.png';
    const onError = fallbackImage('/pengganti.svg');
    onError({ currentTarget: img });
    expect(img.getAttribute('src')).toBe('/pengganti.svg');
    img.src = 'http://localhost/lain.png';
    onError({ currentTarget: img });
    expect(img.getAttribute('src')).toBe('http://localhost/lain.png');
  });
});
