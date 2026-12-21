import { Trash2 } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useToast } from '@/context/ToastContext';
import { useDeleteGateway } from '@/hooks/mutations';
import type { GatewayView } from '@/lib/types';
import { ApiError } from '@/lib/api';
import { Button } from '../ui/Button';
import { Dialog } from '../ui/Dialog';

export function DeleteGatewayDialog({
  gateway,
  open,
  onClose,
  onDeleted,
}: {
  gateway: GatewayView | null;
  open: boolean;
  onClose: () => void;
  onDeleted: () => void;
}) {
  const { auth } = useConnection();
  const toast = useToast();
  const remove = useDeleteGateway(auth);

  const confirm = async () => {
    if (!gateway) return;
    try {
      await remove.mutateAsync(gateway.gatewayId);
      toast.success('Gateway deleted', `${gateway.name} and its derived tools were removed.`);
      onDeleted();
      onClose();
    } catch (error) {
      toast.error(
        'Delete failed',
        error instanceof ApiError ? error.message : 'The gateway could not be deleted.',
      );
    }
  };

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title={`Delete ${gateway?.name ?? 'gateway'}?`}
      eyebrow="Confirm"
      size="sm"
    >
      <p className="dialog-lead">
        The gateway and every operation derived from its specification will be removed. Audit
        history is retained.
      </p>
      <footer className="dialog-foot">
        <Button variant="quiet" onClick={onClose} disabled={remove.isPending}>
          Cancel
        </Button>
        <Button
          variant="danger"
          icon={Trash2}
          loading={remove.isPending}
          onClick={() => void confirm()}
        >
          Delete gateway
        </Button>
      </footer>
    </Dialog>
  );
}
