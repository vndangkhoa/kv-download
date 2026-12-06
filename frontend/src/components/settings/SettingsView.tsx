'use client';

import React, { useState, useEffect } from 'react';
import { OrganizeMode, ThemeMode, YtDlpVersionInfo } from '@/types';
import { PwaState } from '@/hooks/usePwa';
import {
  fetchStorageSettings,
  updateStorageSettings,
  organizeGalleryLibrary,
  fetchYtDlpVersion,
  updateYtDlpChannel,
  fetchWorkers,
  fetchPerformanceSettings,
  updatePerformanceSettings,
  getSavedRateLimit,
  setSavedRateLimit,
} from '@/lib/api';
import {
  AppleBadge,
  AppleBanner,
  AppleButton,
  AppleInsetGroup,
  AppleSegmentedControl,
  AppleSelect,
} from '@/components/ui/ApplePrimitives';
import { ApiDocsView } from '@/components/api-docs/ApiDocsView';
import {
  Check,
  ChevronDown,
  ChevronRight,
  Cpu,
  Download,
  FolderCog,
  FolderSync,
  HardDrive,
  Laptop,
  Moon,
  RefreshCw,
  Save,
  Smartphone,
  Sun,
} from 'lucide-react';

interface SettingsViewProps {
  theme: ThemeMode;
  onSetTheme: (t: ThemeMode) => void;
  pwa?: PwaState;
}

const ORGANIZE_OPTIONS: { label: string; value: OrganizeMode }[] = [
  { label: 'Category / Channel (Recommended)', value: 'category_channel' },
  { label: 'Channel / Category', value: 'channel_category' },
  { label: 'Platform / Channel', value: 'platform_channel' },
  { label: 'Flat by Category', value: 'flat_category' },
];

const WORKER_OPTIONS = ['1', '2', '3', '4', '5', '6', '8', '10', '12', '16'].map((n) => ({
  label: `${n} Concurrent Worker${n === '1' ? '' : 's'}`,
  value: n,
}));

const CONNECTION_OPTIONS = [
  { label: '8 Connections (Conservative)', value: '8' },
  { label: '16 Connections (Balanced)', value: '16' },
  { label: '24 Connections (Recommended · Max NAS)', value: '24' },
  { label: '32 Connections (Turbo · Gigabit+)', value: '32' },
  { label: '48 Connections (Ultra · 2.5GbE+)', value: '48' },
];

const SPEED_OPTIONS = [
  { label: 'Unlimited (Max NAS Speed)', value: '' },
  { label: '250 MB/s (250M)', value: '250M' },
  { label: '100 MB/s (100M)', value: '100M' },
  { label: '50 MB/s (50M)', value: '50M' },
  { label: '25 MB/s (25M)', value: '25M' },
  { label: '10 MB/s (10M)', value: '10M' },
  { label: '5 MB/s (5M)', value: '5M' },
  { label: '2 MB/s (2M)', value: '2M' },
  { label: '1 MB/s (1M)', value: '1M' },
  { label: '500 KB/s (500K)', value: '500K' },
];

const CHANNEL_OPTIONS = [
  { label: 'Stable (Default)', value: 'stable' },
  { label: 'Nightly (Latest Fixes)', value: 'nightly' },
  { label: 'Master (Bleeding Edge)', value: 'master' },
];

