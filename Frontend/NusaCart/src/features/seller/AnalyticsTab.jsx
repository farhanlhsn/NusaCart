import { useCallback, useEffect, useState } from 'react';
import {
  ArcElement,
  BarElement,
  CategoryScale,
  Chart as ChartJS,
  Legend,
  LinearScale,
  LineElement,
  PointElement,
  Tooltip,
} from 'chart.js';
import { Bar, Doughnut, Line } from 'react-chartjs-2';
import { analyticsAPI, getErrorMessage, unwrap } from '../../services/api';
import { formatRupiah } from '../../utils/format';
import Button from '../../components/ui/Button';
import ErrorState from '../../components/ui/ErrorState';
import { Spinner } from '../../components/ui/Spinner';

ChartJS.register(ArcElement, BarElement, CategoryScale, Legend, LinearScale, LineElement, PointElement, Tooltip);

/** Label untuk nilai `period` yang dikenal; nilai baru dari backend tetap tampil apa adanya. */
const PERIOD_LABEL = {
  today: 'Hari ini',
  '7_days': '7 hari terakhir',
  '30_days': '30 hari terakhir',
  '90_days': '90 hari terakhir',
  '1_year': '1 tahun terakhir',
};
/** Tanpa `period`, backend memakai 30 hari terakhir. */
const BACKEND_DEFAULT_PERIOD = '30_days';
const CUSTOM = 'custom';
const CHART_COLORS = ['#c43c3c', '#2563eb', '#059669', '#d97706', '#7c3aed', '#0891b2'];

const shortDay = new Intl.DateTimeFormat('id-ID', { day: 'numeric', month: 'short', timeZone: 'Asia/Jakarta' });
const monthYear = new Intl.DateTimeFormat('id-ID', { month: 'short', year: 'numeric', timeZone: 'Asia/Jakarta' });
/** `yyyy-MM-dd` / `yyyy-MM` (WIB) menjadi label sumbu, mis. "12 Des" / "Des 2026". */
const axisLabel = (formatter, iso) => {
  const date = new Date(`${iso}T00:00:00+07:00`);
  return Number.isNaN(date.getTime()) ? iso : formatter.format(date);
};

const percent = (value) => `${value > 0 ? '+' : ''}${value.toFixed(1).replace('.', ',')}%`;
const rupiahTicks = { y: { ticks: { callback: (v) => formatRupiah(v) } } };

function StatCard({ label, value, hint }) {
  return (
    <div className="rounded-xl border border-gray-200 bg-white p-4">
      <p className="text-sm text-gray-600">{label}</p>
      <p className="mt-1 text-2xl font-bold text-gray-900">{value}</p>
      {hint && <p className="mt-1 text-xs text-gray-500">{hint}</p>}
    </div>
  );
}

function Panel({ title, className = '', children }) {
  return (
    <div className={`rounded-xl border border-gray-200 bg-white p-4 ${className}`}>
      <h3 className="mb-3 font-semibold text-gray-900">{title}</h3>
      {children}
    </div>
  );
}

