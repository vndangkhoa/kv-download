'use client';

import React from 'react';
import { ActiveTab } from '@/types';
import { Download, Compass, Film, Settings } from 'lucide-react';
import { cn } from '@/lib/utils';

interface MobileNavProps {
  activeTab: ActiveTab;
  setActiveTab: (tab: ActiveTab) => void;
  totalTasks: number;
  visible: boolean;
}

const NAV_ITEMS: {
  id: ActiveTab;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
}[] = [
  { id: 'download-center', label: 'Queue', icon: Download },
  { id: 'browser', label: 'Browser', icon: Compass },
  { id: 'history', label: 'Gallery', icon: Film },
  { id: 'settings', label: 'Settings', icon: Settings },
];

export function MobileNav({
  activeTab,
  setActiveTab,
  totalTasks,
  visible,
}: MobileNavProps) {
  if (!visible) return null;

  return (
    <div className="fixed bottom-0 left-0 right-0 z-40 px-3 pb-[max(0.625rem,env(safe-area-inset-bottom))] pointer-events-none">
      <nav
        aria-label="Primary Mobile Navigation"
        className="liquid-glass pointer-events-auto max-w-md mx-auto rounded-[26px] px-1.5 py-1.5"
      >
        <div className="grid grid-cols-4 gap-1">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                aria-current={isActive ? 'page' : undefined}
                className={cn(
                  'apple-focus relative flex flex-col items-center justify-center gap-0.5 min-h-[48px] px-2 py-1 rounded-[20px] transition-colors cursor-pointer select-none',
                  isActive
                    ? 'bg-[var(--accent-soft)] text-[var(--accent-text)] font-semibold'
                    : 'text-[var(--label-secondary)] hover:text-[var(--label-primary)] font-medium'
                )}
              >
                <Icon className="w-[20px] h-[20px]" aria-hidden="true" />
                <span className="text-[11px] tracking-tight leading-none">
                  {item.label}
                </span>
                {item.id === 'download-center' && totalTasks > 0 && (
                  <span className="absolute top-1 right-2.5 min-w-[18px] h-[18px] px-1 flex items-center justify-center rounded-full text-[11px] font-bold font-mono tabular-nums bg-[var(--accent)] text-[var(--on-accent)]">
                    {totalTasks > 99 ? '99+' : totalTasks}
                  </span>
                )}
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
