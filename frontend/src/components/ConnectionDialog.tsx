import { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { ShieldCheck } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useToast } from '@/context/ToastContext';
import { ApiError } from '@/lib/api';
import { Button } from './ui/Button';
import { Dialog } from './ui/Dialog';
import { Field } from './ui/Field';

const schema = z.object({
  token: z.string().optional().default(''),
  tenant: z
    .string()
    .trim()
    .regex(
      /^[0-9a-fA-F-]{36}$/,
      'Enter a UUID tenant id, for example 00000000-0000-0000-0000-000000000001.',
    ),
});

type FormValues = z.input<typeof schema>;

export function ConnectionDialog() {
  const { auth, connected, dialogOpen, closeDialog, save, clear } = useConnection();
  const toast = useToast();
  const [submitError, setSubmitError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { token: auth.token, tenant: auth.tenant },
  });

  useEffect(() => {
    if (dialogOpen) {
      setSubmitError(null);
      reset({ token: auth.token, tenant: auth.tenant });
    }
  }, [auth, dialogOpen, reset]);

  const submit = handleSubmit(async (values) => {
    setSubmitError(null);
    try {
      await save({ token: values.token?.trim() ?? '', tenant: values.tenant.trim() });
      toast.success('Connected', 'The admin API is reachable with this tenant.');
    } catch (error) {
      setSubmitError(
        error instanceof ApiError && error.status === 401
          ? 'Rejected: the JWT is missing, expired, or signed with another secret.'
          : error instanceof Error
            ? error.message
            : 'Could not connect.',
      );
    }
  });

  return (
    <Dialog open={dialogOpen} onClose={closeDialog} title="Connect the console" eyebrow="Access">
      <p className="dialog-lead">
        The admin API uses an HS256 JWT and an <code>X-Tenant-Id</code> header. The MCP endpoint
        uses a separate agent key.
      </p>
      <form className="form" onSubmit={submit}>
        <Field
          label="Admin JWT"
          htmlFor="admin-token"
          hint={
            <>
              Generate one with <code>scripts/dev-jwt.sh</code>. Stored in this browser only.
            </>
          }
        >
          <textarea
            id="admin-token"
            rows={3}
            placeholder="eyJhbGciOiJIUzI1NiIs…"
            spellCheck={false}
            {...register('token')}
          />
        </Field>
        <Field
          label="Tenant ID"
          htmlFor="tenant-id"
          error={errors.tenant?.message}
          hint={
            <>
              Sent as <code>X-Tenant-Id</code> on every admin request.
            </>
          }
        >
          <input
            id="tenant-id"
            placeholder="00000000-0000-0000-0000-000000000001"
            autoComplete="off"
            aria-invalid={Boolean(errors.tenant)}
            {...register('tenant')}
          />
        </Field>

        <div className={connected ? 'connection-status ok' : 'connection-status'}>
          <span className={connected ? 'dot ok' : 'dot warn'} />
          <span>{connected ? 'Admin API reachable with this tenant.' : 'Not tested yet.'}</span>
        </div>
        {submitError ? (
          <p className="form-error" role="alert">
            {submitError}
          </p>
        ) : null}

        <footer className="dialog-foot dialog-foot-inline">
          <Button
            variant="quiet"
            onClick={() => {
              clear();
              reset({ token: '', tenant: '' });
              setSubmitError(null);
            }}
          >
            Clear
          </Button>
          <Button type="submit" variant="primary" icon={ShieldCheck} loading={isSubmitting}>
            Save &amp; test
          </Button>
        </footer>
      </form>
    </Dialog>
  );
}
