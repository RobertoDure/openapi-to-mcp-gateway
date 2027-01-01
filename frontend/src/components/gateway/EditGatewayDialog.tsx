import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { RefreshCw, Save, Trash2 } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useToast } from '@/context/ToastContext';
import {
  useDeleteGatewayCredential,
  useRefreshGateway,
  useUpdateGateway,
  useUpdateGatewayCredential,
} from '@/hooks/mutations';
import { useGatewayCredential } from '@/hooks/queries';
import { ApiError } from '@/lib/api';
import type { CredentialKind, GatewayCredentialView, GatewayView } from '@/lib/types';
import { Button } from '../ui/Button';
import { Dialog } from '../ui/Dialog';
import { Field } from '../ui/Field';

const credentialKinds = ['BEARER', 'API_KEY_HEADER', 'API_KEY_QUERY', 'BASIC'] as const;

const httpUrl = z
  .string()
  .trim()
  .url('Enter a valid URL.')
  .refine((value) => /^https?:\/\//i.test(value), 'Use an http(s) URL.');

const schema = z
  .object({
    name: z
      .string()
      .trim()
      .min(1, 'Name is required.')
      .max(80, 'Keep the name under 80 characters.'),
    baseUrl: httpUrl,
    specUrl: z.union([z.literal(''), httpUrl]),
    kind: z.enum(credentialKinds),
    parameterName: z.string().trim(),
    secret: z.string(),
    refreshTools: z.boolean(),
  })
  .superRefine((values, context) => {
    if (values.kind.startsWith('API_KEY') && !values.parameterName.trim()) {
      context.addIssue({
        code: 'custom',
        path: ['parameterName'],
        message: 'Enter the header or query parameter name.',
      });
    }
  });

type FormValues = z.input<typeof schema>;

const credentialKindLabel: Record<CredentialKind, string> = {
  BEARER: 'Bearer token',
  API_KEY_HEADER: 'API key in header',
  API_KEY_QUERY: 'API key in query string',
  BASIC: 'Basic (username:password)',
};

function defaultParameter(kind: CredentialKind): string {
  if (kind === 'API_KEY_HEADER') return 'X-API-KEY';
  if (kind === 'API_KEY_QUERY') return 'api_key';
  return 'Authorization';
}

function isApiKey(kind: CredentialKind): boolean {
  return kind === 'API_KEY_HEADER' || kind === 'API_KEY_QUERY';
}

function EditGatewayForm({
  gateway,
  credential,
  onClose,
  onUpdated,
}: {
  gateway: GatewayView;
  credential: GatewayCredentialView;
  onClose: () => void;
  onUpdated: (gateway: GatewayView) => void;
}) {
  const { auth } = useConnection();
  const toast = useToast();
  const updateGateway = useUpdateGateway(auth);
  const updateCredential = useUpdateGatewayCredential(auth);
  const deleteCredential = useDeleteGatewayCredential(auth);
  const refresh = useRefreshGateway(auth);
  const [submitError, setSubmitError] = useState<string | null>(null);

  const initialKind = (credential.kind ?? 'BEARER') as CredentialKind;
  const {
    register,
    handleSubmit,
    setValue,
    watch,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      name: gateway.name,
      baseUrl: gateway.baseUrl,
      specUrl: gateway.specUrl ?? '',
      kind: initialKind,
      parameterName: credential.parameterName ?? defaultParameter(initialKind),
      secret: '',
      refreshTools: true,
    },
  });

  const kind = watch('kind') as CredentialKind;
  const pending =
    isSubmitting ||
    updateGateway.isPending ||
    updateCredential.isPending ||
    deleteCredential.isPending ||
    refresh.isPending;

  const submit = handleSubmit(async (values) => {
    setSubmitError(null);
    const secret = values.secret.trim();
    const parameterName = isApiKey(kind) ? values.parameterName.trim() : 'Authorization';
    const credentialChanged =
      !credential.configured ||
      credential.kind !== kind ||
      credential.parameterName !== parameterName ||
      Boolean(secret);

    if (!credential.configured && !secret) {
      setError('secret', { message: 'Enter a secret for this authentication method.' });
      return;
    }

    try {
      const updated = await updateGateway.mutateAsync({
        gatewayId: gateway.gatewayId,
        input: {
          name: values.name.trim(),
          baseUrl: values.baseUrl.trim(),
          specUrl: values.specUrl.trim() ? values.specUrl.trim() : null,
        },
      });

      if (credentialChanged) {
        await updateCredential.mutateAsync({
          gatewayId: gateway.gatewayId,
          input: { kind, parameterName, secret },
        });
      }

      if (values.refreshTools) {
        const report = await refresh.mutateAsync(gateway.gatewayId);
        toast.success(
          'Gateway updated and tools refreshed',
          `${report.added.length} added, ${report.removed.length} removed, ${report.unchanged} unchanged.`,
        );
      } else {
        toast.success('Gateway updated', updated.name);
      }
      onUpdated(updated);
      onClose();
    } catch (error) {
      setSubmitError(error instanceof ApiError ? error.message : 'Could not update the gateway.');
    }
  });

  const removeCredential = async () => {
    setSubmitError(null);
    try {
      await deleteCredential.mutateAsync(gateway.gatewayId);
      toast.success('Stored credential removed', gateway.name);
      onClose();
    } catch (error) {
      setSubmitError(
        error instanceof ApiError ? error.message : 'Could not remove the credential.',
      );
    }
  };

  const changeKind = (next: CredentialKind) => {
    setValue('kind', next, { shouldValidate: true });
    setValue('parameterName', defaultParameter(next), { shouldValidate: true });
  };

  return (
    <form className="form" onSubmit={submit}>
      <Field label="Name" htmlFor="edit-gateway-name" error={errors.name?.message}>
        <input
          id="edit-gateway-name"
          autoComplete="off"
          aria-invalid={Boolean(errors.name)}
          {...register('name')}
        />
      </Field>

      <Field
        label="Base URL"
        htmlFor="edit-base-url"
        error={errors.baseUrl?.message}
        hint="The origin used for upstream API calls."
      >
        <input
          id="edit-base-url"
          type="url"
          autoComplete="off"
          aria-invalid={Boolean(errors.baseUrl)}
          {...register('baseUrl')}
        />
      </Field>

      <Field
        label="Specification URL"
        htmlFor="edit-spec-url"
        error={errors.specUrl?.message}
        hint="Optional. Leave blank to keep using the stored document when refreshing."
      >
        <input
          id="edit-spec-url"
          type="url"
          autoComplete="off"
          placeholder="https://api.example.com/openapi.json"
          aria-invalid={Boolean(errors.specUrl)}
          {...register('specUrl')}
        />
      </Field>

      <div className="form-section">
        <div className="form-section-head">
          <span className="eyebrow">Downstream authentication</span>
        </div>

        {credential.configured ? (
          <div className="credential-note">
            <div>
              <strong>
                {credential.source === 'database'
                  ? 'Stored gateway credential'
                  : 'Environment credential'}
              </strong>
              <span>
                {credential.kind ? credentialKindLabel[credential.kind] : 'Configured'} ·{' '}
                <code>{credential.parameterName}</code>
              </span>
            </div>
            {credential.source === 'configuration' ? (
              <small>
                This credential comes from configuration. Saving a new secret here creates a
                gateway-level override.
              </small>
            ) : (
              <Button
                type="button"
                variant="quiet"
                size="sm"
                icon={Trash2}
                loading={deleteCredential.isPending}
                onClick={() => void removeCredential()}
              >
                Remove stored credential
              </Button>
            )}
          </div>
        ) : (
          <p className="credential-empty">No downstream authentication is configured.</p>
        )}

        <Field label="Authentication type" htmlFor="edit-credential-kind">
          <select
            id="edit-credential-kind"
            value={kind}
            onChange={(event) => changeKind(event.target.value as CredentialKind)}
          >
            {credentialKinds.map((option) => (
              <option key={option} value={option}>
                {credentialKindLabel[option]}
              </option>
            ))}
          </select>
        </Field>

        {isApiKey(kind) ? (
          <Field
            label={kind === 'API_KEY_HEADER' ? 'Header name' : 'Query parameter name'}
            htmlFor="edit-credential-parameter"
            error={errors.parameterName?.message}
          >
            <input
              id="edit-credential-parameter"
              autoComplete="off"
              aria-invalid={Boolean(errors.parameterName)}
              {...register('parameterName')}
            />
          </Field>
        ) : null}

        <Field
          label={kind === 'BASIC' ? 'Basic credentials' : 'Secret / token'}
          htmlFor="edit-credential-secret"
          error={errors.secret?.message}
          hint={
            kind === 'BASIC'
              ? 'Format: username:password.'
              : credential.configured
                ? 'Leave blank to keep the currently configured secret.'
                : 'The secret is stored encrypted and never returned by the API.'
          }
        >
          <input
            id="edit-credential-secret"
            type="password"
            autoComplete="new-password"
            placeholder={
              credential.configured ? 'Leave blank to keep current secret' : 'Enter secret'
            }
            aria-invalid={Boolean(errors.secret)}
            {...register('secret')}
          />
        </Field>
      </div>

      <div className="form-section">
        <div className="form-section-head">
          <span className="eyebrow">Tools</span>
        </div>
        <div className="edit-tools">
          <span>
            <strong>{gateway.toolCount}</strong> derived tools
          </span>
          <label className="checkbox-row">
            <input type="checkbox" {...register('refreshTools')} />
            <span>Refresh tools after saving</span>
          </label>
        </div>
        <small className="muted">
          Refreshing re-imports the specification and replaces the derived operation surface.
        </small>
      </div>

      {submitError ? (
        <p className="form-error" role="alert">
          {submitError}
        </p>
      ) : null}

      <footer className="dialog-foot dialog-foot-inline">
        <Button variant="quiet" onClick={onClose} disabled={pending}>
          Cancel
        </Button>
        <Button type="submit" variant="primary" icon={Save} loading={pending}>
          Save changes
        </Button>
      </footer>
    </form>
  );
}

