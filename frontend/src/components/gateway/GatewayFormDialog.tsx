import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Plus, UploadCloud } from 'lucide-react';
import { useConnection } from '@/context/ConnectionContext';
import { useToast } from '@/context/ToastContext';
import { useCreateGateway } from '@/hooks/mutations';
import { ApiError } from '@/lib/api';
import { Button } from '../ui/Button';
import { Dialog } from '../ui/Dialog';
import { Field } from '../ui/Field';

const schema = z
  .object({
    name: z
      .string()
      .trim()
      .min(1, 'Name is required.')
      .max(80, 'Keep the name under 80 characters.'),
    source: z.enum(['url', 'inline']),
    specUrl: z.string().optional(),
    specDocument: z.string().optional(),
  })
  .superRefine((values, context) => {
    if (values.source === 'url' && !values.specUrl?.trim()) {
      context.addIssue({
        code: 'custom',
        path: ['specUrl'],
        message: 'Enter a specification URL.',
      });
    }
    if (values.source === 'inline' && !values.specDocument?.trim()) {
      context.addIssue({
        code: 'custom',
        path: ['specDocument'],
        message: 'Paste or upload an OpenAPI document.',
      });
    }
  });

type FormValues = z.input<typeof schema>;

export function GatewayFormDialog({
  open,
  onClose,
  onCreated,
}: {
  open: boolean;
  onClose: () => void;
  onCreated: () => void;
}) {
  const { auth } = useConnection();
  const toast = useToast();
  const createGateway = useCreateGateway(auth);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [dragging, setDragging] = useState(false);
  const {
    register,
    handleSubmit,
    reset,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', source: 'url', specUrl: '', specDocument: '' },
  });

  const source = watch('source');

  const submit = handleSubmit(async (values) => {
    setSubmitError(null);
    try {
      const name = values.name.trim();
      const input =
        values.source === 'url'
          ? { name, specUrl: (values.specUrl ?? '').trim() }
          : { name, specDocument: (values.specDocument ?? '').trim() };
      const gateway = await createGateway.mutateAsync(input);
      toast.success('Gateway registered', `${gateway.name} exposes ${gateway.toolCount} tools.`);
      reset();
      onCreated();
      onClose();
    } catch (error) {
      setSubmitError(error instanceof ApiError ? error.message : 'Could not register the gateway.');
    }
  });

  const loadFile = async (file: File | undefined) => {
    if (!file) return;
    const text = await file.text();
    setValue('specDocument', text, { shouldValidate: true });
    setValue('source', 'inline');
    toast.info('Document loaded', file.name);
  };

  return (
    <Dialog open={open} onClose={onClose} title="Register a gateway" eyebrow="Import" size="lg">
      <form className="form" onSubmit={submit}>
        <Field label="Name" htmlFor="gateway-name" error={errors.name?.message}>
          <input
            id="gateway-name"
            placeholder="petstore"
            autoComplete="off"
            aria-invalid={Boolean(errors.name)}
            {...register('name')}
          />
        </Field>

        <div className="segmented" role="tablist" aria-label="Specification source">
          <button
            type="button"
            role="tab"
            aria-selected={source === 'url'}
            className={`seg ${source === 'url' ? 'is-active' : ''}`}
            onClick={() => setValue('source', 'url', { shouldValidate: true })}
          >
            From URL
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={source === 'inline'}
            className={`seg ${source === 'inline' ? 'is-active' : ''}`}
            onClick={() => setValue('source', 'inline', { shouldValidate: true })}
          >
            Paste document
          </button>
        </div>

        {source === 'url' ? (
          <Field
            label="Specification URL"
            htmlFor="spec-url"
            error={errors.specUrl?.message}
            hint={
              <>
                The host must be public and, when configured, on{' '}
                <code>GATEWAY_SPEC_ALLOWED_HOSTS</code>.
              </>
            }
          >
            <input
              id="spec-url"
              type="url"
              placeholder="https://petstore3.swagger.io/api/v3/openapi.json"
              autoComplete="off"
              aria-invalid={Boolean(errors.specUrl)}
              {...register('specUrl')}
            />
          </Field>
        ) : (
          <>
            <Field
              label="OpenAPI document"
              htmlFor="spec-document"
              error={errors.specDocument?.message}
              hint="JSON or YAML. References are resolved at import."
            >
              <textarea
                id="spec-document"
                rows={10}
                placeholder='{ "openapi": "3.0.3", … }'
                spellCheck={false}
                aria-invalid={Boolean(errors.specDocument)}
                {...register('specDocument')}
              />
            </Field>
            <label
              className={`file-drop ${dragging ? 'is-drag' : ''}`}
              onDragOver={(event) => {
                event.preventDefault();
                setDragging(true);
              }}
              onDragLeave={() => setDragging(false)}
              onDrop={(event) => {
                event.preventDefault();
                setDragging(false);
                void loadFile(event.dataTransfer.files[0]);
              }}
            >
              <input
                type="file"
                accept=".json,.yaml,.yml,application/json,text/yaml"
                onChange={(event) => void loadFile(event.target.files?.[0])}
              />
              <UploadCloud aria-hidden="true" />
              <span>
                <strong>Choose a file</strong>
                <small>or drop a .json / .yaml document</small>
              </span>
            </label>
          </>
        )}

        {submitError ? (
          <p className="form-error" role="alert">
            {submitError}
          </p>
        ) : null}

        <footer className="dialog-foot dialog-foot-inline">
          <Button variant="quiet" onClick={onClose} disabled={isSubmitting}>
            Cancel
          </Button>
          <Button type="submit" variant="primary" icon={Plus} loading={isSubmitting}>
            Register
          </Button>
        </footer>
      </form>
    </Dialog>
  );
}
