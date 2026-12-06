'use client';

import React, { useEffect, useState, useRef } from 'react';
import { ActiveTab } from '@/types';
import { useSSE } from '@/hooks/useSSE';
import { useTheme } from '@/hooks/useTheme';
import { useAdaptiveLayout } from '@/hooks/useAdaptiveLayout';
import { usePwa } from '@/hooks/usePwa';
import { usePlayer } from '@/context/PlayerContext';
import { fetchYtDlpVersion } from '@/lib/api';
import { extractUrlsFromText, cn } from '@/lib/utils';
import { Header } from '@/components/layout/Header';
import { Sidebar } from '@/components/layout/Sidebar';
import { MobileNav } from '@/components/layout/MobileNav';
import { MiniPlayerBar } from '@/components/layout/MiniPlayerBar';
import { PhotoLightbox } from '@/components/gallery/PhotoLightbox';
import { DownloadCenterView } from '@/components/download-center/DownloadCenterView';
import { GalleryView } from '@/components/gallery/GalleryView';
import { BrowserView } from '@/components/browser/BrowserView';
import { SettingsView } from '@/components/settings/SettingsView';
import { AlbumModal } from '@/components/modals/AlbumModal';
import { CookieModal } from '@/components/modals/CookieModal';

const VALID_TABS: ActiveTab[] = ['download-center', 'browser', 'history', 'settings'];

