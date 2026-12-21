import { Copy } from 'lucide-react';
import { useToast } from '@/context/ToastContext';
import type { ToolView } from '@/lib/types';
import { Button } from '../ui/Button';
import { Dialog } from '../ui/Dialog';

export function SchemaDialog({
  tool,
  open,
  onClose,
}: {
  tool: ToolView | null;
  open: boolean;
  onClose: () => void;
}) {
  const toast = useToast();
  const json = JSON.stringify(tool?.inputSchema ?? {}, null, 2);

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(json);
      toast.success('Schema copied');
    } catch {
      toast.error('Could not copy', 'Clipboard access was denied.');
    }
  };

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title={tool?.name ?? 'Input schema'}
      eyebrow="Input schema"
      size="lg"
    >
      <div className="schema-wrap">
        <pre>{json}</pre>
      </div>
      <footer className="dialog-foot">
        <Button variant="ghost" icon={Copy} onClick={() => void copy()}>
          Copy JSON
        </Button>
        <Button variant="primary" onClick={onClose}>
          Done
        </Button>
      </footer>
    </Dialog>
  );
}
