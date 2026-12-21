import { useEffect, useId, useRef, type ReactNode } from 'react';
import { createPortal } from 'react-dom';
import { X } from 'lucide-react';
import { classNames } from '@/lib/format';

interface DialogProps {
  open: boolean;
  onClose: () => void;
  title: string;
  eyebrow?: string;
  subtitle?: ReactNode;
  children: ReactNode;
  footer?: ReactNode;
  variant?: 'center' | 'drawer';
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

export function Dialog({
  open,
  onClose,
  title,
  eyebrow,
  subtitle,
  children,
  footer,
  variant = 'center',
  size = 'md',
  className,
}: DialogProps) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();

  useEffect(() => {
    const dialog = ref.current;
    if (!dialog) return;
    if (open && !dialog.open) {
      dialog.showModal();
      document.body.classList.add('dialog-open');
      window.requestAnimationFrame(() => {
        const target = dialog.querySelector<HTMLElement>('input, textarea, select');
        target?.focus();
      });
    } else if (!open && dialog.open) {
      dialog.close();
      document.body.classList.remove('dialog-open');
    }
    return () => {
      if (dialog.open) dialog.close();
      document.body.classList.remove('dialog-open');
    };
  }, [open]);

  if (!open) return null;

  return createPortal(
    <dialog
      ref={ref}
      className={classNames('dialog', `dialog-${variant}`, `dialog-size-${size}`, className)}
      aria-labelledby={titleId}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      onClick={(event) => {
        if (event.target === event.currentTarget) onClose();
      }}
    >
      <div className="dialog-inner">
        <header className="dialog-head">
          <div>
            {eyebrow ? <span className="eyebrow">{eyebrow}</span> : null}
            <h2 id={titleId}>{title}</h2>
            {subtitle ? <p className="dialog-subtitle">{subtitle}</p> : null}
          </div>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close dialog">
            <X aria-hidden="true" />
          </button>
        </header>
        {children}
        {footer ? <footer className="dialog-foot">{footer}</footer> : null}
      </div>
    </dialog>,
    document.body,
  );
}
