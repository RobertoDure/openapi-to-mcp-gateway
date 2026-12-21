import { AlertTriangle, RefreshCw } from 'lucide-react';
import { Button } from './Button';

export function ErrorState({
  title = 'Something went wrong',
  message,
  onRetry,
}: {
  title?: string;
  message: string;
  onRetry?: () => void;
}) {
  return (
    <div className="empty" role="alert">
      <span className="empty-icon error-icon">
        <AlertTriangle aria-hidden="true" />
      </span>
      <h4>{title}</h4>
      <p>{message}</p>
      {onRetry ? (
        <Button variant="ghost" icon={RefreshCw} onClick={onRetry}>
          Try again
        </Button>
      ) : null}
    </div>
  );
}
