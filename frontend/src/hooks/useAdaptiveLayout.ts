'use client';

import { useEffect, useState, useCallback } from 'react';

export type SizeClass = 'compact' | 'medium' | 'regular';
export type NavMode = 'bottom-bar' | 'rail' | 'sidebar';
export type FoldPosture = 'flat' | 'book' | 'tabletop';

export interface AdaptiveLayoutState {
  width: number;
  height: number;
  sizeClass: SizeClass;
  navMode: NavMode;
  foldPosture: FoldPosture;
  isLandscape: boolean;
  isMobile: boolean;
  isStandalonePwa: boolean;
  isSidebarCollapsed: boolean;
  sidebarWidthPx: number;
  toggleSidebar: () => void;
  setSidebarCollapsed: (collapsed: boolean) => void;
}

const SIDEBAR_COLLAPSE_KEY = 'kv_sidebar_collapsed';

function computeLayoutState(
  width: number,
  height: number,
  hasDualHorizontal: boolean,
  hasDualVertical: boolean,
  isStandalonePwa: boolean,
  isSidebarCollapsed: boolean
): Omit<AdaptiveLayoutState, 'toggleSidebar' | 'setSidebarCollapsed'> {
  const isLandscape = width > height;
  const sizeClass: SizeClass =
    width < 640 ? 'compact' : width < 1024 ? 'medium' : 'regular';

  let foldPosture: FoldPosture = 'flat';
  if (hasDualVertical) {
    foldPosture = 'tabletop';
  } else if (hasDualHorizontal) {
    foldPosture = 'book';
  } else if (width >= 660 && width <= 960 && Math.abs(width - height) < 260) {
    // Unfolded foldable inner display heuristic (e.g. Pixel Fold / Galaxy Z Fold / iPhone Duo)
    foldPosture = 'book';
  }

  // Per Apple HIG:
  // - Compact portrait phone / foldable outer cover -> floating bottom tab bar
  // - Compact height landscape phone OR medium width (foldable unfolded / tablet portrait) -> leading vertical rail
  // - Regular desktop / tablet landscape (>= 1024px) -> collapsible sidebar
  let navMode: NavMode;
  if (sizeClass === 'regular') {
    navMode = 'sidebar';
  } else if (sizeClass === 'medium' || (isLandscape && height < 520)) {
    navMode = 'rail';
  } else {
    navMode = 'bottom-bar';
  }

  const sidebarWidthPx =
    navMode === 'bottom-bar'
      ? 0
      : navMode === 'rail'
        ? 76
        : isSidebarCollapsed
          ? 76
          : 252;

  return {
    width,
    height,
    sizeClass,
    navMode,
    foldPosture,
    isLandscape,
    isMobile: navMode === 'bottom-bar',
    isStandalonePwa,
    isSidebarCollapsed,
    sidebarWidthPx,
  };
}

export function useAdaptiveLayout(): AdaptiveLayoutState {
  const [dims, setDims] = useState({ width: 1280, height: 800 });
  const [segments, setSegments] = useState({ horizontal: false, vertical: false });
  const [isStandalonePwa, setIsStandalonePwa] = useState(false);
  const [isSidebarCollapsed, setIsSidebarCollapsed] = useState(false);

  useEffect(() => {
    try {
      const saved = localStorage.getItem(SIDEBAR_COLLAPSE_KEY);
      if (saved === 'true') setIsSidebarCollapsed(true);
    } catch {
      // Ignore storage failures
    }
  }, []);

  useEffect(() => {
    if (typeof window === 'undefined') return;

    const mqlH = window.matchMedia('(horizontal-viewport-segments: 2)');
    const mqlV = window.matchMedia('(vertical-viewport-segments: 2)');
    const mqlStandalone = window.matchMedia('(display-mode: standalone)');

    const sync = () => {
      setDims({ width: window.innerWidth, height: window.innerHeight });
      setSegments({ horizontal: mqlH.matches, vertical: mqlV.matches });
      const iosStandalone = Boolean((window.navigator as { standalone?: boolean }).standalone);
      setIsStandalonePwa(mqlStandalone.matches || iosStandalone);
    };

    sync();
    window.addEventListener('resize', sync);
    mqlH.addEventListener?.('change', sync);
    mqlV.addEventListener?.('change', sync);
    mqlStandalone.addEventListener?.('change', sync);

    return () => {
      window.removeEventListener('resize', sync);
      mqlH.removeEventListener?.('change', sync);
      mqlV.removeEventListener?.('change', sync);
      mqlStandalone.removeEventListener?.('change', sync);
    };
  }, []);

  const setSidebarCollapsed = useCallback((collapsed: boolean) => {
    setIsSidebarCollapsed(collapsed);
    try {
      localStorage.setItem(SIDEBAR_COLLAPSE_KEY, String(collapsed));
    } catch {
      // Ignore
    }
  }, []);

  const toggleSidebar = useCallback(() => {
    setIsSidebarCollapsed((prev) => {
      const next = !prev;
      try {
        localStorage.setItem(SIDEBAR_COLLAPSE_KEY, String(next));
      } catch {
        // Ignore
      }
      return next;
    });
  }, []);

  const base = computeLayoutState(
    dims.width,
    dims.height,
    segments.horizontal,
    segments.vertical,
    isStandalonePwa,
    isSidebarCollapsed
  );

  return {
    ...base,
    toggleSidebar,
    setSidebarCollapsed,
  };
}
