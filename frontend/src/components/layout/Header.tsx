'use client';

import React from 'react';
import { ThemeMode, ActiveTab } from '@/types';
import { NavMode } from '@/hooks/useAdaptiveLayout';
import {
  Sun,
  Moon,
  Laptop,
  Cookie,
  Zap,
  Activity,
  WifiOff,
  PanelLeft,
} from 'lucide-react';
import {
  AppleButton,
  AppleIconButton,
  AppleSegmentedControl,
} from '@/components/ui/ApplePrimitives';
import { cn } from '@/lib/utils';

interface HeaderProps {
  activeTab: ActiveTab;
  totalTasks: number;
  isConnected: boolean;
  globalSpeed: string;
  theme: ThemeMode;
  onSetTheme: (mode: ThemeMode) => void;
  onOpenCookies: () => void;
  navMode: NavMode;
  onToggleSidebar: () => void;
  isScrolled: boolean;
}

const TAB_TITLES: Record<ActiveTab, { title: string; mobileTitle: string; subtitle: string }> = {
  'download-center': {
    title: 'Download Queue',
    mobileTitle: 'Queue',
    subtitle: 'Grouped transfers, playlists & format selection',
  },
  browser: {
    title: 'In-App Browser',
    mobileTitle: 'Browser',
    subtitle: 'Chromium viewport, DNS-resilient proxy & media sniffer',
  },
  history: {
    title: 'Media Gallery',
    mobileTitle: 'Gallery',
    subtitle: 'Organized folders, ZIP archives & instant playback',
  },
  settings: {
    title: 'Settings',
    mobileTitle: 'Settings',
    subtitle: 'Storage layout, engine workers, PWA & appearance',
  },
};

export function Header({
  activeTab,
  totalTasks,
  isConnected,
  globalSpeed,
  theme,
  onSetTheme,
  onOpenCookies,
  navMode,
  onToggleSidebar,
  isScrolled,
}: HeaderProps) {
  const info = TAB_TITLES[activeTab];
  const nextQuickTheme: ThemeMode =
    theme === 'dark' ? 'light' : theme === 'light' ? 'system' : 'dark';

  return (
    <header
      className={cn(
        'sticky top-0 z-30 shrink-0 px-3 pt-[max(0.5rem,env(safe-area-inset-top))] pb-1.5 sm:px-5',
        isScrolled && 'transition-shadow'
      )}
    >
      <div
        className={cn(
          'liquid-glass rounded-[20px] px-3 py-2 sm:px-4 sm:py-2.5 flex items-center justify-between gap-2.5 transition-colors',
          isScrolled && 'bg-[var(--glass-regular-scrolled)]'
        )}
      >
        {/* Leading: Title & Mobile Brand */}
        <div className="flex items-center gap-2.5 min-w-0">
          {navMode === 'bottom-bar' ? (
            <div className="hidden min-[380px]:flex w-8 h-8 rounded-[10px] bg-[var(--accent)] items-center justify-center shrink-0 shadow-sm">
              <Zap className="w-4 h-4 text-[var(--on-accent)] fill-current" aria-hidden="true" />
            </div>
          ) : navMode === 'sidebar' ? (
            <div className="hidden lg:hidden">
              <AppleIconButton
                label="Toggle navigation sidebar"
                size="sm"
                variant="ghost"
                icon={<PanelLeft className="w-4 h-4" />}
                onClick={onToggleSidebar}
              />
            </div>
          ) : null}

          <div className="flex items-baseline gap-2 min-w-0">
            <h1 className="text-[16px] sm:text-[18px] font-bold tracking-tight text-[var(--label-primary)] truncate">
              <span className="sm:hidden">{info.mobileTitle}</span>
              <span className="hidden sm:inline">{info.title}</span>
            </h1>
            {activeTab === 'download-center' && totalTasks > 0 && (
              <span className="hidden sm:inline-flex items-center px-2 py-0.5 rounded-full text-[11px] font-semibold font-mono tabular-nums bg-[var(--accent-soft)] text-[var(--accent-text)] shrink-0">
                {totalTasks}
              </span>
            )}
            <span className="hidden xl:inline text-[12px] text-[var(--label-secondary)] truncate">
              {info.subtitle}
            </span>
          </div>
        </div>

        {/* Trailing: Signature Telemetry Pill, Cookie Manager, Appearance */}
        <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
          <div
            className="flex items-center gap-1.5 min-h-[34px] px-2.5 py-1 rounded-full bg-[var(--surface-secondary)] border border-[var(--separator)] text-[12px] font-medium"
            title={isConnected ? 'Live SSE engine connected' : 'Engine reconnecting'}
          >
            {isConnected ? (
              <Activity className="w-3.5 h-3.5 text-[var(--status-success)] shrink-0" aria-hidden="true" />
            ) : (
              <WifiOff className="w-3.5 h-3.5 text-[var(--status-danger)] shrink-0" aria-hidden="true" />
            )}
            <span className="font-mono tabular-nums text-[var(--label-primary)] text-[12px] font-semibold">
              {isConnected ? globalSpeed || '0 KB/s' : 'Offline'}
            </span>
          </div>

          <div className="hidden sm:block">
            <AppleButton
              label="Cookies"
              size="sm"
              variant="secondary"
              icon={<Cookie className="w-3.5 h-3.5" />}
              onClick={onOpenCookies}
              title="Manage authentication cookies"
            />
          </div>
          <div className="sm:hidden">
            <AppleIconButton
              label="Manage cookies"
              size="sm"
              variant="secondary"
              icon={<Cookie className="w-4 h-4" />}
              onClick={onOpenCookies}
            />
          </div>

          <div className="hidden lg:block">
            <AppleSegmentedControl
              ariaLabel="Color appearance"
              size="sm"
              value={theme}
              onChange={(val) => onSetTheme(val)}
              options={[
                {
                  value: 'light',
                  label: 'Light',
                  hideLabelOnMobile: true,
                  icon: <Sun className="w-3.5 h-3.5" />,
                },
                {
                  value: 'dark',
                  label: 'Dark',
                  hideLabelOnMobile: true,
                  icon: <Moon className="w-3.5 h-3.5" />,
                },
                {
                  value: 'system',
                  label: 'Auto',
                  hideLabelOnMobile: true,
                  icon: <Laptop className="w-3.5 h-3.5" />,
                },
              ]}
            />
          </div>

          <div className="lg:hidden">
            <AppleIconButton
              label={`Appearance: ${theme} (tap to switch)`}
              size="sm"
              variant="secondary"
              icon={
                theme === 'dark' ? (
                  <Moon className="w-4 h-4" />
                ) : theme === 'light' ? (
                  <Sun className="w-4 h-4" />
                ) : (
                  <Laptop className="w-4 h-4" />
                )
              }
              onClick={() => onSetTheme(nextQuickTheme)}
            />
          </div>
        </div>
      </div>
    </header>
  );
}
