import type {
  AgentCredentials,
  AuditEntryView,
  AuditQuery,
  Auth,
  CreateGatewayInput,
  GatewayCredentialView,
  GatewayView,
  HealthStatus,
  Page,
  ProblemDetail,
  RefreshReport,
  ToolListView,
  UpdateGatewayCredentialInput,
  UpdateGatewayInput,
} from './types';

let unauthorizedHandler: (() => void) | null = null;

export const setUnauthorizedHandler = (handler: (() => void) | null): void => {
  unauthorizedHandler = handler;
};

export class ApiError extends Error {
  readonly status: number;
  readonly code: string | null;
  readonly detail: string;

  constructor(status: number, detail: string, code: string | null = null) {
    super(detail);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.detail = detail;
  }
}

const errorFrom = (status: number, body: unknown): ApiError => {
  if (body && typeof body === 'object') {
    const problem = body as ProblemDetail;
    return new ApiError(
      status,
      problem.detail || problem.title || `Request failed with ${status}`,
      problem.code ?? null,
    );
  }
  if (typeof body === 'string' && body.trim()) {
    return new ApiError(status, body);
  }
  return new ApiError(status, `Request failed with ${status}`);
};

async function request<T>(path: string, auth: Auth, init: RequestInit = {}): Promise<T> {
  if (!auth.tenant) {
    throw new ApiError(0, 'Set a tenant before calling the admin API.');
  }

  const headers: Record<string, string> = {
    Accept: 'application/json',
    'X-Tenant-Id': auth.tenant,
    ...(init.body ? { 'Content-Type': 'application/json' } : {}),
  };
  if (auth.token) headers.Authorization = `Bearer ${auth.token}`;

  let response: Response;
  try {
    response = await fetch(path, { ...init, headers: { ...headers, ...(init.headers ?? {}) } });
  } catch {
    throw new ApiError(0, 'The gateway is unreachable. Check that it is running.');
  }

  let body: unknown = null;
  if (response.status !== 204) {
    const text = await response.text();
    if (text) {
      const type = response.headers.get('content-type') ?? '';
      if (type.includes('json')) {
        try {
          body = JSON.parse(text);
        } catch {
          body = text;
        }
      } else {
        body = text;
      }
    }
  }

  if (!response.ok) {
    const error = errorFrom(response.status, body);
    if (response.status === 401) unauthorizedHandler?.();
    throw error;
  }
  return body as T;
}

export const adminApi = {
  listGateways(auth: Auth, page = 0, size = 200): Promise<Page<GatewayView>> {
    return request(`/api/v1/gateways?page=${page}&size=${size}`, auth);
  },

  getGateway(auth: Auth, gatewayId: string): Promise<GatewayView> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}`, auth);
  },

  createGateway(auth: Auth, input: CreateGatewayInput): Promise<GatewayView> {
    return request('/api/v1/gateways', auth, {
      method: 'POST',
      body: JSON.stringify(input),
    });
  },

  updateGateway(auth: Auth, gatewayId: string, input: UpdateGatewayInput): Promise<GatewayView> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}`, auth, {
      method: 'PUT',
      body: JSON.stringify(input),
    });
  },

  getGatewayCredential(auth: Auth, gatewayId: string): Promise<GatewayCredentialView> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/credential`, auth);
  },

  updateGatewayCredential(
    auth: Auth,
    gatewayId: string,
    input: UpdateGatewayCredentialInput,
  ): Promise<GatewayCredentialView> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/credential`, auth, {
      method: 'PUT',
      body: JSON.stringify(input),
    });
  },

  deleteGatewayCredential(auth: Auth, gatewayId: string): Promise<void> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/credential`, auth, {
      method: 'DELETE',
    });
  },

  refreshGateway(auth: Auth, gatewayId: string): Promise<RefreshReport> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/refresh`, auth, {
      method: 'POST',
    });
  },

  deleteGateway(auth: Auth, gatewayId: string): Promise<void> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}`, auth, {
      method: 'DELETE',
    });
  },

  listTools(auth: Auth, gatewayId: string): Promise<ToolListView> {
    return request(`/api/v1/gateways/${encodeURIComponent(gatewayId)}/tools`, auth);
  },

  provisionAgent(auth: Auth, input: { name: string; scopes: string[] }): Promise<AgentCredentials> {
    return request('/api/v1/agents', auth, {
      method: 'POST',
      body: JSON.stringify(input),
    });
  },

  queryAudit(auth: Auth, query: AuditQuery): Promise<Page<AuditEntryView>> {
    const params = new URLSearchParams({
      page: String(query.page),
      size: String(query.size),
    });
    if (query.gatewayId) params.set('gatewayId', query.gatewayId);
    if (query.agentId) params.set('agentId', query.agentId);
    if (query.from) params.set('from', query.from);
    if (query.to) params.set('to', query.to);
    return request(`/api/v1/audit?${params.toString()}`, auth);
  },

  async health(): Promise<HealthStatus> {
    try {
      const response = await fetch('/actuator/health', {
        headers: { Accept: 'application/json' },
      });
      if (!response.ok) throw new Error('health');
      return (await response.json()) as HealthStatus;
    } catch {
      throw new ApiError(0, 'Health endpoint unavailable');
    }
  },
};
