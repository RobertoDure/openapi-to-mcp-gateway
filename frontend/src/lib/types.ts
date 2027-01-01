export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface GatewayView {
  gatewayId: string;
  tenantId: string;
  name: string;
  specUrl: string | null;
  baseUrl: string;
  status: 'READY' | 'IMPORTING' | 'FAILED' | string;
  specHash: string;
  toolCount: number;
  createdAt: string;
  updatedAt: string;
}

export type CredentialKind = 'BEARER' | 'API_KEY_HEADER' | 'API_KEY_QUERY' | 'BASIC';

export interface GatewayCredentialView {
  configured: boolean;
  kind: CredentialKind | null;
  parameterName: string | null;
  source: 'database' | 'configuration' | null;
  storedAt: string | null;
}

export interface UpdateGatewayInput {
  name: string;
  baseUrl: string;
  specUrl: string | null;
}

export interface UpdateGatewayCredentialInput {
  kind: CredentialKind;
  parameterName: string;
  secret: string;
}

export interface ToolView {
  name: string;
  description: string | null;
  inputSchema: Record<string, unknown>;
  mutating: boolean;
  tags: string[];
  group: string | null;
  requiredScopes: string[];
}

export interface ToolGroupView {
  name: string;
  description: string | null;
  tools: string[];
}

export interface ToolListView {
  mode: 'FLAT' | 'GROUPED' | string;
  tools: ToolView[];
  groups: ToolGroupView[];
  searchEnabled: boolean;
  estimatedTokens: number;
}

export interface RefreshReport {
  gatewayId: string;
  specHash: string;
  added: string[];
  removed: string[];
  unchanged: number;
}

export interface AgentCredentials {
  agentId: string;
  name: string;
  apiKey: string;
  scopes: string[];
}

export interface AuditEntryView {
  id: string;
  tenantId: string;
  agentId: string | null;
  gatewayId: string;
  toolName: string;
  occurredAt: string;
  latencyMillis: number;
  outcome: string;
  requestFingerprint: string;
}

export interface HealthStatus {
  status: 'UP' | 'DOWN' | 'DEGRADED' | string;
  components?: Record<string, unknown>;
}

export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  code?: string;
}

export interface AuditQuery {
  page: number;
  size: number;
  gatewayId?: string;
  agentId?: string;
  from?: string;
  to?: string;
}

export interface Auth {
  token: string;
  tenant: string;
}

export type CreateGatewayInput =
  | { name: string; specUrl: string; specDocument?: never }
  | { name: string; specDocument: string; specUrl?: never };
