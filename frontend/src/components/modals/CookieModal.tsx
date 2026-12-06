'use client';

import React, { useState, useEffect } from 'react';
import {
  AppleBanner,
  AppleButton,
  AppleSheet,
} from '@/components/ui/ApplePrimitives';
import { getSavedCookies, setSavedCookies } from '@/lib/api';
import { Save, Trash2, Check, Cookie } from 'lucide-react';

interface CookieModalProps {
  isOpen: boolean;
  onOpenChange: (open: boolean) => void;
}

export function CookieModal({ isOpen, onOpenChange }: CookieModalProps) {
  const [cookieText, setCookieText] = useState('');
  const [savedFeedback, setSavedFeedback] = useState(false);

  useEffect(() => {
    if (isOpen) {
      setCookieText(getSavedCookies());
      setSavedFeedback(false);
    }
  }, [isOpen]);

  const handleSave = () => {
    setSavedCookies(cookieText);
    setSavedFeedback(true);
    setTimeout(() => {
      setSavedFeedback(false);
      onOpenChange(false);
    }, 650);
  };

  const handleClear = () => {
    setCookieText('');
    setSavedCookies('');
    setSavedFeedback(false);
  };

  return (
    <AppleSheet
      isOpen={isOpen}
      onClose={() => onOpenChange(false)}
      title="Cookie Manager"
      subtitle="Netscape cookies.txt for age-gated or member-only downloads"
      maxWidthClass="max-w-xl"
      leadingIcon={
        <div className="w-9 h-9 rounded-[11px] bg-[var(--status-warning-soft)] flex items-center justify-center text-[var(--status-warning)]">
          <Cookie className="w-4 h-4" />
        </div>
      }
      footer={
        <div className="flex flex-wrap items-center justify-between gap-2">
          <AppleButton
            label="Clear Cookies"
            variant="ghost"
            size="sm"
            icon={<Trash2 className="w-3.5 h-3.5" />}
            onClick={handleClear}
          />
          <div className="flex items-center gap-2">
            <AppleButton
              label="Cancel"
              variant="secondary"
              size="sm"
              onClick={() => onOpenChange(false)}
            />
            <AppleButton
              label={savedFeedback ? 'Saved' : 'Save Cookies'}
              variant="primary"
              size="sm"
              icon={
                savedFeedback ? <Check className="w-3.5 h-3.5" /> : <Save className="w-3.5 h-3.5" />
              }
              onClick={handleSave}
            />
          </div>
        </div>
      }
    >
      <div className="p-4 sm:p-5 space-y-3.5">
        <AppleBanner
          status="info"
          title="Stored locally in this browser"
          description="Your cookies are sent directly with download and channel scan requests, and can be cleared at any time."
        />

        <div className="space-y-1.5">
          <label
            htmlFor="cookies-textarea"
            className="text-[13px] font-semibold text-[var(--label-primary)]"
          >
            Netscape cookies.txt content
          </label>
          <textarea
            id="cookies-textarea"
            value={cookieText}
            onChange={(e) => setCookieText(e.target.value)}
            rows={9}
            placeholder="# Netscape HTTP Cookie File&#10;.youtube.com&#9;TRUE&#9;/&#9;TRUE&#9;1799999999&#9;SID&#9;..."
            className="apple-focus w-full rounded-[14px] bg-[var(--surface-secondary)] border border-[var(--separator)] p-3 text-[12px] font-mono text-[var(--label-primary)] placeholder:text-[var(--label-tertiary)] resize-y"
          />
        </div>
      </div>
    </AppleSheet>
  );
}
