import type { ReactNode } from 'react';
import { classNames } from '@/lib/format';

export type BadgeTone = 'neutral' | 'success' | 'danger' | 'warn' | 'info' | 'brand';

export function Badge({
  tone = 'neutral',
  dot = false,
  children,
  className,
}: {
  tone?: BadgeTone;
  dot?: boolean;
  children: ReactNode;
  className?: string;
}) {
  return (
    <span className={classNames('badge', tone !== 'neutral' && `badge-${tone}`, className)}>
      {dot ? <span className="dot" /> : null}
      {children}
    </span>
  );
}

export function StatusBadge({ status }: { status: string }) {
  const tone: BadgeTone = status === 'READY' ? 'success' : status === 'FAILED' ? 'danger' : 'info';
  return (
    <Badge tone={tone} dot>
      {status === 'READY' ? 'Ready' : status === 'FAILED' ? 'Failed' : status}
    </Badge>
  );
}

export function OutcomeBadge({ outcome }: { outcome: string }) {
  const tone: BadgeTone =
    outcome === 'SUCCESS'
      ? 'success'
      : outcome === 'THROTTLED' || outcome === 'INVALID_ARGUMENTS'
        ? 'warn'
        : ['SCOPE_DENIED', 'NOT_FOUND', 'UPSTREAM_ERROR', 'UPSTREAM_UNAVAILABLE'].includes(outcome)
          ? 'danger'
          : 'neutral';
  return <Badge tone={tone}>{outcome}</Badge>;
}
