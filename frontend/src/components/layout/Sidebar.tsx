'use client';

import React from 'react';
import { ActiveTab } from '@/types';
import { NavMode } from '@/hooks/useAdaptiveLayout';
import {
  Download,
  Compass,
  Film,
  Settings,
  PanelLeftClose,
  PanelLeftOpen,
  Wifi,
  WifiOff,
  Zap,
} from 'lucide-react';
import { cn } from '@/lib/utils';

interface SidebarProps {
  activeTab: ActiveTab;
  setActiveTab: (tab: ActiveTab) => void;
  totalTasks: number;
  isConnected: boolean;
  ytdlpVersion?: string;
  navMode: NavMode;
  isCollapsed: boolean;
  onToggleCollapse: () => void;
}

const NAV_ITEMS: {
  id: ActiveTab;
  label: string;
  shortLabel: string;
  icon: React.ComponentType<{ className?: string }>;
}[] = [
  { id: 'download-center', label: 'Download Queue', shortLabel: 'Queue', icon: Download },
  { id: 'browser', label: 'In-App Browser', shortLabel: 'Browser', icon: Compass },
  { id: 'history', label: 'Media Gallery', shortLabel: 'Gallery', icon: Film },
  { id: 'settings', label: 'Settings', shortLabel: 'Settings', icon: Settings },
];

export function Sidebar({
  activeTab,
  setActiveTab,
  totalTasks,
  isConnected,
  ytdlpVersion,
  navMode,
  isCollapsed,
  onToggleCollapse,
}: SidebarProps) {
  if (navMode === 'bottom-bar') return null;

  const compactRail = navMode === 'rail' || isCollapsed;

  return (
    <aside
      aria-label="Primary Sidebar"
      className={cn(
        'shrink-0 h-dvh p-2.5 pr-0 z-30 select-none transition-[width] duration-200',
        compactRail ? 'w-[78px]' : 'w-[252px]'
      )}
    >
      <div className="liquid-glass h-full rounded-[22px] flex flex-col overflow-hidden">
        {/* Brand Header + Collapse Toggle */}
        <div
          className={cn(
            'flex items-center border-b border-[var(--separator)] shrink-0',
            compactRail ? 'flex-col gap-2 py-3 px-2' : 'justify-between gap-2 px-3.5 py-3.5'
          )}
        >
          <div className="flex items-center gap-2.5 min-w-0">
            <div className="w-9 h-9 rounded-[11px] bg-[var(--accent)] flex items-center justify-center shrink-0 shadow-sm">
              <Zap className="w-4 h-4 text-[var(--on-accent)] fill-current" aria-hidden="true" />
            </div>
            {!compactRail && (
              <div className="flex flex-col min-w-0">
                <span className="font-bold text-[15px] tracking-tight text-[var(--label-primary)] truncate">
                  KV Download
                </span>
                <span className="text-[11px] font-medium text-[var(--label-tertiary)] truncate">
                  Personal Media Studio
                </span>
              </div>
            )}
          </div>

          {navMode === 'sidebar' && (
            <button
              type="button"
              onClick={onToggleCollapse}
              aria-label={isCollapsed ? 'Expand sidebar' : 'Collapse sidebar'}
              title={isCollapsed ? 'Expand sidebar (⌘\\)' : 'Collapse sidebar (⌘\\)'}
              className="apple-focus w-8 h-8 rounded-[10px] flex items-center justify-center text-[var(--label-secondary)] hover:text-[var(--label-primary)] hover:bg-[var(--surface-hover)] transition-colors cursor-pointer shrink-0"
            >
              {isCollapsed ? (
                <PanelLeftOpen className="w-4 h-4" />
              ) : (
                <PanelLeftClose className="w-4 h-4" />
              )}
            </button>
          )}
        </div>

        {/* Engine Status Strip near top (per Apple HIG sidebars.md: keep critical status away from bottom edge) */}
        <div className={cn('px-2.5 pt-2.5', compactRail && 'px-2')}>
          <div
            title={
              isConnected
                ? `Engine Live${ytdlpVersion ? ` · yt-dlp ${ytdlpVersion}` : ''}`
                : 'Engine Reconnecting'
            }
            className={cn(
              'rounded-[12px] bg-[var(--surface-hover)] border border-[var(--separator)] flex items-center',
              compactRail ? 'justify-center py-2 px-1' : 'justify-between px-3 py-2 gap-2'
            )}
          >
            <div className="flex items-center gap-1.5 min-w-0">
              {isConnected ? (
                <Wifi className="w-3.5 h-3.5 text-[var(--status-success)] shrink-0" aria-hidden="true" />
              ) : (
                <WifiOff className="w-3.5 h-3.5 text-[var(--status-danger)] shrink-0" aria-hidden="true" />
              )}
              {!compactRail && (
                <span
                  className={cn(
                    'text-[12px] font-semibold truncate',
                    isConnected ? 'text-[var(--status-success)]' : 'text-[var(--status-danger)]'
                  )}
                >
                  {isConnected ? 'Live Engine' : 'Offline'}
                </span>
              )}
            </div>
            {!compactRail && ytdlpVersion && (
              <span className="text-[11px] font-mono tabular-nums text-[var(--label-tertiary)] truncate">
                {ytdlpVersion}
              </span>
            )}
          </div>
        </div>

        {/* Navigation Destinations */}
        <nav aria-label="Primary" className="flex-1 px-2 py-3 space-y-1 overflow-y-auto">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            const showBadge = item.id === 'download-center' && totalTasks > 0;

            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                aria-current={isActive ? 'page' : undefined}
                aria-label={item.label}
                title={item.label}
                className={cn(
                  'apple-focus relative w-full flex items-center rounded-[13px] transition-colors cursor-pointer',
                  compactRail
                    ? 'flex-col justify-center gap-1 py-2.5 px-1 min-h-[54px]'
                    : 'justify-between px-3 py-2.5 min-h-[42px] text-left',
                  isActive
                    ? 'bg-[var(--accent-soft)] text-[var(--accent-text)] font-semibold'
                    : 'text-[var(--label-secondary)] hover:text-[var(--label-primary)] hover:bg-[var(--surface-hover)] font-medium'
                )}
              >
                <div
                  className={cn(
                    'flex items-center min-w-0',
                    compactRail ? 'flex-col gap-1' : 'gap-2.5'
                  )}
                >
                  <Icon
                    className={cn(
                      'w-[18px] h-[18px] shrink-0',
                      isActive ? 'text-[var(--accent-text)]' : 'text-[var(--label-secondary)]'
                    )}
                    aria-hidden="true"
                  />
                  <span
                    className={cn(
                      'truncate',
                      compactRail ? 'text-[11px] leading-tight' : 'text-[14px]'
                    )}
                  >
                    {compactRail ? item.shortLabel : item.label}
                  </span>
                </div>

                {showBadge && (
                  <span
                    className={cn(
                      'inline-flex items-center justify-center rounded-full text-[11px] font-mono font-bold tabular-nums',
                      compactRail
                        ? 'absolute top-1.5 right-1.5 min-w-[18px] h-[18px] px-1 bg-[var(--accent)] text-[var(--on-accent)]'
                        : 'min-w-[22px] h-[20px] px-1.5 bg-[var(--accent)] text-[var(--on-accent)]'
                    )}
                  >
                    {totalTasks > 99 ? '99+' : totalTasks}
                  </span>
                )}
              </button>
            );
          })}
        </nav>
      </div>
    </aside>
  );
}
