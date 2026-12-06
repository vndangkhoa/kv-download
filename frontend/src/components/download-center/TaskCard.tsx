'use client';

import React, { useState } from 'react';
import { DownloadTask, ViewMode } from '@/types';
import { detectPlatform, cn } from '@/lib/utils';
import { usePlayer } from '@/context/PlayerContext';
import { cancelTask, retryTask, deleteTask } from '@/lib/api';
import {
  AppleAlertDialog,
  AppleBadge,
  AppleButton,
  AppleIconButton,
} from '@/components/ui/ApplePrimitives';
import {
  Play,
  RotateCcw,
  Trash2,
  X,
  Download,
  Cookie,
  Film,
  Music,
  AlertCircle,
  CheckCircle2,
  Clock,
  ArrowDownCircle,
  Ban,
} from 'lucide-react';

interface TaskCardProps {
  task: DownloadTask;
  viewMode: ViewMode;
  onRefresh: () => void;
  onOpenCookies?: () => void;
}

function getStatusBadge(
  status: DownloadTask['status']
): {
  label: string;
  variant: 'success' | 'info' | 'warning' | 'danger' | 'neutral';
  icon: React.ReactNode;
} {
  switch (status) {
    case 'completed':
      return { label: 'Done', variant: 'success', icon: <CheckCircle2 className="w-3 h-3" /> };
    case 'downloading':
      return {
        label: 'Active',
        variant: 'info',
        icon: <ArrowDownCircle className="w-3 h-3" />,
      };
    case 'queued':
      return { label: 'Queued', variant: 'neutral', icon: <Clock className="w-3 h-3" /> };
    case 'failed':
      return { label: 'Failed', variant: 'danger', icon: <AlertCircle className="w-3 h-3" /> };
    case 'cancelled':
      return { label: 'Cancelled', variant: 'warning', icon: <Ban className="w-3 h-3" /> };
    default:
      return { label: status, variant: 'neutral', icon: null };
  }
}

function needsCookieHint(errMsg?: string): boolean {
  if (!errMsg) return false;
  return /cookie|sign in|login|auth|403|bot|age|members-only/i.test(errMsg);
}

