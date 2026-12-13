import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  onAuthStateChanged,
  signInWithPopup,
  signInWithRedirect,
  signOut,
  type User as FirebaseUser
} from 'firebase/auth';
import { auth, googleProvider } from './firebase';
import {
  completeClientOnboarding,
  deletePhotoAndBlobs,
  deleteStudioNotification,
  ensureUserProfileExists,
  observeAlbumSubmissions,
  observeAllClients,
  observeEditRequests,
  observeFavorites,
  observePhotos,
  observeStudioConfig,
  observeStudioNotifications,
  observeUnlockRequests,
  observeUserProfile,
  publishGradedPhotoEdit,
  resolveEditRequest,
  reviewUnlockRequest,
  saveStudioConfig,
  sendStudioNotification,
  submitAlbumSelection,
  submitDownloadAccessRequest,
  submitEditRequest,
  toggleFavorite,
  togglePhotoDownloadLock,
  triggerDirectLosslessDownload,
  updateAlbumSubmissionStatus,
  updatePresence,
  updateThemePreference,
  uploadExternalMediaLink,
  uploadLosslessFile
} from './services/studioService';
import {
  DEFAULT_STUDIO_CONFIG,
  isSuperAdminEmail,
  isVideoAsset,
  STUDIO_CONSTANTS,
  type AdminExperienceMode,
  type AlbumSubmission,
  type DownloadProgressState,
  type EditRequest,
  type NotificationTargetScope,
  type PhotoFavorite,
  type StudioConfig,
  type StudioNotification,
  type ToastMessage,
  type UnlockRequest,
  type UploadMetadataConfig,
  type UploadProgressState,
  type UserProfile,
  type VaultPhoto
} from './types';
import { ClientOnboardingScreen, LoginGateScreen } from './components/AuthAndOnboarding';
import { ClientVaultView } from './components/ClientVaultView';
import { AdminStudioView } from './components/AdminStudioView';
import {
  CinematicSlideshowModal,
  LosslessVideoModal,
  NeedEditModal,
  PhotoLightboxModal
} from './components/LightboxAndMediaModals';
import { ProColorEditorModal } from './components/ProColorEditorModal';
import {
  NotificationsDrawer,
  PortfolioModal,
  ProfileDrawer
} from './components/OverlaysAndDrawers';
import { ContentProtectionShield } from './components/StudioPrimitives';

