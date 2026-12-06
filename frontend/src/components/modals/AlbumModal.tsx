'use client';

import React, { useState, useEffect, useMemo, useRef } from 'react';
import { AlbumEntry } from '@/types';
import { enqueueItems, scanMediaUrl, streamScanMediaUrl } from '@/lib/api';
import {
  AppleBadge,
  AppleBanner,
  AppleButton,
  AppleSearchField,
  AppleSelect,
  AppleSheet,
} from '@/components/ui/ApplePrimitives';
import {
  CheckSquare,
  Square,
  Download,
  Loader2,
  ListMusic,
  Check,
  Layers,
} from 'lucide-react';
import { cn } from '@/lib/utils';

interface AlbumModalProps {
  url: string;
  onClose: () => void;
  onSuccess: () => void;
}

const FORMAT_OPTIONS = [
  { label: 'Max / 8K / 4K (Highest)', value: 'highest' },
  { label: '1080p Full HD MP4', value: '1080p' },
  { label: '720p HD MP4', value: '720p' },
  { label: 'Audio Only (MP3)', value: 'audio' },
];

export function AlbumModal({ url, onClose, onSuccess }: AlbumModalProps) {
  const [entries, setEntries] = useState<AlbumEntry[]>([]);
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set());
  const [isLoading, setIsLoading] = useState(true);
  const [isStreaming, setIsStreaming] = useState(false);
  const [isLoadingMore, setIsLoadingMore] = useState(false);
  const [hasMore, setHasMore] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [format, setFormat] = useState('highest');
  const [searchQuery, setSearchQuery] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [scanTitle, setScanTitle] = useState('Channel / Playlist Batch');
  const [scanChannel, setScanChannel] = useState('');
  const [totalEntries, setTotalEntries] = useState<number>(0);
  const autoSelectRef = useRef(true);

  useEffect(() => {
    let active = true;
    const controller = new AbortController();
    autoSelectRef.current = true;

    const mapRawEntry = (e: any, idx: number, fallbackChannel: string): AlbumEntry => ({
      id: e.id || `item-${idx}`,
      url: e.url || e.webpage_url || url,
      title: e.title || `Track ${idx + 1}`,
      duration: e.durationString || e.duration_string || e.duration || '',
      thumbnail: e.thumbnail,
      uploader: e.uploader || fallbackChannel,
      channel: e.channel || e.uploader || fallbackChannel,
      infoJsonPath: e.infoJsonPath || e.info_json_path,
    });

    const loadFallback = async (priorError?: string) => {
      const data = await scanMediaUrl(url, 1, 50);
      if (!active) return;

      const scanData = data?.scan ?? data;
      const scanError = data?.error || scanData?.error;
      if (scanError) {
        setError(scanError);
        return;
      }

      const rawTitle = scanData.title || scanData.playlistTitle || 'Playlist / Channel Selection';
      const rawChannel = scanData.channel || scanData.uploader || '';
      setScanTitle(rawTitle);
      setScanChannel(rawChannel);
      setTotalEntries(Number(scanData.playlistCount || scanData.totalCount || 0));

      const list: AlbumEntry[] = (scanData.entries || []).map((e: any, idx: number) =>
        mapRawEntry(e, idx, rawChannel)
      );

      if (list.length === 0 && scanData.webpage_url) {
        list.push({
          id: scanData.id || 'single',
          url: scanData.webpage_url,
          title: scanData.title || url,
          duration: scanData.durationString || scanData.duration_string || '',
          thumbnail: scanData.thumbnail,
          uploader: rawChannel,
          channel: rawChannel,
          infoJsonPath: scanData.infoJsonPath,
        });
      }

      if (list.length === 0 && priorError) {
        setError(priorError);
        return;
      }

      setEntries(list);
      setSelectedIds(new Set(list.map((it) => it.id)));
      setHasMore(Boolean(scanData.hasMore) || Number(scanData.playlistCount || 0) > list.length);
    };

    const load = async () => {
      setIsLoading(true);
      setIsStreaming(true);
      setError(null);
      setEntries([]);
      setSelectedIds(new Set());
      setHasMore(false);
      setTotalEntries(0);

      let receivedCount = 0;
      let streamChannel = '';
      let streamDoneError = '';
      const seenUrls = new Set<string>();
      const seenIds = new Set<string>();

      try {
        await streamScanMediaUrl(
          url,
          {
            onMeta: (meta) => {
              if (!active) return;
              if (meta.title) setScanTitle(meta.title);
              const ch = meta.channel || meta.uploader || '';
              if (ch) {
                streamChannel = ch;
                setScanChannel(ch);
              }
              if (meta.total && meta.total > 0) {
                setTotalEntries(meta.total);
              }
            },
            onItem: (raw, count) => {
              if (!active) return;
              const entry = mapRawEntry(raw, Math.max(0, count - 1), streamChannel);
              if (seenUrls.has(entry.url) || seenIds.has(entry.id)) return;
              seenUrls.add(entry.url);
              seenIds.add(entry.id);
              receivedCount++;

              setIsLoading(false);
              setEntries((prev) => [...prev, entry]);
              setTotalEntries((prev) => (prev > receivedCount ? prev : receivedCount));
              if (autoSelectRef.current) {
                setSelectedIds((prev) => {
                  const next = new Set(prev);
                  next.add(entry.id);
                  return next;
                });
              }
            },
            onDone: (errMsg) => {
              if (errMsg) streamDoneError = errMsg;
            },
          },
          controller.signal
        );

        if (!active) return;
        setIsStreaming(false);
        if (receivedCount === 0) {
          await loadFallback(streamDoneError || undefined);
        }
      } catch (err: any) {
        if (!active || controller.signal.aborted) return;
        setIsStreaming(false);
        if (receivedCount === 0) {
          try {
            await loadFallback(err?.message);
          } catch (fbErr: any) {
            if (active) setError(fbErr?.message || err?.message || 'Failed to inspect URL');
          }
        }
      } finally {
        if (active) {
          setIsStreaming(false);
          setIsLoading(false);
        }
      }
    };

    load();
    return () => {
      active = false;
      controller.abort();
    };
  }, [url]);

  const handleLoadMore = async () => {
    if (isLoadingMore || isLoading) return;
    setIsLoadingMore(true);
    try {
      const start = entries.length + 1;
      const data = await scanMediaUrl(url, start, 50);
      const scanData = data?.scan ?? data;
      const nextItems: AlbumEntry[] = (scanData.entries || []).map((e: any, idx: number) => ({
        id: e.id || `item-${start + idx}`,
        url: e.url || e.webpage_url || url,
        title: e.title || `Track ${start + idx}`,
        duration: e.durationString || e.duration_string || e.duration || '',
        thumbnail: e.thumbnail,
        uploader: e.uploader || scanChannel,
        channel: e.channel || e.uploader || scanChannel,
        infoJsonPath: e.infoJsonPath || e.info_json_path,
      }));
      if (nextItems.length > 0) {
        setEntries((prev) => {
          const existing = new Set(prev.map((p) => p.url));
          const unique = nextItems.filter((n) => !existing.has(n.url));
          return [...prev, ...unique];
        });
        setSelectedIds((prev) => {
          const next = new Set(prev);
          nextItems.forEach((n) => next.add(n.id));
          return next;
        });
      }
      setHasMore(Boolean(scanData.hasMore) && nextItems.length > 0);
    } catch {
      // Keep already scanned items visible.
    } finally {
      setIsLoadingMore(false);
    }
  };

  const filteredEntries = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return entries;
    return entries.filter(
      (e) =>
        e.title.toLowerCase().includes(q) ||
        (e.channel || '').toLowerCase().includes(q) ||
        e.url.toLowerCase().includes(q)
    );
  }, [entries, searchQuery]);

  const toggleSelectAll = () => {
    if (selectedIds.size >= entries.length) {
      autoSelectRef.current = false;
      setSelectedIds(new Set());
    } else {
      autoSelectRef.current = true;
      setSelectedIds(new Set(entries.map((e) => e.id)));
    }
  };

  const toggleItem = (id: string) => {
    setSelectedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  };

  const handleDownloadSelected = async () => {
    const selected = entries.filter((e) => selectedIds.has(e.id));
    if (selected.length === 0) return;

    setIsSubmitting(true);
    try {
      const res = await enqueueItems(
        selected.map((e) => ({
          url: e.url,
          title: e.title,
          thumbnail: e.thumbnail,
          uploader: e.uploader,
          channel: e.channel || scanChannel,
          duration: e.duration,
          infoJsonPath: e.infoJsonPath,
        })),
        format,
        {
          groupTitle: scanTitle,
          groupType: selected.length > 1 ? 'playlist' : 'single',
          playlistTitle: scanTitle,
          channel: scanChannel || selected[0]?.channel,
        }
      );
      if (!res.success) {
        setError(res.error || 'Failed to enqueue selected items');
        return;
      }
      onSuccess();
      onClose();
    } catch (err: unknown) {
      setError(err instanceof Error ? err.message : 'Failed to enqueue selected items');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <AppleSheet
      isOpen={Boolean(url)}
      onClose={onClose}
      title={scanTitle}
      subtitle={
        scanChannel
          ? `${scanChannel} · ${totalEntries > entries.length ? `${entries.length} of ${totalEntries}` : entries.length} items`
          : `${entries.length} items detected`
      }
      maxWidthClass="max-w-2xl"
      leadingIcon={
        <div className="w-9 h-9 rounded-[11px] bg-[var(--accent-soft)] flex items-center justify-center text-[var(--accent-text)]">
          <ListMusic className="w-4 h-4" />
        </div>
      }
      trailingHeader={
        <AppleBadge
          label={`${selectedIds.size} selected`}
          variant="accent"
          icon={<Layers className="w-3 h-3" />}
        />
      }
      footer={
        <div className="flex flex-wrap items-center justify-between gap-3">
          <span className="text-[12px] text-[var(--label-secondary)]">
            {selectedIds.size > 1
              ? 'Will be grouped automatically as a batch'
              : 'Ready to enqueue'}
          </span>
          <div className="flex items-center gap-2 ml-auto">
            <AppleButton label="Cancel" variant="secondary" size="sm" onClick={onClose} />
            <AppleButton
              label={`Download (${selectedIds.size})`}
              variant="primary"
              size="sm"
              isLoading={isSubmitting}
              disabled={isLoading || isSubmitting || selectedIds.size === 0}
              icon={<Download className="w-3.5 h-3.5" />}
              onClick={handleDownloadSelected}
            />
          </div>
        </div>
      }
    >
      {/* Filter Toolbar */}
      {!isLoading && entries.length > 0 && (
        <div className="px-4 py-3 border-b border-[var(--separator)] bg-[var(--surface-tertiary)] flex flex-col sm:flex-row sm:items-center gap-2.5 sticky top-0 z-10">
          <div className="flex-1 min-w-0">
            <AppleSearchField
              ariaLabel="Filter entries"
              value={searchQuery}
              onChange={setSearchQuery}
              placeholder="Filter videos or tracks..."
            />
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <AppleButton
              label={selectedIds.size >= entries.length ? 'Clear All' : 'Select All'}
              size="sm"
              variant="secondary"
              icon={
                selectedIds.size >= entries.length ? (
                  <CheckSquare className="w-3.5 h-3.5" />
                ) : (
                  <Square className="w-3.5 h-3.5" />
                )
              }
              onClick={toggleSelectAll}
            />
            <AppleSelect
              ariaLabel="Quality"
              value={format}
              onChange={(val) => setFormat(val)}
              options={FORMAT_OPTIONS}
            />
          </div>
        </div>
      )}

      {/* Entries List */}
      <div className="p-4 space-y-2 min-h-[260px]">
        {isLoading ? (
          <div className="flex flex-col items-center justify-center py-14 gap-3 text-center">
            <Loader2 className="w-7 h-7 animate-spin text-[var(--accent-text)]" />
            <div className="space-y-1">
              <p className="text-[14px] font-semibold text-[var(--label-primary)]">
                Inspecting source playlist or channel...
              </p>
              <p className="text-[12px] font-mono text-[var(--label-secondary)] max-w-md truncate">
                {url}
              </p>
            </div>
          </div>
        ) : error ? (
          <AppleBanner status="error" title="Unable to inspect source" description={error} />
        ) : filteredEntries.length === 0 ? (
          <div className="py-12 text-center text-[14px] text-[var(--label-secondary)]">
            No matching entries found.
          </div>
        ) : (
          <div className="space-y-2">
            {isStreaming && (
              <div className="flex items-center gap-2 px-3 py-2 rounded-[12px] bg-[var(--accent-soft)] text-[12px] font-medium text-[var(--label-primary)]">
                <Loader2 className="w-3.5 h-3.5 animate-spin text-[var(--accent-text)] shrink-0" />
                <span>Scanning... {entries.length} items found</span>
              </div>
            )}
            {filteredEntries.map((item, idx) => {
              const isSelected = selectedIds.has(item.id);
              return (
                <button
                  key={`${item.id}-${idx}`}
                  type="button"
                  onClick={() => toggleItem(item.id)}
                  className={cn(
                    'apple-focus w-full min-h-[54px] flex items-center gap-3 p-2.5 rounded-[14px] border text-left transition-colors cursor-pointer',
                    isSelected
                      ? 'bg-[var(--accent-soft)] border-[var(--accent)]'
                      : 'bg-[var(--surface-card)] border-[var(--separator)] hover:bg-[var(--surface-hover)]'
                  )}
                >
                  <div
                    className={cn(
                      'w-5 h-5 rounded-[6px] border flex items-center justify-center shrink-0 transition-colors',
                      isSelected
                        ? 'bg-[var(--accent)] border-[var(--accent)] text-[var(--on-accent)]'
                        : 'border-[var(--separator-strong)] bg-[var(--surface-secondary)]'
                    )}
                  >
                    {isSelected && <Check className="w-3.5 h-3.5" />}
                  </div>

                  {item.thumbnail && (
                    <img
                      src={item.thumbnail}
                      alt=""
                      className="w-16 h-10 rounded-[8px] object-cover border border-[var(--separator)] shrink-0 bg-[var(--surface-secondary)]"
                    />
                  )}

                  <div className="flex-1 min-w-0">
                    <p className="text-[14px] font-medium text-[var(--label-primary)] truncate">
                      {item.title}
                    </p>
                    <p className="text-[12px] text-[var(--label-secondary)] truncate">
                      {item.channel || item.uploader || 'Source item'}
                    </p>
                  </div>

                  {item.duration && (
                    <span className="text-[12px] font-mono tabular-nums text-[var(--label-secondary)] shrink-0">
                      {String(item.duration)}
                    </span>
                  )}
                </button>
              );
            })}

            {hasMore && (
              <div className="pt-2 flex justify-center">
                <AppleButton
                  label={isLoadingMore ? 'Loading more...' : 'Load More Entries'}
                  variant="secondary"
                  size="sm"
                  isLoading={isLoadingMore}
                  onClick={handleLoadMore}
                />
              </div>
            )}
          </div>
        )}
      </div>
    </AppleSheet>
  );
}
