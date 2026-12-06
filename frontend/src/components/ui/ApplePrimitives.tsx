'use client';

import React, { useEffect } from 'react';
import { cn } from '@/lib/utils';
import { ChevronDown, Loader2, Search, X } from 'lucide-react';

export interface AppleButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  label?: string;
  variant?: 'primary' | 'secondary' | 'tinted' | 'ghost' | 'destructive';
  size?: 'sm' | 'md' | 'lg';
  icon?: React.ReactNode;
  isLoading?: boolean;
  fullWidth?: boolean;
}

export function AppleButton({
  label,
  children,
  variant = 'secondary',
  size = 'md',
  icon,
  isLoading = false,
  fullWidth = false,
  disabled,
  className,
  type = 'button',
  ...rest
}: AppleButtonProps) {
  const isDisabled = disabled || isLoading;

  const variantClasses: Record<NonNullable<AppleButtonProps['variant']>, string> = {
    primary:
      'bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--on-accent)] shadow-sm border border-transparent',
    secondary:
      'bg-[var(--surface-secondary)] hover:bg-[var(--surface-pressed)] text-[var(--label-primary)] border border-[var(--separator)]',
    tinted:
      'bg-[var(--accent-soft)] hover:opacity-90 text-[var(--accent-text)] border border-transparent',
    ghost:
      'bg-transparent hover:bg-[var(--surface-hover)] text-[var(--label-primary)] border border-transparent',
    destructive:
      'bg-[var(--status-danger)] hover:opacity-90 text-white shadow-sm border border-transparent',
  };

  const sizeClasses: Record<NonNullable<AppleButtonProps['size']>, string> = {
    sm: 'min-h-[44px] md:min-h-[32px] px-3 text-[13px] rounded-[10px] gap-1.5',
    md: 'min-h-[44px] md:min-h-[38px] px-4 text-[14px] rounded-[12px] gap-2',
    lg: 'min-h-[48px] px-5 text-[15px] rounded-[14px] gap-2',
  };

  return (
    <button
      type={type}
      disabled={isDisabled}
      className={cn(
        'apple-focus inline-flex items-center justify-center font-semibold tracking-tight transition-colors select-none cursor-pointer disabled:opacity-45 disabled:cursor-not-allowed whitespace-nowrap',
        variantClasses[variant],
        sizeClasses[size],
        fullWidth && 'w-full',
        className
      )}
      {...rest}
    >
      {isLoading ? (
        <Loader2 className="w-4 h-4 animate-spin shrink-0" aria-hidden="true" />
      ) : (
        icon && <span className="shrink-0 inline-flex items-center">{icon}</span>
      )}
      {(label || children) && <span>{label ?? children}</span>}
    </button>
  );
}

export interface AppleIconButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  label: string;
  icon: React.ReactNode;
  variant?: 'primary' | 'secondary' | 'ghost' | 'glass' | 'destructive';
  size?: 'sm' | 'md';
  isLoading?: boolean;
}

export function AppleIconButton({
  label,
  icon,
  variant = 'ghost',
  size = 'md',
  isLoading = false,
  disabled,
  className,
  title,
  type = 'button',
  ...rest
}: AppleIconButtonProps) {
  const variantClasses: Record<NonNullable<AppleIconButtonProps['variant']>, string> = {
    primary: 'bg-[var(--accent)] hover:bg-[var(--accent-hover)] text-[var(--on-accent)]',
    secondary:
      'bg-[var(--surface-secondary)] hover:bg-[var(--surface-pressed)] text-[var(--label-primary)] border border-[var(--separator)]',
    ghost: 'bg-transparent hover:bg-[var(--surface-hover)] text-[var(--label-secondary)] hover:text-[var(--label-primary)]',
    glass: 'liquid-glass-clear hover:opacity-90 text-white',
    destructive:
      'bg-[var(--status-danger-soft)] hover:opacity-90 text-[var(--status-danger)]',
  };

  const sizeClasses: Record<NonNullable<AppleIconButtonProps['size']>, string> = {
    sm: 'min-h-[44px] min-w-[44px] md:min-h-[32px] md:min-w-[32px] p-2 md:p-1.5 rounded-[10px]',
    md: 'min-h-[44px] min-w-[44px] md:min-h-[38px] md:min-w-[38px] p-2.5 md:p-2 rounded-[12px]',
  };

  return (
    <button
      type={type}
      aria-label={label}
      title={title ?? label}
      disabled={disabled || isLoading}
      className={cn(
        'apple-focus inline-flex items-center justify-center shrink-0 transition-colors cursor-pointer disabled:opacity-40 disabled:cursor-not-allowed',
        variantClasses[variant],
        sizeClasses[size],
        className
      )}
      {...rest}
    >
      {isLoading ? <Loader2 className="w-4 h-4 animate-spin" aria-hidden="true" /> : icon}
    </button>
  );
}

