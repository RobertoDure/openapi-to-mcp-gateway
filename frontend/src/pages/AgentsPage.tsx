import { Database, KeyRound, ShieldCheck } from 'lucide-react';
import { useState } from 'react';
import type { AgentCredentials } from '@/lib/types';
import { AgentForm } from '@/components/agent/AgentForm';
import { AgentResult } from '@/components/agent/AgentResult';

export function AgentsPage() {
  const [credentials, setCredentials] = useState<AgentCredentials | null>(null);

  return (
    <section className="view">
      <div className="view-head">
        <div>
          <h2>Agents</h2>
          <p>Issue opaque keys scoped to the tools an agent may see and call.</p>
        </div>
      </div>

      <div className="split split-wide">
        <section className="card form-card">
          <div className="card-head">
            <div>
              <h3>Provision an agent</h3>
              <p>The key is shown once. Store it before leaving this page.</p>
            </div>
          </div>
          <AgentForm onProvisioned={setCredentials} />
        </section>
        <section className="card">
          <div className="card-head">
            <div>
              <h3>How access works</h3>
              <p>Least privilege at the tool level.</p>
            </div>
          </div>
          <ul className="info-list">
            <li>
              <span className="info-icon">
                <ShieldCheck aria-hidden="true" />
              </span>
              <div>
                <strong>Scoped visibility</strong>
                <p>
                  A tool without a matching scope does not appear in <code>tools/list</code>.
                </p>
              </div>
            </li>
            <li>
              <span className="info-icon">
                <KeyRound aria-hidden="true" />
              </span>
              <div>
                <strong>Key format</strong>
                <p>
                  Keys are <code>agentId.secret</code>. Only a hash is stored after creation.
                </p>
              </div>
            </li>
            <li>
              <span className="info-icon">
                <Database aria-hidden="true" />
              </span>
              <div>
                <strong>Quotas</strong>
                <p>Calls pass through a per-gateway, per-agent token bucket.</p>
              </div>
            </li>
          </ul>
        </section>
      </div>

      <AgentResult credentials={credentials} onDismiss={() => setCredentials(null)} />
    </section>
  );
}
