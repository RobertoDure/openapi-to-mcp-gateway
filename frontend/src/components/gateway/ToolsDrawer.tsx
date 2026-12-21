import { Code2, Grid2X2, Search, Zap } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useTools } from '@/hooks/queries';
import type { GatewayView, ToolView } from '@/lib/types';
import { formatNumber } from '@/lib/format';
import { Badge } from '../ui/Badge';
import { Button } from '../ui/Button';
import { Dialog } from '../ui/Dialog';
import { EmptyState } from '../ui/EmptyState';
import { ErrorState } from '../ui/ErrorState';
import { BlockSkeleton } from '../ui/Skeleton';

export function ToolsDrawer({
  gateway,
  open,
  onClose,
  onSchema,
}: {
  gateway: GatewayView | null;
  open: boolean;
  onClose: () => void;
  onSchema: (tool: ToolView) => void;
}) {
  const { auth } = useConnection();
  const tools = useTools(auth, open ? (gateway?.gatewayId ?? null) : null);

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title={gateway?.name ?? 'Tools'}
      eyebrow="Surface"
      subtitle={gateway?.baseUrl}
      variant="drawer"
      size="lg"
    >
      {tools.isLoading ? (
        <div className="drawer-body">
          <BlockSkeleton lines={6} />
        </div>
      ) : tools.isError ? (
        <div className="drawer-body">
          <ErrorState message={tools.error.message} onRetry={() => void tools.refetch()} />
        </div>
      ) : !tools.data || tools.data.tools.length === 0 ? (
        <div className="drawer-body">
          <EmptyState
            icon={Zap}
            title="No tools exposed"
            description="The imported document produced no operations."
          />
        </div>
      ) : (
        <div className="drawer-body">
          <div className="tools-summary">
            <span className="pill">
              <Grid2X2 aria-hidden="true" /> {tools.data.mode} surface
            </span>
            <span className="pill">
              <Zap aria-hidden="true" /> {formatNumber(tools.data.estimatedTokens)} est. tokens
            </span>
            <span className="pill">
              <Search aria-hidden="true" /> search {tools.data.searchEnabled ? 'enabled' : 'off'}
            </span>
          </div>

          {tools.data.groups.length === 0 ? (
            <section className="tool-group">
              <div className="tool-group-head">
                <h4>Tools</h4>
                <span>
                  {tools.data.tools.length} operation{tools.data.tools.length === 1 ? '' : 's'}
                </span>
              </div>
              <div className="tool-grid">
                {tools.data.tools.map((tool) => (
                  <ToolCard key={tool.name} tool={tool} onSchema={onSchema} />
                ))}
              </div>
            </section>
          ) : (
            <>
              {tools.data.groups.map((group) => {
                const members = tools.data.tools.filter((tool) => tool.group === group.name);
                return (
                  <section className="tool-group" key={group.name}>
                    <div className="tool-group-head">
                      <h4>{group.name}</h4>
                      <span>
                        {members.length} tool{members.length === 1 ? '' : 's'}
                      </span>
                    </div>
                    {group.description ? (
                      <p className="muted group-description">{group.description}</p>
                    ) : null}
                    <div className="tool-grid">
                      {members.map((tool) => (
                        <ToolCard key={tool.name} tool={tool} onSchema={onSchema} />
                      ))}
                    </div>
                  </section>
                );
              })}
              {(() => {
                const ungrouped = tools.data.tools.filter((tool) => !tool.group);
                if (ungrouped.length === 0) return null;
                return (
                  <section className="tool-group">
                    <div className="tool-group-head">
                      <h4>Search &amp; utilities</h4>
                      <span>{ungrouped.length}</span>
                    </div>
                    <div className="tool-grid">
                      {ungrouped.map((tool) => (
                        <ToolCard key={tool.name} tool={tool} onSchema={onSchema} />
                      ))}
                    </div>
                  </section>
                );
              })()}
            </>
          )}
        </div>
      )}
    </Dialog>
  );
}

function ToolCard({ tool, onSchema }: { tool: ToolView; onSchema: (tool: ToolView) => void }) {
  return (
    <article className="tool-card">
      <div className="tool-top">
        <code>{tool.name}</code>
        {tool.mutating ? <Badge tone="warn">mutating</Badge> : null}
        <span className="tool-actions">
          <Button variant="quiet" size="sm" icon={Code2} onClick={() => onSchema(tool)}>
            Schema
          </Button>
        </span>
      </div>
      <p>{tool.description || 'No description'}</p>
      <div className="tool-meta">
        {tool.tags.map((tag) => (
          <span className="tag" key={tag}>
            {tag}
          </span>
        ))}
        {tool.requiredScopes.map((scope) => (
          <span className="tag" key={scope}>
            {scope}
          </span>
        ))}
      </div>
    </article>
  );
}
