import type { GatewayView } from '@/lib/types';
import { Button } from '../ui/Button';
import { Field } from '../ui/Field';

export interface AuditFilterValues {
  gatewayId: string;
  agentId: string;
  from: string;
  to: string;
}

export function AuditFilters({
  gateways,
  values,
  onChange,
  onApply,
  onReset,
  loading,
}: {
  gateways: GatewayView[];
  values: AuditFilterValues;
  onChange: (values: AuditFilterValues) => void;
  onApply: () => void;
  onReset: () => void;
  loading: boolean;
}) {
  const update = (key: keyof AuditFilterValues, value: string) =>
    onChange({ ...values, [key]: value });

  return (
    <form
      className="card filter-card"
      onSubmit={(event) => {
        event.preventDefault();
        onApply();
      }}
    >
      <Field label="Gateway" htmlFor="audit-gateway" className="compact">
        <select
          id="audit-gateway"
          value={values.gatewayId}
          onChange={(event) => update('gatewayId', event.target.value)}
        >
          <option value="">All gateways</option>
          {gateways.map((gateway) => (
            <option key={gateway.gatewayId} value={gateway.gatewayId}>
              {gateway.name}
            </option>
          ))}
        </select>
      </Field>
      <Field label="Agent ID" htmlFor="audit-agent" className="compact">
        <input
          id="audit-agent"
          value={values.agentId}
          onChange={(event) => update('agentId', event.target.value)}
          placeholder="UUID"
          autoComplete="off"
        />
      </Field>
      <Field label="From" htmlFor="audit-from" className="compact">
        <input
          id="audit-from"
          type="datetime-local"
          value={values.from}
          onChange={(event) => update('from', event.target.value)}
        />
      </Field>
      <Field label="To" htmlFor="audit-to" className="compact">
        <input
          id="audit-to"
          type="datetime-local"
          value={values.to}
          onChange={(event) => update('to', event.target.value)}
        />
      </Field>
      <div className="filter-actions">
        <Button type="submit" variant="primary" loading={loading}>
          Apply
        </Button>
        <Button variant="quiet" onClick={onReset} disabled={loading}>
          Reset
        </Button>
      </div>
    </form>
  );
}
