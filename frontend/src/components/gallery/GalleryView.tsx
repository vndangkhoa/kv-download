'use client';

import React, { useState, useEffect, useMemo, useCallback } from 'react';
import {
  GalleryFolder,
  GalleryItem,
  GallerySortMode,
  MediaType,
  ViewMode,
} from '@/types';
import { FoldPosture } from '@/hooks/useAdaptiveLayout';
import { GalleryCard } from './GalleryCard';
import {
  deleteMultipleGalleryFiles,
  fetchGallery,
  getFolderZipUrl,
  organizeGalleryLibrary,
} from '@/lib/api';
import { detectPlatform, formatBytes, cn } from '@/lib/utils';
import {
  AppleAlertDialog,
  AppleBadge,
  AppleBanner,
  AppleButton,
  AppleSearchField,
  AppleSegmentedControl,
  AppleSelect,
} from '@/components/ui/ApplePrimitives';
import {
  Film,
  Folder,
  FolderArchive,
  FolderKanban,
  FolderSync,
  Image as ImageIcon,
  Layers,
  LayoutGrid,
  List,
  Loader2,
  Music,
  Rows3,
  Trash2,
} from 'lucide-react';

type GroupViewMode = 'flat' | 'folder' | 'platform';

const SORT_OPTIONS: { label: string; value: GallerySortMode }[] = [
  { label: 'Newest First', value: 'newest' },
  { label: 'Oldest First', value: 'oldest' },
  { label: 'Largest Size', value: 'size_desc' },
  { label: 'Smallest Size', value: 'size_asc' },
  { label: 'Title A-Z', value: 'name_asc' },
  { label: 'Title Z-A', value: 'name_desc' },
  { label: 'Channel / Folder', value: 'channel_asc' },
];

