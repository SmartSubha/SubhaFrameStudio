import {
  collection,
  doc,
  getDoc,
  getDocs,
  onSnapshot,
  query,
  setDoc,
  updateDoc,
  deleteDoc,
  where,
  writeBatch,
  serverTimestamp,
  type Unsubscribe
} from 'firebase/firestore';
import { auth, db } from '../firebase';
import {
  DEFAULT_STUDIO_CONFIG,
  STUDIO_CONSTANTS,
  type AlbumSubmission,
  type EditRequest,
  type NotificationTargetScope,
  type PhotoFavorite,
  type StudioConfig,
  type StudioNotification,
  type UnlockRequest,
  type UploadMetadataConfig,
  type UserProfile,
  type VaultPhoto
} from '../types';

// --- IN-MEMORY + CACHE BLOB STORE FOR ULTRA-LOW-LATENCY MEDIA RENDERING ---
const blobBase64Cache = new Map<string, string>();
const blobUrlCache = new Map<string, string>();
const pendingBlobRequests = new Map<string, Promise<string | null>>();

const RAW_CHUNK_SIZE = 540 * 1024; // ~540KB raw -> ~737KB base64 (safely under 850KB Firestore rule limit)

function makeSafeId(prefix: string): string {
  const rand =
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID().replace(/-/g, '').slice(0, 14)
      : `${Date.now().toString(36)}${Math.random().toString(36).slice(2, 8)}`.slice(0, 14);
  return `${prefix}_${rand}`;
}

