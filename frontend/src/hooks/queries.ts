import { useQuery } from '@tanstack/react-query';
import { adminApi } from '@/lib/api';
import type { AuditQuery, Auth } from '@/lib/types';

export const queryKeys = {
  gateways: (tenant: string) => ['gateways', tenant] as const,
  audit: (tenant: string, query: AuditQuery) => ['audit', tenant, query] as const,
  tools: (tenant: string, gatewayId: string) => ['tools', tenant, gatewayId] as const,
  credential: (tenant: string, gatewayId: string) => ['credential', tenant, gatewayId] as const,
  health: ['health'] as const,
};

export function useGateways(auth: Auth) {
  return useQuery({
    queryKey: queryKeys.gateways(auth.tenant),
    queryFn: () => adminApi.listGateways(auth, 0, 200),
    enabled: Boolean(auth.tenant),
    staleTime: 10_000,
  });
}

export function useAudit(auth: Auth, query: AuditQuery, enabled = true) {
  return useQuery({
    queryKey: queryKeys.audit(auth.tenant, query),
    queryFn: () => adminApi.queryAudit(auth, query),
    enabled: Boolean(auth.tenant) && enabled,
    placeholderData: (previous) => previous,
  });
}

export function useTools(auth: Auth, gatewayId: string | null) {
  return useQuery({
    queryKey: queryKeys.tools(auth.tenant, gatewayId ?? ''),
    queryFn: () => adminApi.listTools(auth, gatewayId as string),
    enabled: Boolean(auth.tenant) && Boolean(gatewayId),
  });
}

export function useGatewayCredential(auth: Auth, gatewayId: string | null, enabled = true) {
  return useQuery({
    queryKey: queryKeys.credential(auth.tenant, gatewayId ?? ''),
    queryFn: () => adminApi.getGatewayCredential(auth, gatewayId as string),
    enabled: Boolean(auth.tenant) && Boolean(gatewayId) && enabled,
  });
}

export function useHealth() {
  return useQuery({
    queryKey: queryKeys.health,
    queryFn: () => adminApi.health(),
    refetchInterval: 30_000,
    retry: false,
    staleTime: 15_000,
  });
}
