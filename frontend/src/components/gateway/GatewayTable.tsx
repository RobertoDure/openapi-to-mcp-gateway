import { Eye, Pencil, Plus, RefreshCw, Search, Server, Trash2 } from 'lucide-react';
import { useMemo, useState } from 'react';
import type { GatewayView } from '@/lib/types';
import { formatDate, formatNumber, formatRelative, shortId } from '@/lib/format';
import { Button, IconButton } from '../ui/Button';
import { EmptyState } from '../ui/EmptyState';
import { ErrorState } from '../ui/ErrorState';
import { Pagination } from '../ui/Pagination';
import { StatusBadge } from '../ui/Badge';
import { TableSkeleton } from '../ui/Skeleton';

const PAGE_SIZE = 10;

export function GatewayTable({
  gateways,
  loading,
  error,
  refreshingId,
  onRetry,
  onCreate,
  onInspect,
  onEdit,
  onRefresh,
  onDelete,
}: {
  gateways: GatewayView[];
  loading: boolean;
  error: Error | null;
  refreshingId: string | null;
  onRetry: () => void;
  onCreate: () => void;
  onInspect: (gateway: GatewayView) => void;
  onEdit: (gateway: GatewayView) => void;
  onRefresh: (gateway: GatewayView) => void;
  onDelete: (gateway: GatewayView) => void;
}) {
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle) return gateways;
    return gateways.filter((gateway) =>
      [gateway.name, gateway.baseUrl, gateway.specUrl, gateway.status, gateway.gatewayId].some(
        (value) =>
          String(value ?? '')
            .toLowerCase()
            .includes(needle),
      ),
    );
  }, [gateways, query]);

  const pageCount = Math.max(1, Math.ceil(filtered.length / PAGE_SIZE));
  const currentPage = Math.min(page, pageCount - 1);
  const pageItems = filtered.slice(currentPage * PAGE_SIZE, currentPage * PAGE_SIZE + PAGE_SIZE);

  return (
    <div className="card table-card">
      <div className="table-tools">
        <label className="search">
          <Search aria-hidden="true" />
          <input
            type="search"
            value={query}
            onChange={(event) => {
              setQuery(event.target.value);
              setPage(0);
            }}
            placeholder="Filter by name, URL, or status"
            aria-label="Filter gateways"
          />
        </label>
        <span className="muted">
          {formatNumber(gateways.length)} gateway{gateways.length === 1 ? '' : 's'}
        </span>
      </div>

      {loading ? (
        <TableSkeleton />
      ) : error ? (
        <ErrorState message={error.message} onRetry={onRetry} />
      ) : pageItems.length === 0 ? (
        <EmptyState
          icon={Server}
          title={query ? 'No matches' : 'No gateways yet'}
          description={
            query
              ? 'Try a different name, URL, or status.'
              : 'Register an OpenAPI document to derive your first MCP tool surface.'
          }
          action={
            query ? undefined : (
              <Button variant="primary" icon={Plus} onClick={onCreate}>
                Register gateway
              </Button>
            )
          }
        />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Status</th>
                <th>Tools</th>
                <th>Base URL</th>
                <th>Updated</th>
                <th className="right">Actions</th>
              </tr>
            </thead>
            <tbody>
              {pageItems.map((gateway) => (
                <tr key={gateway.gatewayId}>
                  <td>
                    <div className="cell-title">
                      <strong>{gateway.name}</strong>
                      <small>{shortId(gateway.gatewayId)}</small>
                    </div>
                  </td>
                  <td>
                    <StatusBadge status={gateway.status} />
                  </td>
                  <td className="nowrap">{formatNumber(gateway.toolCount)}</td>
                  <td>
                    <span className="mono-cell" title={gateway.baseUrl}>
                      {gateway.baseUrl}
                    </span>
                  </td>
                  <td className="nowrap">
                    <div className="cell-title">
                      <span>{formatDate(gateway.updatedAt)}</span>
                      <small>{formatRelative(gateway.updatedAt)}</small>
                    </div>
                  </td>
                  <td>
                    <div className="actions">
                      <IconButton
                        icon={Eye}
                        label={`Inspect ${gateway.name}`}
                        onClick={() => onInspect(gateway)}
                      />
                      <IconButton
                        icon={Pencil}
                        label={`Edit ${gateway.name}`}
                        onClick={() => onEdit(gateway)}
                      />
                      <IconButton
                        icon={RefreshCw}
                        label={`Refresh ${gateway.name}`}
                        loading={refreshingId === gateway.gatewayId}
                        onClick={() => onRefresh(gateway)}
                      />
                      <IconButton
                        icon={Trash2}
                        label={`Delete ${gateway.name}`}
                        onClick={() => onDelete(gateway)}
                      />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {!loading && !error && filtered.length > 0 ? (
        <Pagination
          page={currentPage}
          size={PAGE_SIZE}
          total={filtered.length}
          onPage={setPage}
          label="gateways"
        />
      ) : null}
    </div>
  );
}
