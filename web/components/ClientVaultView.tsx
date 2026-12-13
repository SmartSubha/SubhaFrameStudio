import React, { useMemo } from 'react';
import { motion } from 'framer-motion';
import {
  Bell,
  Check,
  Columns2,
  Download,
  Globe,
  Heart,
  Image as ImageIcon,
  Lock,
  MessageCircle,
  Moon,
  Play,
  PlayCircle,
  Sun,
  User,
  Video
} from 'lucide-react';
import {
  getDisplayPreviewSource,
  isVideoAsset,
  STUDIO_CONSTANTS,
  type AlbumSubmission,
  type PhotoFavorite,
  type StudioConfig,
  type UnlockRequest,
  type UserProfile,
  type VaultPhoto
} from '../types';
import { AlbumMoodBoard } from './AlbumMoodBoard';
import {
  MagneticButton,
  StudioAsyncImage,
  StudioBrandMark,
  WatermarkOverlay
} from './StudioPrimitives';

export const ClientVaultView: React.FC<{
  photos: VaultPhoto[];
  favorites: PhotoFavorite[];
  albumSubmissions: AlbumSubmission[];
  unlockRequests: UnlockRequest[];
  studioConfig: StudioConfig;
  userProfile: UserProfile | null;
  currentUserId: string;
  isSuperAdmin: boolean;
  isDarkTheme: boolean;
  unreadNotificationCount: number;
  selectedFolderTab: string;
  onSelectFolderTab: (tab: string) => void;
  onSwitchToAdminCommand: () => void;
  onToggleTheme: () => void;
  onOpenNotifications: () => void;
  onOpenProfileDrawer: () => void;
  onOpenPortfolio: () => void;
  onPhotoClick: (photo: VaultPhoto) => void;
  onToggleFavorite: (photo: VaultPhoto) => void;
  onRequestUnlock: (photo: VaultPhoto) => void;
  onDownloadOriginal: (photo: VaultPhoto) => void;
  onStartSlideshow: (photos: VaultPhoto[]) => void;
  onSubmitAlbumToAdmin: (title: string, finish: string, notes: string, selected: VaultPhoto[]) => Promise<void>;
  onNotify: (title: string, subtitle?: string) => void;
}> = ({
  photos,
  favorites,
  albumSubmissions,
  unlockRequests,
  studioConfig,
  userProfile,
  currentUserId,
  isSuperAdmin,
  isDarkTheme,
  unreadNotificationCount,
  selectedFolderTab,
  onSelectFolderTab,
  onSwitchToAdminCommand,
  onToggleTheme,
  onOpenNotifications,
  onOpenProfileDrawer,
  onOpenPortfolio,
  onPhotoClick,
  onToggleFavorite,
  onRequestUnlock,
  onDownloadOriginal,
  onStartSlideshow,
  onSubmitAlbumToAdmin,
  onNotify
}) => {
  const myFavIds = useMemo(
    () => new Set(favorites.filter((f) => f.userId === currentUserId).map((f) => f.photoId)),
    [favorites, currentUserId]
  );

  const myFavoritedPhotos = useMemo(() => photos.filter((p) => myFavIds.has(p.id)), [photos, myFavIds]);

  const pendingUnlockIds = useMemo(
    () =>
      new Set(
        unlockRequests.filter((r) => r.userId === currentUserId && r.status === 'PENDING').map((r) => r.photoId)
      ),
    [unlockRequests, currentUserId]
  );

  const filteredPhotos = useMemo(() => {
    if (selectedFolderTab === 'All Photos') return photos;
    if (selectedFolderTab === 'Videos') return photos.filter((p) => isVideoAsset(p) || p.folder === 'Videos');
    if (selectedFolderTab === 'Album & Mood Board') return myFavoritedPhotos;
    return photos.filter((p) => p.folder === selectedFolderTab);
  }, [photos, selectedFolderTab, myFavoritedPhotos]);

  const spotlight =
    selectedFolderTab === 'All Photos' && filteredPhotos.length >= 2 ? filteredPhotos[0] : null;
  const gridItems = spotlight ? filteredPhotos.slice(1) : filteredPhotos;
  const whatsappUrl = studioConfig.whatsappUrl || STUDIO_CONSTANTS.DEFAULT_WHATSAPP_URL;

  return (
    <div className="min-h-[100dvh] bg-swissBg dark:bg-obsidian text-zinc-900 dark:text-[#F5F5F7] transition-colors">
      {/* Minimalist naux.party Top Bar */}
      <header className="sticky top-0 z-30 border-b border-swissBorder/70 dark:border-hairline/80 bg-swissBg/85 dark:bg-obsidian/85 backdrop-blur-xl safe-top">
        <div className="mx-auto max-w-6xl px-4 py-3 space-y-2.5">
          <div className="flex items-center justify-between gap-3">
            <StudioBrandMark compact />

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={onOpenPortfolio}
                className="flex h-9 w-9 items-center justify-center rounded-full border border-swissBorder dark:border-hairline bg-white dark:bg-carbon hover:border-volt transition-colors"
                title="Meet SMART SUBHA Portfolio"
              >
                <Globe className="h-4 w-4" />
              </button>

              <button
                type="button"
                onClick={onOpenNotifications}
                className="relative flex h-9 w-9 items-center justify-center rounded-full border border-swissBorder dark:border-hairline bg-white dark:bg-carbon hover:border-volt transition-colors"
                title="Studio Alerts"
              >
                <Bell className={`h-4 w-4 ${unreadNotificationCount > 0 ? 'text-volt' : ''}`} />
                {unreadNotificationCount > 0 && (
                  <span className="absolute -top-0.5 -right-0.5 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-studioRed px-1 text-[9px] font-bold text-white">
                    {unreadNotificationCount > 9 ? '9+' : unreadNotificationCount}
                  </span>
                )}
              </button>

              <button
                type="button"
                onClick={onToggleTheme}
                className="flex h-9 w-9 items-center justify-center rounded-full border border-swissBorder dark:border-hairline bg-white dark:bg-carbon hover:border-volt transition-colors"
                title="Switch Theme"
              >
                {isDarkTheme ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
              </button>

              <button
                type="button"
                onClick={onOpenProfileDrawer}
                className="h-9 w-9 overflow-hidden rounded-full ring-2 ring-volt bg-carbon flex items-center justify-center"
                title="Profile & Settings"
              >
                {userProfile?.avatarUrl ? (
                  <img src={userProfile.avatarUrl} alt="Profile" className="h-full w-full object-cover" />
                ) : (
                  <User className="h-4 w-4 text-volt" />
                )}
              </button>
            </div>
          </div>

          {isSuperAdmin && (
            <button
              type="button"
              onClick={onSwitchToAdminCommand}
              className="w-full flex items-center justify-between rounded-full border border-volt/45 bg-white dark:bg-carbon px-4 py-2 text-xs hover:border-volt transition-colors"
            >
              <span className="flex items-center gap-2 font-mono text-[10px] uppercase tracking-wider text-zinc-500 dark:text-zinc-400">
                <span className="h-2 w-2 rounded-full bg-volt" />
                Client Preview Mode (Admin Bypass Active)
              </span>
              <span className="font-bold text-zinc-900 dark:text-volt">Admin Studio →</span>
            </button>
          )}
        </div>

        {/* Category Selector Pills */}
        {selectedFolderTab !== 'Album & Mood Board' && (
          <div className="mx-auto max-w-6xl px-4 pb-3 flex items-center gap-2 overflow-x-auto no-scrollbar">
            {STUDIO_CONSTANTS.GALLERY_TABS.filter((t) => t !== 'Album & Mood Board').map((tab) => {
              const selected = selectedFolderTab === tab;
              return (
                <button
                  key={tab}
                  type="button"
                  onClick={() => onSelectFolderTab(tab)}
                  className={`shrink-0 inline-flex items-center gap-1.5 rounded-full px-4 py-1.5 text-xs font-bold transition-colors ${
                    selected
                      ? 'bg-volt text-obsidian'
                      : 'border border-swissBorder dark:border-hairline bg-white dark:bg-carbon text-zinc-600 dark:text-zinc-400 hover:border-volt/50'
                  }`}
                >
                  {tab === 'Videos' && <Video className="h-3.5 w-3.5" />}
                  {tab}
                </button>
              );
            })}
          </div>
        )}
      </header>

      {/* Main Content */}
      <main className="mx-auto max-w-6xl pt-4">
        {selectedFolderTab === 'Album & Mood Board' ? (
          <AlbumMoodBoard
            favoritedPhotos={myFavoritedPhotos}
            submissions={albumSubmissions.filter((s) => s.userId === currentUserId || isSuperAdmin)}
            clientName={userProfile?.displayName || 'Client'}
            onPhotoClick={onPhotoClick}
            onRemoveFavorite={onToggleFavorite}
            onSubmitToAdmin={(title, finish, notes) =>
              onSubmitAlbumToAdmin(title, finish, notes, myFavoritedPhotos)
            }
            onNotify={onNotify}
          />
        ) : filteredPhotos.length === 0 ? (
          <div className="mx-auto max-w-md px-4 py-16 text-center">
            <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-8 space-y-3">
              <ImageIcon className="mx-auto h-10 w-10 text-volt" />
              <h2 className="font-display text-lg font-bold">
                {selectedFolderTab === 'All Photos' ? 'Your Vault Is Ready' : `No Items in ${selectedFolderTab}`}
              </h2>
              <p className="text-xs text-zinc-500 dark:text-zinc-400 leading-relaxed">
                Only real photos and videos uploaded by {STUDIO_CONSTANTS.BRAND_TRADEMARK} appear here in real time.
              </p>
              {isSuperAdmin && (
                <div className="pt-2">
                  <MagneticButton variant="volt" onClick={onSwitchToAdminCommand}>
                    Upload Media in Admin Studio →
                  </MagneticButton>
                </div>
              )}
            </div>
          </div>
        ) : (
          <div className="px-4 pb-28 space-y-5">
            {/* Hero Spotlight Card */}
            {spotlight && (
              <motion.div
                initial={{ opacity: 0, y: 12 }}
                animate={{ opacity: 1, y: 0 }}
                onClick={() => onPhotoClick(spotlight)}
                className="group relative overflow-hidden rounded-3xl border border-swissBorder dark:border-hairline bg-black cursor-pointer aspect-[16/10] sm:aspect-[21/9]"
              >
                <StudioAsyncImage
                  source={getDisplayPreviewSource(spotlight)}
                  alt={spotlight.title}
                  className="h-full w-full transition-transform duration-700 group-hover:scale-[1.03]"
                />
                <WatermarkOverlay
                  config={studioConfig}
                  proofingOverride={spotlight.proofingMode && !isVideoAsset(spotlight)}
                />
                <div className="pointer-events-none absolute inset-0 bg-gradient-to-t from-black/90 via-black/20 to-black/30" />

                <span className="absolute top-3.5 left-3.5 rounded-full bg-volt px-3 py-1 font-mono text-[10px] font-bold uppercase text-obsidian">
                  {isVideoAsset(spotlight) ? 'Latest Video' : 'Latest Drop'}
                </span>

                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    onToggleFavorite(spotlight);
                  }}
                  className="absolute top-3.5 right-3.5 flex h-10 w-10 items-center justify-center rounded-full bg-black/65 border border-white/20 text-white hover:scale-105 transition-transform"
                  aria-label="Favorite"
                >
                  <Heart
                    className={`h-5 w-5 ${myFavIds.has(spotlight.id) ? 'fill-studioRed text-studioRed' : ''}`}
                  />
                </button>

                <div className="absolute bottom-0 inset-x-0 flex items-end justify-between gap-3 p-4 sm:p-6">
                  <div className="min-w-0">
                    <h2 className="font-display text-lg sm:text-2xl font-bold text-white truncate">
                      {spotlight.title}
                    </h2>
                    <p className="font-mono text-[11px] text-volt truncate">
                      {spotlight.shootInfo || `${spotlight.folder} • ${spotlight.fileSizeLabel}`}
                    </p>
                  </div>
                  {spotlight.allowDownload || isSuperAdmin ? (
                    <MagneticButton
                      variant="volt"
                      onClick={(e) => {
                        e.stopPropagation();
                        onDownloadOriginal(spotlight);
                      }}
                      className="shrink-0 px-4 py-2 text-xs"
                    >
                      <Download className="h-3.5 w-3.5" /> Save
                    </MagneticButton>
                  ) : (
                    <button
                      type="button"
                      onClick={(e) => {
                        e.stopPropagation();
                        onRequestUnlock(spotlight);
                      }}
                      className={`shrink-0 inline-flex items-center gap-1.5 rounded-full px-3.5 py-2 text-xs font-bold ${
                        pendingUnlockIds.has(spotlight.id)
                          ? 'bg-studioGreen text-white'
                          : 'bg-black/75 border border-white/30 text-white'
                      }`}
                    >
                      {pendingUnlockIds.has(spotlight.id) ? (
                        <>
                          <Check className="h-3.5 w-3.5" /> Requested
                        </>
                      ) : (
                        <>
                          <Lock className="h-3.5 w-3.5 text-volt" /> Request
                        </>
                      )}
                    </button>
                  )}
                </div>
              </motion.div>
            )}

            {/* Responsive Masonry Grid */}
            <div className="columns-2 md:columns-3 lg:columns-4 gap-3.5 space-y-3.5">
              {gridItems.map((photo, idx) => {
                const fav = myFavIds.has(photo.id);
                const pending = pendingUnlockIds.has(photo.id);
                const video = isVideoAsset(photo);
                return (
                  <motion.article
                    key={photo.id}
                    initial={{ opacity: 0, y: 16 }}
                    animate={{ opacity: 1, y: 0 }}
                    transition={{ duration: 0.35, delay: Math.min(idx * 0.04, 0.35) }}
                    onClick={() => onPhotoClick(photo)}
                    className="break-inside-avoid group cursor-pointer overflow-hidden rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon hover:border-volt/50 transition-colors shadow-sm"
                  >
                    <div className="relative overflow-hidden bg-black">
                      <StudioAsyncImage
                        source={getDisplayPreviewSource(photo)}
                        alt={photo.title}
                        className="w-full h-auto min-h-[160px] transition-transform duration-500 group-hover:scale-[1.03]"
                      />
                      <WatermarkOverlay
                        config={studioConfig}
                        proofingOverride={photo.proofingMode && !video}
                      />

                      {video ? (
                        <>
                          <div className="pointer-events-none absolute inset-0 flex items-center justify-center bg-black/25">
                            <PlayCircle className="h-11 w-11 text-white/90 drop-shadow-lg" />
                          </div>
                          <span className="absolute top-2 left-2 rounded-md bg-black/75 px-2 py-0.5 font-mono text-[10px] text-white">
                            {photo.videoDurationLabel || 'VIDEO'}
                          </span>
                        </>
                      ) : (
                        photo.hasEditedVersion && (
                          <span className="absolute top-2 left-2 inline-flex items-center gap-1 rounded-md bg-black/75 px-2 py-0.5 font-mono text-[10px] text-volt">
                            <Columns2 className="h-3 w-3" /> Edited
                          </span>
                        )
                      )}

                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onToggleFavorite(photo);
                        }}
                        className="absolute top-2 right-2 flex h-8 w-8 items-center justify-center rounded-full bg-black/65 border border-white/15 text-white hover:scale-110 transition-transform"
                        aria-label="Toggle favorite"
                      >
                        <Heart className={`h-4 w-4 ${fav ? 'fill-studioRed text-studioRed' : ''}`} />
                      </button>

                      {!photo.allowDownload && (
                        <span className="absolute bottom-2 left-2 inline-flex items-center gap-1 rounded-full bg-black/75 border border-white/15 px-2.5 py-0.5 font-mono text-[9px] text-white">
                          <Lock className="h-2.5 w-2.5 text-volt" />
                          {pending ? 'Requested' : 'Download Off'}
                        </span>
                      )}
                    </div>

                    <div className="flex items-center justify-between gap-2 p-2.5">
                      <div className="min-w-0">
                        <div className="font-display text-xs sm:text-sm font-bold truncate">{photo.title}</div>
                        <div className="font-mono text-[10px] text-zinc-500 truncate">
                          {photo.shootInfo || photo.fileSizeLabel || photo.folder}
                        </div>
                      </div>
                      {photo.allowDownload || isSuperAdmin ? (
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            onDownloadOriginal(photo);
                          }}
                          className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-volt text-obsidian hover:brightness-105"
                          title="Save Lossless Original"
                        >
                          <Download className="h-4 w-4" />
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            onRequestUnlock(photo);
                          }}
                          className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-full border ${
                            pending
                              ? 'border-studioGreen bg-studioGreen/15 text-studioGreen'
                              : 'border-swissBorder dark:border-hairline bg-zinc-100 dark:bg-graphite text-zinc-500 dark:text-zinc-300'
                          }`}
                          title={pending ? 'Requested' : 'Request Download Access'}
                        >
                          {pending ? <Check className="h-4 w-4" /> : <Lock className="h-3.5 w-3.5" />}
                        </button>
                      )}
                    </div>
                  </motion.article>
                );
              })}
            </div>
          </div>
        )}
      </main>

      {/* Sleek naux.party Floating Bottom Console Pill */}
      <nav className="fixed bottom-4 left-1/2 -translate-x-1/2 z-30 w-[calc(100%-2rem)] max-w-md rounded-full border border-hairline bg-carbon/92 backdrop-blur-xl p-1.5 shadow-[0_12px_40px_rgba(0,0,0,0.55)] safe-bottom">
        <div className="grid grid-cols-4 gap-1">
          <button
            type="button"
            onClick={() => onSelectFolderTab('All Photos')}
            className={`flex flex-col items-center justify-center rounded-full py-2 text-[10px] font-bold transition-colors ${
              selectedFolderTab !== 'Album & Mood Board'
                ? 'bg-volt text-obsidian'
                : 'text-zinc-400 hover:text-white'
            }`}
          >
            <ImageIcon className="h-4 w-4 mb-0.5" />
            Gallery
          </button>
          <button
            type="button"
            onClick={() => onSelectFolderTab('Album & Mood Board')}
            className={`flex flex-col items-center justify-center rounded-full py-2 text-[10px] font-bold transition-colors ${
              selectedFolderTab === 'Album & Mood Board'
                ? 'bg-volt text-obsidian'
                : 'text-zinc-400 hover:text-white'
            }`}
          >
            <Heart className="h-4 w-4 mb-0.5" />
            {myFavIds.size > 0 ? `Album (${myFavIds.size})` : 'Album'}
          </button>
          <button
            type="button"
            onClick={() => onStartSlideshow(filteredPhotos)}
            className="flex flex-col items-center justify-center rounded-full py-2 text-[10px] font-bold text-zinc-400 hover:text-white transition-colors"
          >
            <Play className="h-4 w-4 mb-0.5" />
            Slideshow
          </button>
          <a
            href={whatsappUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="flex flex-col items-center justify-center rounded-full py-2 text-[10px] font-bold text-zinc-400 hover:text-studioGreen transition-colors"
          >
            <MessageCircle className="h-4 w-4 mb-0.5" />
            WhatsApp
          </a>
        </div>
      </nav>
    </div>
  );
};
