import { useMutation, useQueryClient } from '@tanstack/react-query';
import { adminApi } from '@/lib/api';
import type { Auth, CreateGatewayInput } from '@/lib/types';
import { queryKeys } from './queries';

export function useCreateGateway(auth: Auth) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (input: CreateGatewayInput) => adminApi.createGateway(auth, input),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: queryKeys.gateways(auth.tenant) });
    },
  });
}

export function useRefreshGateway(auth: Auth) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (gatewayId: string) => adminApi.refreshGateway(auth, gatewayId),
    onSuccess: (_report, gatewayId) => {
      void queryClient.invalidateQueries({ queryKey: queryKeys.gateways(auth.tenant) });
      void queryClient.invalidateQueries({ queryKey: queryKeys.tools(auth.tenant, gatewayId) });
    },
  });
}

export function useDeleteGateway(auth: Auth) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (gatewayId: string) => adminApi.deleteGateway(auth, gatewayId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: queryKeys.gateways(auth.tenant) });
    },
  });
}

export function useProvisionAgent(auth: Auth) {
  return useMutation({
    mutationFn: (input: { name: string; scopes: string[] }) => adminApi.provisionAgent(auth, input),
  });
}