export function formatFileSize(bytes: number): string {
  if (bytes >= 1024 * 1024 * 1024) return `${(bytes / (1024 * 1024 * 1024)).toFixed(2)} GB`;
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
  if (bytes >= 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${bytes} B`;
}

export function uint8ToBase64(bytes: Uint8Array): string {
  let binary = '';
  const sliceSize = 0x8000;
  for (let i = 0; i < bytes.length; i += sliceSize) {
    const sub = bytes.subarray(i, Math.min(i + sliceSize, bytes.length));
    binary += String.fromCharCode(...sub);
  }
  return btoa(binary);
}

export function base64ToUint8(b64: string): Uint8Array<ArrayBuffer> {
  const clean = b64.includes(',') ? b64.split(',').pop() || '' : b64;
  const binary = atob(clean);
  const len = binary.length;
  const out = new Uint8Array(new ArrayBuffer(len));
  for (let i = 0; i < len; i++) {
    out[i] = binary.charCodeAt(i);
  }
  return out;
}

function sortByTimestampDesc<T extends { createdAt?: { toMillis?: () => number } | null; updatedAt?: { toMillis?: () => number } | null }>(
  items: T[]
): T[] {
  return [...items].sort((a, b) => {
    const ta = a.createdAt?.toMillis?.() ?? a.updatedAt?.toMillis?.() ?? 0;
    const tb = b.createdAt?.toMillis?.() ?? b.updatedAt?.toMillis?.() ?? 0;
    return tb - ta;
  });
}

// --- BLOB LOADING & PARALLEL CHUNK REASSEMBLY ---

export async function getPhotoBlobBase64(blobId: string): Promise<string | null> {
  if (blobBase64Cache.has(blobId)) {
    return blobBase64Cache.get(blobId)!;
  }
  if (pendingBlobRequests.has(blobId)) {
    return pendingBlobRequests.get(blobId)!;
  }
  const req = (async () => {
    try {
      const snap = await getDoc(doc(db, 'photo_blobs', blobId));
      const data = snap.exists() ? (snap.data().base64Data as string | undefined) : undefined;
      if (data) {
        blobBase64Cache.set(blobId, data);
        return data;
      }
      return null;
    } catch {
      return null;
    } finally {
      pendingBlobRequests.delete(blobId);
    }
  })();
  pendingBlobRequests.set(blobId, req);
  return req;
}

export async function resolveImageSourceUrl(imageSource: string): Promise<string | null> {
  if (!imageSource) return null;
  if (imageSource.startsWith('http://') || imageSource.startsWith('https://') || imageSource.startsWith('data:')) {
    return imageSource;
  }
  if (imageSource.startsWith('blob:')) {
    const blobId = imageSource.slice(5);
    if (blobUrlCache.has(blobId)) return blobUrlCache.get(blobId)!;
    const b64 = await getPhotoBlobBase64(blobId);
    if (!b64) return null;
    const bytes = base64ToUint8(b64);
    const url = URL.createObjectURL(new Blob([bytes], { type: 'image/jpeg' }));
    blobUrlCache.set(blobId, url);
    return url;
  }
  return null;
}

export async function loadReassembledBlob(
  photo: VaultPhoto,
  onProgress?: (fraction: number) => void
): Promise<Blob | null> {
  const src = photo.imageSource;
  if (src.startsWith('http://') || src.startsWith('https://')) {
    onProgress?.(0.3);
    const resp = await fetch(src);
    if (!resp.ok) return null;
    const blob = await resp.blob();
    onProgress?.(1);
    return blob;
  }
  if (!src.startsWith('blob:')) return null;

  const baseBlobId = src.slice(5);
  const totalChunks = Math.max(1, Number(photo.chunkCount || 1));
  const mime = photo.mimeType || (photo.mediaType === 'VIDEO' ? 'video/mp4' : 'image/jpeg');

  if (totalChunks <= 1) {
    onProgress?.(0.35);
    const b64 = await getPhotoBlobBase64(baseBlobId);
    if (!b64) return null;
    onProgress?.(1);
    return new Blob([base64ToUint8(b64)], { type: mime });
  }

  const prefix = baseBlobId.endsWith('_chunk_0') ? baseBlobId.slice(0, -'_chunk_0'.length) : baseBlobId;
  const decoded: (Uint8Array<ArrayBuffer> | null)[] = new Array(totalChunks).fill(null);
  let doneCount = 0;

  // Parallel windows of 6 chunks for ultra-low latency
  for (let start = 0; start < totalChunks; start += 6) {
    const batchIndices: number[] = [];
    for (let i = start; i < Math.min(start + 6, totalChunks); i++) batchIndices.push(i);

    await Promise.all(
      batchIndices.map(async (idx) => {
        const docId = baseBlobId.endsWith('_chunk_0')
          ? `${prefix}_chunk_${idx}`
          : idx === 0
            ? baseBlobId
            : `${prefix}_chunk_${idx}`;
        const b64 = await getPhotoBlobBase64(docId);
        if (b64) {
          decoded[idx] = base64ToUint8(b64);
        }
        doneCount += 1;
        onProgress?.(Math.min(1, doneCount / totalChunks));
      })
    );
  }

  if (decoded.some((c) => c === null)) return null;
  return new Blob(decoded as Uint8Array<ArrayBuffer>[], { type: mime });
}

export async function triggerDirectLosslessDownload(
  photo: VaultPhoto,
  onProgress?: (fraction: number) => void
): Promise<boolean> {
  const safeName = (photo.title || 'SubhaFrame_Master').replace(/[^a-zA-Z0-9_\-. ]/g, '').trim() || 'SubhaFrame_Master';
  const ext = (photo.mediaType || '').toUpperCase() === 'VIDEO' ? 'mp4' : photo.mimeType?.includes('png') ? 'png' : 'jpg';
  const filename = `${safeName}.${ext}`;

  if (photo.imageSource.startsWith('http://') || photo.imageSource.startsWith('https://')) {
    try {
      const blob = await loadReassembledBlob(photo, onProgress);
      if (blob) {
        saveBlobToDevice(blob, filename);
        return true;
      }
    } catch {
      // Cross-origin fallback: open direct download link
      const a = document.createElement('a');
      a.href = photo.imageSource;
      a.download = filename;
      a.target = '_blank';
      a.rel = 'noopener noreferrer';
      a.click();
      onProgress?.(1);
      return true;
    }
  }

  const blob = await loadReassembledBlob(photo, onProgress);
  if (!blob) return false;
  saveBlobToDevice(blob, filename);
  return true;
}

export function saveBlobToDevice(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}

// --- REAL-TIME FIRESTORE LISTENERS ---

export function observeStudioConfig(onChange: (cfg: StudioConfig) => void): Unsubscribe {
  return onSnapshot(
    doc(db, 'studio_config', STUDIO_CONSTANTS.CONFIG_DOC_ID),
    (snap) => {
      if (snap.exists()) {
        onChange({ ...DEFAULT_STUDIO_CONFIG, ...(snap.data() as Partial<StudioConfig>), id: snap.id });
      } else {
        onChange(DEFAULT_STUDIO_CONFIG);
      }
    },
    () => onChange(DEFAULT_STUDIO_CONFIG)
  );
}

export function observeUserProfile(uid: string, onChange: (profile: UserProfile | null) => void): Unsubscribe {
  return onSnapshot(doc(db, 'users', uid), (snap) => {
    if (snap.exists()) {
      onChange({ id: snap.id, ...(snap.data() as Omit<UserProfile, 'id'>) });
    } else {
      onChange(null);
    }
  });
}

export function observeAllClients(onChange: (clients: UserProfile[]) => void): Unsubscribe {
  return onSnapshot(collection(db, 'users'), (snap) => {
    const items = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<UserProfile, 'id'>) }));
    onChange(sortByTimestampDesc(items));
  });
}

export function observePhotos(uid: string, isAdmin: boolean, onChange: (photos: VaultPhoto[]) => void): Unsubscribe {
  if (isAdmin) {
    return onSnapshot(collection(db, 'photos'), (snap) => {
      const list = snap.docs
        .map((d) => ({ id: d.id, ...(d.data() as Omit<VaultPhoto, 'id'>) }))
        .filter((p) => !p.imageSource?.startsWith('res:'));
      onChange(sortByTimestampDesc(list));
    });
  }

  let pubList: VaultPhoto[] = [];
  let assignedList: VaultPhoto[] = [];

  const emitMerged = () => {
    const map = new Map<string, VaultPhoto>();
    [...pubList, ...assignedList].forEach((p) => {
      if (!p.imageSource?.startsWith('res:')) map.set(p.id, p);
    });
    onChange(sortByTimestampDesc(Array.from(map.values())));
  };

  const u1 = onSnapshot(query(collection(db, 'photos'), where('publicAccess', '==', true)), (snap) => {
    pubList = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<VaultPhoto, 'id'>) }));
    emitMerged();
  });
  const u2 = onSnapshot(query(collection(db, 'photos'), where('assignedUids', 'array-contains', uid)), (snap) => {
    assignedList = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<VaultPhoto, 'id'>) }));
    emitMerged();
  });

  return () => {
    u1();
    u2();
  };
}

export function observeFavorites(uid: string, isAdmin: boolean, onChange: (favs: PhotoFavorite[]) => void): Unsubscribe {
  const q = isAdmin ? collection(db, 'favorites') : query(collection(db, 'favorites'), where('userId', '==', uid));
  return onSnapshot(q, (snap) => {
    const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<PhotoFavorite, 'id'>) }));
    onChange(sortByTimestampDesc(list));
  });
}

export function observeAlbumSubmissions(
  uid: string,
  isAdmin: boolean,
  onChange: (subs: AlbumSubmission[]) => void
): Unsubscribe {
  const q = isAdmin
    ? collection(db, 'album_submissions')
    : query(collection(db, 'album_submissions'), where('userId', '==', uid));
  return onSnapshot(q, (snap) => {
    const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<AlbumSubmission, 'id'>) }));
    onChange(sortByTimestampDesc(list));
  });
}

export function observeUnlockRequests(
  uid: string,
  isAdmin: boolean,
  onChange: (reqs: UnlockRequest[]) => void
): Unsubscribe {
  const q = isAdmin
    ? collection(db, 'unlock_requests')
    : query(collection(db, 'unlock_requests'), where('userId', '==', uid));
  return onSnapshot(q, (snap) => {
    const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<UnlockRequest, 'id'>) }));
    onChange(sortByTimestampDesc(list));
  });
}

export function observeEditRequests(
  uid: string,
  isAdmin: boolean,
  onChange: (reqs: EditRequest[]) => void
): Unsubscribe {
  const q = isAdmin
    ? collection(db, 'edit_requests')
    : query(collection(db, 'edit_requests'), where('userId', '==', uid));
  return onSnapshot(q, (snap) => {
    const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<EditRequest, 'id'>) }));
    onChange(sortByTimestampDesc(list));
  });
}

export function observeStudioNotifications(
  uid: string,
  isAdmin: boolean,
  onChange: (notifs: StudioNotification[]) => void
): Unsubscribe {
  if (isAdmin) {
    return onSnapshot(collection(db, 'studio_notifications'), (snap) => {
      const list = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StudioNotification, 'id'>) }));
      onChange(sortByTimestampDesc(list));
    });
  }

  let broadcastList: StudioNotification[] = [];
  let directList: StudioNotification[] = [];

  const emitMerged = () => {
    const map = new Map<string, StudioNotification>();
    [...broadcastList, ...directList].forEach((n) => map.set(n.id, n));
    onChange(sortByTimestampDesc(Array.from(map.values())));
  };

  const u1 = onSnapshot(query(collection(db, 'studio_notifications'), where('broadcastAll', '==', true)), (snap) => {
    broadcastList = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StudioNotification, 'id'>) }));
    emitMerged();
  });
  const u2 = onSnapshot(query(collection(db, 'studio_notifications'), where('targetUids', 'array-contains', uid)), (snap) => {
    directList = snap.docs.map((d) => ({ id: d.id, ...(d.data() as Omit<StudioNotification, 'id'>) }));
    emitMerged();
  });

  return () => {
    u1();
    u2();
  };
}

// --- USER PROFILE & ONBOARDING ---

export async function ensureUserProfileExists(
  uid: string,
  email: string,
  displayName: string,
  avatarUrl: string | null,
  isAdmin: boolean
): Promise<void> {
  const ref = doc(db, 'users', uid);
  const snap = await getDoc(ref);
  if (!snap.exists()) {
    const safeName = (displayName || email.split('@')[0] || 'Client').trim().slice(0, 80);
    const payload: Record<string, unknown> = {
      uid,
      email: email.slice(0, 160),
      displayName: safeName,
      phone: '',
      onboardingComplete: isAdmin,
      darkModeEnabled: true,
      online: true,
      gpsVerified: isAdmin,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    };
    if (avatarUrl && avatarUrl.length <= 350000) {
      payload.avatarUrl = avatarUrl;
    }
    if (isAdmin) {
      payload.locationLabel = 'Kolkata, WB • Studio HQ';
      payload.lastLat = 22.5726;
      payload.lastLng = 88.3639;
    }
    await setDoc(ref, payload);
  } else {
    await updateDoc(ref, {
      online: true,
      updatedAt: serverTimestamp()
    });
  }
}

export async function completeClientOnboarding(
  uid: string,
  displayName: string,
  phone: string,
  lat: number,
  lng: number,
  locationLabel: string
): Promise<void> {
  await updateDoc(doc(db, 'users', uid), {
    displayName: displayName.trim().slice(0, 80),
    phone: phone.trim().slice(0, 30),
    onboardingComplete: true,
    online: true,
    lastLat: Math.max(-90, Math.min(90, lat)),
    lastLng: Math.max(-180, Math.min(180, lng)),
    locationLabel: locationLabel.slice(0, 160),
    gpsVerified: true,
    updatedAt: serverTimestamp()
  });
}

export async function updatePresence(uid: string, online: boolean): Promise<void> {
  try {
    await updateDoc(doc(db, 'users', uid), {
      online,
      updatedAt: serverTimestamp()
    });
  } catch {
    // Best-effort presence update
  }
}

export async function updateThemePreference(uid: string, darkMode: boolean): Promise<void> {
  try {
    await updateDoc(doc(db, 'users', uid), {
      darkModeEnabled: darkMode,
      updatedAt: serverTimestamp()
    });
  } catch {
    // Best-effort preference sync
  }
}

// --- MEDIA PROCESSING (ZERO-LOSS CHUNKS + FAST THUMBNAIL) ---

async function generateImageThumbnailAndMeta(file: File): Promise<{
  thumbBase64: string;
  width: number;
  height: number;
}> {
  return new Promise((resolve) => {
    const img = new Image();
    const url = URL.createObjectURL(file);
    img.onload = () => {
      const w = img.naturalWidth || 1600;
      const h = img.naturalHeight || 1200;
      const maxEdge = 1080;
      const ratio = Math.min(1, maxEdge / Math.max(w, h));
      const tw = Math.max(1, Math.round(w * ratio));
      const th = Math.max(1, Math.round(h * ratio));
      const canvas = document.createElement('canvas');
      canvas.width = tw;
      canvas.height = th;
      const ctx = canvas.getContext('2d');
      ctx?.drawImage(img, 0, 0, tw, th);
      const dataUrl = canvas.toDataURL('image/jpeg', 0.8);
      URL.revokeObjectURL(url);
      resolve({
        thumbBase64: dataUrl.split(',')[1] || '',
        width: w,
        height: h
      });
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      resolve({ thumbBase64: '', width: 1600, height: 1200 });
    };
    img.src = url;
  });
}

async function generateVideoThumbnailAndMeta(file: File): Promise<{
  thumbBase64: string;
  width: number;
  height: number;
  durationLabel: string;
}> {
  return new Promise((resolve) => {
    const video = document.createElement('video');
    video.preload = 'metadata';
    video.muted = true;
    video.playsInline = true;
    const url = URL.createObjectURL(file);

    const finalizeFallback = () => {
      const canvas = document.createElement('canvas');
      canvas.width = 640;
      canvas.height = 360;
      const ctx = canvas.getContext('2d');
      if (ctx) {
        ctx.fillStyle = '#111115';
        ctx.fillRect(0, 0, 640, 360);
        ctx.fillStyle = '#D4FF2A';
        ctx.font = 'bold 28px sans-serif';
        ctx.fillText('SUBHAFRAME VIDEO', 175, 190);
      }
      URL.revokeObjectURL(url);
      resolve({
        thumbBase64: canvas.toDataURL('image/jpeg', 0.8).split(',')[1] || '',
        width: 1920,
        height: 1080,
        durationLabel: 'HD VIDEO'
      });
    };

    const timer = setTimeout(finalizeFallback, 5000);

    video.onloadedmetadata = () => {
      const dur = Number.isFinite(video.duration) ? video.duration : 0;
      video.currentTime = Math.min(0.4, dur > 0 ? dur / 4 : 0);
    };

    video.onseeked = () => {
      clearTimeout(timer);
      const w = video.videoWidth || 1920;
      const h = video.videoHeight || 1080;
      const durSec = Math.round(video.duration || 0);
      const mm = Math.floor(durSec / 60);
      const ss = (durSec % 60).toString().padStart(2, '0');
      const maxEdge = 960;
      const ratio = Math.min(1, maxEdge / Math.max(w, h));
      const canvas = document.createElement('canvas');
      canvas.width = Math.max(1, Math.round(w * ratio));
      canvas.height = Math.max(1, Math.round(h * ratio));
      const ctx = canvas.getContext('2d');
      ctx?.drawImage(video, 0, 0, canvas.width, canvas.height);
      const thumbBase64 = canvas.toDataURL('image/jpeg', 0.8).split(',')[1] || '';
      URL.revokeObjectURL(url);
      resolve({
        thumbBase64,
        width: w,
        height: h,
        durationLabel: durSec > 0 ? `${mm}:${ss}` : 'LOSSLESS'
      });
    };

    video.onerror = () => {
      clearTimeout(timer);
      finalizeFallback();
    };
    video.src = url;
  });
}

// --- ADMIN LOSSLESS UPLOAD & CLOUD URL ---

export async function uploadLosslessFile(
  file: File,
  metadata: UploadMetadataConfig,
  resolvedTitle: string,
  onChunkProgress: (fraction: number) => void
): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');

  const isVideo = file.type.startsWith('video/');
  const rawBuffer = await file.arrayBuffer();
  const rawBytes = new Uint8Array(rawBuffer);

  const chunks: string[] = [];
  for (let offset = 0; offset < rawBytes.length; offset += RAW_CHUNK_SIZE) {
    const slice = rawBytes.subarray(offset, Math.min(offset + RAW_CHUNK_SIZE, rawBytes.length));
    chunks.push(uint8ToBase64(slice));
  }
  if (chunks.length === 0) throw new Error('Selected file is empty.');
  if (chunks.length > 200) {
    throw new Error('File exceeds 105MB direct chunk limit — use 4K / RAW Cloud URL for larger masters.');
  }

  let thumbBase64 = '';
  let width = 4000;
  let height = 3000;
  let durationLabel = '';

  if (isVideo) {
    const meta = await generateVideoThumbnailAndMeta(file);
    thumbBase64 = meta.thumbBase64;
    width = meta.width;
    height = meta.height;
    durationLabel = meta.durationLabel;
  } else {
    const meta = await generateImageThumbnailAndMeta(file);
    thumbBase64 = meta.thumbBase64 || chunks[0];
    width = meta.width;
    height = meta.height;
  }

  const photoId = makeSafeId(isVideo ? 'video' : 'photo');
  const publicAccess = metadata.visibility === 'PUBLIC';
  const safeAssigned = publicAccess ? [] : Array.from(new Set(metadata.assignedUids)).slice(0, 100);
  const safeFolder = isVideo
    ? 'Videos'
    : (STUDIO_CONSTANTS.FOLDERS as readonly string[]).includes(metadata.folder)
      ? metadata.folder
      : 'Portraits';
  const mimeType = (file.type || (isVideo ? 'video/mp4' : 'image/jpeg')).slice(0, 60);
  const variant = isVideo ? 'VIDEO_CHUNK' : 'ORIGINAL';

  const thumbBlobId = `${photoId}_thumb`;
  const totalOps = chunks.length + 1;
  let doneOps = 0;

  // Upload thumbnail + parallel windows of 6 lossless binary chunks
  blobBase64Cache.set(thumbBlobId, thumbBase64);
  const thumbPromise = setDoc(doc(db, 'photo_blobs', thumbBlobId), {
    photoId,
    variant: 'THUMBNAIL',
    chunkIndex: 0,
    base64Data: thumbBase64,
    mimeType: 'image/jpeg',
    publicAccess,
    assignedUids: safeAssigned,
    createdAt: serverTimestamp()
  }).then(() => {
    doneOps += 1;
    onChunkProgress(Math.min(0.95, doneOps / totalOps));
  });

  for (let start = 0; start < chunks.length; start += 6) {
    const batch = chunks.slice(start, start + 6);
    await Promise.all(
      batch.map(async (b64, offset) => {
        const idx = start + offset;
        const chunkDocId = `${photoId}_chunk_${idx}`;
        blobBase64Cache.set(chunkDocId, b64);
        await setDoc(doc(db, 'photo_blobs', chunkDocId), {
          photoId,
          variant,
          chunkIndex: idx,
          base64Data: b64,
          mimeType,
          publicAccess,
          assignedUids: safeAssigned,
          createdAt: serverTimestamp()
        });
        doneOps += 1;
        onChunkProgress(Math.min(0.95, doneOps / totalOps));
      })
    );
  }
  await thumbPromise;

  const cleanTitle = (resolvedTitle || file.name.replace(/\.[^.]+$/, '') || 'Studio Delivery').trim().slice(0, 120);
  const cleanDesc = metadata.description.trim().slice(0, 1000);
  const cleanInfo = metadata.shootInfo.trim().slice(0, 240);
  const cleanTags = metadata.customTags.trim().slice(0, 160);

  const payload: Record<string, unknown> = {
    title: cleanTitle,
    folder: safeFolder,
    mediaType: isVideo ? 'VIDEO' : 'PHOTO',
    mimeType,
    chunkCount: chunks.length,
    thumbnailSource: `blob:${thumbBlobId}`,
    visibility: metadata.visibility,
    assignedUids: safeAssigned,
    publicAccess,
    allowDownload: !metadata.lockDownload,
    priceInr: 0,
    imageSource: `blob:${photoId}_chunk_0`,
    hasEditedVersion: false,
    exifCamera: isVideo ? 'Lossless Cinema Capture' : 'SubhaFrame Digital Master',
    exifLens: isVideo ? 'Cinema Prime' : 'Studio Prime Lens',
    exifAperture: 'f/1.8',
    exifShutter: isVideo ? '60fps' : '1/500s',
    exifIso: 'ISO 100',
    widthPx: Math.min(20000, Math.max(0, width)),
    heightPx: Math.min(20000, Math.max(0, height)),
    fileSizeLabel: formatFileSize(rawBytes.length),
    proofingMode: metadata.proofingMode,
    uploadedByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (cleanDesc) payload.description = cleanDesc;
  if (cleanInfo) payload.shootInfo = cleanInfo;
  if (cleanTags) payload.customTags = cleanTags;
  if (durationLabel) payload.videoDurationLabel = durationLabel.slice(0, 30);

  await setDoc(doc(db, 'photos', photoId), payload);
  onChunkProgress(1);
}

export async function uploadExternalMediaLink(
  title: string,
  mediaUrl: string,
  isVideo: boolean,
  metadata: UploadMetadataConfig
): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');
  const cleanUrl = mediaUrl.trim();
  if (!cleanUrl.startsWith('https://') && !cleanUrl.startsWith('http://')) {
    throw new Error('Enter a valid https:// link to your lossless photo or 4K video.');
  }

  const photoId = makeSafeId('cloud');
  const publicAccess = metadata.visibility === 'PUBLIC';
  const safeAssigned = publicAccess ? [] : Array.from(new Set(metadata.assignedUids)).slice(0, 100);
  const safeFolder = isVideo
    ? 'Videos'
    : (STUDIO_CONSTANTS.FOLDERS as readonly string[]).includes(metadata.folder)
      ? metadata.folder
      : 'Portraits';
  const cleanDesc = metadata.description.trim().slice(0, 1000);
  const cleanInfo = metadata.shootInfo.trim().slice(0, 240);
  const cleanTags = metadata.customTags.trim().slice(0, 160);

  const payload: Record<string, unknown> = {
    title: (title.trim() || (isVideo ? '4K Studio Film' : 'Ultra-HD Master')).slice(0, 120),
    folder: safeFolder,
    mediaType: isVideo ? 'VIDEO' : 'PHOTO',
    mimeType: isVideo ? 'video/mp4' : 'image/jpeg',
    chunkCount: 1,
    visibility: metadata.visibility,
    assignedUids: safeAssigned,
    publicAccess,
    allowDownload: !metadata.lockDownload,
    priceInr: 0,
    imageSource: cleanUrl.slice(0, 2000),
    hasEditedVersion: false,
    exifCamera: isVideo ? '4K Cinema Master' : 'Full-Frame RAW Master',
    exifLens: 'Lossless Cloud Link',
    exifAperture: 'f/1.4',
    exifShutter: isVideo ? '60fps' : '1/500s',
    exifIso: 'ISO 100',
    widthPx: isVideo ? 3840 : 6000,
    heightPx: isVideo ? 2160 : 4000,
    fileSizeLabel: 'Unlimited Cloud Master',
    proofingMode: metadata.proofingMode && !isVideo,
    uploadedByUid: uid,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (cleanDesc) payload.description = cleanDesc;
  if (cleanInfo) payload.shootInfo = cleanInfo;
  if (cleanTags) payload.customTags = cleanTags;
  if (isVideo) payload.videoDurationLabel = '4K UHD';

  await setDoc(doc(db, 'photos', photoId), payload);
}

export async function publishGradedPhotoEdit(targetPhoto: VaultPhoto, gradedBase64: string): Promise<void> {
  const blobId = `${targetPhoto.id}_graded_${Date.now() % 100000}`;
  const cleanB64 = gradedBase64.includes(',') ? gradedBase64.split(',')[1] : gradedBase64;
  blobBase64Cache.set(blobId, cleanB64);

  const batch = writeBatch(db);
  batch.set(doc(db, 'photo_blobs', blobId), {
    photoId: targetPhoto.id,
    variant: 'EDITED',
    chunkIndex: 0,
    base64Data: cleanB64,
    mimeType: 'image/jpeg',
    publicAccess: targetPhoto.publicAccess,
    assignedUids: targetPhoto.assignedUids || [],
    createdAt: serverTimestamp()
  });
  batch.update(doc(db, 'photos', targetPhoto.id), {
    editedImageSource: `blob:${blobId}`,
    hasEditedVersion: true,
    updatedAt: serverTimestamp()
  });
  await batch.commit();
}

export async function togglePhotoDownloadLock(photoId: string, allowDownload: boolean): Promise<void> {
  await updateDoc(doc(db, 'photos', photoId), {
    allowDownload,
    updatedAt: serverTimestamp()
  });
}

export async function deletePhotoAndBlobs(photoId: string): Promise<void> {
  const related = await getDocs(query(collection(db, 'photo_blobs'), where('photoId', '==', photoId)));
  const batch = writeBatch(db);
  related.docs.forEach((d) => {
    blobBase64Cache.delete(d.id);
    blobUrlCache.delete(d.id);
    batch.delete(d.ref);
  });
  batch.delete(doc(db, 'photos', photoId));
  await batch.commit();
}

export async function saveStudioConfig(config: StudioConfig): Promise<void> {
  const payload: Record<string, unknown> = {
    watermarkX: Math.max(0, Math.min(1, config.watermarkX)),
    watermarkY: Math.max(0, Math.min(1, config.watermarkY)),
    watermarkScale: Math.max(0.1, Math.min(1, config.watermarkScale)),
    watermarkOpacity: Math.max(0.05, Math.min(1, config.watermarkOpacity)),
    proofingMode: config.proofingMode,
    razorpayBaseUrl: (config.razorpayBaseUrl || STUDIO_CONSTANTS.DEFAULT_RAZORPAY_URL).trim().slice(0, 200),
    pricePerPhoto: 0,
    whatsappUrl: (config.whatsappUrl || STUDIO_CONSTANTS.DEFAULT_WHATSAPP_URL).trim().slice(0, 200),
    studioName: (config.studioName || STUDIO_CONSTANTS.DEFAULT_STUDIO_NAME).trim().slice(0, 80),
    updatedAt: serverTimestamp()
  };
  if (config.customWatermarkData && config.customWatermarkData.length <= 350000) {
    payload.customWatermarkData = config.customWatermarkData;
  }
  await setDoc(doc(db, 'studio_config', STUDIO_CONSTANTS.CONFIG_DOC_ID), payload);
}

// --- FAVORITES, ALBUM SUBMISSIONS, ACCESS & EDIT REQUESTS, STUDIO NOTIFICATIONS ---

export async function toggleFavorite(
  photo: VaultPhoto,
  clientName: string,
  currentlyFavorited: boolean
): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');
  const favId = `${uid}_${photo.id}`.replace(/[^a-zA-Z0-9_-]/g, '_').slice(0, 120);
  const ref = doc(db, 'favorites', favId);
  if (currentlyFavorited) {
    await deleteDoc(ref);
  } else {
    await setDoc(ref, {
      userId: uid,
      photoId: photo.id,
      clientName: (clientName || 'Client').slice(0, 80),
      photoTitle: (photo.title || 'Studio Frame').slice(0, 120),
      createdAt: serverTimestamp()
    });
  }
}

export async function submitAlbumSelection(
  clientName: string,
  clientEmail: string,
  albumTitle: string,
  finishStyle: string,
  notes: string,
  selectedPhotos: VaultPhoto[]
): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');
  if (selectedPhotos.length === 0) throw new Error('Favorite at least one photo first.');
  const subId = makeSafeId('album');
  const safeFinish = (STUDIO_CONSTANTS.ALBUM_FINISH_STYLES as readonly string[]).includes(finishStyle)
    ? finishStyle
    : 'Velvet Matte';

  const payload: Record<string, unknown> = {
    userId: uid,
    clientName: (clientName || 'Client').slice(0, 80),
    clientEmail: (clientEmail || 'client@subhaframe.studio').slice(0, 160),
    albumTitle: (albumTitle.trim() || 'Wedding & Event Album').slice(0, 120),
    finishStyle: safeFinish,
    photoIds: selectedPhotos.map((p) => p.id).slice(0, 200),
    photoTitles: selectedPhotos.map((p) => p.title.slice(0, 100)).slice(0, 200),
    photoCount: Math.min(200, selectedPhotos.length),
    status: 'SUBMITTED',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (notes.trim()) payload.notes = notes.trim().slice(0, 600);
  await setDoc(doc(db, 'album_submissions', subId), payload);
}

export async function updateAlbumSubmissionStatus(
  submissionId: string,
  status: 'SUBMITTED' | 'IN_DESIGN' | 'READY_FOR_PRINT'
): Promise<void> {
  await updateDoc(doc(db, 'album_submissions', submissionId), {
    status,
    updatedAt: serverTimestamp()
  });
}

export async function submitDownloadAccessRequest(
  photo: VaultPhoto,
  clientName: string,
  clientEmail: string
): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');
  const reqId = makeSafeId('access');
  await setDoc(doc(db, 'unlock_requests', reqId), {
    userId: uid,
    clientName: (clientName || 'Client').slice(0, 80),
    clientEmail: (clientEmail || 'client@subhaframe.studio').slice(0, 160),
    photoId: photo.id,
    photoTitle: (photo.title || 'Studio Frame').slice(0, 120),
    amountInr: 0,
    transactionId: 'FREE_DOWNLOAD_ACCESS',
    status: 'PENDING',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export async function reviewUnlockRequest(request: UnlockRequest, approve: boolean): Promise<void> {
  const batch = writeBatch(db);
  batch.update(doc(db, 'unlock_requests', request.id), {
    status: approve ? 'APPROVED' : 'REJECTED',
    updatedAt: serverTimestamp()
  });
  if (approve) {
    batch.update(doc(db, 'photos', request.photoId), {
      allowDownload: true,
      updatedAt: serverTimestamp()
    });
  }
  await batch.commit();
}

export async function submitEditRequest(photo: VaultPhoto, clientName: string, message: string): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');
  const cleanMsg = message.trim();
  if (cleanMsg.length < 3) throw new Error('Please describe your edit (at least 3 characters).');
  const reqId = makeSafeId('edit');
  await setDoc(doc(db, 'edit_requests', reqId), {
    userId: uid,
    clientName: (clientName || 'Client').slice(0, 80),
    photoId: photo.id,
    photoTitle: (photo.title || 'Studio Frame').slice(0, 120),
    message: cleanMsg.slice(0, 500),
    status: 'PENDING',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  });
}

export async function resolveEditRequest(
  request: EditRequest,
  adminNote: string,
  targetPhoto?: VaultPhoto,
  editedFile?: File
): Promise<void> {
  const batch = writeBatch(db);
  if (editedFile && targetPhoto) {
    const thumbMeta = await generateImageThumbnailAndMeta(editedFile);
    const blobId = `${targetPhoto.id}_edited_${Date.now() % 10000}`;
    blobBase64Cache.set(blobId, thumbMeta.thumbBase64);
    batch.set(doc(db, 'photo_blobs', blobId), {
      photoId: targetPhoto.id,
      variant: 'EDITED',
      chunkIndex: 0,
      base64Data: thumbMeta.thumbBase64,
      mimeType: 'image/jpeg',
      publicAccess: targetPhoto.publicAccess,
      assignedUids: targetPhoto.assignedUids || [],
      createdAt: serverTimestamp()
    });
    batch.update(doc(db, 'photos', targetPhoto.id), {
      editedImageSource: `blob:${blobId}`,
      hasEditedVersion: true,
      updatedAt: serverTimestamp()
    });
  }
  const updates: Record<string, unknown> = {
    status: 'RESOLVED',
    updatedAt: serverTimestamp()
  };
  if (adminNote.trim()) updates.adminNote = adminNote.trim().slice(0, 300);
  batch.update(doc(db, 'edit_requests', request.id), updates);
  await batch.commit();
}

export async function sendStudioNotification(
  title: string,
  message: string,
  targetScope: NotificationTargetScope,
  targetUids: string[],
  senderName: string,
  isUrgent: boolean
): Promise<void> {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Not signed in');
  const cleanTitle = title.trim();
  const cleanMsg = message.trim();
  if (cleanTitle.length < 2 || cleanMsg.length < 2) {
    throw new Error('Title and message must be at least 2 characters.');
  }
  const broadcastAll = targetScope === 'ALL';
  const safeTargets = broadcastAll ? [] : Array.from(new Set(targetUids)).slice(0, 150);
  if (!broadcastAll && safeTargets.length === 0) {
    throw new Error('Select at least one client or switch to All Users.');
  }

  const notifId = makeSafeId('notif');
  await setDoc(doc(db, 'studio_notifications', notifId), {
    title: cleanTitle.slice(0, 120),
    message: cleanMsg.slice(0, 1000),
    targetScope,
    targetUids: safeTargets,
    broadcastAll,
    senderName: (senderName || STUDIO_CONSTANTS.BRAND_TRADEMARK).slice(0, 80),
    senderUid: uid,
    priority: isUrgent ? 'URGENT' : 'NORMAL',
    createdAt: serverTimestamp()
  });
}

export async function deleteStudioNotification(notifId: string): Promise<void> {
  await deleteDoc(doc(db, 'studio_notifications', notifId));
}
