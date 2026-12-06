'use client';

import React, { useEffect, useMemo, useState } from 'react';
import { DownloadTask, TaskGroup, TaskStatus, ViewMode } from '@/types';
import { TaskCard } from './TaskCard';
import { TaskGroupCard } from './TaskGroupCard';
import {
  enqueueUrls,
  clearCompletedTasks,
  retryFailedTasks,
  getSavedRateLimit,
  setSavedRateLimit,
  fetchPerformanceSettings,
  updatePerformanceSettings,
} from '@/lib/api';
import { detectPlatform, extractUrlsFromText, cn } from '@/lib/utils';
import {
  AppleBadge,
  AppleButton,
  AppleSearchField,
  AppleSegmentedControl,
  AppleSelect,
} from '@/components/ui/ApplePrimitives';
import {
  Clipboard,
  Download,
  FolderKanban,
  LayoutGrid,
  List,
  ListChecks,
  RotateCcw,
  Rows3,
  Sparkles,
  Trash2,
} from 'lucide-react';

interface DownloadCenterViewProps {
  tasks: DownloadTask[];
  onRefresh: () => void;
  onOpenAlbumModal: (url: string) => void;
  onOpenCookies?: () => void;
  initialUrlsText?: string;
  onConsumedInitialUrls?: () => void;
}

type FilterStatus = 'all' | 'active' | TaskStatus;
type OrganizationView = 'grouped' | 'flat';
type SortOption = 'newest' | 'oldest' | 'status' | 'group' | 'title';

const FORMAT_OPTIONS = [
  { label: 'Max / 8K / 4K (Highest)', value: 'highest' },
  { label: '1080p Full HD MP4', value: '1080p' },
  { label: '720p HD MP4', value: '720p' },
  { label: 'Audio Only (MP3)', value: 'audio' },
];

const SORT_OPTIONS: { label: string; value: SortOption }[] = [
  { label: 'Newest First', value: 'newest' },
  { label: 'Oldest First', value: 'oldest' },
  { label: 'By Status', value: 'status' },
  { label: 'By Group / Channel', value: 'group' },
  { label: 'Title A-Z', value: 'title' },
];

const STATUS_WEIGHT: Record<TaskStatus, number> = {
  downloading: 0,
  queued: 1,
  failed: 2,
  cancelled: 3,
  completed: 4,
};

function buildGroupsAndSingles(tasks: DownloadTask[]): {
  groups: TaskGroup[];
  singles: DownloadTask[];
} {
  const buckets = new Map<string, DownloadTask[]>();
  const singles: DownloadTask[] = [];

  for (const task of tasks) {
    const key =
      (task.groupId && task.groupId.trim()) ||
      (task.playlistTitle && `pl:${task.playlistTitle.trim()}`) ||
      (task.channel && `ch:${task.platform || detectPlatform(task.url).name}:${task.channel.trim()}`) ||
      '';
    if (!key) {
      singles.push(task);
      continue;
    }
    const existing = buckets.get(key);
    if (existing) existing.push(task);
    else buckets.set(key, [task]);
  }

  const groups: TaskGroup[] = [];

  for (const [key, list] of buckets.entries()) {
    const hasExplicitGroup = Boolean(list[0]?.groupId || list[0]?.playlistTitle);
    if (list.length === 1 && !hasExplicitGroup) {
      singles.push(list[0]);
      continue;
    }

    let completedCount = 0;
    let downloadingCount = 0;
    let queuedCount = 0;
    let failedCount = 0;
    let cancelledCount = 0;
    let totalBytes = 0;
    let pctSum = 0;
    let latest = list[0]?.createdAt || '';

    for (const t of list) {
      if (t.status === 'completed') {
        completedCount++;
        pctSum += 100;
      } else if (t.status === 'downloading') {
        downloadingCount++;
        pctSum += Math.max(0, Math.min(100, t.percent || 0));
      } else if (t.status === 'queued') {
        queuedCount++;
      } else if (t.status === 'failed') {
        failedCount++;
      } else if (t.status === 'cancelled') {
        cancelledCount++;
      }
      totalBytes += t.totalBytes || 0;
      if (t.createdAt > latest) latest = t.createdAt;
    }

    const first = list[0];
    const title =
      first.groupTitle ||
      first.playlistTitle ||
      first.channel ||
      `Batch (${list.length} items)`;
    const groupType =
      first.groupType ||
      (first.playlistTitle ? 'playlist' : first.channel ? 'channel' : 'batch');
    const platform = first.platform || detectPlatform(first.url).name;

    groups.push({
      groupId: first.groupId || key,
      title,
      groupType,
      platform,
      tasks: list,
      completedCount,
      downloadingCount,
      queuedCount,
      failedCount,
      cancelledCount,
      totalBytes,
      overallPercent: list.length > 0 ? Math.round(pctSum / list.length) : 0,
      latestCreatedAt: latest,
    });
  }

  return { groups, singles };
}

