import { Component, type ReactNode } from 'react';
import { AlertTriangle, RefreshCw } from 'lucide-react';
import { Button } from './ui/Button';

interface State {
  error: Error | null;
}

export class ErrorBoundary extends Component<{ children: ReactNode }, State> {
  state: State = { error: null };

  static getDerivedStateFromError(error: Error): State {
    return { error };
  }

  render() {
    if (this.state.error) {
      return (
        <div className="fatal-error" role="alert">
          <span className="empty-icon error-icon">
            <AlertTriangle aria-hidden="true" />
          </span>
          <h1>The console hit an unexpected error</h1>
          <p>{this.state.error.message}</p>
          <Button variant="primary" icon={RefreshCw} onClick={() => window.location.reload()}>
            Reload console
          </Button>
        </div>
      );
    }
    return this.props.children;
  }
}
