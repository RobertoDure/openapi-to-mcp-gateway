import { Activity, Copy } from 'lucide-react';
import type { AuditEntryView } from '@/lib/types';
import { formatDate, formatNumber, formatRelative, shortId } from '@/lib/format';
import { useToast } from '@/context/ToastContext';
import { EmptyState } from '../ui/EmptyState';
import { ErrorState } from '../ui/ErrorState';
import { IconButton } from '../ui/Button';
import { OutcomeBadge } from '../ui/Badge';
import { Pagination } from '../ui/Pagination';
import { TableSkeleton } from '../ui/Skeleton';

export function AuditTable({
  entries,
  total,
  page,
  size,
  loading,
  error,
  onPage,
  onRetry,
}: {
  entries: AuditEntryView[];
  total: number;
  page: number;
  size: number;
  loading: boolean;
  error: Error | null;
  onPage: (page: number) => void;
  onRetry: () => void;
}) {
  const toast = useToast();

  const copyFingerprint = async (fingerprint: string) => {
    try {
      await navigator.clipboard.writeText(fingerprint);
      toast.success('Fingerprint copied');
    } catch {
      toast.error('Could not copy', 'Clipboard access was denied.');
    }
  };

  if (loading) {
    return (
      <div className="card table-card">
        <TableSkeleton rows={6} />
      </div>
    );
  }
  if (error) {
    return (
      <div className="card table-card">
        <ErrorState message={error.message} onRetry={onRetry} />
      </div>
    );
  }

  return (
    <div className="card table-card">
      {entries.length === 0 ? (
        <EmptyState
          icon={Activity}
          title="No audit events"
          description="Tool calls appear here as soon as an agent invokes a gateway."
        />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Time</th>
                <th>Tool</th>
                <th>Outcome</th>
                <th>Latency</th>
                <th>Agent</th>
                <th>Fingerprint</th>
              </tr>
            </thead>
            <tbody>
              {entries.map((entry) => (
                <tr key={entry.id}>
                  <td className="nowrap">
                    <div className="cell-title">
                      <span>{formatDate(entry.occurredAt)}</span>
                      <small>{formatRelative(entry.occurredAt)}</small>
                    </div>
                  </td>
                  <td>
                    <div className="cell-title">
                      <strong>{entry.toolName}</strong>
                      <small>{shortId(entry.gatewayId)}</small>
                    </div>
                  </td>
                  <td>
                    <OutcomeBadge outcome={entry.outcome} />
                  </td>
                  <td className="nowrap">{formatNumber(entry.latencyMillis)} ms</td>
                  <td className="nowrap">
                    <span className="mono-cell" title={entry.agentId ?? 'anonymous'}>
                      {shortId(entry.agentId)}
                    </span>
                  </td>
                  <td>
                    <div className="fingerprint">
                      <code className="mono-cell" title={entry.requestFingerprint}>
                        {entry.requestFingerprint.slice(0, 14)}…
                      </code>
                      <IconButton
                        icon={Copy}
                        label="Copy fingerprint"
                        onClick={() => void copyFingerprint(entry.requestFingerprint)}
                      />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {entries.length > 0 ? (
        <Pagination page={page} size={size} total={total} onPage={onPage} label="audit events" />
      ) : null}
    </div>
  );
}