export interface BadgeOption {
  label: string;
  variant?: 'neutral' | 'accent' | 'success' | 'info' | 'warning' | 'danger';
  icon?: React.ReactNode;
  className?: string;
}

export function AppleBadge({
  label,
  variant = 'neutral',
  icon,
  className,
}: BadgeOption) {
  const styles: Record<NonNullable<BadgeOption['variant']>, string> = {
    neutral: 'bg-[var(--surface-secondary)] text-[var(--label-secondary)] border-[var(--separator)]',
    accent: 'bg-[var(--accent-soft)] text-[var(--accent-text)] border-transparent',
    success: 'bg-[var(--status-success-soft)] text-[var(--status-success)] border-transparent',
    info: 'bg-[var(--status-info-soft)] text-[var(--status-info)] border-transparent',
    warning: 'bg-[var(--status-warning-soft)] text-[var(--status-warning)] border-transparent',
    danger: 'bg-[var(--status-danger-soft)] text-[var(--status-danger)] border-transparent',
  };

  return (
    <span
      className={cn(
        'inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] font-semibold leading-tight border tabular-nums',
        styles[variant],
        className
      )}
    >
      {icon && <span className="shrink-0 inline-flex items-center">{icon}</span>}
      <span>{label}</span>
    </span>
  );
}

export interface SegmentedOption<T extends string> {
  value: T;
  label: string;
  icon?: React.ReactNode;
  badge?: string | number;
  hideLabelOnMobile?: boolean;
}

export function AppleSegmentedControl<T extends string>({
  options,
  value,
  onChange,
  ariaLabel,
  size = 'md',
  className,
}: {
  options: SegmentedOption<T>[];
  value: T;
  onChange: (val: T) => void;
  ariaLabel: string;
  size?: 'sm' | 'md';
  className?: string;
}) {
  return (
    <div
      role="tablist"
      aria-label={ariaLabel}
      className={cn(
        'inline-flex items-center p-1 rounded-[12px] bg-[var(--surface-secondary)] border border-[var(--separator)] gap-0.5',
        className
      )}
    >
      {options.map((opt) => {
        const active = opt.value === value;
        return (
          <button
            key={opt.value}
            type="button"
            role="tab"
            aria-selected={active}
            aria-label={opt.label}
            title={opt.label}
            onClick={() => onChange(opt.value)}
            className={cn(
              'apple-focus inline-flex items-center justify-center gap-1.5 font-semibold rounded-[9px] transition-all cursor-pointer whitespace-nowrap',
              size === 'sm'
                ? 'min-h-[36px] md:min-h-[28px] px-2.5 text-[12px]'
                : 'min-h-[40px] md:min-h-[32px] px-3 text-[13px]',
              active
                ? 'bg-[var(--surface-card)] text-[var(--label-primary)] shadow-sm'
                : 'text-[var(--label-secondary)] hover:text-[var(--label-primary)]'
            )}
          >
            {opt.icon && <span className="shrink-0 inline-flex items-center">{opt.icon}</span>}
            <span className={opt.hideLabelOnMobile ? 'hidden sm:inline' : ''}>
              {opt.label}
            </span>
            {opt.badge !== undefined && opt.badge !== 0 && (
              <span
                className={cn(
                  'px-1.5 py-0.2 rounded-full text-[11px] font-mono tabular-nums',
                  active
                    ? 'bg-[var(--accent-soft)] text-[var(--accent-text)]'
                    : 'bg-[var(--surface-hover)] text-[var(--label-tertiary)]'
                )}
              >
                {opt.badge}
              </span>
            )}
          </button>
        );
      })}
    </div>
  );
}

export function AppleSearchField({
  value,
  onChange,
  placeholder = 'Search...',
  ariaLabel = 'Search',
  onEnter,
  className,
}: {
  value: string;
  onChange: (val: string) => void;
  placeholder?: string;
  ariaLabel?: string;
  onEnter?: () => void;
  className?: string;
}) {
  return (
    <div className={cn('relative flex items-center', className)}>
      <Search
        className="w-4 h-4 text-[var(--label-tertiary)] absolute left-3 pointer-events-none"
        aria-hidden="true"
      />
      <input
        type="search"
        aria-label={ariaLabel}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onKeyDown={(e) => {
          if (e.key === 'Enter' && onEnter) {
            e.preventDefault();
            onEnter();
          }
        }}
        placeholder={placeholder}
        className="apple-focus w-full min-h-[44px] md:min-h-[36px] pl-9 pr-9 rounded-[12px] bg-[var(--surface-secondary)] border border-[var(--separator)] text-[14px] text-[var(--label-primary)] placeholder:text-[var(--label-tertiary)] transition-colors"
      />
      {value && (
        <button
          type="button"
          onClick={() => onChange('')}
          aria-label="Clear search"
          className="apple-focus absolute right-1.5 w-8 h-8 md:w-6 md:h-6 rounded-full flex items-center justify-center text-[var(--label-tertiary)] hover:text-[var(--label-primary)] hover:bg-[var(--surface-hover)] cursor-pointer"
        >
          <X className="w-3.5 h-3.5" />
        </button>
      )}
    </div>
  );
}

