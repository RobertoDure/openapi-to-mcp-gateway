import { KeyRound, Menu } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { classNames } from '@/lib/format';

const TITLES: Record<string, [string, string]> = {
  overview: ['Overview', 'Control plane for your OpenAPI-derived MCP surfaces.'],
  gateways: ['Gateways', 'Register, refresh, inspect, or remove an OpenAPI-derived surface.'],
  agents: ['Agents', 'Issue scoped keys for the callers that use your MCP surfaces.'],
  audit: ['Audit', 'Every tool call, with outcome and a request fingerprint.'],
};

export function Topbar({ path, onMenu }: { path: string; onMenu: () => void }) {
  const { auth, connected, checking, openDialog } = useConnection();
  const segment =
    path
      .replace(/^\/admin/, '')
      .split('/')
      .filter(Boolean)[0] ?? 'overview';
  const [title, subtitle] = TITLES[segment] ?? TITLES.overview;
  const tenantLabel = auth.tenant
    ? auth.tenant.length > 14
      ? `Tenant …${auth.tenant.slice(-6)}`
      : `Tenant ${auth.tenant}`
    : 'No tenant';

  return (
    <header className="topbar">
      <button
        type="button"
        className="icon-btn menu-btn"
        onClick={onMenu}
        aria-label="Open navigation"
      >
        <Menu aria-hidden="true" />
      </button>
      <div className="titles">
        <h1>{title}</h1>
        <p>{subtitle}</p>
      </div>
      <div className="top-actions">
        <span className="pill tenant-pill" title={auth.tenant || 'No tenant selected'}>
          {tenantLabel}
        </span>
        <span
          className="pill conn-pill"
          title={connected ? 'Admin API connected' : 'Admin API disconnected'}
        >
          <span className={classNames('dot', checking ? 'warn' : connected ? 'ok' : 'bad')} />
          <span>{checking ? 'Checking' : connected ? 'Connected' : 'Disconnected'}</span>
        </span>
        <button type="button" className="btn btn-ghost" onClick={openDialog}>
          <KeyRound aria-hidden="true" />
          <span>Connection</span>
        </button>
      </div>
    </header>
  );
}
