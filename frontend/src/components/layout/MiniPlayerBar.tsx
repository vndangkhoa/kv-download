'use client';

import React, { useEffect, useState, useRef } from 'react';
import Hls from 'hls.js';
import { usePlayer } from '@/context/PlayerContext';
import { FoldPosture, NavMode } from '@/hooks/useAdaptiveLayout';
import {
  Play,
  Pause,
  X,
  Maximize2,
  Minimize2,
  SkipBack,
  SkipForward,
  Volume2,
  VolumeX,
  Music,
  Film,
  Download,
  RefreshCw,
} from 'lucide-react';
import { AppleButton, AppleIconButton } from '@/components/ui/ApplePrimitives';
import { formatTime, cn } from '@/lib/utils';

const PLAYBACK_RATES = [1, 1.25, 1.5, 2] as const;

export function MiniPlayerBar({
  navMode,
  sidebarWidthPx,
  foldPosture,
}: {
  navMode: NavMode;
  sidebarWidthPx: number;
  foldPosture: FoldPosture;
}) {
  const {
    currentMedia,
    isPlaying,
    currentTime,
    duration,
    volume,
    isExpanded,
    setIsExpanded,
    togglePlay,
    syncPlaying,
    seek,
    skip,
    setVolume,
    closePlayer,
    onTimeUpdate,
    videoRef,
    audioRef,
  } = usePlayer();

  const [isHoveredProgress, setIsHoveredProgress] = useState(false);
  const [useCompatFallback, setUseCompatFallback] = useState(false);
  const [playbackError, setPlaybackError] = useState<string | null>(null);
  const [playbackRate, setPlaybackRate] = useState<number>(1);
  const previousVolumeRef = useRef(1);
  const hlsInstanceRef = useRef<Hls | null>(null);
  const activeMediaKeyRef = useRef<string>('');

  useEffect(() => {
    activeMediaKeyRef.current = `${currentMedia?.id || ''}|${currentMedia?.streamUrl || ''}`;
    setUseCompatFallback(false);
    setPlaybackError(null);
    setPlaybackRate(1);
  }, [currentMedia?.id, currentMedia?.streamUrl]);

  useEffect(() => {
    if (!currentMedia) return;
    const el = currentMedia.isAudio ? audioRef.current : videoRef.current;
    if (el) {
      el.volume = volume;
      el.playbackRate = playbackRate;
    }
  }, [volume, playbackRate, currentMedia, audioRef, videoRef]);

  useEffect(() => {
    if (hlsInstanceRef.current) {
      hlsInstanceRef.current.destroy();
      hlsInstanceRef.current = null;
    }
    if (!currentMedia) return;
    const el = currentMedia.isAudio ? audioRef.current : videoRef.current;
    if (!el || !currentMedia.streamUrl) return;

    const effectiveSrc =
      useCompatFallback && !currentMedia.streamUrl.includes('compat=1')
        ? `${currentMedia.streamUrl}${currentMedia.streamUrl.includes('?') ? '&' : '?'}compat=1`
        : currentMedia.streamUrl;

    setPlaybackError(null);

    if (currentMedia.isHls && !currentMedia.isAudio) {
      const videoEl = el as HTMLVideoElement;
      if (videoEl.canPlayType('application/vnd.apple.mpegurl')) {
        videoEl.src = effectiveSrc;
        videoEl.play().catch(() => {});
      } else if (Hls.isSupported()) {
        const hls = new Hls({ enableWorker: true, lowLatencyMode: false });
        hlsInstanceRef.current = hls;
        hls.loadSource(effectiveSrc);
        hls.attachMedia(videoEl);
        hls.on(Hls.Events.MANIFEST_PARSED, () => {
          videoEl.play().catch(() => {});
        });
        hls.on(Hls.Events.ERROR, (_event, data) => {
          if (data.fatal) {
            if (data.type === Hls.ErrorTypes.NETWORK_ERROR) {
              hls.startLoad();
            } else if (data.type === Hls.ErrorTypes.MEDIA_ERROR) {
              hls.recoverMediaError();
            } else {
              setPlaybackError('Unable to decode this HLS stream in the current browser.');
              hls.destroy();
            }
          }
        });
      } else {
        setPlaybackError('HLS playback is not supported in this browser.');
      }
      return () => {
        if (hlsInstanceRef.current) {
          hlsInstanceRef.current.destroy();
          hlsInstanceRef.current = null;
        }
      };
    }

    el.src = effectiveSrc;
    el.play().catch(() => {});

    return () => {
      if (hlsInstanceRef.current) {
        hlsInstanceRef.current.destroy();
        hlsInstanceRef.current = null;
      }
    };
  }, [
    currentMedia?.id,
    currentMedia?.streamUrl,
    currentMedia?.isAudio,
    currentMedia?.isHls,
    useCompatFallback,
    audioRef,
    videoRef,
  ]);

  // Escape & Space keyboard shortcuts while expanded theater is open
  useEffect(() => {
    if (!isExpanded) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsExpanded(false);
      } else if (e.key === ' ' && (e.target as HTMLElement)?.tagName !== 'INPUT') {
        e.preventDefault();
        togglePlay();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [isExpanded, setIsExpanded, togglePlay]);

  if (!currentMedia) return null;

  const handleToggleMute = () => {
    if (volume > 0) {
      previousVolumeRef.current = volume;
      setVolume(0);
    } else {
      setVolume(previousVolumeRef.current || 1);
    }
  };

  const handleCycleSpeed = () => {
    const idx = PLAYBACK_RATES.indexOf(playbackRate as (typeof PLAYBACK_RATES)[number]);
    const next = PLAYBACK_RATES[(idx + 1) % PLAYBACK_RATES.length];
    setPlaybackRate(next);
  };

  const handleVideoFullscreen = () => {
    const v = videoRef.current;
    if (!v) return;
    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {});
    } else if (v.requestFullscreen) {
      v.requestFullscreen().catch(() => {});
    }
  };

  const handleSeekChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    seek(parseFloat(e.target.value));
  };

  const handleMediaError = () => {
    if (
      !useCompatFallback &&
      !currentMedia.isAudio &&
      currentMedia.streamUrl.startsWith('/download')
    ) {
      setUseCompatFallback(true);
      return;
    }

    const effectiveSrc =
      useCompatFallback && !currentMedia.streamUrl.includes('compat=1')
        ? `${currentMedia.streamUrl}${currentMedia.streamUrl.includes('?') ? '&' : '?'}compat=1`
        : currentMedia.streamUrl;
    const expectedKey = `${currentMedia.id}|${currentMedia.streamUrl}`;

    setPlaybackError('Browser could not decode this video format directly. Try Save File or Chrome/Edge.');
    fetch(effectiveSrc, { method: 'HEAD' })
      .then((resp) => {
        if (activeMediaKeyRef.current === expectedKey && resp.status === 404) {
          setPlaybackError('Media file was moved or deleted from server storage.');
        }
      })
      .catch(() => {});
  };

  const progressPercent = duration > 0 ? Math.min(100, (currentTime / duration) * 100) : 0;
  const dockLeftStyle =
    navMode === 'bottom-bar' ? undefined : { left: `${sidebarWidthPx + 16}px` };

  return (
    <>
      <audio
        ref={audioRef}
        preload="metadata"
        onLoadedMetadata={(e) => onTimeUpdate(e.currentTarget.currentTime, e.currentTarget.duration)}
        onDurationChange={(e) => onTimeUpdate(e.currentTarget.currentTime, e.currentTarget.duration)}
        onTimeUpdate={(e) => onTimeUpdate(e.currentTarget.currentTime, e.currentTarget.duration)}
        onPlay={() => syncPlaying(true)}
        onPause={() => syncPlaying(false)}
        onEnded={() => syncPlaying(false)}
        className="hidden"
      />

      {/* Expanded Theater Overlay (supports Foldable Tabletop posture) */}
      <div
        role={isExpanded ? 'dialog' : undefined}
        aria-modal={isExpanded ? 'true' : undefined}
        aria-label={isExpanded ? currentMedia.title : undefined}
        className={cn(
          'fixed inset-0 z-50 flex flex-col justify-between bg-black text-white transition-all duration-200',
          isExpanded ? 'opacity-100 pointer-events-auto' : 'opacity-0 pointer-events-none translate-y-6'
        )}
      >
        {/* Floating Clear Glass Top Bar */}
        <div className="px-3 pt-[max(0.75rem,env(safe-area-inset-top))] sm:px-6 z-20 shrink-0">
          <div className="liquid-glass-clear rounded-[18px] px-3.5 py-2.5 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3 min-w-0">
              <div className="w-9 h-9 rounded-[11px] bg-white/15 flex items-center justify-center shrink-0">
                {currentMedia.isAudio ? <Music className="w-4 h-4" /> : <Film className="w-4 h-4" />}
              </div>
              <div className="flex flex-col min-w-0">
                <span className="text-[14px] font-semibold truncate">{currentMedia.title}</span>
                <span className="text-[12px] text-white/75 truncate">
                  {currentMedia.channel || 'Media Studio'}
                  {currentMedia.humanSize ? ` · ${currentMedia.humanSize}` : ''}
                  {useCompatFallback ? ' · H.264 Compat' : ''}
                </span>
              </div>
            </div>

            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={handleCycleSpeed}
                className="apple-focus min-h-[44px] md:min-h-[32px] px-2.5 rounded-[10px] text-[12px] font-mono font-semibold bg-white/15 hover:bg-white/25 text-white transition-colors cursor-pointer tabular-nums"
                title="Playback speed"
              >
                {playbackRate}x
              </button>
              <a
                href={currentMedia.downloadUrl}
                download
                target="_blank"
                rel="noreferrer"
                className="apple-focus hidden sm:inline-flex items-center gap-1.5 min-h-[32px] px-3 rounded-[10px] text-[12px] font-semibold bg-white/15 hover:bg-white/25 text-white transition-colors"
              >
                <Download className="w-3.5 h-3.5" />
                Save File
              </a>
              {!currentMedia.isAudio && (
                <AppleIconButton
                  label="Fullscreen video"
                  variant="glass"
                  size="sm"
                  icon={<Maximize2 className="w-4 h-4" />}
                  onClick={handleVideoFullscreen}
                />
              )}
              <AppleIconButton
                label="Minimize player"
                variant="glass"
                size="sm"
                icon={<Minimize2 className="w-4 h-4" />}
                onClick={() => setIsExpanded(false)}
              />
              <AppleIconButton
                label="Close player"
                variant="glass"
                size="sm"
                icon={<X className="w-4 h-4" />}
                onClick={closePlayer}
              />
            </div>
          </div>
        </div>

        {/* Center Stage (pins cleanly to top half in Foldable Tabletop posture) */}
        <div
          className={cn(
            'flex-1 flex items-center justify-center p-4 sm:p-6 overflow-hidden relative',
            foldPosture === 'tabletop' && 'fold-tabletop-stage'
          )}
        >
          {currentMedia.isAudio ? (
            <div className="flex flex-col items-center gap-5 text-center max-w-md w-full px-4">
              <div className="relative w-52 h-52 sm:w-64 sm:h-64 rounded-[26px] overflow-hidden border border-white/15 bg-zinc-900 shadow-2xl">
                {currentMedia.thumbnail ? (
                  <img
                    src={currentMedia.thumbnail}
                    alt={currentMedia.title}
                    className="w-full h-full object-cover"
                  />
                ) : (
                  <div className="w-full h-full flex items-center justify-center text-indigo-400">
                    <Music className="w-20 h-20" />
                  </div>
                )}
              </div>
              <div className="space-y-1">
                <h3 className="text-[18px] font-bold text-white line-clamp-2">{currentMedia.title}</h3>
                <p className="text-[13px] text-white/70">{currentMedia.channel || 'Audio Track'}</p>
              </div>
            </div>
          ) : playbackError ? (
            <div className="flex flex-col items-center gap-3 text-center max-w-md p-6 rounded-[22px] border border-white/15 bg-zinc-900/95 text-white">
              <Film className="w-10 h-10 text-indigo-400" />
              <p className="text-[14px] font-medium text-white/90">{playbackError}</p>
              <div className="flex items-center gap-2 pt-1">
                <AppleButton
                  label="Retry Transcode"
                  size="sm"
                  variant="primary"
                  icon={<RefreshCw className="w-3.5 h-3.5" />}
                  onClick={() => {
                    setPlaybackError(null);
                    setUseCompatFallback((prev) => !prev);
                  }}
                />
                <a
                  href={currentMedia.downloadUrl}
                  download
                  className="inline-flex items-center gap-1.5 min-h-[34px] px-3 rounded-[10px] text-[13px] font-semibold bg-white/15 text-white hover:bg-white/25"
                >
                  <Download className="w-3.5 h-3.5" />
                  Save File
                </a>
              </div>
            </div>
          ) : (
            <video
              ref={videoRef}
              controls
              playsInline
              poster={currentMedia.thumbnail}
              className="max-h-full max-w-full rounded-[14px] outline-none shadow-2xl"
              onLoadedMetadata={(e) => {
                e.currentTarget.playbackRate = playbackRate;
                onTimeUpdate(e.currentTarget.currentTime, e.currentTarget.duration);
              }}
              onDurationChange={(e) => onTimeUpdate(e.currentTarget.currentTime, e.currentTarget.duration)}
              onTimeUpdate={(e) => onTimeUpdate(e.currentTarget.currentTime, e.currentTarget.duration)}
              onCanPlay={() => setPlaybackError(null)}
              onPlay={() => syncPlaying(true)}
              onPause={() => syncPlaying(false)}
              onEnded={() => syncPlaying(false)}
              onError={handleMediaError}
            />
          )}
        </div>

        {/* Theater Controls (Clear Liquid Glass Dock) */}
        <div
          className={cn(
            'px-3 pb-[max(0.75rem,env(safe-area-inset-bottom))] sm:px-6 z-20 shrink-0',
            foldPosture === 'tabletop' && 'fold-tabletop-controls flex items-center justify-center'
          )}
        >
          <div className="liquid-glass-clear max-w-3xl w-full mx-auto rounded-[22px] px-4 py-3.5 space-y-3">
            <div className="flex items-center gap-3">
              <span className="text-[12px] font-mono tabular-nums text-white/80 w-12 text-right shrink-0">
                {formatTime(currentTime)}
              </span>
              <input
                type="range"
                aria-label="Seek timeline"
                min={0}
                max={duration || 100}
                step={0.1}
                value={currentTime}
                onChange={handleSeekChange}
                className="flex-1 h-1.5 rounded-full accent-indigo-500 cursor-pointer"
              />
              <span className="text-[12px] font-mono tabular-nums text-white/80 w-12 shrink-0">
                {formatTime(duration)}
              </span>
            </div>

            <div className="flex items-center justify-center gap-4">
              <AppleIconButton
                label="Skip back 10 seconds"
                variant="glass"
                size="md"
                icon={<SkipBack className="w-4 h-4" />}
                onClick={() => skip(-10)}
              />
              <AppleButton
                label={isPlaying ? 'Pause' : 'Play'}
                variant="primary"
                size="md"
                icon={
                  isPlaying ? (
                    <Pause className="w-4 h-4 fill-current" />
                  ) : (
                    <Play className="w-4 h-4 fill-current" />
                  )
                }
                onClick={togglePlay}
              />
              <AppleIconButton
                label="Skip forward 10 seconds"
                variant="glass"
                size="md"
                icon={<SkipForward className="w-4 h-4" />}
                onClick={() => skip(10)}
              />
            </div>
          </div>
        </div>
      </div>

      {/* Floating Liquid Glass Compact Mini-Player Capsule */}
      {!isExpanded && (
        <div
          style={dockLeftStyle}
          className={cn(
            'fixed z-40 rounded-[20px] liquid-glass overflow-hidden transition-all duration-200',
            navMode === 'bottom-bar'
              ? 'left-3 right-3 bottom-[calc(88px+env(safe-area-inset-bottom))]'
              : 'right-5 bottom-4'
          )}
        >
          <div
            className="w-full h-1 bg-[var(--surface-secondary)] cursor-pointer relative"
            onMouseEnter={() => setIsHoveredProgress(true)}
            onMouseLeave={() => setIsHoveredProgress(false)}
          >
            <div
              className="h-full bg-[var(--accent)] transition-all duration-150"
              style={{ width: `${progressPercent}%` }}
            />
            {isHoveredProgress && (
              <input
                type="range"
                aria-label="Seek media position"
                min={0}
                max={duration || 100}
                step={0.1}
                value={currentTime}
                onChange={handleSeekChange}
                className="absolute inset-0 w-full opacity-0 cursor-pointer"
              />
            )}
          </div>

          <div className="flex items-center justify-between px-3 py-2 gap-2.5">
            <button
              type="button"
              onClick={() => setIsExpanded(true)}
              className="apple-focus flex items-center gap-2.5 min-w-0 flex-1 text-left rounded-[12px] cursor-pointer"
            >
              <div className="w-10 h-10 rounded-[10px] overflow-hidden bg-[var(--surface-secondary)] border border-[var(--separator)] shrink-0 flex items-center justify-center">
                {currentMedia.thumbnail ? (
                  <img
                    src={currentMedia.thumbnail}
                    alt={currentMedia.title}
                    className="w-full h-full object-cover"
                  />
                ) : currentMedia.isAudio ? (
                  <Music className="w-4 h-4 text-[var(--accent-text)]" />
                ) : (
                  <Film className="w-4 h-4 text-[var(--accent-text)]" />
                )}
              </div>
              <div className="flex flex-col min-w-0">
                <span className="text-[13px] font-semibold text-[var(--label-primary)] truncate">
                  {currentMedia.title}
                </span>
                <span className="text-[11px] font-mono tabular-nums text-[var(--label-secondary)] truncate">
                  {formatTime(currentTime)} / {formatTime(duration || 0)}
                  {currentMedia.channel ? ` · ${currentMedia.channel}` : ''}
                </span>
              </div>
            </button>

            <div className="flex items-center gap-1 shrink-0">
              <div className="hidden lg:flex items-center gap-1.5 mr-1">
                <AppleIconButton
                  label={volume > 0 ? 'Mute' : 'Unmute'}
                  variant="ghost"
                  size="sm"
                  icon={
                    volume === 0 ? <VolumeX className="w-4 h-4" /> : <Volume2 className="w-4 h-4" />
                  }
                  onClick={handleToggleMute}
                />
                <input
                  type="range"
                  aria-label="Volume"
                  min={0}
                  max={1}
                  step={0.05}
                  value={volume}
                  onChange={(e) => setVolume(parseFloat(e.target.value))}
                  className="w-16 h-1 accent-[var(--accent)] cursor-pointer"
                />
              </div>

              <div className="hidden sm:block">
                <AppleIconButton
                  label="Back 10 seconds"
                  variant="ghost"
                  size="sm"
                  icon={<SkipBack className="w-4 h-4" />}
                  onClick={() => skip(-10)}
                />
              </div>
              <AppleIconButton
                label={isPlaying ? 'Pause' : 'Play'}
                variant="primary"
                size="sm"
                icon={
                  isPlaying ? (
                    <Pause className="w-4 h-4 fill-current" />
                  ) : (
                    <Play className="w-4 h-4 fill-current" />
                  )
                }
                onClick={togglePlay}
              />
              <div className="hidden sm:block">
                <AppleIconButton
                  label="Forward 10 seconds"
                  variant="ghost"
                  size="sm"
                  icon={<SkipForward className="w-4 h-4" />}
                  onClick={() => skip(10)}
                />
              </div>
              <AppleIconButton
                label="Expand player"
                variant="ghost"
                size="sm"
                icon={<Maximize2 className="w-4 h-4" />}
                onClick={() => setIsExpanded(true)}
              />
              <AppleIconButton
                label="Close player"
                variant="ghost"
                size="sm"
                icon={<X className="w-4 h-4" />}
                onClick={closePlayer}
              />
            </div>
          </div>
        </div>
      )}
    </>
  );
}