export interface SelectOption<T extends string = string> {
  label: string;
  value: T;
}

export function AppleSelect<T extends string = string>({
  value,
  onChange,
  options,
  ariaLabel,
  className,
}: {
  value: T;
  onChange: (val: T) => void;
  options: SelectOption<T>[];
  ariaLabel: string;
  className?: string;
}) {
  return (
    <div className={cn('relative inline-flex items-center', className)}>
      <select
        aria-label={ariaLabel}
        value={value}
        onChange={(e) => onChange(e.target.value as T)}
        className="apple-focus appearance-none w-full min-h-[44px] md:min-h-[34px] pl-3 pr-8 rounded-[10px] bg-[var(--surface-secondary)] border border-[var(--separator)] text-[13px] font-medium text-[var(--label-primary)] cursor-pointer"
      >
        {options.map((o) => (
          <option key={o.value} value={o.value}>
            {o.label}
          </option>
        ))}
      </select>
      <ChevronDown
        className="w-3.5 h-3.5 text-[var(--label-tertiary)] absolute right-2.5 pointer-events-none"
        aria-hidden="true"
      />
    </div>
  );
}

export function AppleSheet({
  isOpen,
  onClose,
  title,
  subtitle,
  leadingIcon,
  trailingHeader,
  footer,
  maxWidthClass = 'max-w-xl',
  children,
}: {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  leadingIcon?: React.ReactNode;
  trailingHeader?: React.ReactNode;
  footer?: React.ReactNode;
  maxWidthClass?: string;
  children: React.ReactNode;
}) {
  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        onClose();
      }
    };
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', onKeyDown);
    return () => {
      document.body.style.overflow = prevOverflow;
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-end sm:items-center justify-center sm:p-4"
      role="dialog"
      aria-modal="true"
      aria-label={title}
    >
      {/* Backdrop Scrim */}
      <div
        className="fixed inset-0 bg-[var(--scrim)] backdrop-blur-[2px] transition-opacity"
        onClick={onClose}
        aria-hidden="true"
      />

      {/* Sheet Container: bottom sheet on compact mobile, centered rounded sheet on tablet/desktop */}
      <div
        className={cn(
          'relative z-10 w-full flex flex-col max-h-[90dvh] sm:max-h-[85dvh] overflow-hidden bg-[var(--surface-card)] border border-[var(--separator)] shadow-[var(--shadow-sheet)] rounded-t-[26px] sm:rounded-[22px]',
          maxWidthClass
        )}
      >
        {/* Mobile grabber indicator */}
        <div className="sm:hidden flex justify-center pt-2.5 pb-1 shrink-0" aria-hidden="true">
          <div className="w-9 h-1 rounded-full bg-[var(--separator-strong)]" />
        </div>

        {/* Sheet Header */}
        <div className="flex items-center justify-between gap-3 px-4 py-3 sm:px-5 sm:py-4 border-b border-[var(--separator)] shrink-0">
          <div className="flex items-center gap-3 min-w-0">
            {leadingIcon && <div className="shrink-0">{leadingIcon}</div>}
            <div className="min-w-0">
              <h2 className="text-[16px] sm:text-[17px] font-bold tracking-tight text-[var(--label-primary)] truncate">
                {title}
              </h2>
              {subtitle && (
                <p className="text-[12px] text-[var(--label-secondary)] truncate">{subtitle}</p>
              )}
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {trailingHeader}
            <AppleIconButton
              label="Close"
              variant="secondary"
              size="sm"
              icon={<X className="w-4 h-4" />}
              onClick={onClose}
            />
          </div>
        </div>

        {/* Scrollable Sheet Body */}
        <div className="flex-1 overflow-y-auto overscroll-contain">{children}</div>

        {/* Sheet Footer */}
        {footer && (
          <div className="px-4 py-3 sm:px-5 border-t border-[var(--separator)] bg-[var(--surface-tertiary)] pb-[max(0.75rem,env(safe-area-inset-bottom))] sm:pb-3 shrink-0">
            {footer}
          </div>
        )}
      </div>
    </div>
  );
}

