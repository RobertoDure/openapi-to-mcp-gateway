import { lazy, Suspense } from 'react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { createBrowserRouter, Navigate, RouterProvider } from 'react-router-dom';
import { AppShell } from '@/components/layout/AppShell';
import { ErrorBoundary } from '@/components/ErrorBoundary';
import { ThemeProvider } from '@/context/ThemeContext';
import { ToastProvider } from '@/context/ToastContext';
import { ConnectionProvider } from '@/context/ConnectionContext';
const OverviewPage = lazy(() =>
  import('@/pages/OverviewPage').then((module) => ({ default: module.OverviewPage })),
);
const GatewaysPage = lazy(() =>
  import('@/pages/GatewaysPage').then((module) => ({ default: module.GatewaysPage })),
);
const AgentsPage = lazy(() =>
  import('@/pages/AgentsPage').then((module) => ({ default: module.AgentsPage })),
);
const AuditPage = lazy(() =>
  import('@/pages/AuditPage').then((module) => ({ default: module.AuditPage })),
);

function RouteFallback() {
  return (
    <div className="route-fallback" aria-label="Loading page">
      <span className="skeleton skeleton-line" />
      <span className="skeleton skeleton-line short" />
    </div>
  );
}

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
      staleTime: 5_000,
    },
    mutations: {
      retry: 0,
    },
  },
});

const router = createBrowserRouter(
  [
    {
      path: '/',
      element: <AppShell />,
      children: [
        { index: true, element: <Navigate to="/overview" replace /> },
        { path: 'overview', element: <OverviewPage /> },
        { path: 'gateways', element: <GatewaysPage /> },
        { path: 'agents', element: <AgentsPage /> },
        { path: 'audit', element: <AuditPage /> },
        { path: 'index.html', element: <Navigate to="/overview" replace /> },
        { path: '*', element: <Navigate to="/overview" replace /> },
      ],
    },
  ],
  { basename: '/admin' },
);

export default function App() {
  return (
    <ErrorBoundary>
      <QueryClientProvider client={queryClient}>
        <ToastProvider>
          <ThemeProvider>
            <ConnectionProvider>
              <Suspense fallback={<RouteFallback />}>
                <RouterProvider router={router} />
              </Suspense>
            </ConnectionProvider>
          </ThemeProvider>
        </ToastProvider>
      </QueryClientProvider>
    </ErrorBoundary>
  );
}