/** Menu Analitik: pilihan periode dari `supportedPeriods` backend, ringkasan, dan grafik penjualan. */
export default function AnalyticsTab() {
  const [period, setPeriod] = useState(null); // null = periode bawaan backend
  const [range, setRange] = useState({ startDate: '', endDate: '' });
  const [query, setQuery] = useState({});
  const [periods, setPeriods] = useState([]);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async (params) => {
    setLoading(true);
    setError('');
    try {
      const result = unwrap(await analyticsAPI.get(params));
      setData(result);
      if (Array.isArray(result?.supportedPeriods)) setPeriods(result.supportedPeriods);
    } catch (err) {
      setError(getErrorMessage(err, 'Data analitik belum bisa dimuat. Silakan coba lagi.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load(query);
  }, [load, query]);

  const selected = period ?? (periods.includes(BACKEND_DEFAULT_PERIOD) ? BACKEND_DEFAULT_PERIOD : '');
  const handlePeriodChange = (value) => {
    setPeriod(value);
    if (value !== CUSTOM) setQuery({ period: value });
  };
  const applyRange = (event) => {
    event.preventDefault();
    if (range.startDate && range.endDate) setQuery({ startDate: range.startDate, endDate: range.endDate });
  };

  const summary = data?.summary ?? {};
  const daily = data?.dailySales ?? [];
  const monthly = data?.monthlySales ?? [];
  const categories = data?.categorySales ?? [];
  const topProducts = data?.topProducts ?? [];

  return (
    <section aria-labelledby="seller-analytics-title" className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 id="seller-analytics-title" className="text-xl font-bold text-gray-900">Analitik Penjualan</h2>
          <p className="text-sm text-gray-600">
            Pendapatan dihitung dari pesanan yang sudah dibayar sampai selesai, sebelum diskon.
          </p>
        </div>
        <div className="flex flex-wrap items-end gap-2">
          <div>
            <label htmlFor="analytics-period" className="mb-1 block text-sm font-medium text-gray-800">Periode</label>
            <select
              id="analytics-period"
              value={selected}
              onChange={(e) => handlePeriodChange(e.target.value)}
              disabled={periods.length === 0}
              className="rounded-lg border border-gray-300 px-3 py-2 text-sm focus:border-brand-600 focus:outline-none focus:ring-2 focus:ring-brand-200"
            >
              {!selected && <option value="">Pilih periode</option>}
              {periods.map((p) => <option key={p} value={p}>{PERIOD_LABEL[p] ?? p}</option>)}
              <option value={CUSTOM}>Rentang tanggal</option>
            </select>
          </div>
          {selected === CUSTOM && (
            <form onSubmit={applyRange} className="flex flex-wrap items-end gap-2">
              <div>
                <label htmlFor="analytics-start" className="mb-1 block text-sm font-medium text-gray-800">Dari</label>
                <input id="analytics-start" type="date" value={range.startDate} max={range.endDate || undefined}
                  onChange={(e) => setRange((r) => ({ ...r, startDate: e.target.value }))}
                  className="rounded-lg border border-gray-300 px-3 py-2 text-sm" />
              </div>
              <div>
                <label htmlFor="analytics-end" className="mb-1 block text-sm font-medium text-gray-800">Sampai</label>
                <input id="analytics-end" type="date" value={range.endDate} min={range.startDate || undefined}
                  onChange={(e) => setRange((r) => ({ ...r, endDate: e.target.value }))}
                  className="rounded-lg border border-gray-300 px-3 py-2 text-sm" />
              </div>
              <Button type="submit" disabled={!range.startDate || !range.endDate}>Terapkan</Button>
            </form>
          )}
        </div>
      </div>

      {loading && !data ? (
        <div className="flex justify-center py-12 text-brand-600"><Spinner className="h-8 w-8" label="Memuat analitik" /></div>
      ) : error ? (
        <ErrorState message={error} onRetry={() => load(query)} />
      ) : (
        <div className="space-y-4" aria-busy={loading || undefined}>
          <div className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
            <StatCard label="Pendapatan (pesanan lunas)" value={formatRupiah(summary.totalRevenue)} />
            <StatCard
              label="Pertumbuhan pendapatan"
              value={summary.growthRate == null ? '—' : percent(summary.growthRate)}
              hint="Dibanding periode sebelumnya dengan panjang yang sama"
            />
            <StatCard label="Pesanan lunas" value={summary.totalOrders ?? 0} />
            <StatCard label="Produk terjual" value={summary.totalProductsSold ?? 0} />
            <StatCard label="Rata-rata per pesanan" value={formatRupiah(summary.averageOrderValue)} />
            <StatCard label="Jumlah pembeli" value={summary.totalCustomers ?? 0} />
          </div>

          {daily.length === 0 && topProducts.length === 0 ? (
            <p className="rounded-xl border border-gray-200 bg-white p-6 text-center text-sm text-gray-600">
              Belum ada penjualan lunas pada periode ini.
            </p>
          ) : (
            <div className="grid gap-4 lg:grid-cols-2">
              {daily.length > 0 && (
                <Panel title="Pendapatan harian" className="lg:col-span-2">
                  <div className="h-72">
                    <Bar
                      data={{
                        labels: daily.map((d) => axisLabel(shortDay, d.date)),
                        datasets: [{ label: 'Pendapatan', data: daily.map((d) => d.revenue), backgroundColor: CHART_COLORS[0] }],
                      }}
                      options={{ responsive: true, maintainAspectRatio: false, scales: rupiahTicks, plugins: { legend: { display: false } } }}
                    />
                  </div>
                </Panel>
              )}
              {topProducts.length > 0 && (
                <Panel title="Produk terlaris">
                  <ol className="space-y-2 text-sm">
                    {topProducts.slice(0, 5).map((p, i) => (
                      <li key={p.productId ?? i} className="flex justify-between gap-3">
                        <span className="min-w-0 truncate text-gray-900">{i + 1}. {p.productName}</span>
                        <span className="whitespace-nowrap text-gray-600">{p.quantitySold} terjual · {formatRupiah(p.revenue)}</span>
                      </li>
                    ))}
                  </ol>
                </Panel>
              )}
              {categories.length > 0 && (
                <Panel title="Pendapatan per kategori">
                  <div className="h-64">
                    <Doughnut
                      data={{
                        labels: categories.map((c) => c.categoryName || 'Tanpa kategori'),
                        datasets: [{ data: categories.map((c) => c.revenue), backgroundColor: CHART_COLORS, borderWidth: 0 }],
                      }}
                      options={{ responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }}
                    />
                  </div>
                </Panel>
              )}
              {monthly.length > 1 && (
                <Panel title="Tren pendapatan bulanan" className="lg:col-span-2">
                  <div className="h-72">
                    <Line
                      data={{
                        labels: monthly.map((m) => axisLabel(monthYear, `${m.month}-01`)),
                        datasets: [{ label: 'Pendapatan', data: monthly.map((m) => m.revenue), borderColor: CHART_COLORS[1], tension: 0.3 }],
                      }}
                      options={{ responsive: true, maintainAspectRatio: false, scales: rupiahTicks, plugins: { legend: { display: false } } }}
                    />
                  </div>
                </Panel>
              )}
            </div>
          )}
        </div>
      )}
    </section>
  );
}
