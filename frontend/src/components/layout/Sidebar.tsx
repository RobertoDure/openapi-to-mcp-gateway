import { NavLink } from 'react-router-dom';
import { Activity, LayoutDashboard, Moon, Server, Sparkles, Sun, Users, X } from 'lucide-react';
import { useGateways, useHealth } from '@/hooks/queries';
import { useConnection } from '@/context/ConnectionContext';
import { useTheme } from '@/context/ThemeContext';
import { classNames } from '@/lib/format';

const nav = [
  { to: '/overview', label: 'Overview', icon: LayoutDashboard },
  { to: '/gateways', label: 'Gateways', icon: Server, count: true },
  { to: '/agents', label: 'Agents', icon: Users },
  { to: '/audit', label: 'Audit', icon: Activity },
];

export function Sidebar({ open, onNavigate }: { open: boolean; onNavigate: () => void }) {
  const { auth } = useConnection();
  const gateways = useGateways(auth);
  const health = useHealth();
  const { theme, toggle } = useTheme();

  const healthLabel = health.isError
    ? 'Health unavailable'
    : health.data?.status === 'UP'
      ? 'Platform healthy'
      : 'Platform degraded';
  const healthTone = health.isError || health.data?.status !== 'UP' ? 'bad' : 'ok';

  return (
    <aside className={classNames('sidebar', open && 'is-open')} id="sidebar">
      <div className="brand">
        <span className="brand-mark">
          <Sparkles aria-hidden="true" />
        </span>
        <span className="brand-copy">
          <strong>MCP Gateway</strong>
          <small>Admin console</small>
        </span>
        <button
          type="button"
          className="icon-btn sidebar-close"
          onClick={onNavigate}
          aria-label="Close navigation"
        >
          <X aria-hidden="true" />
        </button>
      </div>

      <nav className="nav" aria-label="Sections">
        {nav.map(({ to, label, icon: Icon, count }) => (
          <NavLink
            key={to}
            to={to}
            onClick={onNavigate}
            className={({ isActive }) => classNames('nav-item', isActive && 'is-active')}
          >
            <Icon aria-hidden="true" />
            <span>{label}</span>
            {count ? <span className="nav-count">{gateways.data?.total ?? 0}</span> : null}
          </NavLink>
        ))}
      </nav>

      <div className="sidebar-foot">
        <div className="health-line">
          <span className={classNames('dot', healthTone)} />
          <span>{healthLabel}</span>
        </div>
        <div className="sidebar-actions">
          <button
            type="button"
            className="theme-btn"
            onClick={toggle}
            aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
            title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
          >
            {theme === 'dark' ? <Sun aria-hidden="true" /> : <Moon aria-hidden="true" />}
          </button>
          <span className="version">v0.1.0</span>
        </div>
      </div>
    </aside>
  );
}