export function TaskCard({
  task,
  viewMode,
  onRefresh,
  onOpenCookies,
}: TaskCardProps) {
  const { playMedia } = usePlayer();
  const [imgError, setImgError] = useState(false);
  const [isActionLoading, setIsActionLoading] = useState(false);
  const [showDiskDeleteDialog, setShowDiskDeleteDialog] = useState(false);

  const platformInfo = detectPlatform(task.url);
  const platformName = task.platform || platformInfo.name;
  const displayTitle = task.title || task.mediaName || task.url;
  const displaySubtitle = task.channel || task.uploader || platformName;
  const mediaIdQuery = task.mediaId ? `&mediaId=${encodeURIComponent(task.mediaId)}` : '';
  const thumbUrl = task.thumbnail || `/thumbnail?id=${encodeURIComponent(task.id)}${mediaIdQuery}`;
  const downloadHref = `/download?id=${encodeURIComponent(task.id)}${mediaIdQuery}`;
  const isCompleted = task.status === 'completed';
  const isDownloading = task.status === 'downloading';
  const isRetryable = task.status === 'failed' || task.status === 'cancelled';
  const statusBadge = getStatusBadge(task.status);
  const isAudio = task.format === 'audio';
  const clampedPct = Math.max(0, Math.min(100, task.percent || 0));

  const handleRetry = async () => {
    setIsActionLoading(true);
    try {
      await retryTask(task.id);
      onRefresh();
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleCancel = async () => {
    setIsActionLoading(true);
    try {
      await cancelTask(task.id);
      onRefresh();
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleRemoveQueue = async () => {
    setIsActionLoading(true);
    try {
      await deleteTask(task.id, false);
      onRefresh();
    } finally {
      setIsActionLoading(false);
    }
  };

  const handleConfirmDeleteDisk = async () => {
    setIsActionLoading(true);
    try {
      await deleteTask(task.id, true);
      setShowDiskDeleteDialog(false);
      onRefresh();
    } finally {
      setIsActionLoading(false);
    }
  };

  const renderThumbnail = (sizeClass: string) => (
    <div
      className={cn(
        'relative rounded-[12px] overflow-hidden border border-[var(--separator)] bg-[var(--surface-secondary)] shrink-0 flex items-center justify-center',
        sizeClass
      )}
    >
      {!imgError && thumbUrl ? (
        <img
          src={thumbUrl}
          alt={displayTitle}
          loading="lazy"
          className="w-full h-full object-cover"
          onError={() => setImgError(true)}
        />
      ) : isAudio ? (
        <Music className="w-5 h-5 text-[var(--accent-text)]" />
      ) : (
        <Film className="w-5 h-5 text-[var(--label-tertiary)]" />
      )}
      {task.duration && (
        <span className="absolute bottom-1 right-1 px-1.5 py-0.5 rounded-md bg-black/75 text-white text-[11px] font-mono tabular-nums leading-none">
          {task.duration}
        </span>
      )}
    </div>
  );

  // List density row
  if (viewMode === 'list') {
    return (
      <>
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5 p-3 rounded-[16px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] hover:border-[var(--separator-strong)] transition-colors">
          <div className="flex items-center gap-3 min-w-0 flex-1">
            {renderThumbnail('w-16 h-10')}

            <div className="flex-1 min-w-0 space-y-0.5">
              <div className="flex items-center gap-2 min-w-0">
                <p className="text-[14px] font-semibold text-[var(--label-primary)] truncate">
                  {displayTitle}
                </p>
                <AppleBadge
                  label={statusBadge.label}
                  variant={statusBadge.variant}
                  icon={statusBadge.icon}
                />
              </div>

              <div className="flex flex-wrap items-center gap-2 text-[12px] text-[var(--label-secondary)]">
                <span className="truncate max-w-[180px]">{displaySubtitle}</span>
                {task.format && (
                  <span className="font-mono uppercase text-[11px] text-[var(--accent-text)]">
                    {task.format}
                  </span>
                )}
                {task.humanSize && (
                  <span className="font-mono tabular-nums">{task.humanSize}</span>
                )}
                {isDownloading && (
                  <span className="font-mono tabular-nums text-[var(--status-info)] font-semibold">
                    {Math.round(clampedPct)}% {task.speed ? `· ${task.speed}` : ''}
                    {task.eta ? ` · ETA ${task.eta}` : ''}
                  </span>
                )}
              </div>

              {task.errorMessage && (
                <div className="flex items-center gap-1.5 text-[12px] text-[var(--status-danger)]">
                  <AlertCircle className="w-3.5 h-3.5 shrink-0" />
                  <span className="truncate">{task.errorMessage}</span>
                  {needsCookieHint(task.errorMessage) && onOpenCookies && (
                    <button
                      type="button"
                      onClick={onOpenCookies}
                      className="underline font-semibold shrink-0 hover:opacity-80 cursor-pointer"
                    >
                      Cookies
                    </button>
                  )}
                </div>
              )}
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0 justify-end">
            {isCompleted && (
              <>
                <AppleButton
                  label="Play"
                  size="sm"
                  variant="primary"
                  icon={<Play className="w-3.5 h-3.5 fill-current" />}
                  onClick={() => playMedia(task)}
                />
                <a
                  href={downloadHref}
                  download
                  className="apple-focus inline-flex items-center justify-center min-h-[44px] min-w-[44px] md:min-h-[32px] md:min-w-[32px] p-2 md:p-1.5 rounded-[10px] border border-[var(--separator)] bg-[var(--surface-secondary)] text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors"
                  title="Save file to device"
                  aria-label="Save file to device"
                >
                  <Download className="w-4 h-4 md:w-3.5 md:h-3.5" />
                </a>
                <AppleIconButton
                  label="Delete file from disk"
                  size="sm"
                  variant="ghost"
                  icon={<Trash2 className="w-4 h-4 text-[var(--status-danger)]" />}
                  onClick={() => setShowDiskDeleteDialog(true)}
                />
              </>
            )}

            {isRetryable && (
              <AppleButton
                label="Retry"
                size="sm"
                variant="secondary"
                isLoading={isActionLoading}
                icon={<RotateCcw className="w-3.5 h-3.5" />}
                onClick={handleRetry}
              />
            )}

            {(task.status === 'downloading' || task.status === 'queued') && (
              <AppleIconButton
                label="Cancel task"
                size="sm"
                variant="secondary"
                isLoading={isActionLoading}
                icon={<Ban className="w-3.5 h-3.5" />}
                onClick={handleCancel}
              />
            )}

            <AppleIconButton
              label="Remove from queue"
              size="sm"
              variant="ghost"
              isLoading={isActionLoading}
              icon={<X className="w-4 h-4" />}
              onClick={handleRemoveQueue}
            />
          </div>
        </div>

        <AppleAlertDialog
          isOpen={showDiskDeleteDialog}
          onClose={() => setShowDiskDeleteDialog(false)}
          title="Delete File from Server Disk?"
          description={`Permanently delete "${displayTitle}" from storage and remove this task from your queue?`}
          confirmLabel="Delete File"
          isLoading={isActionLoading}
          onConfirm={handleConfirmDeleteDisk}
        />
      </>
    );
  }

  // Standard and Compact cards (opaque grouped content layer)
  return (
    <>
      <div
        className={cn(
          'flex flex-col justify-between rounded-[18px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] transition-colors hover:border-[var(--separator-strong)]',
          viewMode === 'compact' ? 'p-3 gap-2.5' : 'p-4 gap-3'
        )}
      >
        <div className="flex items-start gap-3 min-w-0">
          {renderThumbnail(viewMode === 'compact' ? 'w-20 h-12' : 'w-24 h-14')}

          <div className="flex-1 min-w-0 space-y-1">
            <h4
              className={cn(
                'font-semibold text-[var(--label-primary)] leading-snug',
                viewMode === 'compact' ? 'text-[13px] line-clamp-1' : 'text-[14px] line-clamp-2'
              )}
              title={displayTitle}
            >
              {displayTitle}
            </h4>

            <p className="text-[12px] text-[var(--label-secondary)] truncate">
              {displaySubtitle}
              {task.humanSize ? ` · ${task.humanSize}` : ''}
            </p>

            <div className="flex flex-wrap items-center gap-1.5 pt-0.5">
              <AppleBadge label={platformName} variant="neutral" />
              {task.format && (
                <AppleBadge label={task.format.toUpperCase()} variant="accent" />
              )}
              <AppleBadge
                label={statusBadge.label}
                variant={statusBadge.variant}
                icon={statusBadge.icon}
              />
            </div>
          </div>
        </div>

        {!isCompleted && !task.errorMessage && (
          <div className="space-y-1.5">
            <div className="flex items-center justify-between text-[12px] font-mono tabular-nums text-[var(--label-secondary)]">
              <span>{isDownloading ? task.speed || 'Starting...' : statusBadge.label}</span>
              <span className="font-semibold text-[var(--label-primary)]">
                {Math.round(clampedPct)}%
                {isDownloading && task.eta ? ` · ETA ${task.eta}` : ''}
              </span>
            </div>
            <div
              role="progressbar"
              aria-valuenow={Math.round(clampedPct)}
              aria-valuemin={0}
              aria-valuemax={100}
              aria-label={`Progress for ${displayTitle}`}
              className="w-full h-1.5 rounded-full bg-[var(--surface-secondary)] overflow-hidden"
            >
              <div
                className={cn(
                  'h-full rounded-full transition-all duration-300',
                  isDownloading
                    ? 'bg-[var(--accent)]'
                    : task.status === 'cancelled'
                      ? 'bg-[var(--status-warning)]'
                      : 'bg-[var(--label-tertiary)]'
                )}
                style={{ width: `${clampedPct}%` }}
              />
            </div>
          </div>
        )}

        {task.errorMessage && (
          <div className="rounded-[12px] px-3 py-2.5 bg-[var(--status-danger-soft)] text-[var(--status-danger)] text-[12px] space-y-2">
            <div className="flex items-start gap-2">
              <AlertCircle className="w-4 h-4 shrink-0 mt-0.5" />
              <span className="line-clamp-2 text-[var(--label-primary)]">{task.errorMessage}</span>
            </div>
            {needsCookieHint(task.errorMessage) && onOpenCookies && (
              <AppleButton
                label="Open Cookie Manager"
                size="sm"
                variant="secondary"
                icon={<Cookie className="w-3.5 h-3.5" />}
                onClick={onOpenCookies}
              />
            )}
          </div>
        )}

        <div className="flex items-center justify-between gap-2 pt-2.5 border-t border-[var(--separator)]">
          <div className="flex items-center gap-2">
            {isCompleted && (
              <>
                <AppleButton
                  label="Play"
                  size="sm"
                  variant="primary"
                  icon={<Play className="w-3.5 h-3.5 fill-current" />}
                  onClick={() => playMedia(task)}
                />
                <a
                  href={downloadHref}
                  download
                  className="apple-focus inline-flex items-center gap-1.5 min-h-[44px] md:min-h-[32px] px-3 rounded-[10px] text-[13px] font-semibold border border-[var(--separator)] bg-[var(--surface-secondary)] text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors"
                >
                  <Download className="w-3.5 h-3.5" />
                  Save
                </a>
              </>
            )}

            {isRetryable && (
              <AppleButton
                label="Retry"
                size="sm"
                variant="secondary"
                isLoading={isActionLoading}
                icon={<RotateCcw className="w-3.5 h-3.5" />}
                onClick={handleRetry}
              />
            )}

            {(task.status === 'downloading' || task.status === 'queued') && (
              <AppleButton
                label="Cancel"
                size="sm"
                variant="secondary"
                isLoading={isActionLoading}
                icon={<Ban className="w-3.5 h-3.5" />}
                onClick={handleCancel}
              />
            )}
          </div>

          <div className="flex items-center gap-1">
            {isCompleted && (
              <AppleIconButton
                label="Delete downloaded file"
                size="sm"
                variant="ghost"
                icon={<Trash2 className="w-4 h-4 text-[var(--status-danger)]" />}
                onClick={() => setShowDiskDeleteDialog(true)}
              />
            )}
            <AppleIconButton
              label="Remove from queue"
              size="sm"
              variant="ghost"
              isLoading={isActionLoading}
              icon={<X className="w-4 h-4" />}
              onClick={handleRemoveQueue}
            />
          </div>
        </div>
      </div>

      <AppleAlertDialog
        isOpen={showDiskDeleteDialog}
        onClose={() => setShowDiskDeleteDialog(false)}
        title="Delete File from Server Disk?"
        description={`Permanently delete "${displayTitle}" from storage and remove this task from your queue?`}
        confirmLabel="Delete File"
        isLoading={isActionLoading}
        onConfirm={handleConfirmDeleteDisk}
      />
    </>
  );
}
