import { useId, useState } from 'react';
import { formatRating } from '../utils/format';

const SIZE_CLASSES = {
  sm: 'text-sm',
  md: 'text-lg',
  lg: 'text-xl',
  xl: 'text-2xl',
};

/**
 * Tampilan: satu elemen `role="img"` dengan label "Rating 4,5 dari 5" (bintang dekoratif disembunyikan
 * dari pembaca layar). Mode `interactive`: radio group berisi satu radio per bintang.
 */
const StarRating = ({
  rating = 0,
  maxStars = 5,
  size = 'md',
  interactive = false,
  onRatingChange = null,
  showNumber = false,
  label = 'Rating',
  className = '',
}) => {
  const [hoverRating, setHoverRating] = useState(0);
  const groupName = useId();
  const sizeClass = SIZE_CLASSES[size] ?? SIZE_CLASSES.md;
  const value = Number(rating) || 0;

  if (interactive) {
    const shown = hoverRating > 0 ? hoverRating : value;
    return (
      <div role="radiogroup" aria-label={label} className={`flex items-center ${className}`}>
        {Array.from({ length: maxStars }, (_, index) => {
          const starValue = index + 1;
          return (
            <label
              key={starValue}
              className={`${sizeClass} cursor-pointer rounded transition-colors focus-within:ring-2 focus-within:ring-blue-500 ${
                starValue <= shown ? 'text-yellow-400' : 'text-gray-300'
              }`}
              onMouseEnter={() => setHoverRating(starValue)}
              onMouseLeave={() => setHoverRating(0)}
            >
              <input
                type="radio"
                name={groupName}
                value={starValue}
                checked={Math.round(value) === starValue}
                onChange={() => onRatingChange?.(starValue)}
                className="sr-only"
                aria-label={`${starValue} dari ${maxStars} bintang`}
              />
              <span aria-hidden="true">★</span>
            </label>
          );
        })}
      </div>
    );
  }

  return (
    <div className={`flex items-center gap-1 ${className}`}>
      <span role="img" aria-label={`Rating ${formatRating(value)} dari ${maxStars}`} className={`flex ${sizeClass}`}>
        {Array.from({ length: maxStars }, (_, index) => {
          const starValue = index + 1;
          const full = value >= starValue;
          const half = !full && value >= starValue - 0.5;
          return (
            <span key={starValue} aria-hidden="true" className="relative inline-block text-gray-300">
              ★
              {(full || half) && (
                <span
                  className="absolute inset-y-0 left-0 overflow-hidden text-yellow-400"
                  style={{ width: full ? '100%' : '50%' }}
                >
                  ★
                </span>
              )}
            </span>
          );
        })}
      </span>
      {showNumber && <span className={`ml-1 text-gray-600 ${sizeClass}`}>{formatRating(value)}</span>}
    </div>
  );
};

export default StarRating;
