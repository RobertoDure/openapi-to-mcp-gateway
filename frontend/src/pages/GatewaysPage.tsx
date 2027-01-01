import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Plus, RefreshCw } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useToast } from '@/context/ToastContext';
import { useGateways } from '@/hooks/queries';
import { useRefreshGateway } from '@/hooks/mutations';
import type { GatewayView, ToolView } from '@/lib/types';
import { ApiError } from '@/lib/api';
import { Button } from '@/components/ui/Button';
import { GatewayTable } from '@/components/gateway/GatewayTable';
import { GatewayFormDialog } from '@/components/gateway/GatewayFormDialog';
import { ToolsDrawer } from '@/components/gateway/ToolsDrawer';
import { SchemaDialog } from '@/components/gateway/SchemaDialog';
import { DeleteGatewayDialog } from '@/components/gateway/DeleteGatewayDialog';
import { EditGatewayDialog } from '@/components/gateway/EditGatewayDialog';

export function GatewaysPage() {
  const { auth } = useConnection();
  const toast = useToast();
  const gateways = useGateways(auth);
  const refresh = useRefreshGateway(auth);
  const [searchParams, setSearchParams] = useSearchParams();
  const [createOpen, setCreateOpen] = useState(false);
  const [toolsGateway, setToolsGateway] = useState<GatewayView | null>(null);
  const [schemaTool, setSchemaTool] = useState<ToolView | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<GatewayView | null>(null);
  const [editTarget, setEditTarget] = useState<GatewayView | null>(null);

  const paramsKey = searchParams.toString();
  useEffect(() => {
    const params = new URLSearchParams(paramsKey);
    let changed = false;
    if (params.get('new') === '1') {
      setCreateOpen(true);
      params.delete('new');
      changed = true;
    }
    const inspect = params.get('inspect');
    if (inspect && gateways.data) {
      const gateway = gateways.data.items.find((item) => item.gatewayId === inspect);
      if (gateway) {
        setToolsGateway(gateway);
        params.delete('inspect');
        changed = true;
      }
    }
    if (changed) setSearchParams(params, { replace: true });
  }, [gateways.data, paramsKey, setSearchParams]);

  const onRefresh = async (gateway: GatewayView) => {
    try {
      const report = await refresh.mutateAsync(gateway.gatewayId);
      toast.success(
        'Gateway refreshed',
        `+${report.added.length} added, −${report.removed.length} removed, ${report.unchanged} unchanged`,
      );
      if (toolsGateway?.gatewayId === gateway.gatewayId) setToolsGateway(gateway);
    } catch (error) {
      toast.error(
        'Refresh failed',
        error instanceof ApiError ? error.message : 'The gateway could not be refreshed.',
      );
    }
  };

  return (
    <section className="view">
      <div className="view-head">
        <div>
          <h2>Gateways</h2>
          <p>Register, refresh, inspect, or remove an OpenAPI-derived surface.</p>
        </div>
        <div className="view-actions">
          <Button
            variant="ghost"
            icon={RefreshCw}
            loading={gateways.isFetching && !gateways.isLoading}
            onClick={() => void gateways.refetch()}
          >
            Refresh
          </Button>
          <Button variant="primary" icon={Plus} onClick={() => setCreateOpen(true)}>
            Register gateway
          </Button>
        </div>
      </div>

      <GatewayTable
        gateways={gateways.data?.items ?? []}
        loading={gateways.isLoading}
        error={gateways.isError ? gateways.error : null}
        refreshingId={refresh.isPending ? (refresh.variables ?? null) : null}
        onRetry={() => void gateways.refetch()}
        onCreate={() => setCreateOpen(true)}
        onInspect={setToolsGateway}
        onEdit={setEditTarget}
        onRefresh={(gateway) => void onRefresh(gateway)}
        onDelete={setDeleteTarget}
      />

      <GatewayFormDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={() => void gateways.refetch()}
      />
      <ToolsDrawer
        gateway={toolsGateway}
        open={Boolean(toolsGateway)}
        onClose={() => setToolsGateway(null)}
        onSchema={setSchemaTool}
      />
      <SchemaDialog
        tool={schemaTool}
        open={Boolean(schemaTool)}
        onClose={() => setSchemaTool(null)}
      />
      <EditGatewayDialog
        gateway={editTarget}
        open={Boolean(editTarget)}
        onClose={() => setEditTarget(null)}
        onUpdated={(updated) => {
          if (toolsGateway?.gatewayId === updated.gatewayId) setToolsGateway(updated);
          void gateways.refetch();
        }}
      />
      <DeleteGatewayDialog
        gateway={deleteTarget}
        open={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onDeleted={() => {
          if (toolsGateway?.gatewayId === deleteTarget?.gatewayId) setToolsGateway(null);
        }}
      />
    </section>
  );
}
