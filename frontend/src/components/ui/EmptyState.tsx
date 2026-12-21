import type { LucideIcon } from 'lucide-react';
import type { ReactNode } from 'react';

export function EmptyState({
  icon: Icon,
  title,
  description,
  action,
  compact = false,
}: {
  icon: LucideIcon;
  title: string;
  description: string;
  action?: ReactNode;
  compact?: boolean;
}) {
  return (
    <div className={compact ? 'empty empty-compact' : 'empty'}>
      <span className="empty-icon">
        <Icon aria-hidden="true" />
      </span>
      <h4>{title}</h4>
      <p>{description}</p>
      {action}
    </div>
  );
}