export function AppleAlertDialog({
  isOpen,
  onClose,
  title,
  description,
  confirmLabel = 'Delete',
  cancelLabel = 'Cancel',
  isDestructive = true,
  isLoading = false,
  onConfirm,
}: {
  isOpen: boolean;
  onClose: () => void;
  title: string;
  description: string;
  confirmLabel?: string;
  cancelLabel?: string;
  isDestructive?: boolean;
  isLoading?: boolean;
  onConfirm: () => void;
}) {
  useEffect(() => {
    if (!isOpen) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && !isLoading) onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isOpen, isLoading, onClose]);

  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center p-4"
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="apple-alert-title"
      aria-describedby="apple-alert-desc"
    >
      <div
        className="fixed inset-0 bg-[var(--scrim)] backdrop-blur-[2px]"
        onClick={() => !isLoading && onClose()}
        aria-hidden="true"
      />
      <div className="relative z-10 w-full max-w-[360px] rounded-[22px] bg-[var(--surface-card)] border border-[var(--separator)] shadow-[var(--shadow-sheet)] overflow-hidden">
        <div className="p-5 text-center space-y-1.5">
          <h3 id="apple-alert-title" className="text-[17px] font-bold text-[var(--label-primary)]">
            {title}
          </h3>
          <p id="apple-alert-desc" className="text-[13px] text-[var(--label-secondary)] leading-relaxed">
            {description}
          </p>
        </div>
        <div className="grid grid-cols-2 border-t border-[var(--separator)] divide-x divide-[var(--separator)]">
          <button
            type="button"
            disabled={isLoading}
            onClick={onClose}
            className="apple-focus min-h-[48px] text-[15px] font-semibold text-[var(--label-primary)] hover:bg-[var(--surface-hover)] transition-colors cursor-pointer disabled:opacity-50"
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            disabled={isLoading}
            onClick={onConfirm}
            className={cn(
              'apple-focus min-h-[48px] text-[15px] font-bold hover:bg-[var(--surface-hover)] transition-colors cursor-pointer disabled:opacity-50 inline-flex items-center justify-center gap-1.5',
              isDestructive ? 'text-[var(--status-danger)]' : 'text-[var(--accent-text)]'
            )}
          >
            {isLoading && <Loader2 className="w-4 h-4 animate-spin" />}
            <span>{confirmLabel}</span>
          </button>
        </div>
      </div>
    </div>
  );
}

export function AppleInsetGroup({
  title,
  footer,
  children,
  className,
}: {
  title?: string;
  footer?: string;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <section className={cn('space-y-1.5', className)}>
      {title && (
        <h3 className="px-3 text-[12px] font-semibold uppercase tracking-wider text-[var(--label-tertiary)]">
          {title}
        </h3>
      )}
      <div className="rounded-[18px] bg-[var(--surface-card)] border border-[var(--separator)] shadow-[var(--shadow-card)] divide-y divide-[var(--separator)] overflow-hidden">
        {children}
      </div>
      {footer && (
        <p className="px-3 text-[12px] text-[var(--label-tertiary)] leading-relaxed">
          {footer}
        </p>
      )}
    </section>
  );
}

export function AppleBanner({
  status = 'info',
  title,
  description,
  onDismiss,
  action,
}: {
  status?: 'info' | 'success' | 'warning' | 'error';
  title: string;
  description?: string;
  onDismiss?: () => void;
  action?: React.ReactNode;
}) {
  const styles: Record<'info' | 'success' | 'warning' | 'error', string> = {
    info: 'bg-[var(--status-info-soft)] text-[var(--status-info)] border-[var(--status-info)]/25',
    success: 'bg-[var(--status-success-soft)] text-[var(--status-success)] border-[var(--status-success)]/25',
    warning: 'bg-[var(--status-warning-soft)] text-[var(--status-warning)] border-[var(--status-warning)]/25',
    error: 'bg-[var(--status-danger-soft)] text-[var(--status-danger)] border-[var(--status-danger)]/25',
  };

  return (
    <div
      role="status"
      className={cn(
        'rounded-[16px] border px-4 py-3 flex items-start justify-between gap-3',
        styles[status]
      )}
    >
      <div className="space-y-0.5 min-w-0">
        <p className="text-[13px] font-semibold leading-snug">{title}</p>
        {description && (
          <p className="text-[12px] opacity-90 text-[var(--label-primary)] leading-relaxed">
            {description}
          </p>
        )}
        {action && <div className="pt-1.5">{action}</div>}
      </div>
      {onDismiss && (
        <AppleIconButton
          label="Dismiss notice"
          size="sm"
          variant="ghost"
          icon={<X className="w-4 h-4" />}
          onClick={onDismiss}
        />
      )}
    </div>
  );
}
