import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { KeyRound } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useToast } from '@/context/ToastContext';
import { useProvisionAgent } from '@/hooks/mutations';
import { ApiError } from '@/lib/api';
import type { AgentCredentials } from '@/lib/types';
import { Button } from '../ui/Button';
import { Field } from '../ui/Field';

const schema = z.object({
  name: z.string().trim().min(1, 'Name is required.').max(80, 'Keep the name under 80 characters.'),
  scopes: z.string().optional().default(''),
});

type FormValues = z.input<typeof schema>;

const PRESETS = [
  { label: 'Petstore', value: 'read:pets,write:pets' },
  { label: 'Read + write', value: 'pets:read,pets:write' },
  { label: 'Admin', value: 'admin' },
];

export function AgentForm({
  onProvisioned,
}: {
  onProvisioned: (credentials: AgentCredentials) => void;
}) {
  const { auth } = useConnection();
  const toast = useToast();
  const provision = useProvisionAgent(auth);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    setValue,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', scopes: '' },
  });

  const submit = handleSubmit(async (values) => {
    setSubmitError(null);
    try {
      const scopes = (values.scopes ?? '')
        .split(',')
        .map((scope) => scope.trim())
        .filter(Boolean);
      const credentials = await provision.mutateAsync({ name: values.name.trim(), scopes });
      toast.success('Agent provisioned', 'Copy the key now; it is shown once.');
      onProvisioned(credentials);
      reset();
    } catch (error) {
      setSubmitError(error instanceof ApiError ? error.message : 'Could not provision the agent.');
    }
  });

  return (
    <form className="form" onSubmit={submit}>
      <Field label="Name" htmlFor="agent-name" error={errors.name?.message}>
        <input
          id="agent-name"
          placeholder="research-assistant"
          autoComplete="off"
          aria-invalid={Boolean(errors.name)}
          {...register('name')}
        />
      </Field>
      <Field
        label="Scopes"
        htmlFor="agent-scopes"
        error={errors.scopes?.message}
        hint="Comma-separated. An operation is visible only when every required scope is present."
      >
        <input
          id="agent-scopes"
          placeholder="read:pets, write:pets"
          autoComplete="off"
          {...register('scopes')}
        />
      </Field>
      <div className="chip-row" aria-label="Scope presets">
        {PRESETS.map((preset) => (
          <button
            key={preset.label}
            type="button"
            className="chip"
            onClick={() => setValue('scopes', preset.value)}
          >
            {preset.label}
          </button>
        ))}
      </div>
      {submitError ? (
        <p className="form-error" role="alert">
          {submitError}
        </p>
      ) : null}
      <Button type="submit" variant="primary" icon={KeyRound} loading={provision.isPending}>
        Create agent
      </Button>
    </form>
  );
}
