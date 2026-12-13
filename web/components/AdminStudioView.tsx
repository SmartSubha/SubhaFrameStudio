import React, { useMemo, useRef, useState } from 'react';
import {
  Bell,
  Check,
  CheckCircle2,
  Cloud,
  Download,
  Eye,
  Film,
  Image as ImageIcon,
  Inbox,
  Link2,
  Lock,
  MapPin,
  Moon,
  Palette,
  Search,
  Send,
  Sliders,
  Sun,
  Trash2,
  UploadCloud,
  User,
  Users,
  X
} from 'lucide-react';
import {
  getDisplayPreviewSource,
  isVideoAsset,
  STUDIO_CONSTANTS,
  type AlbumSubmission,
  type EditRequest,
  type NotificationTargetScope,
  type PhotoVisibility,
  type StudioConfig,
  type StudioNotification,
  type UnlockRequest,
  type UploadMetadataConfig,
  type UploadProgressState,
  type UserProfile,
  type VaultPhoto
} from '../types';
import { MagneticButton, StudioAsyncImage, StudioBrandMark } from './StudioPrimitives';

type AdminTab = 'VAULT' | 'UPLOAD' | 'CLIENTS' | 'REQUESTS' | 'ALERTS';

export const AdminStudioView: React.FC<{
  photos: VaultPhoto[];
  clients: UserProfile[];
  unlockRequests: UnlockRequest[];
  editRequests: EditRequest[];
  albumSubmissions: AlbumSubmission[];
  notifications: StudioNotification[];
  studioConfig: StudioConfig;
  userProfile: UserProfile | null;
  uploadProgress: UploadProgressState | null;
  isDarkTheme: boolean;
  onSwitchToClientView: () => void;
  onToggleTheme: () => void;
  onOpenProfileDrawer: () => void;
  onOpenPhoto: (photo: VaultPhoto) => void;
  onOpenProEditor: (photo: VaultPhoto) => void;
  onToggleDownloadLock: (photoId: string, allowDownload: boolean) => Promise<void>;
  onDeletePhoto: (photoId: string) => Promise<void>;
  onUploadFiles: (files: FileList | File[], metadata: UploadMetadataConfig) => Promise<void>;
  onUploadExternalUrl: (
    title: string,
    url: string,
    isVideo: boolean,
    metadata: UploadMetadataConfig
  ) => Promise<void>;
  onDismissUploadProgress: () => void;
  onSaveStudioConfig: (cfg: StudioConfig) => Promise<void>;
  onReviewUnlock: (req: UnlockRequest, approve: boolean) => Promise<void>;
  onResolveEdit: (req: EditRequest, adminNote: string, targetPhoto?: VaultPhoto, editedFile?: File) => Promise<void>;
  onUpdateAlbumStatus: (submissionId: string, status: 'SUBMITTED' | 'IN_DESIGN' | 'READY_FOR_PRINT') => Promise<void>;
  onSendNotification: (
    title: string,
    message: string,
    scope: NotificationTargetScope,
    targetUids: string[],
    isUrgent: boolean
  ) => Promise<void>;
  onDeleteNotification: (id: string) => Promise<void>;
}> = ({
  photos,
  clients,
  unlockRequests,
  editRequests,
  albumSubmissions,
  notifications,
  studioConfig,
  userProfile,
  uploadProgress,
  isDarkTheme,
  onSwitchToClientView,
  onToggleTheme,
  onOpenProfileDrawer,
  onOpenPhoto,
  onOpenProEditor,
  onToggleDownloadLock,
  onDeletePhoto,
  onUploadFiles,
  onUploadExternalUrl,
  onDismissUploadProgress,
  onSaveStudioConfig,
  onReviewUnlock,
  onResolveEdit,
  onUpdateAlbumStatus,
  onSendNotification,
  onDeleteNotification
}) => {
  const [activeTab, setActiveTab] = useState<AdminTab>('VAULT');
  const [vaultQuery, setVaultQuery] = useState('');

  // Upload Form State (Full Custom Metadata + Download ON/OFF + Audience)
  const [customTitle, setCustomTitle] = useState('');
  const [shootInfo, setShootInfo] = useState('');
  const [description, setDescription] = useState('');
  const [customTags, setCustomTags] = useState('');
  const [folder, setFolder] = useState<string>('Portraits');
  const [visibility, setVisibility] = useState<PhotoVisibility>('PUBLIC');
  const [selectedClientUids, setSelectedClientUids] = useState<string[]>([]);
  const [allowDownload, setAllowDownload] = useState(true);
  const [proofingMode, setProofingMode] = useState(true);
  const [showCloudUrl, setShowCloudUrl] = useState(false);
  const [cloudUrl, setCloudUrl] = useState('');
  const [cloudIsVideo, setCloudIsVideo] = useState(false);
  const [showWatermarkSettings, setShowWatermarkSettings] = useState(false);

  // Watermark & Studio Config Draft
  const [cfgDraft, setCfgDraft] = useState<StudioConfig>(studioConfig);
  React.useEffect(() => setCfgDraft(studioConfig), [studioConfig]);

  // Alerts Composer State
  const [alertTitle, setAlertTitle] = useState('');
  const [alertMessage, setAlertMessage] = useState('');
  const [alertScope, setAlertScope] = useState<NotificationTargetScope>('ALL');
  const [alertTargets, setAlertTargets] = useState<string[]>([]);
  const [alertUrgent, setAlertUrgent] = useState(false);
  const [sendingAlert, setSendingAlert] = useState(false);

  // Edit Request Resolution State
  const [editNotes, setEditNotes] = useState<Record<string, string>>({});

  const photoInputRef = useRef<HTMLInputElement>(null);
  const videoInputRef = useRef<HTMLInputElement>(null);

  const pendingReqCount = useMemo(
    () =>
      unlockRequests.filter((r) => r.status === 'PENDING').length +
      editRequests.filter((r) => r.status === 'PENDING').length,
    [unlockRequests, editRequests]
  );

  const filteredVault = useMemo(() => {
    const q = vaultQuery.trim().toLowerCase();
    if (!q) return photos;
    return photos.filter(
      (p) =>
        p.title.toLowerCase().includes(q) ||
        (p.shootInfo || '').toLowerCase().includes(q) ||
        (p.description || '').toLowerCase().includes(q) ||
        p.folder.toLowerCase().includes(q)
    );
  }, [photos, vaultQuery]);

  const currentMetadata: UploadMetadataConfig = {
    customTitle,
    description,
    shootInfo,
    customTags,
    folder,
    visibility,
    assignedUids: visibility === 'PUBLIC' ? [] : selectedClientUids,
    lockDownload: !allowDownload,
    proofingMode
  };

  const toggleAudienceUid = (uid: string) => {
    if (visibility === 'SINGLE_CLIENT') {
      setSelectedClientUids([uid]);
    } else {
      setSelectedClientUids((prev) => (prev.includes(uid) ? prev.filter((id) => id !== uid) : [...prev, uid]));
    }
  };

  const toggleAlertUid = (uid: string) => {
    if (alertScope === 'SPECIFIC') {
      setAlertTargets([uid]);
    } else {
      setAlertTargets((prev) => (prev.includes(uid) ? prev.filter((id) => id !== uid) : [...prev, uid]));
    }
  };

  const audienceSummary =
    visibility === 'PUBLIC'
      ? 'All Users'
      : selectedClientUids.length === 0
        ? 'Select Client'
        : `${selectedClientUids.length} Client${selectedClientUids.length > 1 ? 's' : ''}`;

  const handleDropFiles = async (e: React.DragEvent) => {
    e.preventDefault();
    if (e.dataTransfer.files && e.dataTransfer.files.length > 0) {
      await onUploadFiles(e.dataTransfer.files, currentMetadata);
    }
  };

  const tabs: { id: AdminTab; label: string; icon: React.ReactNode; badge?: number }[] = [
    { id: 'VAULT', label: 'Vault', icon: <ImageIcon className="h-4 w-4" /> },
    { id: 'UPLOAD', label: 'Upload', icon: <UploadCloud className="h-4 w-4" /> },
    { id: 'CLIENTS', label: 'Clients', icon: <Users className="h-4 w-4" /> },
    { id: 'REQUESTS', label: 'Requests', icon: <Inbox className="h-4 w-4" />, badge: pendingReqCount },
    { id: 'ALERTS', label: 'Alerts', icon: <Bell className="h-4 w-4" /> }
  ];

  return (
    <div className="min-h-[100dvh] bg-swissBg dark:bg-obsidian text-zinc-900 dark:text-[#F5F5F7] transition-colors">
      {/* Top Admin Header */}
      <header className="sticky top-0 z-30 border-b border-swissBorder dark:border-hairline bg-swissBg/90 dark:bg-obsidian/90 backdrop-blur-xl safe-top">
        <div className="mx-auto max-w-6xl px-4 py-3 space-y-3">
          <div className="flex items-center justify-between gap-3">
            <StudioBrandMark compact />
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onSwitchToClientView}
                className="inline-flex items-center gap-1.5 rounded-full bg-volt px-3.5 py-2 text-xs font-bold text-obsidian hover:brightness-105"
              >
                <Eye className="h-3.5 w-3.5" /> Client View
              </button>
              <button
                type="button"
                onClick={onToggleTheme}
                className="flex h-9 w-9 items-center justify-center rounded-full border border-swissBorder dark:border-hairline bg-white dark:bg-carbon"
                title="Toggle Theme"
              >
                {isDarkTheme ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </button>
              <button
                type="button"
                onClick={onOpenProfileDrawer}
                className="h-9 w-9 overflow-hidden rounded-full ring-2 ring-volt bg-carbon flex items-center justify-center"
              >
                {userProfile?.avatarUrl ? (
                  <img src={userProfile.avatarUrl} alt="Admin" className="h-full w-full object-cover" />
                ) : (
                  <User className="h-4 w-4 text-volt" />
                )}
              </button>
            </div>
          </div>

          {/* 5-Tab Segmented Bar */}
          <div className="flex items-center gap-1.5 overflow-x-auto no-scrollbar pb-0.5">
            {tabs.map((tab) => {
              const active = activeTab === tab.id;
              return (
                <button
                  key={tab.id}
                  type="button"
                  onClick={() => setActiveTab(tab.id)}
                  className={`shrink-0 inline-flex items-center gap-1.5 rounded-full px-4 py-2 text-xs font-bold transition-colors ${
                    active
                      ? 'bg-volt text-obsidian'
                      : 'border border-swissBorder dark:border-hairline bg-white dark:bg-carbon text-zinc-600 dark:text-zinc-400 hover:border-volt/50'
                  }`}
                >
                  {tab.icon}
                  {tab.label}
                  {tab.badge && tab.badge > 0 ? (
                    <span
                      className={`ml-0.5 rounded-full px-1.5 py-0.5 font-mono text-[9px] ${
                        active ? 'bg-obsidian text-volt' : 'bg-studioRed text-white'
                      }`}
                    >
                      {tab.badge}
                    </span>
                  ) : null}
                </button>
              );
            })}
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-6xl px-4 py-5 pb-20">
        {/* === TAB 1: VAULT === */}
        {activeTab === 'VAULT' && (
          <div className="space-y-5">
            {/* Telemetry Strip */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              {[
                { label: 'VAULT MEDIA', value: photos.length, accent: true },
                { label: 'CLIENTS ONLINE', value: `${clients.filter((c) => c.online).length}/${clients.length}` },
                { label: 'PENDING REQUESTS', value: pendingReqCount },
                { label: 'ALBUM LISTS', value: albumSubmissions.length }
              ].map((stat) => (
                <div
                  key={stat.label}
                  className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-4"
                >
                  <div className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">{stat.label}</div>
                  <div className={`mt-1 font-display text-2xl font-bold ${stat.accent ? 'text-volt' : ''}`}>
                    {stat.value}
                  </div>
                </div>
              ))}
            </div>

            {/* Search + Quick Upload Button */}
            <div className="flex flex-col sm:flex-row gap-3">
              <div className="relative flex-1">
                <Search className="absolute left-3.5 top-1/2 -translate-y-1/2 h-4 w-4 text-zinc-500" />
                <input
                  type="text"
                  value={vaultQuery}
                  onChange={(e) => setVaultQuery(e.target.value)}
                  placeholder="Search photos, videos, shoot info, or folder..."
                  className="w-full rounded-full border border-swissBorder dark:border-hairline bg-white dark:bg-carbon pl-10 pr-4 py-2.5 text-sm outline-none focus:border-volt"
                />
              </div>
              <MagneticButton variant="volt" onClick={() => setActiveTab('UPLOAD')}>
                <UploadCloud className="h-4 w-4" /> Upload New Media
              </MagneticButton>
            </div>

            {filteredVault.length === 0 ? (
              <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-10 text-center space-y-3">
                <UploadCloud className="mx-auto h-10 w-10 text-volt" />
                <h3 className="font-display text-lg font-bold">No Media Uploaded Yet</h3>
                <p className="text-xs text-zinc-500 max-w-sm mx-auto">
                  Switch to the Upload tab to deliver lossless photos, videos, or 4K cloud links with custom titles and download controls.
                </p>
              </div>
            ) : (
              <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-4">
                {filteredVault.map((photo) => {
                  const video = isVideoAsset(photo);
                  return (
                    <div
                      key={photo.id}
                      className="overflow-hidden rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon flex flex-col"
                    >
                      <div
                        onClick={() => onOpenPhoto(photo)}
                        className="relative aspect-[16/10] bg-black cursor-pointer overflow-hidden"
                      >
                        <StudioAsyncImage
                          source={getDisplayPreviewSource(photo)}
                          alt={photo.title}
                          className="h-full w-full hover:scale-105 transition-transform duration-500"
                        />
                        <span className="absolute top-2.5 left-2.5 rounded-full bg-black/75 px-2.5 py-0.5 font-mono text-[10px] text-white">
                          {photo.publicAccess ? 'ALL USERS' : `${photo.assignedUids.length} CLIENT(S)`}
                        </span>
                        <span className="absolute top-2.5 right-2.5 rounded-full bg-black/75 px-2.5 py-0.5 font-mono text-[10px] text-volt">
                          {video ? 'VIDEO' : photo.folder}
                        </span>
                      </div>
                      <div className="p-3.5 flex-1 flex flex-col justify-between gap-3">
                        <div>
                          <div className="font-display text-sm font-bold truncate">{photo.title}</div>
                          {photo.shootInfo && (
                            <div className="text-xs text-volt/90 truncate mt-0.5">{photo.shootInfo}</div>
                          )}
                          <div className="font-mono text-[10px] text-zinc-500 mt-0.5">
                            {photo.fileSizeLabel} • {photo.chunkCount || 1} chunk(s)
                          </div>
                        </div>

                        <div className="flex items-center gap-2 pt-1 border-t border-swissBorder/70 dark:border-hairline">
                          <button
                            type="button"
                            onClick={() => onToggleDownloadLock(photo.id, !photo.allowDownload)}
                            className={`flex-1 inline-flex items-center justify-center gap-1.5 rounded-xl py-2 text-xs font-bold transition-colors ${
                              photo.allowDownload
                                ? 'bg-studioGreen/15 text-studioGreen border border-studioGreen/35'
                                : 'bg-zinc-200/70 dark:bg-graphite text-zinc-500 dark:text-zinc-300 border border-hairline'
                            }`}
                          >
                            {photo.allowDownload ? (
                              <>
                                <Download className="h-3.5 w-3.5" /> DL ON
                              </>
                            ) : (
                              <>
                                <Lock className="h-3.5 w-3.5" /> DL OFF
                              </>
                            )}
                          </button>

                          {!video && (
                            <button
                              type="button"
                              onClick={() => onOpenProEditor(photo)}
                              className="flex h-9 w-9 items-center justify-center rounded-xl border border-hairline bg-graphite text-volt hover:border-volt"
                              title="Open Pro Color Grading Studio"
                            >
                              <Palette className="h-4 w-4" />
                            </button>
                          )}

                          <button
                            type="button"
                            onClick={() => {
                              if (window.confirm(`Permanently delete "${photo.title}" and all lossless chunks?`)) {
                                onDeletePhoto(photo.id);
                              }
                            }}
                            className="flex h-9 w-9 items-center justify-center rounded-xl border border-studioRed/35 bg-studioRed/10 text-studioRed hover:bg-studioRed/20"
                            title="Delete Permanently"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        )}

        {/* === TAB 2: UPLOAD (CUSTOM METADATA + LIVE PROGRESS + DOWNLOAD ON/OFF + AUDIENCE) === */}
        {activeTab === 'UPLOAD' && (
          <div className="mx-auto max-w-3xl space-y-4">
            {/* Live Upload Progress Card */}
            {uploadProgress && (
              <div className="rounded-3xl border border-volt/60 bg-carbon p-5 text-white shadow-[0_0_40px_rgba(212,255,42,0.12)] space-y-3">
                <div className="flex items-center justify-between gap-3">
                  <div className="flex items-center gap-2">
                    <span
                      className={`h-2.5 w-2.5 rounded-full ${
                        uploadProgress.isFinished ? 'bg-studioGreen' : 'bg-volt animate-pulse'
                      }`}
                    />
                    <span className="font-mono text-xs font-bold uppercase tracking-wider text-volt">
                      {uploadProgress.isFinished
                        ? `DONE • ${uploadProgress.completedFiles}/${uploadProgress.totalFiles} UPLOADED`
                        : `LIVE • ${uploadProgress.completedFiles}/${uploadProgress.totalFiles} UPLOADED`}
                    </span>
                  </div>
                  <span className="font-mono text-sm font-bold text-white">
                    {Math.round(uploadProgress.overallProgress * 100)}%
                  </span>
                </div>

                <div className="h-2.5 w-full overflow-hidden rounded-full bg-graphite">
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${
                      uploadProgress.isFinished ? 'bg-studioGreen' : 'bg-volt'
                    }`}
                    style={{ width: `${Math.max(4, Math.round(uploadProgress.overallProgress * 100))}%` }}
                  />
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-zinc-400">
                  <span className="truncate">
                    {uploadProgress.statusLabel}
                    {uploadProgress.currentFileName ? ` • ${uploadProgress.currentFileName}` : ''}
                  </span>
                  {uploadProgress.isFinished && (
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => {
                          onDismissUploadProgress();
                          setActiveTab('VAULT');
                        }}
                        className="rounded-full bg-volt px-3.5 py-1.5 font-bold text-obsidian text-xs"
                      >
                        Open Vault →
                      </button>
                      <button
                        type="button"
                        onClick={onDismissUploadProgress}
                        className="rounded-full bg-graphite px-3 py-1.5 text-xs text-zinc-300"
                      >
                        Dismiss
                      </button>
                    </div>
                  )}
                </div>
              </div>
            )}

            {/* Card 1: Custom Details */}
            <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 space-y-3.5">
              <div className="flex items-center justify-between">
                <div>
                  <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">
                    STEP 1
                  </div>
                  <h2 className="font-display text-base font-bold">Custom Details</h2>
                </div>
                {(customTitle || shootInfo || description || customTags) && (
                  <button
                    type="button"
                    onClick={() => {
                      setCustomTitle('');
                      setShootInfo('');
                      setDescription('');
                      setCustomTags('');
                    }}
                    className="rounded-full border border-hairline px-3 py-1 text-[11px] font-semibold text-zinc-400 hover:text-white"
                  >
                    Clear
                  </button>
                )}
              </div>

              <div className="grid sm:grid-cols-2 gap-3">
                <div>
                  <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1">
                    Name / Title (auto-numbered for batch)
                  </label>
                  <input
                    type="text"
                    value={customTitle}
                    onChange={(e) => setCustomTitle(e.target.value)}
                    placeholder="e.g. Subha & Ananya Reception"
                    className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
                  />
                </div>
                <div>
                  <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1">
                    Info (Event / Date / Venue / Camera)
                  </label>
                  <input
                    type="text"
                    value={shootInfo}
                    onChange={(e) => setShootInfo(e.target.value)}
                    placeholder="e.g. Royal Palace Kolkata • Sony A7RV"
                    className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
                  />
                </div>
              </div>

              <div>
                <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1">
                  Description / Story
                </label>
                <textarea
                  rows={2}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Write client notes, story, or editing details..."
                  className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
                />
              </div>

              <div>
                <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1">
                  Other Info / Tags (comma separated)
                </label>
                <input
                  type="text"
                  value={customTags}
                  onChange={(e) => setCustomTags(e.target.value)}
                  placeholder="e.g. Candid, 4K RAW, Golden Hour, Print Ready"
                  className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
                />
              </div>
            </div>

            {/* Card 2: Download Option ON/OFF & Watermark */}
            <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 space-y-3.5">
              <div>
                <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">STEP 2</div>
                <h2 className="font-display text-base font-bold">Download Option &amp; Watermark</h2>
              </div>

              <div className="grid grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={() => setAllowDownload(true)}
                  className={`flex items-center justify-center gap-2 rounded-2xl py-3 text-xs font-bold border transition-all ${
                    allowDownload
                      ? 'bg-volt text-obsidian border-volt'
                      : 'bg-zinc-50 dark:bg-graphite border-swissBorder dark:border-hairline text-zinc-500'
                  }`}
                >
                  <Download className="h-4 w-4" /> Download ON
                </button>
                <button
                  type="button"
                  onClick={() => setAllowDownload(false)}
                  className={`flex items-center justify-center gap-2 rounded-2xl py-3 text-xs font-bold border transition-all ${
                    !allowDownload
                      ? 'bg-studioRed text-white border-studioRed'
                      : 'bg-zinc-50 dark:bg-graphite border-swissBorder dark:border-hairline text-zinc-500'
                  }`}
                >
                  <Lock className="h-4 w-4" /> Download OFF
                </button>
              </div>

              <label className="flex items-center justify-between rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-3 cursor-pointer">
                <div>
                  <div className="text-xs font-bold">Center Proofing Watermark</div>
                  <div className="text-[11px] text-zinc-500">
                    Overlay SubhaFrame Studio branding on preview frames
                  </div>
                </div>
                <input
                  type="checkbox"
                  checked={proofingMode}
                  onChange={(e) => setProofingMode(e.target.checked)}
                  className="h-5 w-5 accent-volt"
                />
              </label>
            </div>

            {/* Card 3: Folder & Target Audience */}
            <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 space-y-4">
              <div>
                <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">STEP 3</div>
                <h2 className="font-display text-base font-bold">Folder &amp; Audience</h2>
              </div>

              <div className="flex flex-wrap gap-2">
                {STUDIO_CONSTANTS.FOLDERS.map((f) => (
                  <button
                    key={f}
                    type="button"
                    onClick={() => setFolder(f)}
                    className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition-colors ${
                      folder === f
                        ? 'bg-volt text-obsidian'
                        : 'border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite text-zinc-500 dark:text-zinc-300'
                    }`}
                  >
                    {f}
                  </button>
                ))}
              </div>

              <div className="grid grid-cols-3 gap-2">
                {(
                  [
                    { id: 'PUBLIC', label: 'All Users' },
                    { id: 'SINGLE_CLIENT', label: '1 Client' },
                    { id: 'MULTI_CLIENT', label: 'Multi Clients' }
                  ] as const
                ).map((opt) => (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => {
                      setVisibility(opt.id);
                      if (opt.id === 'PUBLIC') setSelectedClientUids([]);
                      if (opt.id === 'SINGLE_CLIENT' && selectedClientUids.length > 1) {
                        setSelectedClientUids(selectedClientUids.slice(0, 1));
                      }
                    }}
                    className={`rounded-2xl py-2.5 text-xs font-bold border transition-colors ${
                      visibility === opt.id
                        ? 'bg-volt text-obsidian border-volt'
                        : 'bg-zinc-50 dark:bg-graphite border-swissBorder dark:border-hairline text-zinc-500 dark:text-zinc-300'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>

              {visibility !== 'PUBLIC' && (
                <div className="space-y-2 max-h-56 overflow-y-auto pr-1">
                  {clients.length === 0 ? (
                    <div className="text-xs text-zinc-500 py-3">
                      No registered clients yet — clients appear here as soon as they sign in with Google.
                    </div>
                  ) : (
                    clients.map((c) => {
                      const picked = selectedClientUids.includes(c.uid);
                      return (
                        <button
                          key={c.uid}
                          type="button"
                          onClick={() => toggleAudienceUid(c.uid)}
                          className={`w-full flex items-center justify-between gap-3 rounded-2xl border px-3.5 py-2.5 text-left transition-colors ${
                            picked
                              ? 'border-volt bg-volt/10'
                              : 'border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite'
                          }`}
                        >
                          <div className="flex items-center gap-2.5 min-w-0">
                            <span
                              className={`h-2 w-2 rounded-full shrink-0 ${
                                c.online ? 'bg-studioGreen' : 'bg-zinc-500'
                              }`}
                            />
                            <div className="min-w-0">
                              <div className="text-xs font-bold truncate">{c.displayName || 'Client'}</div>
                              <div className="font-mono text-[10px] text-zinc-500 truncate">{c.email}</div>
                            </div>
                          </div>
                          {picked && <Check className="h-4 w-4 text-volt shrink-0" />}
                        </button>
                      );
                    })
                  )}
                </div>
              )}
            </div>

            {/* Card 4: Select Files / Drag & Drop & Cloud URL */}
            <div
              onDragOver={(e) => e.preventDefault()}
              onDrop={handleDropFiles}
              className="rounded-3xl border-2 border-dashed border-volt/45 bg-white dark:bg-carbon p-5 space-y-4"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">STEP 4</div>
                  <h2 className="font-display text-base font-bold">Select Files &amp; Upload (100% Lossless)</h2>
                </div>
                <span className="rounded-full bg-graphite border border-hairline px-3 py-1 font-mono text-[10px] text-volt">
                  {folder} • {audienceSummary} • {allowDownload ? 'DL ON' : 'DL OFF'}
                </span>
              </div>

              <input
                ref={photoInputRef}
                type="file"
                accept="image/*"
                multiple
                className="hidden"
                onChange={(e) => {
                  if (e.target.files?.length) {
                    onUploadFiles(e.target.files, currentMetadata);
                    e.target.value = '';
                  }
                }}
              />
              <input
                ref={videoInputRef}
                type="file"
                accept="video/*"
                multiple
                className="hidden"
                onChange={(e) => {
                  if (e.target.files?.length) {
                    onUploadFiles(e.target.files, currentMetadata);
                    e.target.value = '';
                  }
                }}
              />

              <div className="grid sm:grid-cols-2 gap-3">
                <MagneticButton
                  variant="volt"
                  onClick={() => photoInputRef.current?.click()}
                  className="w-full py-3.5"
                >
                  <ImageIcon className="h-4 w-4" /> Upload Lossless Photos
                </MagneticButton>
                <MagneticButton
                  variant="carbon"
                  shimmer={false}
                  onClick={() => videoInputRef.current?.click()}
                  className="w-full py-3.5"
                >
                  <Film className="h-4 w-4 text-volt" /> Upload Lossless Videos
                </MagneticButton>
              </div>
              <p className="text-center text-[11px] text-zinc-500">
                Or drag &amp; drop multiple photos / videos directly into this box — live progress syncs to Android &amp; Web.
              </p>

              {/* Collapsible 4K / RAW Cloud URL */}
              <div className="border-t border-swissBorder dark:border-hairline pt-3">
                <button
                  type="button"
                  onClick={() => setShowCloudUrl((v) => !v)}
                  className="inline-flex items-center gap-2 text-xs font-bold text-volt"
                >
                  <Link2 className="h-3.5 w-3.5" />
                  {showCloudUrl ? 'Hide 4K / RAW Cloud URL' : '+ Deliver Unlimited 4K / RAW Cloud Link'}
                </button>

                {showCloudUrl && (
                  <div className="mt-3 space-y-3 rounded-2xl bg-zinc-50 dark:bg-graphite p-4">
                    <input
                      type="url"
                      value={cloudUrl}
                      onChange={(e) => setCloudUrl(e.target.value)}
                      placeholder="https://... direct link to 4K video or uncompressed RAW photo"
                      className="w-full rounded-xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon px-3.5 py-2.5 text-sm outline-none focus:border-volt"
                    />
                    <div className="flex items-center justify-between gap-3">
                      <label className="inline-flex items-center gap-2 text-xs">
                        <input
                          type="checkbox"
                          checked={cloudIsVideo}
                          onChange={(e) => setCloudIsVideo(e.target.checked)}
                          className="accent-volt"
                        />
                        This link is a 4K Video
                      </label>
                      <MagneticButton
                        variant="volt"
                        onClick={async () => {
                          if (!cloudUrl.trim()) return;
                          await onUploadExternalUrl(
                            customTitle || (cloudIsVideo ? '4K Cinema Master' : 'Ultra-HD RAW Master'),
                            cloudUrl.trim(),
                            cloudIsVideo,
                            currentMetadata
                          );
                          setCloudUrl('');
                        }}
                      >
                        <Cloud className="h-4 w-4" /> Publish Cloud Link
                      </MagneticButton>
                    </div>
                  </div>
                )}
              </div>
            </div>

            {/* Collapsible Studio Watermark & Brand Config */}
            <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5">
              <button
                type="button"
                onClick={() => setShowWatermarkSettings((v) => !v)}
                className="w-full flex items-center justify-between"
              >
                <span className="flex items-center gap-2 font-display text-sm font-bold">
                  <Sliders className="h-4 w-4 text-volt" /> Watermark &amp; Studio Settings
                </span>
                <span className="font-mono text-[10px] text-volt">
                  {showWatermarkSettings ? 'HIDE' : 'CONFIGURE'}
                </span>
              </button>

              {showWatermarkSettings && (
                <div className="mt-4 space-y-3.5 border-t border-swissBorder dark:border-hairline pt-4">
                  <div className="grid sm:grid-cols-2 gap-3">
                    <div>
                      <div className="flex justify-between text-xs mb-1">
                        <span>Watermark Opacity</span>
                        <span className="font-mono text-volt">{Math.round(cfgDraft.watermarkOpacity * 100)}%</span>
                      </div>
                      <input
                        type="range"
                        min={10}
                        max={100}
                        value={Math.round(cfgDraft.watermarkOpacity * 100)}
                        onChange={(e) =>
                          setCfgDraft((c) => ({ ...c, watermarkOpacity: Number(e.target.value) / 100 }))
                        }
                        className="w-full accent-volt"
                      />
                    </div>
                    <div>
                      <div className="flex justify-between text-xs mb-1">
                        <span>Watermark Scale</span>
                        <span className="font-mono text-volt">{Math.round(cfgDraft.watermarkScale * 100)}%</span>
                      </div>
                      <input
                        type="range"
                        min={15}
                        max={90}
                        value={Math.round(cfgDraft.watermarkScale * 100)}
                        onChange={(e) =>
                          setCfgDraft((c) => ({ ...c, watermarkScale: Number(e.target.value) / 100 }))
                        }
                        className="w-full accent-volt"
                      />
                    </div>
                  </div>
                  <div>
                    <label className="block font-mono text-[10px] uppercase text-zinc-500 mb-1">
                      Studio WhatsApp URL
                    </label>
                    <input
                      type="url"
                      value={cfgDraft.whatsappUrl}
                      onChange={(e) => setCfgDraft((c) => ({ ...c, whatsappUrl: e.target.value }))}
                      className="w-full rounded-xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-3.5 py-2 text-sm outline-none focus:border-volt"
                    />
                  </div>
                  <MagneticButton variant="volt" onClick={() => onSaveStudioConfig(cfgDraft)}>
                    Save Studio Settings
                  </MagneticButton>
                </div>
              )}
            </div>
          </div>
        )}

        {/* === TAB 3: CLIENTS === */}
        {activeTab === 'CLIENTS' && (
          <div className="space-y-3">
            <h2 className="font-display text-lg font-bold">Live Clients &amp; Activity ({clients.length})</h2>
            {clients.length === 0 ? (
              <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-8 text-center text-xs text-zinc-500">
                No clients signed in yet.
              </div>
            ) : (
              <div className="grid sm:grid-cols-2 gap-3.5">
                {clients.map((c) => (
                  <div
                    key={c.uid}
                    className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-4 flex items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0">
                      <div className="relative shrink-0">
                        {c.avatarUrl ? (
                          <img src={c.avatarUrl} alt={c.displayName} className="h-11 w-11 rounded-full object-cover" />
                        ) : (
                          <div className="flex h-11 w-11 items-center justify-center rounded-full bg-graphite text-volt">
                            <User className="h-5 w-5" />
                          </div>
                        )}
                        <span
                          className={`absolute bottom-0 right-0 h-3 w-3 rounded-full ring-2 ring-carbon ${
                            c.online ? 'bg-studioGreen' : 'bg-zinc-500'
                          }`}
                        />
                      </div>
                      <div className="min-w-0">
                        <div className="font-display text-sm font-bold truncate">{c.displayName}</div>
                        <div className="font-mono text-[10px] text-zinc-500 truncate">{c.email}</div>
                        {c.locationLabel && (
                          <div className="text-[11px] text-volt/90 truncate mt-0.5 flex items-center gap-1">
                            <MapPin className="h-3 w-3 shrink-0" /> {c.locationLabel}
                          </div>
                        )}
                      </div>
                    </div>
                    {c.lastLat && c.lastLng ? (
                      <a
                        href={`https://maps.google.com/?q=${c.lastLat},${c.lastLng}`}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="shrink-0 rounded-full border border-hairline bg-graphite px-3 py-1.5 font-mono text-[10px] text-volt hover:border-volt"
                      >
                        Map →
                      </a>
                    ) : null}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* === TAB 4: REQUESTS (ACCESS, EDITS, ALBUMS) === */}
        {activeTab === 'REQUESTS' && (
          <div className="space-y-6">
            {/* Download Access Requests */}
            <section className="space-y-3">
              <h2 className="font-display text-base font-bold">
                Download Access Requests ({unlockRequests.length})
              </h2>
              {unlockRequests.length === 0 ? (
                <div className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 text-xs text-zinc-500">
                  No download access requests yet.
                </div>
              ) : (
                unlockRequests.map((req) => (
                  <div
                    key={req.id}
                    className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-4 flex flex-wrap items-center justify-between gap-3"
                  >
                    <div>
                      <div className="font-display text-sm font-bold">{req.photoTitle}</div>
                      <div className="text-xs text-zinc-500">
                        {req.clientName} ({req.clientEmail})
                      </div>
                    </div>
                    {req.status === 'PENDING' ? (
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => onReviewUnlock(req, true)}
                          className="rounded-full bg-volt px-4 py-2 text-xs font-bold text-obsidian"
                        >
                          Approve &amp; Enable DL
                        </button>
                        <button
                          type="button"
                          onClick={() => onReviewUnlock(req, false)}
                          className="rounded-full border border-studioRed/40 bg-studioRed/10 px-3.5 py-2 text-xs font-bold text-studioRed"
                        >
                          Reject
                        </button>
                      </div>
                    ) : (
                      <span className="rounded-full bg-graphite px-3 py-1 font-mono text-[10px] font-bold text-volt">
                        {req.status}
                      </span>
                    )}
                  </div>
                ))
              )}
            </section>

            {/* Need Edit Requests */}
            <section className="space-y-3">
              <h2 className="font-display text-base font-bold">Retouching Edit Requests ({editRequests.length})</h2>
              {editRequests.length === 0 ? (
                <div className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 text-xs text-zinc-500">
                  No retouching requests yet.
                </div>
              ) : (
                editRequests.map((req) => {
                  const targetPhoto = photos.find((p) => p.id === req.photoId);
                  return (
                    <div
                      key={req.id}
                      className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-4 space-y-3"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <div>
                          <div className="font-display text-sm font-bold">{req.photoTitle}</div>
                          <div className="text-xs text-zinc-500">From {req.clientName}</div>
                          <p className="mt-1.5 text-sm text-zinc-700 dark:text-zinc-200">&quot;{req.message}&quot;</p>
                        </div>
                        <span className="rounded-full bg-graphite px-3 py-1 font-mono text-[10px] font-bold text-volt">
                          {req.status}
                        </span>
                      </div>

                      {req.status === 'PENDING' && (
                        <div className="flex flex-wrap items-center gap-2 pt-2 border-t border-hairline">
                          <input
                            type="text"
                            value={editNotes[req.id] || ''}
                            onChange={(e) => setEditNotes((prev) => ({ ...prev, [req.id]: e.target.value }))}
                            placeholder="Optional studio note..."
                            className="flex-1 min-w-[160px] rounded-xl border border-hairline bg-graphite px-3 py-2 text-xs text-white outline-none focus:border-volt"
                          />
                          {targetPhoto && !isVideoAsset(targetPhoto) && (
                            <button
                              type="button"
                              onClick={() => onOpenProEditor(targetPhoto)}
                              className="rounded-full border border-volt/50 px-3.5 py-2 text-xs font-bold text-volt"
                            >
                              Pro Grade
                            </button>
                          )}
                          <label className="cursor-pointer rounded-full bg-volt px-3.5 py-2 text-xs font-bold text-obsidian">
                            Upload Edited &amp; Resolve
                            <input
                              type="file"
                              accept="image/*"
                              className="hidden"
                              onChange={(e) => {
                                const f = e.target.files?.[0];
                                if (f) onResolveEdit(req, editNotes[req.id] || 'Retouching delivered', targetPhoto, f);
                              }}
                            />
                          </label>
                          <button
                            type="button"
                            onClick={() => onResolveEdit(req, editNotes[req.id] || 'Completed', targetPhoto)}
                            className="rounded-full bg-graphite border border-hairline px-3.5 py-2 text-xs font-bold"
                          >
                            Mark Resolved
                          </button>
                        </div>
                      )}
                    </div>
                  );
                })
              )}
            </section>

            {/* Album Submissions */}
            <section className="space-y-3">
              <h2 className="font-display text-base font-bold">
                Client Album Print Submissions ({albumSubmissions.length})
              </h2>
              {albumSubmissions.length === 0 ? (
                <div className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 text-xs text-zinc-500">
                  No album lists submitted yet.
                </div>
              ) : (
                albumSubmissions.map((sub) => (
                  <div
                    key={sub.id}
                    className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-4 space-y-2.5"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div>
                        <div className="font-display text-sm font-bold">{sub.albumTitle}</div>
                        <div className="text-xs text-zinc-500">
                          {sub.clientName} • {sub.photoCount} frames • {sub.finishStyle}
                        </div>
                        {sub.notes && <div className="text-xs text-volt/90 mt-1">Notes: {sub.notes}</div>}
                      </div>
                      <div className="flex items-center gap-1.5">
                        {(['SUBMITTED', 'IN_DESIGN', 'READY_FOR_PRINT'] as const).map((st) => (
                          <button
                            key={st}
                            type="button"
                            onClick={() => onUpdateAlbumStatus(sub.id, st)}
                            className={`rounded-full px-3 py-1 font-mono text-[10px] font-bold ${
                              sub.status === st
                                ? 'bg-volt text-obsidian'
                                : 'bg-graphite text-zinc-400 border border-hairline'
                            }`}
                          >
                            {st.replace(/_/g, ' ')}
                          </button>
                        ))}
                      </div>
                    </div>
                  </div>
                ))
              )}
            </section>
          </div>
        )}

        {/* === TAB 5: ALERTS BROADCAST COMPOSER === */}
        {activeTab === 'ALERTS' && (
          <div className="mx-auto max-w-3xl space-y-5">
            <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 space-y-4">
              <div className="flex items-center justify-between">
                <div>
                  <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">
                    REAL-TIME PUSH &amp; INBOX
                  </div>
                  <h2 className="font-display text-base font-bold">Send Studio Notification</h2>
                </div>
                <label className="inline-flex items-center gap-2 text-xs font-bold text-volt cursor-pointer">
                  <input
                    type="checkbox"
                    checked={alertUrgent}
                    onChange={(e) => setAlertUrgent(e.target.checked)}
                    className="accent-volt"
                  />
                  Urgent Priority
                </label>
              </div>

              <div className="grid grid-cols-3 gap-2">
                {(
                  [
                    { id: 'ALL', label: 'All Users' },
                    { id: 'SPECIFIC', label: '1 Client' },
                    { id: 'MULTI', label: 'Multi Clients' }
                  ] as const
                ).map((opt) => (
                  <button
                    key={opt.id}
                    type="button"
                    onClick={() => {
                      setAlertScope(opt.id);
                      if (opt.id === 'ALL') setAlertTargets([]);
                    }}
                    className={`rounded-2xl py-2.5 text-xs font-bold border ${
                      alertScope === opt.id
                        ? 'bg-volt text-obsidian border-volt'
                        : 'bg-zinc-50 dark:bg-graphite border-swissBorder dark:border-hairline text-zinc-500'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>

              {alertScope !== 'ALL' && (
                <div className="space-y-2 max-h-44 overflow-y-auto">
                  {clients.map((c) => {
                    const picked = alertTargets.includes(c.uid);
                    return (
                      <button
                        key={c.uid}
                        type="button"
                        onClick={() => toggleAlertUid(c.uid)}
                        className={`w-full flex items-center justify-between rounded-xl border px-3 py-2 text-left text-xs ${
                          picked ? 'border-volt bg-volt/10' : 'border-hairline bg-graphite'
                        }`}
                      >
                        <span>
                          <strong>{c.displayName}</strong> • {c.email}
                        </span>
                        {picked && <Check className="h-4 w-4 text-volt" />}
                      </button>
                    );
                  })}
                </div>
              )}

              <input
                type="text"
                value={alertTitle}
                onChange={(e) => setAlertTitle(e.target.value)}
                placeholder="Notification Title (e.g. Your Wedding Vault Is Live!)"
                className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
              />
              <textarea
                rows={3}
                value={alertMessage}
                onChange={(e) => setAlertMessage(e.target.value)}
                placeholder="Write your announcement or personal message..."
                className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
              />

              <MagneticButton
                variant="volt"
                disabled={sendingAlert}
                onClick={async () => {
                  setSendingAlert(true);
                  try {
                    await onSendNotification(alertTitle, alertMessage, alertScope, alertTargets, alertUrgent);
                    setAlertTitle('');
                    setAlertMessage('');
                    setAlertUrgent(false);
                  } finally {
                    setSendingAlert(false);
                  }
                }}
                className="w-full py-3"
              >
                <Send className="h-4 w-4" /> {sendingAlert ? 'Dispatching...' : 'Send Notification Now'}
              </MagneticButton>
            </div>

            {/* Sent History */}
            <div className="space-y-2.5">
              <h3 className="font-display text-sm font-bold">Sent Alerts ({notifications.length})</h3>
              {notifications.map((n) => (
                <div
                  key={n.id}
                  className="rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-4 flex items-start justify-between gap-3"
                >
                  <div className="min-w-0">
                    <div className="font-mono text-[10px] text-volt uppercase">
                      {n.priority} • {n.broadcastAll ? 'ALL USERS' : `${n.targetUids.length} CLIENT(S)`}
                    </div>
                    <div className="font-display text-sm font-bold">{n.title}</div>
                    <p className="text-xs text-zinc-500 dark:text-zinc-300 mt-1">{n.message}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onDeleteNotification(n.id)}
                    className="rounded-full p-2 text-studioRed hover:bg-studioRed/15"
                    aria-label="Delete alert"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}
      </main>
    </div>
  );
};
