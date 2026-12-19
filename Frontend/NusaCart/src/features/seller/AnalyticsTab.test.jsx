import { beforeEach, describe, expect, it, vi } from 'vitest';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';

vi.mock('../../services/api', async (importOriginal) => {
  const actual = await importOriginal();
  return { ...actual, analyticsAPI: { get: vi.fn() } };
});
// jsdom tidak punya canvas; grafik diganti penanda sederhana.
vi.mock('react-chartjs-2', () => ({
  Bar: () => <div data-testid="chart-bar" />,
  Line: () => <div data-testid="chart-line" />,
  Doughnut: () => <div data-testid="chart-doughnut" />,
}));

import { analyticsAPI } from '../../services/api';
import AnalyticsTab from './AnalyticsTab';

const response = (over = {}) => ({
  data: {
    summary: { totalOrders: 3, totalRevenue: 150000, totalProductsSold: 6, averageOrderValue: 50000, totalCustomers: 2, growthRate: null },
    dailySales: [{ date: '2026-12-10', orderCount: 3, revenue: 150000, productsSold: 6 }],
    topProducts: [{ productId: 1, productName: 'Kopi Gayo', quantitySold: 6, revenue: 150000 }],
    categorySales: [],
    monthlySales: [],
    supportedPeriods: ['today', '7_days', '30_days', '90_days', '1_year'],
    ...over,
  },
});

beforeEach(() => {
  vi.clearAllMocks();
});

describe('AnalyticsTab', () => {
  it('pilihan periode berasal dari supportedPeriods; growthRate null tampil "—"; pendapatan berlabel jelas', async () => {
    analyticsAPI.get.mockResolvedValue(response());
    render(<AnalyticsTab />);

    expect(await screen.findByText('Pendapatan (pesanan lunas)')).toBeInTheDocument();
    expect(analyticsAPI.get).toHaveBeenCalledWith({});
    expect(screen.getByText('Rp150.000', { selector: 'p' })).toBeInTheDocument();
    const growth = screen.getByText('Pertumbuhan pendapatan').parentElement;
    expect(within(growth).getByText('—')).toBeInTheDocument();

    const select = screen.getByLabelText('Periode');
    expect(within(select).getAllByRole('option').map((o) => o.value)).toEqual([
      'today', '7_days', '30_days', '90_days', '1_year', 'custom',
    ]);
    expect(within(select).getByRole('option', { name: '7 hari terakhir' })).toBeInTheDocument();
    expect(select).toHaveValue('30_days');

    fireEvent.change(select, { target: { value: '7_days' } });
    await waitFor(() => expect(analyticsAPI.get).toHaveBeenLastCalledWith({ period: '7_days' }));
  });

  it('growthRate berisi angka ditampilkan sebagai persen gaya Indonesia', async () => {
    analyticsAPI.get.mockResolvedValue(response({ summary: { totalRevenue: 0, growthRate: 12.345 } }));
    render(<AnalyticsTab />);
    expect(await screen.findByText('+12,3%')).toBeInTheDocument();
  });

  it('rentang tanggal kustom mengirim startDate dan endDate', async () => {
    analyticsAPI.get.mockResolvedValue(response());
    render(<AnalyticsTab />);
    fireEvent.change(await screen.findByLabelText('Periode'), { target: { value: 'custom' } });
    fireEvent.change(screen.getByLabelText('Dari'), { target: { value: '2026-12-01' } });
    fireEvent.change(screen.getByLabelText('Sampai'), { target: { value: '2026-12-10' } });
    fireEvent.click(screen.getByRole('button', { name: 'Terapkan' }));
    await waitFor(() =>
      expect(analyticsAPI.get).toHaveBeenLastCalledWith({ startDate: '2026-12-01', endDate: '2026-12-10' }),
    );
  });
});
