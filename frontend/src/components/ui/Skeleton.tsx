import type { CSSProperties } from 'react';
import { classNames } from '@/lib/format';

export function Skeleton({ className, style }: { className?: string; style?: CSSProperties }) {
  return (
    <span
      className={classNames('skeleton skeleton-line', className)}
      style={style}
      aria-hidden="true"
    />
  );
}

export function TableSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <div className="skeleton-table" aria-hidden="true">
      {Array.from({ length: rows }).map((_, index) => (
        <div key={index} className="skeleton-row">
          <span className="skeleton skeleton-line" />
          <span className="skeleton skeleton-line short" />
          <span className="skeleton skeleton-line" />
          <span className="skeleton skeleton-line short" />
        </div>
      ))}
    </div>
  );
}

export function BlockSkeleton({ lines = 3 }: { lines?: number }) {
  return (
    <div aria-hidden="true">
      {Array.from({ length: lines }).map((_, index) => (
        <span
          key={index}
          className="skeleton skeleton-line"
          style={{ width: index === lines - 1 ? '52%' : '100%' }}
        />
      ))}
    </div>
  );
}
