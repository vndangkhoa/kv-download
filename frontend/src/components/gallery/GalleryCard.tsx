'use client';

import React, { useState } from 'react';
import { GalleryItem, ViewMode } from '@/types';
import { usePlayer } from '@/context/PlayerContext';
import { deleteGalleryFile } from '@/lib/api';
import { detectPlatform, cn } from '@/lib/utils';
import {
  AppleAlertDialog,
  AppleBadge,
  AppleButton,
  AppleIconButton,
} from '@/components/ui/ApplePrimitives';
import {
  Check,
  Download,
  Film,
  Image as ImageIcon,
  Music,
  Play,
  Trash2,
} from 'lucide-react';

interface GalleryCardProps {
  item: GalleryItem;
  viewMode: ViewMode;
  isSelected: boolean;
  onToggleSelect: (path: string) => void;
  onDeleted: () => void;
}

export function GalleryCard({
  item,
  viewMode,
  isSelected,
  onToggleSelect,
  onDeleted,
}: GalleryCardProps) {
  const { playMedia, openPhotoLightbox } = usePlayer();
  const [imgError, setImgError] = useState(false);
  const [showDeleteDialog, setShowDeleteDialog] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);

  const displayTitle = item.title || item.name;
  const platformName = item.platform || detectPlatform(item.url || '').name;
  const isPhoto = item.type === 'photo';
  const isAudio = item.type === 'audio';

  const streamUrl = `/download?file=${encodeURIComponent(item.path)}&inline=true`;
  const downloadUrl = `/download?file=${encodeURIComponent(item.path)}`;
  const thumbSrc = isPhoto
    ? streamUrl
    : item.thumbnail || `/thumbnail?path=${encodeURIComponent(item.path)}`;

  const handleOpenPhoto = () => {
    openPhotoLightbox({
      url: streamUrl,
      downloadUrl,
      title: displayTitle,
      channel: item.channel,
      humanSize: item.humanSize,
    });
  };

  const handleConfirmDelete = async () => {
    setIsDeleting(true);
    try {
      await deleteGalleryFile(item.path);
      setShowDeleteDialog(false);
      onDeleted();
    } finally {
      setIsDeleting(false);
    }
  };

  if (viewMode === 'list') {
    return (
      <>
        <div
          className={cn(
            'group flex items-center justify-between gap-3 p-3 rounded-[16px] border transition-colors shadow-[var(--shadow-card)]',
            isSelected
              ? 'bg-[var(--accent-soft)] border-[var(--accent)]'
              : 'bg-[var(--surface-card)] border-[var(--separator)] hover:border-[var(--separator-strong)]'
          )}
        >
          <div className="flex items-center gap-3 min-w-0 flex-1">
            <button
              type="button"
              onClick={() => onToggleSelect(item.path)}
              aria-label={`Select ${displayTitle}`}
              aria-pressed={isSelected}
              className="apple-focus min-w-[44px] min-h-[44px] md:min-w-[28px] md:min-h-[28px] -ml-1.5 md:ml-0 flex items-center justify-center shrink-0 cursor-pointer"
            >
              <span
                className={cn(
                  'w-5 h-5 rounded-[6px] border flex items-center justify-center transition-colors',
                  isSelected
                    ? 'bg-[var(--accent)] border-[var(--accent)] text-[var(--on-accent)]'
                    : 'border-[var(--separator-strong)] bg-[var(--surface-secondary)]'
                )}
              >
                {isSelected && <Check className="w-3.5 h-3.5" />}
              </span>
            </button>

            <div className="w-16 h-10 rounded-[10px] overflow-hidden border border-[var(--separator)] bg-[var(--surface-secondary)] shrink-0 flex items-center justify-center">
              {!imgError ? (
                <img
                  src={thumbSrc}
                  alt={displayTitle}
                  loading="lazy"
                  className="w-full h-full object-cover"
                  onError={() => setImgError(true)}
                />
              ) : isAudio ? (
                <Music className="w-4 h-4 text-[var(--accent-text)]" />
              ) : (
                <Film className="w-4 h-4 text-[var(--label-tertiary)]" />
              )}
            </div>

            <div className="flex-1 min-w-0">
              <p className="text-[14px] font-semibold text-[var(--label-primary)] truncate">
                {displayTitle}
              </p>
              <p className="text-[12px] text-[var(--label-secondary)] truncate">
                {item.channel || 'General'}
                {item.group ? ` · ${item.group}` : ''}
                {platformName && platformName !== 'Web' ? ` · ${platformName}` : ''}
                {' · '}
                <span className="font-mono tabular-nums">{item.humanSize}</span>
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            {!isPhoto ? (
              <AppleButton
                label="Play"
                size="sm"
                variant="primary"
                icon={<Play className="w-3.5 h-3.5 fill-current" />}
                onClick={() => playMedia(item)}
              />
            ) : (
              <AppleButton
                label="View"
                size="sm"
                variant="secondary"
                icon={<ImageIcon className="w-3.5 h-3.5" />}
                onClick={handleOpenPhoto}
              />
            )}
            <a
              href={downloadUrl}
              download={item.name}
              aria-label={`Download ${displayTitle}`}
              title="Download to device"
              className="apple-focus inline-flex items-center justify-center min-h-[44px] min-w-[44px] md:min-h-[32px] md:min-w-[32px] p-2 md:p-1.5 rounded-[10px] border border-[var(--separator)] bg-[var(--surface-secondary)] text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors"
            >
              <Download className="w-4 h-4 md:w-3.5 md:h-3.5" />
            </a>
            <AppleIconButton
              label={`Delete ${displayTitle}`}
              size="sm"
              variant="ghost"
              icon={<Trash2 className="w-4 h-4 text-[var(--status-danger)]" />}
              onClick={() => setShowDeleteDialog(true)}
            />
          </div>
        </div>

        <AppleAlertDialog
          isOpen={showDeleteDialog}
          onClose={() => setShowDeleteDialog(false)}
          title="Delete Media File?"
          description={`Permanently delete "${displayTitle}" (${item.humanSize}) from server storage?`}
          confirmLabel="Delete File"
          isLoading={isDeleting}
          onConfirm={handleConfirmDelete}
        />
      </>
    );
  }

  return (
    <>
      <article
        className={cn(
          'group flex flex-col justify-between rounded-[20px] border overflow-hidden transition-colors shadow-[var(--shadow-card)]',
          isSelected
            ? 'bg-[var(--accent-soft)] border-[var(--accent)]'
            : 'bg-[var(--surface-card)] border-[var(--separator)] hover:border-[var(--separator-strong)]'
        )}
      >
        {/* Artwork Preview */}
        <div
          className={cn(
            'relative w-full bg-[var(--surface-secondary)] overflow-hidden',
            viewMode === 'compact' ? 'aspect-[16/10]' : 'aspect-video'
          )}
        >
          {!imgError ? (
            <img
              src={thumbSrc}
              alt={displayTitle}
              loading="lazy"
              className="w-full h-full object-cover cursor-pointer"
              onClick={() => (isPhoto ? handleOpenPhoto() : playMedia(item))}
              onError={() => setImgError(true)}
            />
          ) : (
            <button
              type="button"
              onClick={() => (isPhoto ? handleOpenPhoto() : playMedia(item))}
              aria-label={`Open ${displayTitle}`}
              className="w-full h-full flex items-center justify-center text-[var(--label-tertiary)] cursor-pointer"
            >
              {isAudio ? (
                <Music className="w-10 h-10 text-[var(--accent-text)]" />
              ) : isPhoto ? (
                <ImageIcon className="w-10 h-10" />
              ) : (
                <Film className="w-10 h-10" />
              )}
            </button>
          )}

          {/* Accessible 44px selection tap region */}
          <button
            type="button"
            onClick={() => onToggleSelect(item.path)}
            aria-label={`Select ${displayTitle}`}
            aria-pressed={isSelected}
            className={cn(
              'apple-focus absolute top-1 left-1 w-11 h-11 md:w-9 md:h-9 flex items-center justify-center rounded-full cursor-pointer transition-opacity',
              isSelected
                ? 'opacity-100'
                : 'opacity-85 md:opacity-0 md:group-hover:opacity-100 focus-visible:opacity-100'
            )}
          >
            <span
              className={cn(
                'w-6 h-6 rounded-[8px] border flex items-center justify-center shadow-sm',
                isSelected
                  ? 'bg-[var(--accent)] border-[var(--accent)] text-[var(--on-accent)]'
                  : 'liquid-glass-clear border-white/50 text-white'
              )}
            >
              {isSelected && <Check className="w-3.5 h-3.5" />}
            </span>
          </button>

          {item.channel && (
            <span className="liquid-glass-clear absolute top-2.5 right-2.5 max-w-[60%] truncate px-2.5 py-0.5 rounded-full text-[11px] font-medium">
              {item.channel}
            </span>
          )}

          <div className="absolute bottom-2 right-2 flex items-center gap-1">
            {item.duration && (
              <span className="liquid-glass-clear px-2 py-0.5 rounded-full text-[11px] font-mono tabular-nums">
                {item.duration}
              </span>
            )}
            <span className="liquid-glass-clear px-2 py-0.5 rounded-full text-[11px] font-mono tabular-nums">
              {item.humanSize}
            </span>
          </div>
        </div>

        {/* Metadata & Actions */}
        <div
          className={cn(
            'flex flex-col flex-1 justify-between gap-2.5',
            viewMode === 'compact' ? 'p-3' : 'p-3.5'
          )}
        >
          <div className="space-y-1.5">
            <h4
              className={cn(
                'font-semibold text-[var(--label-primary)] leading-snug',
                viewMode === 'compact' ? 'text-[13px] line-clamp-1' : 'text-[14px] line-clamp-2'
              )}
              title={displayTitle}
            >
              {displayTitle}
            </h4>

            <div className="flex flex-wrap items-center gap-1.5">
              {platformName && <AppleBadge label={platformName} variant="neutral" />}
              {item.group && item.group !== item.channel && (
                <AppleBadge label={item.group} variant="accent" />
              )}
            </div>
          </div>

          <div className="flex items-center justify-between gap-2 pt-2.5 border-t border-[var(--separator)]">
            {!isPhoto ? (
              <AppleButton
                label="Play"
                size="sm"
                variant="primary"
                icon={<Play className="w-3.5 h-3.5 fill-current" />}
                onClick={() => playMedia(item)}
              />
            ) : (
              <AppleButton
                label="View"
                size="sm"
                variant="secondary"
                icon={<ImageIcon className="w-3.5 h-3.5" />}
                onClick={handleOpenPhoto}
              />
            )}

            <div className="flex items-center gap-1">
              <a
                href={downloadUrl}
                download={item.name}
                aria-label={`Save ${displayTitle}`}
                title="Save to device"
                className="apple-focus inline-flex items-center justify-center min-h-[44px] min-w-[44px] md:min-h-[32px] md:min-w-[32px] p-2 md:p-1.5 rounded-[10px] border border-[var(--separator)] bg-[var(--surface-secondary)] text-[var(--label-primary)] hover:bg-[var(--surface-pressed)] transition-colors"
              >
                <Download className="w-4 h-4 md:w-3.5 md:h-3.5" />
              </a>
              <AppleIconButton
                label={`Delete ${displayTitle}`}
                size="sm"
                variant="ghost"
                icon={<Trash2 className="w-4 h-4 text-[var(--status-danger)]" />}
                onClick={() => setShowDeleteDialog(true)}
              />
            </div>
          </div>
        </div>
      </article>

      <AppleAlertDialog
        isOpen={showDeleteDialog}
        onClose={() => setShowDeleteDialog(false)}
        title="Delete Media File?"
        description={`Permanently delete "${displayTitle}" (${item.humanSize}) from server storage?`}
        confirmLabel="Delete File"
        isLoading={isDeleting}
        onConfirm={handleConfirmDelete}
      />
    </>
  );
}
