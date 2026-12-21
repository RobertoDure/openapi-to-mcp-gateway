import { CheckCircle2, Copy, X } from 'lucide-react';
import { useToast } from '@/context/ToastContext';
import type { AgentCredentials } from '@/lib/types';
import { Button } from '../ui/Button';

export function AgentResult({
  credentials,
  onDismiss,
}: {
  credentials: AgentCredentials | null;
  onDismiss: () => void;
}) {
  const toast = useToast();
  if (!credentials) return null;

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(credentials.apiKey);
      toast.success('Agent key copied');
    } catch {
      toast.error('Could not copy', 'Clipboard access was denied.');
    }
  };

  return (
    <section className="card credential-card">
      <div className="credential-head">
        <span className="stat-icon tone-emerald">
          <CheckCircle2 aria-hidden="true" />
        </span>
        <div>
          <h3>Agent created</h3>
          <p>
            {credentials.name} · {credentials.agentId}
          </p>
        </div>
        <button type="button" className="icon-btn" onClick={onDismiss} aria-label="Dismiss">
          <X aria-hidden="true" />
        </button>
      </div>
      <div className="credential-row">
        <code>{credentials.apiKey}</code>
        <Button variant="ghost" icon={Copy} onClick={() => void copy()}>
          Copy key
        </Button>
      </div>
      <p className="warn">
        <span className="dot warn" />
        This secret is displayed once. Provision a new agent if it is lost.
      </p>
    </section>
  );
}
