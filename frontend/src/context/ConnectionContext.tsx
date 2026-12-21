import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { useQueryClient } from '@tanstack/react-query';
import { adminApi, ApiError, setUnauthorizedHandler } from '@/lib/api';
import { storage } from '@/lib/storage';
import type { Auth } from '@/lib/types';
import { useToast } from './ToastContext';

interface ConnectionContextValue {
  auth: Auth;
  connected: boolean;
  checking: boolean;
  dialogOpen: boolean;
  openDialog: () => void;
  closeDialog: () => void;
  save: (auth: Auth) => Promise<void>;
  clear: () => void;
}

const ConnectionContext = createContext<ConnectionContextValue | null>(null);

const initialTenant = (): string => {
  const fromQuery = new URLSearchParams(window.location.search).get('tenant')?.trim();
  if (fromQuery) {
    storage.set('tenant', fromQuery);
    return fromQuery;
  }
  return storage.get('tenant');
};

export function ConnectionProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState(() => storage.get('token'));
  const [tenant, setTenant] = useState(initialTenant);
  const [connected, setConnected] = useState(false);
  const [checking, setChecking] = useState(false);
  const [dialogOpen, setDialogOpen] = useState(() => !initialTenant());
  const toast = useToast();
  const queryClient = useQueryClient();

  const auth = useMemo<Auth>(() => ({ token, tenant }), [token, tenant]);

  // The tenant query parameter is a convenience for local hand-off; do not keep it
  // in the address bar after the first read.
  useEffect(() => {
    const url = new URL(window.location.href);
    if (url.searchParams.has('tenant')) {
      url.searchParams.delete('tenant');
      window.history.replaceState({}, '', url.pathname + url.search + url.hash);
    }
  }, []);

  useEffect(() => {
    let active = true;
    if (!tenant) {
      setConnected(false);
      setDialogOpen(true);
      return () => {
        active = false;
      };
    }
    setChecking(true);
    adminApi
      .listGateways({ token, tenant }, 0, 1)
      .then(() => {
        if (active) setConnected(true);
      })
      .catch((error: unknown) => {
        if (!active) return;
        setConnected(false);
        if (error instanceof ApiError && error.status === 401) setDialogOpen(true);
      })
      .finally(() => {
        if (active) setChecking(false);
      });
    return () => {
      active = false;
    };
  }, [token, tenant]);

  useEffect(() => {
    setUnauthorizedHandler(() => {
      setConnected(false);
      setDialogOpen(true);
      toast.error('Session rejected', 'Open Connection and paste a fresh admin JWT.');
    });
    return () => setUnauthorizedHandler(null);
  }, [toast]);

  const save = useCallback(
    async (next: Auth) => {
      await adminApi.listGateways(next, 0, 1);
      storage.set('token', next.token);
      storage.set('tenant', next.tenant);
      setToken(next.token);
      setTenant(next.tenant);
      setConnected(true);
      setDialogOpen(false);
      queryClient.clear();
    },
    [queryClient],
  );

  const clear = useCallback(() => {
    storage.remove('token');
    storage.remove('tenant');
    setToken('');
    setTenant('');
    setConnected(false);
    setDialogOpen(true);
    queryClient.clear();
  }, [queryClient]);

  const value = useMemo<ConnectionContextValue>(
    () => ({
      auth,
      connected,
      checking,
      dialogOpen,
      openDialog: () => setDialogOpen(true),
      closeDialog: () => setDialogOpen(false),
      save,
      clear,
    }),
    [auth, checking, clear, connected, dialogOpen, save],
  );

  return <ConnectionContext.Provider value={value}>{children}</ConnectionContext.Provider>;
}

export function useConnection(): ConnectionContextValue {
  const context = useContext(ConnectionContext);
  if (!context) throw new Error('useConnection must be used inside ConnectionProvider');
  return context;
}
