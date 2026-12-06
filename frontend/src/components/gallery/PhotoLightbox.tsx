'use client';

import React, { useEffect, useState } from 'react';
import { usePlayer } from '@/context/PlayerContext';
import { Download, ZoomIn, ZoomOut, X, Image as ImageIcon } from 'lucide-react';
import { AppleIconButton } from '@/components/ui/ApplePrimitives';
import { cn } from '@/lib/utils';

export function PhotoLightbox() {
  const { lightboxPhoto, closePhotoLightbox } = usePlayer();
  const [zoomed, setZoomed] = useState(false);

  useEffect(() => {
    setZoomed(false);
    if (!lightboxPhoto) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') closePhotoLightbox();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [lightboxPhoto, closePhotoLightbox]);

  if (!lightboxPhoto) return null;

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label={lightboxPhoto.title}
      className="fixed inset-0 z-50 flex flex-col bg-black/95 text-white"
    >
      {/* Floating Clear Glass Top Bar */}
      <div className="px-3 pt-[max(0.75rem,env(safe-area-inset-top))] sm:px-6 z-20 shrink-0">
        <div className="liquid-glass-clear rounded-[18px] px-3.5 py-2.5 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-9 h-9 rounded-[11px] bg-white/15 flex items-center justify-center shrink-0">
              <ImageIcon className="w-4 h-4" />
            </div>
            <div className="min-w-0">
              <p className="text-[14px] font-semibold truncate">{lightboxPhoto.title}</p>
              <p className="text-[12px] text-white/75 truncate">
                {lightboxPhoto.channel || 'Photo'}
                {lightboxPhoto.humanSize ? ` · ${lightboxPhoto.humanSize}` : ''}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <AppleIconButton
              label={zoomed ? 'Zoom out' : 'Zoom in'}
              variant="glass"
              size="sm"
              icon={zoomed ? <ZoomOut className="w-4 h-4" /> : <ZoomIn className="w-4 h-4" />}
              onClick={() => setZoomed((z) => !z)}
            />
            <a
              href={lightboxPhoto.downloadUrl}
              download
              className="apple-focus inline-flex items-center gap-1.5 min-h-[44px] md:min-h-[32px] px-3 rounded-[10px] text-[12px] font-semibold liquid-glass-clear hover:opacity-90"
            >
              <Download className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">Save</span>
            </a>
            <AppleIconButton
              label="Close photo"
              variant="glass"
              size="sm"
              icon={<X className="w-4 h-4" />}
              onClick={closePhotoLightbox}
            />
          </div>
        </div>
      </div>

      {/* Photo Stage */}
      <div
        className="flex-1 flex items-center justify-center p-4 overflow-auto cursor-zoom-in"
        onClick={(e) => {
          if (e.target === e.currentTarget) closePhotoLightbox();
        }}
      >
        <img
          src={lightboxPhoto.url}
          alt={lightboxPhoto.title}
          onClick={() => setZoomed((z) => !z)}
          className={cn(
            'rounded-[12px] transition-transform duration-200 select-none',
            zoomed
              ? 'max-w-none max-h-none scale-125 cursor-zoom-out'
              : 'max-w-full max-h-full object-contain cursor-zoom-in'
          )}
        />
      </div>
    </div>
  );
}