export function GalleryView({ foldPosture = 'flat' }: { foldPosture?: FoldPosture }) {
  const [items, setItems] = useState<GalleryItem[]>([]);
  const [folders, setFolders] = useState<GalleryFolder[]>([]);
  const [totalSize, setTotalSize] = useState('');
  const [isLoading, setIsLoading] = useState(true);
  const [isOrganizing, setIsOrganizing] = useState(false);
  const [organizeMessage, setOrganizeMessage] = useState<string | null>(null);

  const [activeCategory, setActiveCategory] = useState<'all' | MediaType>('all');
  const [selectedFolder, setSelectedFolder] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [sortBy, setSortBy] = useState<GallerySortMode>('newest');
  const [groupMode, setGroupMode] = useState<GroupViewMode>('folder');
  const [viewMode, setViewMode] = useState<ViewMode>('standard');

  const [selectedPaths, setSelectedPaths] = useState<Set<string>>(new Set());
  const [showBatchDeleteDialog, setShowBatchDeleteDialog] = useState(false);
  const [isBatchDeleting, setIsBatchDeleting] = useState(false);

  const loadGallery = useCallback(async () => {
    setIsLoading(true);
    try {
      const data = await fetchGallery({ sort: sortBy });
      setItems(data.items || []);
      setFolders(data.folders || []);
      setTotalSize(data.totalSize || '');
    } catch (err) {
      console.error('Failed to load gallery:', err);
    } finally {
      setIsLoading(false);
    }
  }, [sortBy]);

  useEffect(() => {
    loadGallery();
  }, [loadGallery]);

  const handleAutoOrganize = async () => {
    setIsOrganizing(true);
    setOrganizeMessage(null);
    try {
      const res = await organizeGalleryLibrary();
      setOrganizeMessage(
        `Organized library using "${res.organizeMode || 'configured'}" layout (${res.movedFiles ?? 0} files relocated, ${res.totalItems ?? items.length} indexed).`
      );
      await loadGallery();
    } catch (err: unknown) {
      setOrganizeMessage(err instanceof Error ? err.message : 'Failed to auto-organize library');
    } finally {
      setIsOrganizing(false);
    }
  };

  const toggleSelect = (path: string) => {
    setSelectedPaths((prev) => {
      const next = new Set(prev);
      if (next.has(path)) next.delete(path);
      else next.add(path);
      return next;
    });
  };

  const handleConfirmBatchDelete = async () => {
    if (selectedPaths.size === 0) return;
    setIsBatchDeleting(true);
    try {
      await deleteMultipleGalleryFiles(Array.from(selectedPaths));
      setSelectedPaths(new Set());
      setShowBatchDeleteDialog(false);
      await loadGallery();
    } finally {
      setIsBatchDeleting(false);
    }
  };

  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    const list = items.filter((item) => {
      if (activeCategory !== 'all' && item.type !== activeCategory) return false;
      if (selectedFolder) {
        const ch = (item.channel || '').toLowerCase();
        const grp = (item.group || '').toLowerCase();
        const pth = (item.path || '').toLowerCase();
        const fLower = selectedFolder.toLowerCase();
        if (
          ch !== fLower &&
          grp !== fLower &&
          !pth.includes(`/${fLower}/`) &&
          !pth.startsWith(`${fLower}/`)
        ) {
          return false;
        }
      }
      if (q) {
        const hay = [item.title, item.name, item.channel, item.group, item.platform, item.path]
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
          return a.modTime.localeCompare(b.modTime);
        case 'size_desc':
          return (b.sizeInBytes || 0) - (a.sizeInBytes || 0);
        case 'size_asc':
          return (a.sizeInBytes || 0) - (b.sizeInBytes || 0);
        case 'name_asc':
          return (a.title || a.name).localeCompare(b.title || b.name);
        case 'name_desc':
          return (b.title || b.name).localeCompare(a.title || a.name);
        case 'channel_asc':
          return (a.channel || 'zzz').localeCompare(b.channel || 'zzz');
        case 'newest':
        default:
          return b.modTime.localeCompare(a.modTime);
      }
    });
    return copy;
  }, [items, activeCategory, selectedFolder, searchQuery, sortBy]);

  const groupedSections = useMemo(() => {
    if (groupMode === 'flat' || selectedFolder) {
      return [{ key: 'all', title: selectedFolder || 'All Media', items: filteredItems }];
    }

    const map = new Map<string, GalleryItem[]>();
    for (const item of filteredItems) {
      const key =
        groupMode === 'platform'
          ? item.platform || detectPlatform(item.url || '').name || 'Local'
          : item.channel || item.group || 'General';
      const arr = map.get(key);
      if (arr) arr.push(item);
      else map.set(key, [item]);
    }

    return Array.from(map.entries())
      .map(([key, sectionItems]) => ({
        key,
        title: key,
        items: sectionItems,
      }))
      .sort((a, b) => a.title.localeCompare(b.title));
  }, [filteredItems, groupMode, selectedFolder]);

  // Even-column grids on unfolded foldables so cards divide cleanly around the center hinge
  const gridClass =
    viewMode === 'list'
      ? 'flex flex-col gap-2'
      : foldPosture === 'book'
        ? 'grid grid-cols-2 gap-3.5'
        : viewMode === 'compact'
          ? 'grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3'
          : 'grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4';

  return (
    <div className="max-w-7xl mx-auto space-y-4">
      {/* Library Controls Card */}
      <section className="rounded-[22px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] p-3.5 sm:p-4 space-y-3">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-2.5">
          <div className="flex-1 max-w-md">
            <AppleSearchField
              ariaLabel="Search library"
              value={searchQuery}
              onChange={setSearchQuery}
              placeholder="Search title, channel, folder, or platform..."
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            {selectedFolder && (
              <a
                href={getFolderZipUrl(selectedFolder)}
                download
                className="apple-focus inline-flex items-center gap-1.5 min-h-[44px] md:min-h-[34px] px-3 rounded-[10px] text-[13px] font-semibold border border-[var(--separator)] bg-[var(--surface-secondary)] text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors"
              >
                <FolderArchive className="w-3.5 h-3.5 text-[var(--accent-text)]" />
                Folder ZIP
              </a>
            )}

            <AppleButton
              label="Auto-Organize"
              size="sm"
              variant="secondary"
              isLoading={isOrganizing}
              icon={<FolderSync className="w-3.5 h-3.5" />}
              onClick={handleAutoOrganize}
            />

            <AppleSelect
              ariaLabel="Sort gallery"
              value={sortBy}
              onChange={(val) => setSortBy(val)}
              options={SORT_OPTIONS}
            />
          </div>
        </div>

        <div className="flex flex-col md:flex-row md:items-center justify-between gap-2.5 pt-2.5 border-t border-[var(--separator)]">
          <div className="overflow-x-auto scrollbar-none pb-0.5">
            <AppleSegmentedControl
              ariaLabel="Media type filter"
              size="sm"
              value={activeCategory}
              onChange={(val) => setActiveCategory(val)}
              options={[
                { value: 'all', label: 'All' },
                { value: 'video', label: 'Videos', icon: <Film className="w-3.5 h-3.5" /> },
                { value: 'audio', label: 'Audio', icon: <Music className="w-3.5 h-3.5" /> },
                { value: 'photo', label: 'Photos', icon: <ImageIcon className="w-3.5 h-3.5" /> },
              ]}
            />
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <AppleSegmentedControl
              ariaLabel="Library grouping"
              size="sm"
              value={groupMode}
              onChange={(val) => setGroupMode(val)}
              options={[
                { value: 'folder', label: 'Folder', icon: <FolderKanban className="w-3.5 h-3.5" /> },
                { value: 'platform', label: 'Platform', icon: <Layers className="w-3.5 h-3.5" /> },
                { value: 'flat', label: 'Flat' },
              ]}
            />

            <AppleSegmentedControl
              ariaLabel="Gallery card size"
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

        {/* Folder Filter Pills */}
        {folders.length > 0 && (
          <div className="flex items-center gap-1.5 overflow-x-auto scrollbar-none pt-1">
            <button
              type="button"
              onClick={() => setSelectedFolder('')}
              className={cn(
                'apple-focus shrink-0 inline-flex items-center gap-1.5 min-h-[36px] px-3 py-1 rounded-full text-[12px] font-semibold border transition-colors cursor-pointer tabular-nums',
                !selectedFolder
                  ? 'bg-[var(--accent)] border-transparent text-[var(--on-accent)]'
                  : 'bg-[var(--surface-secondary)] border-[var(--separator)] text-[var(--label-secondary)] hover:text-[var(--label-primary)]'
              )}
            >
              All ({items.length})
              {totalSize ? ` · ${totalSize}` : ''}
            </button>

            {folders.map((folder) => {
              const isActive = selectedFolder === folder.name;
              return (
                <button
                  key={folder.name}
                  type="button"
                  onClick={() => setSelectedFolder(isActive ? '' : folder.name)}
                  className={cn(
                    'apple-focus shrink-0 inline-flex items-center gap-1.5 min-h-[36px] px-3 py-1 rounded-full text-[12px] font-semibold border transition-colors cursor-pointer',
                    isActive
                      ? 'bg-[var(--accent)] border-transparent text-[var(--on-accent)]'
                      : 'bg-[var(--surface-secondary)] border-[var(--separator)] text-[var(--label-secondary)] hover:text-[var(--label-primary)]'
                  )}
                >
                  <Folder className="w-3.5 h-3.5" />
                  <span>{folder.name}</span>
                  <span className="font-mono tabular-nums opacity-80">({folder.fileCount})</span>
                </button>
              );
            })}
          </div>
        )}
      </section>

      {organizeMessage && (
        <AppleBanner
          status="success"
          title="Library Organization Complete"
          description={organizeMessage}
          onDismiss={() => setOrganizeMessage(null)}
        />
      )}

      {/* Batch Selection Toolbar */}
      {selectedPaths.size > 0 && (
        <div className="liquid-glass rounded-[18px] p-2.5 sm:px-4 flex flex-wrap items-center justify-between gap-2">
          <div className="flex flex-wrap items-center gap-2">
            <AppleBadge label={`${selectedPaths.size} selected`} variant="accent" />
            <AppleButton
              label="Select All Visible"
              size="sm"
              variant="ghost"
              onClick={() => setSelectedPaths(new Set(filteredItems.map((i) => i.path)))}
            />
            <AppleButton
              label="Clear"
              size="sm"
              variant="ghost"
              onClick={() => setSelectedPaths(new Set())}
            />
          </div>

          <AppleButton
            label={`Delete Selected (${selectedPaths.size})`}
            size="sm"
            variant="destructive"
            icon={<Trash2 className="w-3.5 h-3.5" />}
            onClick={() => setShowBatchDeleteDialog(true)}
          />
        </div>
      )}

      {/* Library Grid */}
      {isLoading ? (
        <div className="py-16 flex flex-col items-center justify-center gap-3">
          <Loader2 className="w-7 h-7 animate-spin text-[var(--accent-text)]" />
          <span className="text-[14px] text-[var(--label-secondary)]">
            Scanning organized media library...
          </span>
        </div>
      ) : filteredItems.length === 0 ? (
        <div className="rounded-[22px] border border-[var(--separator)] bg-[var(--surface-card)] shadow-[var(--shadow-card)] py-14 px-6 text-center space-y-2.5">
          <div className="w-12 h-12 rounded-[16px] bg-[var(--accent-soft)] text-[var(--accent-text)] flex items-center justify-center mx-auto">
            <Film className="w-6 h-6" />
          </div>
          <h3 className="text-[16px] font-bold text-[var(--label-primary)]">No media files found</h3>
          <p className="text-[13px] text-[var(--label-secondary)] max-w-md mx-auto">
            Completed downloads and organized channel folders will appear here automatically.
          </p>
        </div>
      ) : (
        <div className="space-y-6">
          {groupedSections.map((section) => {
            const sectionBytes = section.items.reduce(
              (sum, it) => sum + (it.sizeInBytes || 0),
              0
            );
            return (
              <section key={section.key} className="space-y-3">
                {groupMode !== 'flat' && !selectedFolder && (
                  <div className="flex items-center justify-between gap-2 pb-2 border-b border-[var(--separator)]">
                    <div className="flex items-center gap-2 min-w-0">
                      <Folder className="w-4 h-4 text-[var(--accent-text)] shrink-0" />
                      <h3 className="text-[15px] font-bold text-[var(--label-primary)] truncate">
                        {section.title}
                      </h3>
                      <AppleBadge label={`${section.items.length}`} variant="neutral" />
                      <span className="text-[12px] font-mono tabular-nums text-[var(--label-secondary)]">
                        {formatBytes(sectionBytes)}
                      </span>
                    </div>

                    {groupMode === 'folder' && section.title !== 'General' && (
                      <a
                        href={getFolderZipUrl(section.title)}
                        download
                        className="apple-focus inline-flex items-center gap-1.5 min-h-[34px] px-2.5 py-1 rounded-[10px] text-[12px] font-semibold text-[var(--accent-text)] hover:bg-[var(--accent-soft)] transition-colors"
                      >
                        <FolderArchive className="w-3.5 h-3.5" />
                        ZIP
                      </a>
                    )}
                  </div>
                )}

                <div className={gridClass}>
                  {section.items.map((item) => (
                    <GalleryCard
                      key={item.id || item.path}
                      item={item}
                      viewMode={viewMode}
                      isSelected={selectedPaths.has(item.path)}
                      onToggleSelect={toggleSelect}
                      onDeleted={loadGallery}
                    />
                  ))}
                </div>
              </section>
            );
          })}
        </div>
      )}

      <AppleAlertDialog
        isOpen={showBatchDeleteDialog}
        onClose={() => setShowBatchDeleteDialog(false)}
        title="Delete Selected Media Files?"
        description={`Permanently delete ${selectedPaths.size} selected file(s) from server storage? This cannot be undone.`}
        confirmLabel="Delete All"
        isLoading={isBatchDeleting}
        onConfirm={handleConfirmBatchDelete}
      />
    </div>
  );
}
