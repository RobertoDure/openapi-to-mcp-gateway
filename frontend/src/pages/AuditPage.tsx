import { useMemo, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useAudit, useGateways } from '@/hooks/queries';
import type { AuditQuery } from '@/lib/types';
import { Button } from '@/components/ui/Button';
import { AuditFilters, type AuditFilterValues } from '@/components/audit/AuditFilters';
import { AuditTable } from '@/components/audit/AuditTable';

const emptyFilters: AuditFilterValues = { gatewayId: '', agentId: '', from: '', to: '' };
const PAGE_SIZE = 20;

const toIso = (value: string): string | undefined => {
  if (!value) return undefined;
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? undefined : date.toISOString();
};

export function AuditPage() {
  const { auth } = useConnection();
  const gateways = useGateways(auth);
  const [values, setValues] = useState<AuditFilterValues>(emptyFilters);
  const [applied, setApplied] = useState<AuditFilterValues>(emptyFilters);
  const [page, setPage] = useState(0);

  const query = useMemo<AuditQuery>(
    () => ({
      page,
      size: PAGE_SIZE,
      gatewayId: applied.gatewayId || undefined,
      agentId: applied.agentId.trim() || undefined,
      from: toIso(applied.from),
      to: toIso(applied.to),
    }),
    [applied, page],
  );

  const audit = useAudit(auth, query);

  const apply = () => {
    setPage(0);
    setApplied({ ...values, agentId: values.agentId.trim() });
  };

  const reset = () => {
    setValues(emptyFilters);
    setApplied(emptyFilters);
    setPage(0);
  };

  return (
    <section className="view">
      <div className="view-head">
        <div>
          <h2>Audit</h2>
          <p>
            Every tool call, with caller, target, latency, outcome, and a fingerprint — never raw
            arguments.
          </p>
        </div>
        <Button
          variant="ghost"
          icon={RefreshCw}
          loading={audit.isFetching && !audit.isLoading}
          onClick={() => void audit.refetch()}
        >
          Refresh
        </Button>
      </div>

      <AuditFilters
        gateways={gateways.data?.items ?? []}
        values={values}
        onChange={setValues}
        onApply={apply}
        onReset={reset}
        loading={audit.isFetching && !audit.isLoading}
      />

      <AuditTable
        entries={audit.data?.items ?? []}
        total={audit.data?.total ?? 0}
        page={page}
        size={PAGE_SIZE}
        loading={audit.isLoading}
        error={audit.isError ? audit.error : null}
        onPage={setPage}
        onRetry={() => void audit.refetch()}
      />
    </section>
  );
}