export default function App() {
  const [authReady, setAuthReady] = useState(false);
  const [firebaseUser, setFirebaseUser] = useState<FirebaseUser | null>(null);
  const [isSigningIn, setIsSigningIn] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  // Synced Firestore State
  const [studioConfig, setStudioConfig] = useState<StudioConfig>(DEFAULT_STUDIO_CONFIG);
  const [userProfile, setUserProfile] = useState<UserProfile | null>(null);
  const [clients, setClients] = useState<UserProfile[]>([]);
  const [photos, setPhotos] = useState<VaultPhoto[]>([]);
  const [favorites, setFavorites] = useState<PhotoFavorite[]>([]);
  const [albumSubmissions, setAlbumSubmissions] = useState<AlbumSubmission[]>([]);
  const [unlockRequests, setUnlockRequests] = useState<UnlockRequest[]>([]);
  const [editRequests, setEditRequests] = useState<EditRequest[]>([]);
  const [notifications, setNotifications] = useState<StudioNotification[]>([]);

  // UI Navigation & Modal State (Persisted to sessionStorage so reload/return preserves state)
  const [isDarkTheme, setIsDarkTheme] = useState<boolean>(() => {
    const saved = localStorage.getItem('subhaframe_dark_theme');
    return saved === null ? true : saved === 'true';
  });
  const [adminMode, setAdminMode] = useState<AdminExperienceMode>('ADMIN_COMMAND');
  const [selectedFolderTab, setSelectedFolderTab] = useState<string>('All Photos');
  const [lightboxPhotoId, setLightboxPhotoId] = useState<string | null>(null);
  const [needEditPhoto, setNeedEditPhoto] = useState<VaultPhoto | null>(null);
  const [proEditorPhoto, setProEditorPhoto] = useState<VaultPhoto | null>(null);
  const [slideshowPhotos, setSlideshowPhotos] = useState<VaultPhoto[] | null>(null);
  const [showPortfolio, setShowPortfolio] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);
  const [showProfileDrawer, setShowProfileDrawer] = useState(false);
  const [seenNotifCount, setSeenNotifCount] = useState(0);

  // Live Upload & Download Progress + Protection Shield + Toast
  const [uploadProgress, setUploadProgress] = useState<UploadProgressState | null>(null);
  const [downloadProgress, setDownloadProgress] = useState<DownloadProgressState | null>(null);
  const [shieldActive, setShieldActive] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);
  const toastTimerRef = useRef<number | null>(null);

  const isSuperAdmin = isSuperAdminEmail(firebaseUser?.email);

  const pushToast = useCallback((title: string, subtitle?: string, accent = true) => {
    setToast({ id: Date.now(), title, subtitle, accent });
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToast(null), 3600);
  }, []);

  // Apply Dark/Light Theme class to <html>
  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDarkTheme);
    localStorage.setItem('subhaframe_dark_theme', String(isDarkTheme));
  }, [isDarkTheme]);

  // Anti-Screenshot & Content Protection Deterrence Shield
  useEffect(() => {
    if (!firebaseUser) return;
    const onKeyDown = (e: KeyboardEvent) => {
      const isPrintScreen = e.key === 'PrintScreen';
      const isSnip =
        (e.metaKey || e.ctrlKey) &&
        e.shiftKey &&
        ['s', 'S', '3', '4', '5'].includes(e.key);
      if (isPrintScreen || isSnip) {
        setShieldActive(true);
      }
    };
    const onVisibility = () => {
      if (document.hidden && !isSuperAdmin) {
        setShieldActive(true);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    document.addEventListener('visibilitychange', onVisibility);
    return () => {
      window.removeEventListener('keydown', onKeyDown);
      document.removeEventListener('visibilitychange', onVisibility);
    };
  }, [firebaseUser, isSuperAdmin]);

  // Firebase Auth Listener
  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (user) => {
      setFirebaseUser(user);
      setAuthReady(true);
      if (user && user.email) {
        const admin = isSuperAdminEmail(user.email);
        setAdminMode(admin ? 'ADMIN_COMMAND' : 'NORMAL_USER_VIEW');
        try {
          await ensureUserProfileExists(
            user.uid,
            user.email,
            user.displayName || user.email.split('@')[0],
            user.photoURL,
            admin
          );
        } catch {
          // Profile may still sync via snapshot
        }
      } else {
        setUserProfile(null);
        setPhotos([]);
        setClients([]);
        setFavorites([]);
        setNotifications([]);
      }
    });
    return () => unsub();
  }, []);

  // Presence Cleanup on Page Unload
  useEffect(() => {
    if (!firebaseUser) return;
    const handleBeforeUnload = () => {
      updatePresence(firebaseUser.uid, false);
    };
    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => window.removeEventListener('beforeunload', handleBeforeUnload);
  }, [firebaseUser]);

  // Real-Time Firestore Subscriptions once Authenticated
  useEffect(() => {
    if (!firebaseUser) return;
    const uid = firebaseUser.uid;
    const admin = isSuperAdminEmail(firebaseUser.email);

    const unsubs = [
      observeStudioConfig(setStudioConfig),
      observeUserProfile(uid, setUserProfile),
      observePhotos(uid, admin, setPhotos),
      observeFavorites(uid, admin, setFavorites),
      observeAlbumSubmissions(uid, admin, setAlbumSubmissions),
      observeUnlockRequests(uid, admin, setUnlockRequests),
      observeEditRequests(uid, admin, setEditRequests),
      observeStudioNotifications(uid, admin, setNotifications)
    ];
    if (admin) {
      unsubs.push(observeAllClients(setClients));
    }
    return () => {
      unsubs.forEach((u) => u());
    };
  }, [firebaseUser]);

  // Sign In with Google (Popup first, Redirect fallback if popup blocked on mobile)
  const handleSignInWithGoogle = async () => {
    setIsSigningIn(true);
    setAuthError(null);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err: unknown) {
      const code = (err as { code?: string })?.code || '';
      if (code === 'auth/popup-blocked' || code === 'auth/operation-not-supported-in-this-environment') {
        try {
          await signInWithRedirect(auth, googleProvider);
          return;
        } catch (redirectErr) {
          setAuthError(redirectErr instanceof Error ? redirectErr.message : 'Sign-in redirect failed.');
        }
      } else if (code !== 'auth/popup-closed-by-user') {
        setAuthError(err instanceof Error ? err.message : 'Google Sign-In failed.');
      }
    } finally {
      setIsSigningIn(false);
    }
  };

  const handleSignOut = async () => {
    if (firebaseUser) await updatePresence(firebaseUser.uid, false);
    setShowProfileDrawer(false);
    await signOut(auth);
  };

  const handleToggleTheme = () => {
    const next = !isDarkTheme;
    setIsDarkTheme(next);
    if (firebaseUser) updateThemePreference(firebaseUser.uid, next);
  };

  // Real-Time Direct Device Download
  const handleDownloadOriginal = async (photo: VaultPhoto) => {
    setDownloadProgress({
      photoId: photo.id,
      title: photo.title,
      progress: 0.08,
      statusLabel: 'Reassembling lossless master...'
    });
    try {
      const ok = await triggerDirectLosslessDownload(photo, (p) => {
        setDownloadProgress({
          photoId: photo.id,
          title: photo.title,
          progress: p,
          statusLabel: p >= 1 ? 'Saved to device!' : `Downloading lossless chunks (${Math.round(p * 100)}%)`
        });
      });
      if (ok) {
        pushToast('Saved to Device', `"${photo.title}" downloaded in 100% original quality.`);
      } else {
        pushToast('Download Failed', 'Unable to fetch original file chunks.', false);
      }
    } catch {
      pushToast('Download Error', 'Please check your internet connection.', false);
    } finally {
      setTimeout(() => setDownloadProgress(null), 900);
    }
  };

  // Multi-File Lossless Admin Upload with Live Per-File + Per-Chunk Progress
  const handleUploadFiles = async (fileList: FileList | File[], metadata: UploadMetadataConfig) => {
    const files = Array.from(fileList);
    if (files.length === 0) return;

    if (metadata.visibility !== 'PUBLIC' && metadata.assignedUids.length === 0) {
      pushToast('Select a Client', 'Pick at least one client or switch audience to All Users.', false);
      return;
    }

    let completed = 0;
    let failed = 0;
    const total = files.length;
    const baseTitle = metadata.customTitle.trim();

    for (let idx = 0; idx < total; idx++) {
      const file = files[idx];
      const resolvedTitle = baseTitle
        ? total > 1
          ? `${baseTitle} #${idx + 1}`
          : baseTitle
        : file.name.replace(/\.[^.]+$/, '') || `Studio Frame #${idx + 1}`;

      setUploadProgress({
        totalFiles: total,
        completedFiles: completed,
        failedFiles: failed,
        currentFileIndex: idx + 1,
        currentFileName: resolvedTitle,
        overallProgress: completed / total,
        statusLabel: `Uploading ${idx + 1} of ${total}`,
        isFinished: false
      });

      try {
        await uploadLosslessFile(file, metadata, resolvedTitle, (chunkFraction) => {
          setUploadProgress({
            totalFiles: total,
            completedFiles: completed,
            failedFiles: failed,
            currentFileIndex: idx + 1,
            currentFileName: resolvedTitle,
            overallProgress: Math.min(0.99, (completed + chunkFraction) / total),
            statusLabel: `Uploading ${idx + 1} of ${total} (${Math.round(chunkFraction * 100)}%)`,
            isFinished: false
          });
        });
        completed += 1;
      } catch (err) {
        failed += 1;
        pushToast('Upload Error', err instanceof Error ? err.message : `Failed to upload ${file.name}`, false);
      }
    }

    setUploadProgress({
      totalFiles: total,
      completedFiles: completed,
      failedFiles: failed,
      currentFileIndex: total,
      currentFileName: '',
      overallProgress: 1,
      statusLabel:
        failed === 0
          ? `All ${completed} file(s) synced live to Vault!`
          : `${completed} uploaded, ${failed} failed`,
      isFinished: true
    });
    if (completed > 0) {
      pushToast('Upload Complete', `${completed} lossless file(s) delivered live.`);
    }
  };

  // Auth Boot Spinner
  if (!authReady) {
    return (
      <div className="min-h-[100dvh] bg-obsidian flex flex-col items-center justify-center gap-4 text-white">
        <div className="h-10 w-10 animate-spin rounded-full border-2 border-volt border-t-transparent" />
        <div className="font-mono text-xs uppercase tracking-[0.25em] text-volt">
          SUBHAFRAME STUDIO
        </div>
      </div>
    );
  }

  // Strict Google Auth Gate
  if (!firebaseUser) {
    return (
      <LoginGateScreen
        isSigningIn={isSigningIn}
        authError={authError}
        onSignInWithGoogle={handleSignInWithGoogle}
      />
    );
  }

  // First-Time Client Onboarding Gate (Bypassed for Super Admins)
  if (!isSuperAdmin && userProfile && !userProfile.onboardingComplete) {
    return (
      <ClientOnboardingScreen
        initialName={userProfile.displayName || firebaseUser.displayName || ''}
        email={firebaseUser.email || ''}
        onComplete={async (name, phone, lat, lng, label) => {
          await completeClientOnboarding(firebaseUser.uid, name, phone, lat, lng, label);
          pushToast('Welcome to SubhaFrame', 'Your private vault is unlocked.');
        }}
        onSignOut={handleSignOut}
      />
    );
  }

  const activeLightboxPhoto = lightboxPhotoId ? photos.find((p) => p.id === lightboxPhotoId) || null : null;
  const unreadNotifs = Math.max(0, notifications.length - seenNotifCount);

  return (
    <>
      {isSuperAdmin && adminMode === 'ADMIN_COMMAND' ? (
        <AdminStudioView
          photos={photos}
          clients={clients}
          unlockRequests={unlockRequests}
          editRequests={editRequests}
          albumSubmissions={albumSubmissions}
          notifications={notifications}
          studioConfig={studioConfig}
          userProfile={userProfile}
          uploadProgress={uploadProgress}
          isDarkTheme={isDarkTheme}
          onSwitchToClientView={() => setAdminMode('NORMAL_USER_VIEW')}
          onToggleTheme={handleToggleTheme}
          onOpenProfileDrawer={() => setShowProfileDrawer(true)}
          onOpenPhoto={(p) => setLightboxPhotoId(p.id)}
          onOpenProEditor={(p) => setProEditorPhoto(p)}
          onToggleDownloadLock={async (photoId, allow) => {
            await togglePhotoDownloadLock(photoId, allow);
            pushToast(allow ? 'Downloads Enabled' : 'Downloads Disabled', 'Synced live across Web & Android.');
          }}
          onDeletePhoto={async (photoId) => {
            await deletePhotoAndBlobs(photoId);
            if (lightboxPhotoId === photoId) setLightboxPhotoId(null);
            pushToast('Deleted Permanently', 'Media and all lossless chunks removed.');
          }}
          onUploadFiles={handleUploadFiles}
          onUploadExternalUrl={async (title, url, isVideo, meta) => {
            if (meta.visibility !== 'PUBLIC' && meta.assignedUids.length === 0) {
              pushToast('Select a Client', 'Pick at least one client or switch to All Users.', false);
              return;
            }
            await uploadExternalMediaLink(title, url, isVideo, meta);
            pushToast('Cloud Master Published', `"${title}" is now live in the vault.`);
          }}
          onDismissUploadProgress={() => setUploadProgress(null)}
          onSaveStudioConfig={async (cfg) => {
            await saveStudioConfig(cfg);
            pushToast('Studio Settings Saved', 'Watermark & branding synced live.');
          }}
          onReviewUnlock={async (req, approve) => {
            await reviewUnlockRequest(req, approve);
            pushToast(
              approve ? 'Download Unlocked' : 'Request Rejected',
              `${req.clientName} • ${req.photoTitle}`
            );
          }}
          onResolveEdit={async (req, note, target, file) => {
            await resolveEditRequest(req, note, target, file);
            pushToast('Edit Request Resolved', file ? 'Before/After frame published live!' : 'Status updated.');
          }}
          onUpdateAlbumStatus={async (id, st) => {
            await updateAlbumSubmissionStatus(id, st);
            pushToast('Album Status Updated', st.replace(/_/g, ' '));
          }}
          onSendNotification={async (title, msg, scope, targets, urgent) => {
            try {
              await sendStudioNotification(
                title,
                msg,
                scope,
                targets,
                userProfile?.displayName || STUDIO_CONSTANTS.BRAND_TRADEMARK,
                urgent
              );
              pushToast('Notification Sent', 'Delivered live to client inboxes.');
            } catch (err) {
              pushToast('Cannot Send Alert', err instanceof Error ? err.message : 'Check fields.', false);
            }
          }}
          onDeleteNotification={async (id) => {
            await deleteStudioNotification(id);
            pushToast('Alert Deleted');
          }}
        />
      ) : (
        <ClientVaultView
          photos={photos}
          favorites={favorites}
          albumSubmissions={albumSubmissions}
          unlockRequests={unlockRequests}
          studioConfig={studioConfig}
          userProfile={userProfile}
          currentUserId={firebaseUser.uid}
          isSuperAdmin={isSuperAdmin}
          isDarkTheme={isDarkTheme}
          unreadNotificationCount={unreadNotifs}
          selectedFolderTab={selectedFolderTab}
          onSelectFolderTab={setSelectedFolderTab}
          onSwitchToAdminCommand={() => setAdminMode('ADMIN_COMMAND')}
          onToggleTheme={handleToggleTheme}
          onOpenNotifications={() => {
            setSeenNotifCount(notifications.length);
            setShowNotifications(true);
          }}
          onOpenProfileDrawer={() => setShowProfileDrawer(true)}
          onOpenPortfolio={() => setShowPortfolio(true)}
          onPhotoClick={(p) => setLightboxPhotoId(p.id)}
          onToggleFavorite={async (photo) => {
            const currentlyFav = favorites.some(
              (f) => f.userId === firebaseUser.uid && f.photoId === photo.id
            );
            await toggleFavorite(photo, userProfile?.displayName || 'Client', currentlyFav);
            pushToast(
              currentlyFav ? 'Removed from Album' : 'Added to Album Mood Board',
              photo.title
            );
          }}
          onRequestUnlock={async (photo) => {
            await submitDownloadAccessRequest(
              photo,
              userProfile?.displayName || 'Client',
              firebaseUser.email || ''
            );
            pushToast('Access Requested', 'Smart Subha has been notified to enable downloads.');
          }}
          onDownloadOriginal={handleDownloadOriginal}
          onStartSlideshow={(list) => {
            const imgs = list.filter((p) => !isVideoAsset(p));
            if (imgs.length === 0) {
              pushToast('No Photos for Slideshow', 'Switch to a photo folder first.', false);
            } else {
              setSlideshowPhotos(imgs);
            }
          }}
          onSubmitAlbumToAdmin={async (title, finish, notes, selected) => {
            await submitAlbumSelection(
              userProfile?.displayName || 'Client',
              firebaseUser.email || '',
              title,
              finish,
              notes,
              selected
            );
            pushToast('Album List Submitted', `${selected.length} frames sent to Smart Subha for printing.`);
          }}
          onNotify={(title, sub) => pushToast(title, sub)}
        />
      )}

      {/* Photo Lightbox OR Lossless Video Player */}
      {activeLightboxPhoto &&
        (isVideoAsset(activeLightboxPhoto) ? (
          <LosslessVideoModal
            photo={activeLightboxPhoto}
            isSuperAdminBypass={isSuperAdmin}
            onClose={() => setLightboxPhotoId(null)}
            onRequestUnlock={async () => {
              await submitDownloadAccessRequest(
                activeLightboxPhoto,
                userProfile?.displayName || 'Client',
                firebaseUser.email || ''
              );
              pushToast('Access Requested', 'Download request sent to Studio Admin.');
            }}
            onDownloadOriginal={() => handleDownloadOriginal(activeLightboxPhoto)}
          />
        ) : (
          <PhotoLightboxModal
            photo={activeLightboxPhoto}
            studioConfig={studioConfig}
            isFavorited={favorites.some(
              (f) => f.userId === firebaseUser.uid && f.photoId === activeLightboxPhoto.id
            )}
            isSuperAdminBypass={isSuperAdmin}
            onClose={() => setLightboxPhotoId(null)}
            onToggleFavorite={async () => {
              const currentlyFav = favorites.some(
                (f) => f.userId === firebaseUser.uid && f.photoId === activeLightboxPhoto.id
              );
              await toggleFavorite(
                activeLightboxPhoto,
                userProfile?.displayName || 'Client',
                currentlyFav
              );
            }}
            onRequestUnlock={async () => {
              await submitDownloadAccessRequest(
                activeLightboxPhoto,
                userProfile?.displayName || 'Client',
                firebaseUser.email || ''
              );
              pushToast('Access Requested', 'Download request sent to Studio Admin.');
            }}
            onRequestEdit={() => setNeedEditPhoto(activeLightboxPhoto)}
            onDownloadOriginal={() => handleDownloadOriginal(activeLightboxPhoto)}
            onOpenProEditor={
              isSuperAdmin ? () => setProEditorPhoto(activeLightboxPhoto) : undefined
            }
          />
        ))}

      {/* Need Edit Modal */}
      {needEditPhoto && (
        <NeedEditModal
          photo={needEditPhoto}
          onClose={() => setNeedEditPhoto(null)}
          onSubmit={async (msg) => {
            await submitEditRequest(needEditPhoto, userProfile?.displayName || 'Client', msg);
            pushToast('Edit Request Sent', 'Smart Subha received your retouching instructions.');
          }}
        />
      )}

      {/* Pro Color Grading Studio Modal */}
      {proEditorPhoto && (
        <ProColorEditorModal
          photo={proEditorPhoto}
          onClose={() => setProEditorPhoto(null)}
          onPublishGraded={async (photo, b64) => {
            await publishGradedPhotoEdit(photo, b64);
            pushToast('Color Grade Published', 'Clients can now drag the Before/After slider live!');
          }}
        />
      )}

      {/* Cinematic Slideshow Modal */}
      {slideshowPhotos && (
        <CinematicSlideshowModal
          photos={slideshowPhotos}
          studioConfig={studioConfig}
          onClose={() => setSlideshowPhotos(null)}
        />
      )}

      {/* Embedded Portfolio Modal */}
      <PortfolioModal open={showPortfolio} onClose={() => setShowPortfolio(false)} />

      {/* Studio Alerts Inbox Drawer */}
      <NotificationsDrawer
        open={showNotifications}
        notifications={notifications}
        onClose={() => setShowNotifications(false)}
      />

      {/* Profile & Mode Switcher Drawer */}
      <ProfileDrawer
        open={showProfileDrawer}
        userProfile={userProfile}
        studioConfig={studioConfig}
        isSuperAdmin={isSuperAdmin}
        adminMode={adminMode}
        isDarkTheme={isDarkTheme}
        onClose={() => setShowProfileDrawer(false)}
        onSwitchAdminMode={setAdminMode}
        onToggleTheme={handleToggleTheme}
        onOpenPortfolio={() => setShowPortfolio(true)}
        onSignOut={handleSignOut}
      />

      {/* Live Lossless Download Progress Pill */}
      {downloadProgress && (
        <div className="fixed bottom-24 left-1/2 -translate-x-1/2 z-[70] w-[calc(100%-2rem)] max-w-sm rounded-2xl border border-volt/60 bg-carbon/95 backdrop-blur-xl p-3.5 text-white shadow-2xl">
          <div className="flex justify-between text-xs font-bold mb-1.5">
            <span className="truncate pr-2">{downloadProgress.title}</span>
            <span className="font-mono text-volt">{Math.round(downloadProgress.progress * 100)}%</span>
          </div>
          <div className="h-1.5 w-full overflow-hidden rounded-full bg-graphite">
            <div
              className="h-full bg-volt transition-all duration-200"
              style={{ width: `${Math.round(downloadProgress.progress * 100)}%` }}
            />
          </div>
          <div className="mt-1 font-mono text-[10px] text-zinc-400">{downloadProgress.statusLabel}</div>
        </div>
      )}

      {/* Live Toast Notification */}
      {toast && (
        <div className="fixed top-4 right-4 z-[80] max-w-xs rounded-2xl border border-hairline bg-carbon/95 backdrop-blur-xl px-4 py-3 text-white shadow-2xl safe-top">
          <div className={`font-display text-xs font-bold ${toast.accent ? 'text-volt' : 'text-studioRed'}`}>
            {toast.title}
          </div>
          {toast.subtitle && <div className="mt-0.5 text-[11px] text-zinc-300">{toast.subtitle}</div>}
        </div>
      )}

      {/* Anti-Screenshot Deterrence Shield */}
      <ContentProtectionShield active={shieldActive} onDismiss={() => setShieldActive(false)} />
    </>
  );
}