export function EditGatewayDialog({
  gateway,
  open,
  onClose,
  onUpdated,
}: {
  gateway: GatewayView | null;
  open: boolean;
  onClose: () => void;
  onUpdated: (gateway: GatewayView) => void;
}) {
  const { auth } = useConnection();
  const credential = useGatewayCredential(auth, open ? (gateway?.gatewayId ?? null) : null, open);

  if (!gateway) return null;

  return (
    <Dialog
      open={open}
      onClose={onClose}
      title="Edit gateway"
      eyebrow="Settings"
      subtitle={gateway.name}
      size="lg"
    >
      {credential.isLoading ? (
        <div className="form">
          <p className="muted">Loading authentication settings…</p>
        </div>
      ) : credential.isError ? (
        <div className="form">
          <p className="form-error" role="alert">
            {credential.error instanceof Error
              ? credential.error.message
              : 'Could not load credential settings.'}
          </p>
          <footer className="dialog-foot dialog-foot-inline">
            <Button variant="quiet" onClick={onClose}>
              Close
            </Button>
            <Button icon={RefreshCw} onClick={() => void credential.refetch()}>
              Retry
            </Button>
          </footer>
        </div>
      ) : credential.data ? (
        <EditGatewayForm
          key={gateway.gatewayId}
          gateway={gateway}
          credential={credential.data}
          onClose={onClose}
          onUpdated={onUpdated}
        />
      ) : null}
    </Dialog>
  );
}