export default function App() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('download-center');
  const { taskList, isConnected, globalSpeed, syncQueue } = useSSE();
  const { theme, setTheme } = useTheme();
  const layout = useAdaptiveLayout();
  const pwa = usePwa();
  const { currentMedia } = usePlayer();

  const [ytdlpVersion, setYtdlpVersion] = useState<string>('');
  const [sharedUrlsText, setSharedUrlsText] = useState<string>('');
  const [albumUrl, setAlbumUrl] = useState<string | null>(null);
  const [showCookies, setShowCookies] = useState(false);
  const [isScrolled, setIsScrolled] = useState(false);
  const mainScrollRef = useRef<HTMLElement | null>(null);

  useEffect(() => {
    fetchYtDlpVersion()
      .then((info) => {
        const ver = info?.version || info?.current;
        if (ver) setYtdlpVersion(ver);
      })
      .catch(() => {});
  }, []);

  // Handle PWA Shortcuts (?tab=...) and Web Share Target (?url=...&text=...)
  useEffect(() => {
    if (typeof window === 'undefined') return;
    const params = new URLSearchParams(window.location.search);
    const tabParam = params.get('tab') as ActiveTab | null;
    if (tabParam && VALID_TABS.includes(tabParam)) {
      setActiveTab(tabParam);
    }

    const sharedCombined = [params.get('url'), params.get('text')]
      .filter(Boolean)
      .join('\n');
    if (sharedCombined) {
      const urls = extractUrlsFromText(sharedCombined);
      if (urls.length > 0) {
        setSharedUrlsText(urls.join('\n'));
        setActiveTab('download-center');
      }
    }
  }, []);

  // Desktop keyboard shortcuts: Cmd/Ctrl+\ to toggle sidebar, Alt+1..4 to switch tabs
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key === '\\') {
        e.preventDefault();
        layout.toggleSidebar();
      } else if (e.altKey && !e.metaKey && !e.ctrlKey) {
        if (e.key === '1') setActiveTab('download-center');
        else if (e.key === '2') setActiveTab('browser');
        else if (e.key === '3') setActiveTab('history');
        else if (e.key === '4') setActiveTab('settings');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [layout]);

  useEffect(() => {
    setIsScrolled(false);
    if (mainScrollRef.current) {
      mainScrollRef.current.scrollTop = 0;
    }
  }, [activeTab]);

  const hasMiniPlayer = Boolean(currentMedia);
  const bottomPaddingClass =
    layout.navMode === 'bottom-bar'
      ? hasMiniPlayer
        ? 'pb-[calc(168px+env(safe-area-inset-bottom))]'
        : 'pb-[calc(96px+env(safe-area-inset-bottom))]'
      : hasMiniPlayer
        ? 'pb-24'
        : 'pb-8';

  return (
    <div className="flex h-dvh w-screen overflow-hidden bg-[var(--surface-canvas)] text-[var(--label-primary)]">
      {/* Desktop Collapsible Sidebar / Tablet & Foldable Vertical Navigation Rail */}
      <Sidebar
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        totalTasks={taskList.length}
        isConnected={isConnected}
        ytdlpVersion={ytdlpVersion}
        navMode={layout.navMode}
        isCollapsed={layout.isSidebarCollapsed}
        onToggleCollapse={layout.toggleSidebar}
      />

      {/* Main Content Shell */}
      <div className="flex-1 flex flex-col min-w-0 overflow-hidden relative">
        <Header
          activeTab={activeTab}
          totalTasks={taskList.length}
          isConnected={isConnected}
          globalSpeed={globalSpeed}
          theme={theme}
          onSetTheme={setTheme}
          onOpenCookies={() => setShowCookies(true)}
          navMode={layout.navMode}
          onToggleSidebar={layout.toggleSidebar}
          isScrolled={isScrolled}
        />

        {/* Scrollable Content Layer (extends cleanly beneath floating Liquid Glass bars) */}
        <main
          ref={mainScrollRef}
          onScroll={(e) => {
            const top = e.currentTarget.scrollTop;
            setIsScrolled(top > 6);
          }}
          className={cn(
            activeTab === 'browser'
              ? cn(
                  'flex-1 min-h-0 overflow-hidden px-3 pt-1 flex flex-col',
                  layout.navMode === 'bottom-bar'
                    ? hasMiniPlayer
                      ? 'pb-[calc(148px+env(safe-area-inset-bottom))]'
                      : 'pb-[calc(82px+env(safe-area-inset-bottom))]'
                    : hasMiniPlayer
                      ? 'pb-20'
                      : 'pb-3'
                )
              : cn(
                  'flex-1 overflow-y-auto px-3.5 pt-3 sm:px-6 sm:pt-4',
                  bottomPaddingClass
                )
          )}
        >
          {activeTab === 'download-center' && (
            <DownloadCenterView
              tasks={taskList}
              onRefresh={syncQueue}
              onOpenAlbumModal={(url) => setAlbumUrl(url)}
              onOpenCookies={() => setShowCookies(true)}
              initialUrlsText={sharedUrlsText}
              onConsumedInitialUrls={() => setSharedUrlsText('')}
            />
          )}
          {activeTab === 'history' && <GalleryView foldPosture={layout.foldPosture} />}
          {activeTab === 'browser' && (
            <BrowserView
              onOpenAlbumModal={(url) => setAlbumUrl(url)}
              onQueued={() => {
                syncQueue();
                setActiveTab('download-center');
              }}
              foldPosture={layout.foldPosture}
              isMobile={layout.isMobile}
            />
          )}
          {activeTab === 'settings' && (
            <SettingsView theme={theme} onSetTheme={setTheme} pwa={pwa} />
          )}
        </main>
      </div>

      {/* Floating Liquid Glass Mini-Player Capsule & Expanded Theater */}
      <MiniPlayerBar
        navMode={layout.navMode}
        sidebarWidthPx={layout.sidebarWidthPx}
        foldPosture={layout.foldPosture}
      />

      {/* Full-Screen Photo Lightbox */}
      <PhotoLightbox />

      {/* Floating Liquid Glass Bottom Tab Bar (Compact Mobile / Outer Cover Screen) */}
      <MobileNav
        activeTab={activeTab}
        setActiveTab={setActiveTab}
        totalTasks={taskList.length}
        visible={layout.navMode === 'bottom-bar'}
      />

      {/* Adaptive Modals / Bottom Sheets */}
      {albumUrl && (
        <AlbumModal
          url={albumUrl}
          onClose={() => setAlbumUrl(null)}
          onSuccess={() => {
            syncQueue();
            setActiveTab('download-center');
          }}
        />
      )}

      <CookieModal isOpen={showCookies} onOpenChange={setShowCookies} />
    </div>
  );
}
