import { useCallback, useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { adminChatReportAPI, getErrorMessage } from '../../services/api';
import useConfirm from '../../hooks/useConfirm';
import { notify } from '../../lib/notify';
import { formatDate } from '../../utils/format';
import { readPage } from '../../utils/page';
import Button from '../../components/ui/Button';
import EmptyState from '../../components/ui/EmptyState';
import ErrorState from '../../components/ui/ErrorState';
import Pagination from '../../components/ui/Pagination';
import { Spinner } from '../../components/ui/Spinner';

const PAGE_SIZE = 20;
const STATUS_TABS = [
  { value: 'OPEN', label: 'Belum Ditangani' },
  { value: 'RESOLVED', label: 'Selesai' },
  { value: 'ALL', label: 'Semua' },
];
const EMPTY_TEXT = {
  OPEN: ['Tidak ada laporan yang menunggu', 'Laporan baru dari pengguna akan muncul di sini.'],
  RESOLVED: ['Belum ada laporan yang selesai', 'Laporan yang Anda tandai selesai akan muncul di sini.'],
  ALL: ['Belum ada laporan', 'Pengguna belum pernah melaporkan lawan chat.'],
};

const readStatus = (value) => (STATUS_TABS.some((tab) => tab.value === value) ? value : 'OPEN');
const readPageParam = (value) => Math.max(0, (Number.parseInt(value, 10) || 1) - 1);
/** Parameter URL: `status` bila bukan bawaan (OPEN), `page` 1-based bila bukan halaman pertama. */
const toSearch = (status, page) => ({
  ...(status !== 'OPEN' ? { status } : {}),
  ...(page > 0 ? { page: String(page + 1) } : {}),
});

function Party({ label, party }) {
  return (
    <div className="min-w-0">
      <dt className="text-xs uppercase text-gray-500">{label}</dt>
      <dd className="text-sm text-gray-900">
        {party?.name ? (
          <>
            <span className="font-medium">{party.name}</span>
            <span className="block break-all text-gray-600">{party.email}</span>
          </>
        ) : (
          <span className="text-gray-600">Akun sudah tidak ada</span>
        )}
        {party?.userId != null && <span className="block text-xs text-gray-500">ID pengguna {party.userId}</span>}
      </dd>
    </div>
  );
}

function ReportCard({ report, busy, onResolve, onReopen }) {
  const resolved = report.status === 'RESOLVED';
  const when = report.createdAt
    ? formatDate(report.createdAt, { withTime: true })
    : report.legacyTime
      ? `Laporan lama, pukul ${report.legacyTime}`
      : 'Waktu tidak tercatat';
  return (
    <article aria-label={`Laporan #${report.reportId}`} className="rounded-xl border border-gray-200 bg-white p-4 sm:p-5">
      <div className="mb-3 flex flex-wrap items-start justify-between gap-2">
        <div>
          <h2 className="text-base font-semibold text-gray-900">Laporan #{report.reportId}</h2>
          <p className="text-sm text-gray-600">{when}</p>
        </div>
        <span className={`rounded-full px-3 py-1 text-xs font-medium ${resolved ? 'bg-green-100 text-green-800' : 'bg-orange-100 text-orange-800'}`}>
          {resolved ? 'Selesai' : 'Belum Ditangani'}
        </span>
      </div>

      <dl className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        <Party label="Pelapor" party={report.reporter} />
        <Party label="Dilaporkan" party={report.reportedUser} />
      </dl>
      {report.reportedUserReportCount > 1 && (
        <p className="mt-3 rounded-lg bg-orange-50 px-3 py-2 text-sm text-orange-900">
          Pengguna ini sudah dilaporkan {report.reportedUserReportCount} kali.
        </p>
      )}

      <div className="mt-3 rounded-lg bg-gray-50 p-3 text-sm">
        <p className="font-medium text-gray-900">{report.reason}</p>
        <p className="mt-1 whitespace-pre-line break-words text-gray-700">
          {report.description?.trim() ? report.description : 'Tanpa deskripsi tambahan.'}
        </p>
      </div>

      {resolved && (
        <p className="mt-3 text-sm text-gray-600">
          Ditandai selesai {formatDate(report.handledAt, { withTime: true })}
          {report.handledBy?.name ? ` oleh ${report.handledBy.name}` : ''}.
        </p>
      )}

      <div className="mt-4 flex justify-end">
        {resolved ? (
          <Button size="sm" variant="secondary" disabled={busy} onClick={() => onReopen(report)}>Buka Kembali</Button>
        ) : (
          <Button size="sm" disabled={busy} onClick={() => onResolve(report)}>Tandai Selesai</Button>
        )}
      </div>
    </article>
  );
}

/** Halaman admin `/admin/chat-reports`: laporan chat per status, tandai selesai, dan buka kembali. */
export default function ChatReportsAdminPage() {
  const confirm = useConfirm();
  const [params, setParams] = useSearchParams();
  const status = readStatus(params.get('status'));
  const page = readPageParam(params.get('page'));

  const [reports, setReports] = useState([]);
  const [pagination, setPagination] = useState({ totalPages: 0, totalElements: 0 });
  const [state, setState] = useState('loading');
  const [loadError, setLoadError] = useState('');
  const [busyId, setBusyId] = useState(null);
  const requestRef = useRef(0);

  const load = useCallback(async () => {
    const request = ++requestRef.current;
    setState('loading');
    try {
      const result = readPage(await adminChatReportAPI.list({
        status: status === 'ALL' ? undefined : status, page, size: PAGE_SIZE,
      }));
      // Respons dari filter/halaman sebelumnya tidak boleh menimpa yang terbaru.
      if (request !== requestRef.current) return;
      setReports(result.items);
      setPagination(result.pagination);
      setState('ready');
    } catch (err) {
      if (request !== requestRef.current) return;
      setLoadError(getErrorMessage(err, 'Laporan belum bisa dimuat.'));
      setState('error');
    }
  }, [status, page]);

  useEffect(() => {
    load();
  }, [load]);

  const act = async (report, call, success) => {
    setBusyId(report.reportId);
    try {
      await call(report.reportId);
      notify.success(success);
      // Muat ulang agar laporan berpindah tab dan paginasi tidak melompati baris.
      if (reports.length === 1 && page > 0 && status !== 'ALL') setParams(toSearch(status, page - 1));
      else await load();
    } catch (err) {
      if (err?.response?.status !== 403) notify.error(getErrorMessage(err, 'Laporan belum bisa diubah.'));
    } finally {
      setBusyId(null);
    }
  };

  const handleResolve = async (report) => {
    const ok = await confirm({
      title: `Tandai laporan #${report.reportId} selesai?`,
      message: 'Lakukan ini setelah laporan ditinjau dan ditindaklanjuti. Laporan bisa dibuka kembali kapan saja.',
      confirmText: 'Ya, Tandai Selesai',
    });
    if (ok) await act(report, adminChatReportAPI.resolve, 'Laporan ditandai selesai.');
  };
  const handleReopen = (report) => act(report, adminChatReportAPI.reopen, 'Laporan dibuka kembali.');

  const [emptyTitle, emptyDescription] = EMPTY_TEXT[status];

  return (
    <div className="mx-auto max-w-4xl space-y-4 p-4 sm:p-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Laporan Chat</h1>
        <p className="max-w-2xl text-sm text-gray-600">
          Laporan pengguna terhadap lawan chatnya, terbaru dulu. Halaman ini tidak menampilkan isi percakapan;
          hubungi pelapor lewat emailnya bila perlu bukti tambahan.
        </p>
      </div>

      <div role="group" aria-label="Filter status laporan" className="flex flex-wrap gap-2">
        {STATUS_TABS.map((tab) => (
          <button
            key={tab.value}
            type="button"
            aria-pressed={status === tab.value}
            onClick={() => setParams(toSearch(tab.value, 0))}
            className={`rounded-full border px-4 py-2 text-sm font-medium transition-colors ${
              status === tab.value ? 'border-brand-600 bg-brand-600 text-white' : 'border-gray-300 bg-white text-gray-700 hover:bg-gray-50'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {state === 'loading' ? (
        <div className="flex justify-center py-12 text-brand-600"><Spinner className="h-8 w-8" label="Memuat laporan" /></div>
      ) : state === 'error' ? (
        <ErrorState message={loadError} onRetry={load} />
      ) : reports.length === 0 ? (
        <EmptyState title={emptyTitle} description={emptyDescription} />
      ) : (
        <>
          <p className="text-sm text-gray-600">{pagination.totalElements} laporan</p>
          <div className="space-y-3">
            {reports.map((report) => (
              <ReportCard key={report.reportId} report={report} busy={busyId === report.reportId}
                onResolve={handleResolve} onReopen={handleReopen} />
            ))}
          </div>
          <Pagination page={page} totalPages={pagination.totalPages} onPageChange={(next) => setParams(toSearch(status, next))} />
        </>
      )}
    </div>
  );
}