export function SettingsView({ theme, onSetTheme, pwa }: SettingsViewProps) {
  const [downloadDir, setDownloadDir] = useState('');
  const [organizeMode, setOrganizeMode] = useState<OrganizeMode>('category_channel');
  const [isSavingStorage, setIsSavingStorage] = useState(false);
  const [isOrganizing, setIsOrganizing] = useState(false);

  const [ytdlpInfo, setYtdlpInfo] = useState<YtDlpVersionInfo | null>(null);
  const [channel, setChannel] = useState('stable');
  const [isUpdatingEngine, setIsUpdatingEngine] = useState(false);

  const [maxWorkers, setMaxWorkers] = useState('4');
  const [connectionsPerTask, setConnectionsPerTask] = useState('24');
  const [speedLimit, setSpeedLimit] = useState('');
  const [showApiDocs, setShowApiDocs] = useState(false);

  const [feedback, setFeedback] = useState<{
    status: 'success' | 'error' | 'info';
    title: string;
    desc?: string;
  } | null>(null);

  useEffect(() => {
    fetchStorageSettings()
      .then((res) => {
        setDownloadDir(res.downloadDir || res.path || '');
        if (res.organizeMode) setOrganizeMode(res.organizeMode);
      })
      .catch(() => {});

    fetchYtDlpVersion()
      .then((res) => {
        setYtdlpInfo(res);
        if (res.channel) setChannel(res.channel);
      })
      .catch(() => {});

    const localCap = getSavedRateLimit();
    fetchPerformanceSettings()
      .then((perf) => {
        if (perf?.maxWorkers) setMaxWorkers(String(perf.maxWorkers));
        if (perf?.connectionsPerTask) setConnectionsPerTask(String(perf.connectionsPerTask));
        const serverCap = perf?.rateLimit || '';
        const effectiveCap = serverCap || localCap;
        setSpeedLimit(effectiveCap);
        if (localCap && !serverCap) {
          setFeedback({
            status: 'info',
            title: `Browser speed cap active: ${localCap}/s`,
            desc: 'Switch Per-Task Bandwidth Limit to "Unlimited (Max NAS Speed)" to unlock full NAS speed.',
          });
        }
      })
      .catch(() => {
        if (localCap) setSpeedLimit(localCap);
        fetchWorkers()
          .then((res) => {
            if (res?.maxWorkers) setMaxWorkers(String(res.maxWorkers));
          })
          .catch(() => {});
      });
  }, []);

  const handleSaveStorage = async () => {
    setIsSavingStorage(true);
    setFeedback(null);
    try {
      const updated = await updateStorageSettings(downloadDir.trim(), organizeMode);
      setDownloadDir(updated.downloadDir);
      if (updated.organizeMode) setOrganizeMode(updated.organizeMode);
      setFeedback({
        status: 'success',
        title: 'Storage & Organization Settings Saved',
        desc: `Destination: ${updated.downloadDir} · Layout: ${updated.organizeMode}`,
      });
    } catch (err: unknown) {
      setFeedback({
        status: 'error',
        title: 'Failed to save storage settings',
        desc: err instanceof Error ? err.message : undefined,
      });
    } finally {
      setIsSavingStorage(false);
    }
  };

  const handleOrganizeNow = async () => {
    setIsOrganizing(true);
    setFeedback(null);
    try {
      await updateStorageSettings(downloadDir.trim(), organizeMode);
      const res = await organizeGalleryLibrary();
      setFeedback({
        status: 'success',
        title: 'Library Re-organized Successfully',
        desc: `Relocated ${res.movedFiles ?? 0} files into ${res.organizeMode || organizeMode} layout (${res.totalItems ?? 0} total items).`,
      });
    } catch (err: unknown) {
      setFeedback({
        status: 'error',
        title: 'Failed to organize existing library',
        desc: err instanceof Error ? err.message : undefined,
      });
    } finally {
      setIsOrganizing(false);
    }
  };

  const handleUpdateYtdlp = async () => {
    setIsUpdatingEngine(true);
    setFeedback(null);
    try {
      const res = await updateYtDlpChannel(channel);
      const nextVer = await fetchYtDlpVersion().catch(() => null);
      if (nextVer) setYtdlpInfo(nextVer);
      setFeedback({
        status: 'success',
        title: 'Extraction Engine Updated',
        desc: res.message,
      });
    } catch (err: unknown) {
      setFeedback({
        status: 'error',
        title: 'Engine update failed',
        desc: err instanceof Error ? err.message : undefined,
      });
    } finally {
      setIsUpdatingEngine(false);
    }
  };

  const handleWorkersChange = async (val: string) => {
    setMaxWorkers(val);
    const count = parseInt(val, 10) || 4;
    try {
      const updated = await updatePerformanceSettings({ maxWorkers: count });
      setMaxWorkers(String(updated.maxWorkers));
      setFeedback({
        status: 'info',
        title: `Concurrent workers updated to ${updated.maxWorkers}`,
      });
    } catch (err: unknown) {
      setFeedback({
        status: 'error',
        title: 'Failed to update concurrent workers',
        desc: err instanceof Error ? err.message : undefined,
      });
    }
  };

  const handleConnectionsChange = async (val: string) => {
    setConnectionsPerTask(val);
    const count = parseInt(val, 10) || 24;
    try {
      const updated = await updatePerformanceSettings({ connectionsPerTask: count });
      setConnectionsPerTask(String(updated.connectionsPerTask));
      setFeedback({
        status: 'info',
        title: `Connections per download set to ${updated.connectionsPerTask}`,
      });
    } catch (err: unknown) {
      setFeedback({
        status: 'error',
        title: 'Failed to update connections per download',
        desc: err instanceof Error ? err.message : undefined,
      });
    }
  };

  const handleSpeedChange = async (val: string) => {
    setSpeedLimit(val);
    setSavedRateLimit(val);
    try {
      const updated = await updatePerformanceSettings({ rateLimit: val });
      const normalized = updated.rateLimit || '';
      setSpeedLimit(normalized);
      setSavedRateLimit(normalized);
      setFeedback({
        status: 'info',
        title: normalized
          ? `Rate limit set to ${normalized}/s`
          : 'Rate limit set to Unlimited (Max NAS Speed)',
      });
    } catch {
      setFeedback({
        status: 'info',
        title: val ? `Rate limit set to ${val}/s` : 'Rate limit set to Unlimited (Max NAS Speed)',
      });
    }
  };

  const ytdlpVersionLabel = ytdlpInfo?.version || ytdlpInfo?.current;
  const connectionOptions = CONNECTION_OPTIONS.some((o) => o.value === connectionsPerTask)
    ? CONNECTION_OPTIONS
    : [
        { label: `${connectionsPerTask} Connections (Custom)`, value: connectionsPerTask },
        ...CONNECTION_OPTIONS,
      ];
  const speedOptions =
    !speedLimit || SPEED_OPTIONS.some((o) => o.value === speedLimit)
      ? SPEED_OPTIONS
      : [{ label: `${speedLimit}/s (Custom)`, value: speedLimit }, ...SPEED_OPTIONS];

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      {feedback && (
        <AppleBanner
          status={feedback.status}
          title={feedback.title}
          description={feedback.desc}
          onDismiss={() => setFeedback(null)}
        />
      )}

      {/* Storage & Folder Organization */}
      <AppleInsetGroup
        title="Storage & Folder Organization"
        footer="Controls where completed transfers are saved and how channels, playlists, and categories map into subfolders."
      >
        <div className="p-4 space-y-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-[10px] bg-[var(--accent-soft)] text-[var(--accent-text)] flex items-center justify-center shrink-0">
              <FolderCog className="w-4 h-4" />
            </div>
            <label
              htmlFor="settings-download-dir"
              className="text-[14px] font-semibold text-[var(--label-primary)]"
            >
              Server Download Directory
            </label>
          </div>
          <div className="relative flex items-center">
            <HardDrive
              className="w-4 h-4 text-[var(--label-tertiary)] absolute left-3 pointer-events-none"
              aria-hidden="true"
            />
            <input
              id="settings-download-dir"
              type="text"
              value={downloadDir}
              onChange={(e) => setDownloadDir(e.target.value)}
              placeholder="/download"
              className="apple-focus w-full min-h-[44px] md:min-h-[38px] pl-9 pr-3 rounded-[12px] bg-[var(--surface-secondary)] border border-[var(--separator)] text-[14px] font-mono text-[var(--label-primary)]"
            />
          </div>
        </div>

        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <p className="text-[14px] font-semibold text-[var(--label-primary)]">
              Folder Organization Mode
            </p>
            <p className="text-[12px] text-[var(--label-secondary)]">
              Videos/ChannelName/Group/file.mp4
            </p>
          </div>
          <AppleSelect
            ariaLabel="Folder Organization Mode"
            value={organizeMode}
            onChange={(val) => setOrganizeMode(val)}
            options={ORGANIZE_OPTIONS}
            className="sm:w-[300px]"
          />
        </div>

        <div className="p-4 flex flex-wrap items-center justify-between gap-2.5 bg-[var(--surface-tertiary)]">
          <AppleButton
            label="Auto-Organize Existing Library"
            size="sm"
            variant="secondary"
            isLoading={isOrganizing}
            icon={<FolderSync className="w-3.5 h-3.5" />}
            onClick={handleOrganizeNow}
          />
          <AppleButton
            label="Save Storage Settings"
            size="sm"
            variant="primary"
            isLoading={isSavingStorage}
            icon={<Save className="w-3.5 h-3.5" />}
            onClick={handleSaveStorage}
          />
        </div>
      </AppleInsetGroup>

      {/* Extraction & Queue Engine */}
      <AppleInsetGroup
        title="Extraction & Transfer Engine"
        footer="Higher connection fan-out saturates NAS Gigabit+ WAN links across HLS segments and parallel byte ranges."
      >
        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-[10px] bg-[var(--accent-soft)] text-[var(--accent-text)] flex items-center justify-center shrink-0">
              <Cpu className="w-4 h-4" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <p className="text-[14px] font-semibold text-[var(--label-primary)]">
                  yt-dlp Release Channel
                </p>
                {ytdlpVersionLabel && (
                  <AppleBadge
                    label={ytdlpVersionLabel}
                    variant="success"
                    icon={<Check className="w-3 h-3" />}
                  />
                )}
              </div>
              <p className="text-[12px] text-[var(--label-secondary)]">
                Choose release stream for site extractors
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <AppleSelect
              ariaLabel="Release channel"
              value={channel}
              onChange={(val) => setChannel(val)}
              options={CHANNEL_OPTIONS}
            />
            <AppleButton
              label="Update"
              size="sm"
              variant="secondary"
              isLoading={isUpdatingEngine}
              icon={<RefreshCw className="w-3.5 h-3.5" />}
              onClick={handleUpdateYtdlp}
            />
          </div>
        </div>

        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <p className="text-[14px] font-semibold text-[var(--label-primary)]">
              Concurrent Download Workers
            </p>
            <p className="text-[12px] text-[var(--label-secondary)]">
              Parallel active queue items
            </p>
          </div>
          <AppleSelect
            ariaLabel="Concurrent Download Workers"
            value={maxWorkers}
            onChange={handleWorkersChange}
            options={WORKER_OPTIONS}
            className="sm:w-[300px]"
          />
        </div>

        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <p className="text-[14px] font-semibold text-[var(--label-primary)]">
              Connections per Download
            </p>
            <p className="text-[12px] text-[var(--label-secondary)]">
              Parallel streams for HLS & direct files
            </p>
          </div>
          <AppleSelect
            ariaLabel="Connections per Download"
            value={connectionsPerTask}
            onChange={handleConnectionsChange}
            options={connectionOptions}
            className="sm:w-[300px]"
          />
        </div>

        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <p className="text-[14px] font-semibold text-[var(--label-primary)]">
              Per-Task Bandwidth Limit
            </p>
            <p className="text-[12px] text-[var(--label-secondary)]">
              Throttle individual transfers if needed
            </p>
          </div>
          <AppleSelect
            ariaLabel="Per-Task Bandwidth Limit"
            value={speedLimit}
            onChange={handleSpeedChange}
            options={speedOptions}
            className="sm:w-[300px]"
          />
        </div>
      </AppleInsetGroup>

      {/* Appearance & PWA */}
      <AppleInsetGroup title="Appearance & App Experience">
        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <p className="text-[14px] font-semibold text-[var(--label-primary)]">Appearance</p>
            <p className="text-[12px] text-[var(--label-secondary)]">
              Adapts automatically to system Dark Mode and PWA window chrome
            </p>
          </div>

          <AppleSegmentedControl
            ariaLabel="Theme preference"
            size="md"
            value={theme}
            onChange={(val) => onSetTheme(val)}
            options={[
              { value: 'light', label: 'Light', icon: <Sun className="w-4 h-4" /> },
              { value: 'dark', label: 'Dark', icon: <Moon className="w-4 h-4" /> },
              { value: 'system', label: 'System', icon: <Laptop className="w-4 h-4" /> },
            ]}
          />
        </div>

        <div className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <div className="w-8 h-8 rounded-[10px] bg-[var(--accent-soft)] text-[var(--accent-text)] flex items-center justify-center shrink-0">
              <Smartphone className="w-4 h-4" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <p className="text-[14px] font-semibold text-[var(--label-primary)]">
                  Progressive Web App (PWA)
                </p>
                <AppleBadge
                  label={
                    pwa?.isStandalone
                      ? 'Standalone App'
                      : pwa?.swReady
                        ? 'Offline Ready'
                        : 'Web Session'
                  }
                  variant={pwa?.isStandalone ? 'success' : 'accent'}
                />
              </div>
              <p className="text-[12px] text-[var(--label-secondary)]">
                {pwa?.isStandalone
                  ? 'Running as an installed app with share target & quick shortcuts.'
                  : 'Install to your Home Screen or Desktop Dock for native full-screen launch & link sharing.'}
              </p>
            </div>
          </div>

          {pwa?.canInstall && (
            <AppleButton
              label="Install App"
              size="sm"
              variant="primary"
              icon={<Download className="w-3.5 h-3.5" />}
              onClick={() => pwa.promptInstall()}
            />
          )}
        </div>
      </AppleInsetGroup>

      {/* Collapsible REST API & Aria2 Section */}
      <AppleInsetGroup title="Developer & Automation">
        <div>
          <button
            type="button"
            onClick={() => setShowApiDocs((v) => !v)}
            aria-expanded={showApiDocs}
            className="apple-focus w-full px-4 py-3.5 flex items-center justify-between gap-3 text-left hover:bg-[var(--surface-hover)] transition-colors cursor-pointer"
          >
            <div>
              <p className="text-[14px] font-semibold text-[var(--label-primary)]">
                REST API & Aria2 JSON-RPC Documentation
              </p>
              <p className="text-[12px] text-[var(--label-secondary)]">
                Endpoints for browser extensions, scripts, and remote queue control
              </p>
            </div>
            {showApiDocs ? (
              <ChevronDown className="w-4 h-4 text-[var(--label-tertiary)] shrink-0" />
            ) : (
              <ChevronRight className="w-4 h-4 text-[var(--label-tertiary)] shrink-0" />
            )}
          </button>

          {showApiDocs && (
            <div className="p-4 border-t border-[var(--separator)]">
              <ApiDocsView />
            </div>
          )}
        </div>
      </AppleInsetGroup>
    </div>
  );
}
