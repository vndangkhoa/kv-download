'use client';

import React, { useState } from 'react';
import { TaskGroup, ViewMode } from '@/types';
import { TaskCard } from './TaskCard';
import {
  AppleBadge,
  AppleButton,
  AppleIconButton,
  AppleSheet,
} from '@/components/ui/ApplePrimitives';
import {
  cancelTaskGroup,
  deleteTaskGroup,
  getGroupZipUrl,
  retryTaskGroup,
} from '@/lib/api';
import {
  ChevronDown,
  ChevronRight,
  FolderArchive,
  Layers,
  RotateCcw,
  StopCircle,
  Trash2,
} from 'lucide-react';
import { formatBytes, cn } from '@/lib/utils';

interface TaskGroupCardProps {
  group: TaskGroup;
  viewMode: ViewMode;
  onRefresh: () => void;
  onOpenCookies?: () => void;
}

const INITIAL_VISIBLE_TASKS = 12;

function getGroupBadgeLabel(groupType: string): string {
  switch (groupType) {
    case 'channel':
      return 'Channel';
    case 'playlist':
      return 'Playlist';
    case 'album':
      return 'Album';
    case 'batch':
      return 'Batch';
    default:
      return 'Group';
  }
}

export function TaskGroupCard({
  group,
  viewMode,
  onRefresh,
  onOpenCookies,
}: TaskGroupCardProps) {
  const [isExpanded, setIsExpanded] = useState(
    group.downloadingCount > 0 || group.tasks.length <= 4
  );
  const [visibleCount, setVisibleCount] = useState(INITIAL_VISIBLE_TASKS);
  const [isBusy, setIsBusy] = useState(false);
  const [showDeleteDialog, setShowDeleteDialog] = useState(false);

  const thumbnails = group.tasks
    .map((t) => t.thumbnail || `/thumbnail?id=${encodeURIComponent(t.id)}`)
    .filter(Boolean)
    .slice(0, 4);

  const hasActive = group.downloadingCount > 0 || group.queuedCount > 0;
  const hasRetryable = group.failedCount > 0 || group.cancelledCount > 0;
  const allCompleted = group.completedCount === group.tasks.length && group.tasks.length > 0;
  const activeSpeedText = group.tasks.find((t) => t.status === 'downloading' && t.speed)?.speed;

  const handleCancelGroup = async () => {
    setIsBusy(true);
    try {
      await cancelTaskGroup(group.groupId);
      onRefresh();
    } finally {
      setIsBusy(false);
    }
  };

  const handleRetryGroup = async () => {
    setIsBusy(true);
    try {
      await retryTaskGroup(group.groupId);
      onRefresh();
    } finally {
      setIsBusy(false);
    }
  };

  const handleDeleteGroup = async (deleteFiles: boolean) => {
    setIsBusy(true);
    try {
      await deleteTaskGroup(group.groupId, deleteFiles);
      setShowDeleteDialog(false);
      onRefresh();
    } finally {
      setIsBusy(false);
    }
  };

  const visibleTasks = group.tasks.slice(0, visibleCount);
  const remainingCount = Math.max(0, group.tasks.length - visibleTasks.length);

  return (
    <div className="rounded-[20px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] p-3.5 sm:p-4 space-y-3">
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
        <button
          type="button"
          onClick={() => setIsExpanded((prev) => !prev)}
          aria-expanded={isExpanded}
          className="apple-focus flex items-start sm:items-center gap-3 min-w-0 flex-1 text-left rounded-[12px] cursor-pointer"
        >
          {/* 2x2 Thumbnail Collage */}
          <div className="w-16 h-12 sm:w-20 sm:h-14 rounded-[12px] overflow-hidden border border-[var(--separator)] bg-[var(--surface-secondary)] shrink-0 grid grid-cols-2 grid-rows-2 gap-px">
            {thumbnails.length > 0 ? (
              [0, 1, 2, 3].map((slot) => {
                const thumb = thumbnails[slot % thumbnails.length];
                return (
                  <div key={slot} className="w-full h-full bg-[var(--surface-tertiary)] overflow-hidden">
                    <img
                      src={thumb}
                      alt=""
                      loading="lazy"
                      className="w-full h-full object-cover"
                      onError={(e) => {
                        (e.currentTarget as HTMLImageElement).style.display = 'none';
                      }}
                    />
                  </div>
                );
              })
            ) : (
              <div className="col-span-2 row-span-2 flex items-center justify-center text-[var(--accent-text)]">
                <Layers className="w-5 h-5" />
              </div>
            )}
          </div>

          <div className="flex-1 min-w-0 space-y-1">
            <div className="flex items-center gap-1.5 min-w-0">
              {isExpanded ? (
                <ChevronDown className="w-4 h-4 shrink-0 text-[var(--label-secondary)]" />
              ) : (
                <ChevronRight className="w-4 h-4 shrink-0 text-[var(--label-secondary)]" />
              )}
              <h3 className="text-[15px] sm:text-[16px] font-bold text-[var(--label-primary)] truncate">
                {group.title}
              </h3>
            </div>

            <div className="flex flex-wrap items-center gap-1.5">
              {group.platform && <AppleBadge label={group.platform} variant="neutral" />}
              <AppleBadge label={getGroupBadgeLabel(group.groupType)} variant="accent" />
              <span className="text-[12px] font-mono tabular-nums text-[var(--label-secondary)]">
                {group.tasks.length} items
              </span>
              {group.totalBytes > 0 && (
                <span className="text-[12px] font-mono tabular-nums text-[var(--label-secondary)]">
                  · {formatBytes(group.totalBytes)}
                </span>
              )}
              {group.completedCount > 0 && (
                <AppleBadge label={`${group.completedCount} done`} variant="success" />
              )}
              {group.downloadingCount > 0 && (
                <AppleBadge
                  label={
                    activeSpeedText
                      ? `${group.downloadingCount} active · ${activeSpeedText}`
                      : `${group.downloadingCount} active`
                  }
                  variant="info"
                />
              )}
              {group.queuedCount > 0 && (
                <AppleBadge label={`${group.queuedCount} queued`} variant="neutral" />
              )}
              {group.failedCount > 0 && (
                <AppleBadge label={`${group.failedCount} failed`} variant="danger" />
              )}
              {group.cancelledCount > 0 && (
                <AppleBadge label={`${group.cancelledCount} cancelled`} variant="warning" />
              )}
            </div>
          </div>
        </button>

        {/* Group Actions */}
        <div className="flex flex-wrap items-center gap-2 shrink-0">
          {group.completedCount > 0 && (
            <a
              href={getGroupZipUrl(group.groupId)}
              download
              className="apple-focus inline-flex items-center gap-1.5 min-h-[44px] md:min-h-[32px] px-3 rounded-[10px] text-[13px] font-semibold border border-[var(--separator)] bg-[var(--surface-secondary)] text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors"
            >
              <FolderArchive className="w-3.5 h-3.5 text-[var(--accent-text)]" />
              ZIP ({group.completedCount})
            </a>
          )}

          {hasRetryable && (
            <AppleButton
              label="Retry Failed"
              size="sm"
              variant="secondary"
              disabled={isBusy}
              icon={<RotateCcw className="w-3.5 h-3.5" />}
              onClick={handleRetryGroup}
            />
          )}

          {hasActive && (
            <AppleButton
              label="Cancel Active"
              size="sm"
              variant="secondary"
              disabled={isBusy}
              icon={<StopCircle className="w-3.5 h-3.5" />}
              onClick={handleCancelGroup}
            />
          )}

          <AppleIconButton
            label="Remove group"
            size="sm"
            variant="ghost"
            disabled={isBusy}
            icon={<Trash2 className="w-4 h-4 text-[var(--status-danger)]" />}
            onClick={() => setShowDeleteDialog(true)}
          />
        </div>
      </div>

      {!allCompleted && (
        <div className="space-y-1">
          <div className="flex items-center justify-between text-[11px] font-mono tabular-nums text-[var(--label-secondary)]">
            <span>Batch progress</span>
            <span className="font-semibold text-[var(--label-primary)]">{group.overallPercent}%</span>
          </div>
          <div className="w-full h-1.5 rounded-full bg-[var(--surface-secondary)] overflow-hidden">
            <div
              className={cn(
                'h-full rounded-full transition-all duration-300',
                group.failedCount > 0 && group.downloadingCount === 0
                  ? 'bg-[var(--status-danger)]'
                  : group.downloadingCount > 0
                    ? 'bg-[var(--accent)]'
                    : 'bg-[var(--label-tertiary)]'
              )}
              style={{ width: `${group.overallPercent}%` }}
            />
          </div>
        </div>
      )}

      {isExpanded && (
        <div className="pt-3 border-t border-[var(--separator)] space-y-3">
          <div
            className={cn(
              viewMode === 'list'
                ? 'flex flex-col gap-2'
                : viewMode === 'compact'
                  ? 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-2.5'
                  : 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-3'
            )}
          >
            {visibleTasks.map((task) => (
              <TaskCard
                key={task.id}
                task={task}
                viewMode={viewMode}
                onRefresh={onRefresh}
                onOpenCookies={onOpenCookies}
              />
            ))}
          </div>

          {remainingCount > 0 && (
            <div className="flex items-center justify-center gap-2 pt-1">
              <AppleButton
                label={`Show 24 More (${remainingCount} remaining)`}
                size="sm"
                variant="secondary"
                onClick={() => setVisibleCount((prev) => prev + 24)}
              />
              {remainingCount > 24 && (
                <AppleButton
                  label={`Show All ${group.tasks.length}`}
                  size="sm"
                  variant="ghost"
                  onClick={() => setVisibleCount(group.tasks.length)}
                />
              )}
            </div>
          )}
        </div>
      )}

      <AppleSheet
        isOpen={showDeleteDialog}
        onClose={() => setShowDeleteDialog(false)}
        title="Remove Download Group"
        subtitle={group.title}
        maxWidthClass="max-w-md"
        footer={
          <div className="flex flex-wrap items-center justify-end gap-2">
            <AppleButton
              label="Cancel"
              size="sm"
              variant="secondary"
              onClick={() => setShowDeleteDialog(false)}
            />
            <AppleButton
              label="Queue Only"
              size="sm"
              variant="secondary"
              isLoading={isBusy}
              onClick={() => handleDeleteGroup(false)}
            />
            {group.completedCount > 0 && (
              <AppleButton
                label="Delete Group & Files"
                size="sm"
                variant="destructive"
                isLoading={isBusy}
                icon={<Trash2 className="w-3.5 h-3.5" />}
                onClick={() => handleDeleteGroup(true)}
              />
            )}
          </div>
        }
      >
        <div className="p-4 sm:p-5 text-[14px] text-[var(--label-secondary)] leading-relaxed">
          Choose whether to remove all {group.tasks.length} entries in this group from the queue
          only, or also delete their downloaded files from server storage.
        </div>
      </AppleSheet>
    </div>
  );
}
