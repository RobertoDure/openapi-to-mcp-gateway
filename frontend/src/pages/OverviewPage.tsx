import { useNavigate } from 'react-router-dom';
import { Activity, ArrowRight, Eye, Server, ShieldCheck, Sparkles, Zap } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useAudit, useGateways, useHealth } from '@/hooks/queries';
import { formatDate, formatNumber, shortId } from '@/lib/format';
import { Button, IconButton } from '@/components/ui/Button';
import { EmptyState } from '@/components/ui/EmptyState';
import { ErrorState } from '@/components/ui/ErrorState';
import { Skeleton } from '@/components/ui/Skeleton';
import { OutcomeBadge } from '@/components/ui/Badge';

export function OverviewPage() {
  const { auth } = useConnection();
  const gateways = useGateways(auth);
  const audit = useAudit(auth, { page: 0, size: 5 });
  const health = useHealth();
  const navigate = useNavigate();

  const gatewayItems = gateways.data?.items ?? [];
  const totalTools = gatewayItems.reduce((sum, gateway) => sum + gateway.toolCount, 0);
  const healthLabel = health.isError
    ? 'Unavailable'
    : health.data?.status === 'UP'
      ? 'Healthy'
      : 'Degraded';
  const loading = gateways.isLoading;

  return (
    <section className="view" aria-labelledby="overview-heading">
      <div className="hero">
        <div>
          <span className="eyebrow">Control plane</span>
          <h2 id="overview-heading">Your APIs, agent-ready.</h2>
          <p>
            Import an OpenAPI document, expose a scoped MCP surface, and watch every call in one
            place.
          </p>
          <div className="hero-actions">
            <Button variant="primary" icon={Sparkles} onClick={() => navigate('/gateways?new=1')}>
              Register gateway
            </Button>
            <Button variant="ghost" icon={ShieldCheck} onClick={() => navigate('/agents')}>
              Provision an agent
            </Button>
          </div>
        </div>
        <div className="hero-orbit" aria-hidden="true">
          <span className="orbit orbit-a" />
          <span className="orbit orbit-b" />
          <span className="orbit-core">
            <Sparkles />
          </span>
        </div>
      </div>

      <div className="stat-grid">
        <article className="stat">
          <span className="stat-icon tone-teal">
            <Server aria-hidden="true" />
          </span>
          <div>
            <span className="stat-label">Gateways</span>
            {loading ? (
              <Skeleton className="stat-skeleton" />
            ) : (
              <strong>{formatNumber(gateways.data?.total ?? 0)}</strong>
            )}
            <small>across this tenant</small>
          </div>
        </article>
        <article className="stat">
          <span className="stat-icon tone-indigo">
            <Zap aria-hidden="true" />
          </span>
          <div>
            <span className="stat-label">Exposed tools</span>
            {loading ? (
              <Skeleton className="stat-skeleton" />
            ) : (
              <strong>{formatNumber(totalTools)}</strong>
            )}
            <small>derived from operations</small>
          </div>
        </article>
        <article className="stat">
          <span className="stat-icon tone-amber">
            <Activity aria-hidden="true" />
          </span>
          <div>
            <span className="stat-label">Audit events</span>
            {audit.isLoading ? (
              <Skeleton className="stat-skeleton" />
            ) : (
              <strong>{formatNumber(audit.data?.total ?? 0)}</strong>
            )}
            <small>fingerprinted calls</small>
          </div>
        </article>
        <article className="stat">
          <span className="stat-icon tone-emerald">
            <ShieldCheck aria-hidden="true" />
          </span>
          <div>
            <span className="stat-label">Platform</span>
            {health.isLoading ? (
              <Skeleton className="stat-skeleton" />
            ) : (
              <strong>{healthLabel}</strong>
            )}
            <small>actuator health</small>
          </div>
        </article>
      </div>

      <div className="split">
        <section className="card">
          <div className="card-head">
            <div>
              <h3>Recent gateways</h3>
              <p>Newest surfaces in this tenant.</p>
            </div>
            <Button variant="quiet" size="sm" onClick={() => navigate('/gateways')}>
              View all
            </Button>
          </div>
          {gateways.isError ? (
            <ErrorState message={gateways.error.message} onRetry={() => void gateways.refetch()} />
          ) : loading ? (
            <div className="mini-list">
              {[0, 1, 2].map((item) => (
                <div className="mini-row" key={item}>
                  <Skeleton className="skeleton-line" />
                </div>
              ))}
            </div>
          ) : gatewayItems.length === 0 ? (
            <EmptyState
              icon={Server}
              title="No gateways yet"
              description="Register an OpenAPI document to get started."
              compact
              action={
                <Button
                  variant="primary"
                  icon={Sparkles}
                  onClick={() => navigate('/gateways?new=1')}
                >
                  Register gateway
                </Button>
              }
            />
          ) : (
            <div className="mini-list">
              {gatewayItems.slice(0, 5).map((gateway) => (
                <div className="mini-row" key={gateway.gatewayId}>
                  <span className="stat-icon tone-teal">
                    <Server aria-hidden="true" />
                  </span>
                  <div className="mini-main">
                    <strong>{gateway.name}</strong>
                    <small>{gateway.baseUrl}</small>
                  </div>
                  <span className="badge badge-brand">
                    {formatNumber(gateway.toolCount)} tool{gateway.toolCount === 1 ? '' : 's'}
                  </span>
                  <IconButton
                    icon={Eye}
                    label={`Inspect ${gateway.name}`}
                    onClick={() =>
                      navigate(`/gateways?inspect=${encodeURIComponent(gateway.gatewayId)}`)
                    }
                  />
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="card">
          <div className="card-head">
            <div>
              <h3>Recent activity</h3>
              <p>Latest audited tool calls.</p>
            </div>
            <Button variant="quiet" size="sm" onClick={() => navigate('/audit')}>
              Open audit
            </Button>
          </div>
          {audit.isError ? (
            <ErrorState message={audit.error.message} onRetry={() => void audit.refetch()} />
          ) : audit.isLoading ? (
            <div className="mini-list">
              {[0, 1, 2].map((item) => (
                <div className="mini-row" key={item}>
                  <Skeleton className="skeleton-line" />
                </div>
              ))}
            </div>
          ) : (audit.data?.items.length ?? 0) === 0 ? (
            <EmptyState
              icon={Activity}
              title="No activity yet"
              description="Call a tool through MCP to see it here."
              compact
            />
          ) : (
            <div className="mini-list">
              {audit.data?.items.map((entry) => (
                <div className="mini-row" key={entry.id}>
                  <div className="mini-main">
                    <strong>{entry.toolName}</strong>
                    <small>
                      {formatDate(entry.occurredAt)} · {shortId(entry.gatewayId)}
                    </small>
                  </div>
                  <div className="mini-meta">
                    <OutcomeBadge outcome={entry.outcome} />
                    <span>{formatNumber(entry.latencyMillis)} ms</span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      <div className="overview-footnote">
        <ArrowRight aria-hidden="true" />
        <span>
          Every admin operation is available from the sidebar. Use <strong>Connection</strong> to
          switch tenant or refresh the JWT.
        </span>
      </div>
    </section>
  );
}
