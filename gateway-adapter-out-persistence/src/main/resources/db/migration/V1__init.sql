-- OpenAPI MCP Gateway, version 1.
create table tenant (
  id uuid primary key,
  name text not null,
  created_at timestamptz not null
);

create table gateway (
  id uuid primary key,
  tenant_id uuid not null,
  name text not null,
  spec_url text,
  spec_document text not null,
  spec_hash text not null,
  base_url text not null,
  status text not null,
  created_at timestamptz not null,
  updated_at timestamptz not null
);
create index idx_gateway_tenant on gateway (tenant_id);
create unique index uq_gateway_tenant_name on gateway (tenant_id, name);

create table operation (
  id bigserial primary key,
  gateway_id uuid not null references gateway (id) on delete cascade,
  operation_key text not null,
  operation_id text,
  method text not null,
  path text not null,
  summary text,
  description text,
  tags_json jsonb not null default '[]'::jsonb,
  parameters_json jsonb not null default '[]'::jsonb,
  request_body_json jsonb,
  responses_json jsonb not null default '{}'::jsonb,
  scopes_json jsonb not null default '[]'::jsonb,
  deprecated boolean not null default false,
  unique (gateway_id, operation_key)
);
create index idx_operation_gateway on operation (gateway_id);

create table tool_group (
  id bigserial primary key,
  gateway_id uuid not null references gateway (id) on delete cascade,
  name text not null,
  description text,
  members_json jsonb not null default '[]'::jsonb,
  unique (gateway_id, name)
);

create table agent_client (
  id uuid primary key,
  tenant_id uuid not null,
  name text not null,
  scopes_json jsonb not null default '[]'::jsonb,
  api_key_hash text not null unique,
  created_at timestamptz not null
);
create index idx_agent_tenant on agent_client (tenant_id);

create table upstream_credential (
  id uuid primary key,
  gateway_id uuid not null references gateway (id) on delete cascade,
  kind text not null,
  parameter_name text not null,
  ciphertext bytea not null,
  created_at timestamptz not null,
  unique (gateway_id)
);

create table audit_event (
  id uuid primary key,
  tenant_id uuid not null,
  agent_id uuid,
  gateway_id uuid not null,
  tool_name text not null,
  occurred_at timestamptz not null,
  latency_millis bigint not null,
  outcome text not null,
  request_fingerprint text not null
);
create index idx_audit_gateway_time on audit_event (gateway_id, occurred_at desc);
create index idx_audit_agent_time on audit_event (agent_id, occurred_at desc);

create table spec_import (
  id bigserial primary key,
  gateway_id uuid not null references gateway (id) on delete cascade,
  spec_hash text not null,
  source text not null,
  imported_at timestamptz not null,
  warnings_json jsonb not null default '[]'::jsonb
);
create index idx_spec_import_gateway on spec_import (gateway_id, imported_at desc);
