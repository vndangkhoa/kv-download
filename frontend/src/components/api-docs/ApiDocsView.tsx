'use client';

import React, { useState, useEffect } from 'react';
import { AppleBadge, AppleIconButton } from '@/components/ui/ApplePrimitives';
import { BookOpen, Check, Copy, Cpu, Terminal } from 'lucide-react';

const ENDPOINTS = [
  {
    method: 'POST',
    path: '/api/queue/add',
    desc: 'Enqueue one or multiple URLs or media items for background downloading.',
  },
  {
    method: 'GET',
    path: '/api/queue',
    desc: 'Retrieve active, pending, and completed download queue tasks.',
  },
  {
    method: 'GET',
    path: '/api/events',
    desc: 'Server-Sent Events (SSE) stream for live transfer speed and progress telemetry.',
  },
  {
    method: 'GET',
    path: '/api/gallery',
    desc: 'List organized media items and channel/category folders on disk.',
  },
];

export function ApiDocsView() {
  const [origin, setOrigin] = useState('http://localhost:9292');
  const [copiedPath, setCopiedPath] = useState<string | null>(null);

  useEffect(() => {
    if (typeof window !== 'undefined' && window.location?.origin) {
      setOrigin(window.location.origin);
    }
  }, []);

  const handleCopy = async (text: string) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedPath(text);
      setTimeout(() => setCopiedPath(null), 1200);
    } catch {
      // Ignore clipboard errors
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex items-start gap-3">
        <div className="w-9 h-9 rounded-[11px] bg-[var(--accent-soft)] text-[var(--accent-text)] flex items-center justify-center shrink-0">
          <BookOpen className="w-4 h-4" />
        </div>
        <div>
          <h4 className="text-[14px] font-bold text-[var(--label-primary)]">
            REST API & Aria2 JSON-RPC
          </h4>
          <p className="text-[12px] text-[var(--label-secondary)]">
            Connect automation scripts or browser download extensions directly to this server.
          </p>
        </div>
      </div>

      <div className="space-y-2">
        <div className="flex items-center gap-1.5 text-[12px] font-semibold text-[var(--label-secondary)]">
          <Terminal className="w-3.5 h-3.5" />
          <span>Core Endpoints</span>
        </div>

        <div className="divide-y divide-[var(--separator)] rounded-[14px] border border-[var(--separator)] bg-[var(--surface-tertiary)] overflow-hidden">
          {ENDPOINTS.map((ep) => {
            const fullUrl = `${origin}${ep.path}`;
            const isCopied = copiedPath === fullUrl;
            return (
              <div
                key={ep.path}
                className="px-3.5 py-2.5 flex items-center justify-between gap-3"
              >
                <div className="min-w-0 space-y-0.5">
                  <div className="flex items-center gap-2">
                    <AppleBadge
                      label={ep.method}
                      variant={ep.method === 'POST' ? 'success' : 'info'}
                    />
                    <code className="text-[12px] font-mono font-semibold text-[var(--label-primary)] truncate">
                      {ep.path}
                    </code>
                  </div>
                  <p className="text-[12px] text-[var(--label-secondary)]">{ep.desc}</p>
                </div>

                <AppleIconButton
                  label={`Copy ${ep.path} URL`}
                  size="sm"
                  variant="ghost"
                  icon={
                    isCopied ? (
                      <Check className="w-3.5 h-3.5 text-[var(--status-success)]" />
                    ) : (
                      <Copy className="w-3.5 h-3.5" />
                    )
                  }
                  onClick={() => handleCopy(fullUrl)}
                />
              </div>
            );
          })}
        </div>
      </div>

      <div className="rounded-[14px] border border-[var(--separator)] bg-[var(--surface-tertiary)] p-3.5 flex items-center justify-between gap-3">
        <div className="space-y-0.5 min-w-0">
          <div className="flex items-center gap-1.5 text-[13px] font-semibold text-[var(--label-primary)]">
            <Cpu className="w-3.5 h-3.5 text-[var(--accent-text)]" />
            <span>Aria2 JSON-RPC Endpoint</span>
          </div>
          <p className="text-[12px] text-[var(--label-secondary)] truncate font-mono">
            {origin}/jsonrpc
          </p>
        </div>

        <AppleIconButton
          label="Copy Aria2 JSON-RPC URL"
          size="sm"
          variant="secondary"
          icon={
            copiedPath === `${origin}/jsonrpc` ? (
              <Check className="w-3.5 h-3.5 text-[var(--status-success)]" />
            ) : (
              <Copy className="w-3.5 h-3.5" />
            )
          }
          onClick={() => handleCopy(`${origin}/jsonrpc`)}
        />
      </div>
    </div>
  );
}