export function DownloadCenterView({
  tasks,
  onRefresh,
  onOpenAlbumModal,
  onOpenCookies,
  initialUrlsText,
  onConsumedInitialUrls,
}: DownloadCenterViewProps) {
  const [urlsText, setUrlsText] = useState('');
  const [format, setFormat] = useState('highest');
  const [isSubmitting, setIsSubmitting] = useState(false);

  const [filterStatus, setFilterStatus] = useState<FilterStatus>('all');
  const [orgView, setOrgView] = useState<OrganizationView>('grouped');
  const [viewMode, setViewMode] = useState<ViewMode>('standard');
  const [sortBy, setSortBy] = useState<SortOption>('newest');
  const [searchQuery, setSearchQuery] = useState('');
  const [activeRateCap, setActiveRateCap] = useState('');

  useEffect(() => {
    if (initialUrlsText) {
      setUrlsText(initialUrlsText);
      onConsumedInitialUrls?.();
    }
  }, [initialUrlsText, onConsumedInitialUrls]);

  useEffect(() => {
    const localCap = getSavedRateLimit();
    if (localCap) {
      setActiveRateCap(localCap);
    }
    fetchPerformanceSettings()
      .then((perf) => {
        const cap = localCap || perf?.rateLimit || '';
        setActiveRateCap(cap);
      })
      .catch(() => {});
  }, []);

  const handleClearRateCap = async () => {
    setSavedRateLimit('');
    setActiveRateCap('');
    try {
      await updatePerformanceSettings({ rateLimit: '' });
    } catch {
      // Local override already cleared.
    }
  };

  const parsedUrls = useMemo(() => extractUrlsFromText(urlsText), [urlsText]);

  const counts = useMemo(() => {
    let active = 0;
    let queued = 0;
    let completed = 0;
    let failed = 0;
    for (const t of tasks) {
      if (t.status === 'downloading') active++;
      else if (t.status === 'queued') queued++;
      else if (t.status === 'completed') completed++;
      else if (t.status === 'failed' || t.status === 'cancelled') failed++;
    }
    return { all: tasks.length, active: active + queued, queued, completed, failed };
  }, [tasks]);

  const handlePaste = async () => {
    try {
      const text = await navigator.clipboard.readText();
      if (text) {
        setUrlsText((prev) => (prev.trim() ? `${prev.trim()}\n${text.trim()}` : text.trim()));
      }
    } catch {
      // Clipboard access denied.
    }
  };

  const handleStartDownload = async () => {
    if (parsedUrls.length === 0 || isSubmitting) return;
    setIsSubmitting(true);
    try {
      const res = await enqueueUrls(parsedUrls, format, {
        groupType: parsedUrls.length > 1 ? 'batch' : undefined,
        groupTitle:
          parsedUrls.length > 1
            ? `${detectPlatform(parsedUrls[0]).name} Batch (${parsedUrls.length} URLs)`
            : undefined,
      });
      if (res.success) {
        setUrlsText('');
        onRefresh();
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const filteredAndSortedTasks = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = tasks.filter((t) => {
      if (filterStatus === 'active' && t.status !== 'downloading' && t.status !== 'queued') {
        return false;
      }
      if (filterStatus === 'queued' && t.status !== 'queued') return false;
      if (filterStatus === 'completed' && t.status !== 'completed') return false;
      if (
        filterStatus === 'failed' &&
        t.status !== 'failed' &&
        t.status !== 'cancelled'
      ) {
        return false;
      }
      if (q) {
        const hay = [
          t.title,
          t.mediaName,
          t.channel,
          t.uploader,
          t.groupTitle,
          t.playlistTitle,
          t.platform,
          t.url,
        ]
          .filter(Boolean)
          .join(' ')
          .toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    const copy = [...list];
    copy.sort((a, b) => {
      switch (sortBy) {
        case 'oldest':
          return a.createdAt.localeCompare(b.createdAt);
        case 'status':
          return (STATUS_WEIGHT[a.status] ?? 9) - (STATUS_WEIGHT[b.status] ?? 9);
        case 'group':
          return (a.groupTitle || a.channel || 'zzz').localeCompare(
            b.groupTitle || b.channel || 'zzz'
          );
        case 'title':
          return (a.title || a.url).localeCompare(b.title || b.url);
        case 'newest':
        default:
          return b.createdAt.localeCompare(a.createdAt);
      }
    });
    return copy;
  }, [tasks, filterStatus, searchQuery, sortBy]);

  const { groups, singles } = useMemo(() => {
    const res = buildGroupsAndSingles(filteredAndSortedTasks);
    res.groups.sort((a, b) => {
      switch (sortBy) {
        case 'oldest':
          return a.latestCreatedAt.localeCompare(b.latestCreatedAt);
        case 'status':
          return b.downloadingCount - a.downloadingCount || b.failedCount - a.failedCount;
        case 'group':
        case 'title':
          return a.title.localeCompare(b.title);
        case 'newest':
        default:
          return b.latestCreatedAt.localeCompare(a.latestCreatedAt);
      }
    });
    return res;
  }, [filteredAndSortedTasks, sortBy]);

  return (
    <div className="max-w-7xl mx-auto space-y-5">
      {/* URL Input Composer Card */}
      <section className="rounded-[22px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] p-4 sm:p-5 space-y-3.5">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            <h2 className="text-[16px] font-bold tracking-tight text-[var(--label-primary)]">
              New Transfer
            </h2>
            {parsedUrls.length > 0 && (
              <AppleBadge
                label={
                  parsedUrls.length > 1
                    ? `${parsedUrls.length} URLs (auto-grouped)`
                    : '1 URL ready'
                }
                variant="accent"
              />
            )}
            {activeRateCap && (
              <button
                type="button"
                onClick={handleClearRateCap}
                title="Remove speed limit to restore max NAS download speed"
                className="apple-focus inline-flex items-center gap-1.5 rounded-full border border-[var(--separator)] bg-[var(--surface-secondary)] px-2.5 py-1 text-[12px] font-medium text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors cursor-pointer"
              >
                <span>Speed cap: {activeRateCap}/s</span>
                <span className="text-[var(--accent-text)] font-semibold">Set Unlimited</span>
              </button>
            )}
          </div>
          <span className="text-[12px] text-[var(--label-tertiary)]">
            YouTube, X, TikTok, Facebook, AV01, HLS & direct URLs
          </span>
        </div>

        <textarea
          aria-label="Media URLs to download"
          rows={3}
          value={urlsText}
          onChange={(e) => setUrlsText(e.target.value)}
          placeholder="Paste one or more media, playlist, or channel URLs (one per line)..."
          className="apple-focus w-full rounded-[14px] bg-[var(--surface-secondary)] border border-[var(--separator)] px-3.5 py-2.5 text-[14px] text-[var(--label-primary)] placeholder:text-[var(--label-tertiary)] resize-y min-h-[84px]"
        />

        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2.5">
          <div className="flex flex-wrap items-center gap-2">
            <AppleButton
              label="Paste"
              size="sm"
              variant="secondary"
              icon={<Clipboard className="w-3.5 h-3.5" />}
              onClick={handlePaste}
            />
            <AppleSelect
              ariaLabel="Download quality"
              value={format}
              onChange={(val) => setFormat(val)}
              options={FORMAT_OPTIONS}
            />
          </div>

          <div className="flex flex-wrap items-center gap-2 justify-end">
            {parsedUrls.length >= 1 && (
              <AppleButton
                label="Inspect & Pick"
                size="sm"
                variant="secondary"
                icon={<ListChecks className="w-3.5 h-3.5" />}
                onClick={() => onOpenAlbumModal(parsedUrls[0])}
              />
            )}
            <AppleButton
              label={
                parsedUrls.length > 1
                  ? `Download Group (${parsedUrls.length})`
                  : 'Download'
              }
              size="sm"
              variant="primary"
              isLoading={isSubmitting}
              disabled={parsedUrls.length === 0}
              icon={<Download className="w-3.5 h-3.5" />}
              onClick={handleStartDownload}
            />
          </div>
        </div>
      </section>

      {/* Queue Filter & Toolbar */}
      <div className="space-y-3">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-3">
          <div className="overflow-x-auto scrollbar-none pb-0.5">
            <AppleSegmentedControl
              ariaLabel="Filter transfers by status"
              size="sm"
              value={filterStatus}
              onChange={(val) => setFilterStatus(val)}
              options={[
                { value: 'all', label: 'All', badge: counts.all },
                { value: 'active', label: 'Active', badge: counts.active || undefined },
                { value: 'completed', label: 'Done', badge: counts.completed || undefined },
                { value: 'failed', label: 'Failed', badge: counts.failed || undefined },
              ]}
            />
          </div>

          {(counts.failed > 0 || counts.completed > 0) && (
            <div className="flex flex-wrap items-center gap-2">
              {counts.failed > 0 && (
                <AppleButton
                  label="Retry Failed"
                  size="sm"
                  variant="secondary"
                  icon={<RotateCcw className="w-3.5 h-3.5" />}
                  onClick={async () => {
                    await retryFailedTasks();
                    onRefresh();
                  }}
                />
              )}
              {counts.completed > 0 && (
                <AppleButton
                  label="Clear Done"
                  size="sm"
                  variant="secondary"
                  icon={<Trash2 className="w-3.5 h-3.5" />}
                  onClick={async () => {
                    await clearCompletedTasks();
                    onRefresh();
                  }}
                />
              )}
            </div>
          )}
        </div>

        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-2.5">
          <div className="flex-1 min-w-[220px] lg:max-w-md">
            <AppleSearchField
              ariaLabel="Search queue"
              value={searchQuery}
              onChange={setSearchQuery}
              placeholder="Search titles, channels, groups, or URLs..."
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <AppleSegmentedControl
              ariaLabel="Queue organization"
              size="sm"
              value={orgView}
              onChange={(val) => setOrgView(val)}
              options={[
                {
                  value: 'grouped',
                  label: 'Grouped',
                  icon: <FolderKanban className="w-3.5 h-3.5" />,
                },
                {
                  value: 'flat',
                  label: 'All Items',
                  icon: <List className="w-3.5 h-3.5" />,
                },
              ]}
            />

            <AppleSelect
              ariaLabel="Sort downloads"
              value={sortBy}
              onChange={(val) => setSortBy(val)}
              options={SORT_OPTIONS}
            />

            <AppleSegmentedControl
              ariaLabel="Card density"
              size="sm"
              value={viewMode}
              onChange={(val) => setViewMode(val)}
              options={[
                {
                  value: 'standard',
                  label: 'Grid',
                  hideLabelOnMobile: true,
                  icon: <LayoutGrid className="w-3.5 h-3.5" />,
                },
                {
                  value: 'compact',
                  label: 'Compact',
                  hideLabelOnMobile: true,
                  icon: <Rows3 className="w-3.5 h-3.5" />,
                },
                {
                  value: 'list',
                  label: 'List',
                  hideLabelOnMobile: true,
                  icon: <List className="w-3.5 h-3.5" />,
                },
              ]}
            />
          </div>
        </div>
      </div>

      {/* Queue Results */}
      {filteredAndSortedTasks.length === 0 ? (
        <div className="rounded-[22px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] py-14 px-6 text-center space-y-2.5">
          <div className="w-12 h-12 rounded-[16px] bg-[var(--accent-soft)] text-[var(--accent-text)] flex items-center justify-center mx-auto">
            <Sparkles className="w-6 h-6" />
          </div>
          <h3 className="text-[16px] font-bold text-[var(--label-primary)]">
            {tasks.length === 0
              ? 'Your download queue is empty'
              : 'No transfers match the current filter'}
          </h3>
          <p className="text-[13px] text-[var(--label-secondary)] max-w-md mx-auto">
            {tasks.length === 0
              ? 'Paste media links, playlist URLs, or browse with the In-App Browser to begin.'
              : 'Try switching status filters or clearing your search query.'}
          </p>
        </div>
      ) : orgView === 'grouped' ? (
        <div className="space-y-4">
          {groups.map((group) => (
            <TaskGroupCard
              key={group.groupId}
              group={group}
              viewMode={viewMode}
              onRefresh={onRefresh}
              onOpenCookies={onOpenCookies}
            />
          ))}

          {singles.length > 0 && (
            <div
              className={cn(
                viewMode === 'list'
                  ? 'flex flex-col gap-2'
                  : viewMode === 'compact'
                    ? 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-2.5'
                    : 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-3.5'
              )}
            >
              {singles.map((task) => (
                <TaskCard
                  key={task.id}
                  task={task}
                  viewMode={viewMode}
                  onRefresh={onRefresh}
                  onOpenCookies={onOpenCookies}
                />
              ))}
            </div>
          )}
        </div>
      ) : (
        <div
          className={cn(
            viewMode === 'list'
              ? 'flex flex-col gap-2'
              : viewMode === 'compact'
                ? 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-2.5'
                : 'grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-3 gap-3.5'
          )}
        >
          {filteredAndSortedTasks.map((task) => (
            <TaskCard
              key={task.id}
              task={task}
              viewMode={viewMode}
              onRefresh={onRefresh}
              onOpenCookies={onOpenCookies}
            />
          ))}
        </div>
      )}
    </div>
  );
}
