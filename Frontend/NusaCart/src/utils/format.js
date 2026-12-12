const rupiahFormatter = new Intl.NumberFormat('id-ID', {
  style: 'currency',
  currency: 'IDR',
  maximumFractionDigits: 0,
});

/** Format uang Rupiah, mis. 15000 → "Rp15.000". null/undefined/bukan angka → "Rp0". */
export function formatRupiah(value) {
  const amount = value === null || value === undefined || value === '' ? 0 : Number(value);
  return rupiahFormatter.format(Number.isFinite(amount) ? amount : 0).replace(/\s/g, '');
}

const ZONE = 'Asia/Jakarta';
const dateFormatter = new Intl.DateTimeFormat('id-ID', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
  timeZone: ZONE,
});
const dateTimeFormatter = new Intl.DateTimeFormat('id-ID', {
  day: 'numeric',
  month: 'long',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  timeZone: ZONE,
});

// LocalDateTime dari backend tidak membawa zona; server berjalan di WIB, jadi dibaca sebagai +07:00.
const LOCAL_DATE_TIME = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2}(\.\d+)?)?$/;
const LOCAL_DATE = /^\d{4}-\d{2}-\d{2}$/;

function toDate(value) {
  if (value instanceof Date) return value;
  if (typeof value === 'number') return new Date(value);
  if (typeof value !== 'string') return null;
  if (LOCAL_DATE.test(value)) return new Date(`${value}T00:00:00+07:00`);
  if (LOCAL_DATE_TIME.test(value)) return new Date(`${value}+07:00`);
  return new Date(value);
}

/** Tanggal dalam bahasa Indonesia dan zona WIB, mis. "12 Desember 2026" atau dengan jam bila `withTime`. */
export function formatDate(value, { withTime = false } = {}) {
  if (value === null || value === undefined || value === '') return '';
  const date = toDate(value);
  if (!date || Number.isNaN(date.getTime())) return '';
  return (withTime ? dateTimeFormatter : dateFormatter).format(date);
}

/** Angka rating gaya Indonesia: 4.5 → "4,5", 4 → "4". */
export function formatRating(value) {
  return String(Number(Number(value || 0).toFixed(1))).replace('.', ',');
}
