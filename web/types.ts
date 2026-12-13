import type { Timestamp } from 'firebase/firestore';

export const STUDIO_CONSTANTS = {
  SUPER_ADMIN_EMAILS: new Set([
    'iamsubha4200@gmail.com',
    'sanpuianup88@gmail.com'
  ]),
  DEFAULT_RAZORPAY_URL: 'https://razorpay.me/@subhajitsanpui',
  DEFAULT_WHATSAPP_NUMBER: '9641695332',
  DEFAULT_WHATSAPP_URL: 'https://wa.me/919641695332',
  PORTFOLIO_URL: 'https://smartsubha.ai.studio',
  BRAND_TRADEMARK: 'SMART SUBHA ®',
  DEFAULT_STUDIO_NAME: 'SubhaFrame Studio',
  CONFIG_DOC_ID: 'main',
  FOLDERS: ['Portraits', 'Event Highlights', 'Public Showcase', 'Videos'] as const,
  GALLERY_TABS: [
    'All Photos',
    'Portraits',
    'Event Highlights',
    'Public Showcase',
    'Videos',
    'Album & Mood Board'
  ] as const,
  ALBUM_FINISH_STYLES: ['Velvet Matte', 'Metallic Silk', 'Fine Art Linen'] as const
};

export function isSuperAdminEmail(email?: string | null): boolean {
  if (!email) return false;
  return STUDIO_CONSTANTS.SUPER_ADMIN_EMAILS.has(email.trim().toLowerCase());
}

export type PhotoVisibility = 'PUBLIC' | 'SINGLE_CLIENT' | 'MULTI_CLIENT';
export type NotificationTargetScope = 'ALL' | 'SPECIFIC' | 'MULTI';
export type AdminExperienceMode = 'ADMIN_COMMAND' | 'NORMAL_USER_VIEW';

export interface StudioConfig {
  id: string;
  watermarkX: number;
  watermarkY: number;
  watermarkScale: number;
  watermarkOpacity: number;
  proofingMode: boolean;
  razorpayBaseUrl: string;
  pricePerPhoto: number;
  whatsappUrl: string;
  studioName: string;
  customWatermarkData?: string;
  updatedAt?: Timestamp | null;
}

export const DEFAULT_STUDIO_CONFIG: StudioConfig = {
  id: STUDIO_CONSTANTS.CONFIG_DOC_ID,
  watermarkX: 0.5,
  watermarkY: 0.5,
  watermarkScale: 0.34,
  watermarkOpacity: 0.72,
  proofingMode: true,
  razorpayBaseUrl: STUDIO_CONSTANTS.DEFAULT_RAZORPAY_URL,
  pricePerPhoto: 0,
  whatsappUrl: STUDIO_CONSTANTS.DEFAULT_WHATSAPP_URL,
  studioName: STUDIO_CONSTANTS.DEFAULT_STUDIO_NAME,
  customWatermarkData: ''
};

export interface UserProfile {
  id: string;
  uid: string;
  email: string;
  displayName: string;
  phone: string;
  avatarUrl?: string;
  onboardingComplete: boolean;
  darkModeEnabled: boolean;
  online: boolean;
  lastLat?: number;
  lastLng?: number;
  locationLabel?: string;
  gpsVerified: boolean;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface VaultPhoto {
  id: string;
  title: string;
  description?: string;
  shootInfo?: string;
  customTags?: string;
  folder: string;
  mediaType?: 'PHOTO' | 'VIDEO';
  mimeType?: string;
  chunkCount?: number;
  thumbnailSource?: string;
  videoDurationLabel?: string;
  visibility: PhotoVisibility;
  assignedUids: string[];
  publicAccess: boolean;
  allowDownload: boolean;
  priceInr: number;
  imageSource: string;
  editedImageSource?: string;
  hasEditedVersion: boolean;
  exifCamera: string;
  exifLens: string;
  exifAperture: string;
  exifShutter: string;
  exifIso: string;
  widthPx: number;
  heightPx: number;
  fileSizeLabel: string;
  proofingMode: boolean;
  uploadedByUid: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export function isVideoAsset(photo: VaultPhoto): boolean {
  return (photo.mediaType || '').toUpperCase() === 'VIDEO';
}

export function getDisplayPreviewSource(photo: VaultPhoto): string {
  if (isVideoAsset(photo) && photo.thumbnailSource) return photo.thumbnailSource;
  if (photo.hasEditedVersion && photo.editedImageSource) return photo.editedImageSource;
  if (photo.thumbnailSource) return photo.thumbnailSource;
  return photo.imageSource;
}

export interface PhotoFavorite {
  id: string;
  userId: string;
  photoId: string;
  clientName: string;
  photoTitle: string;
  createdAt?: Timestamp | null;
}

export interface AlbumSubmission {
  id: string;
  userId: string;
  clientName: string;
  clientEmail: string;
  albumTitle: string;
  finishStyle: string;
  notes?: string;
  photoIds: string[];
  photoTitles: string[];
  photoCount: number;
  status: 'SUBMITTED' | 'IN_DESIGN' | 'READY_FOR_PRINT';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface UnlockRequest {
  id: string;
  userId: string;
  clientName: string;
  clientEmail: string;
  photoId: string;
  photoTitle: string;
  amountInr: number;
  transactionId: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface EditRequest {
  id: string;
  userId: string;
  clientName: string;
  photoId: string;
  photoTitle: string;
  message: string;
  status: 'PENDING' | 'RESOLVED';
  adminNote?: string;
  createdAt?: Timestamp | null;
  updatedAt?: Timestamp | null;
}

export interface StudioNotification {
  id: string;
  title: string;
  message: string;
  targetScope: NotificationTargetScope;
  targetUids: string[];
  broadcastAll: boolean;
  senderName: string;
  senderUid: string;
  priority: 'NORMAL' | 'URGENT';
  createdAt?: Timestamp | null;
}

export interface UploadMetadataConfig {
  customTitle: string;
  description: string;
  shootInfo: string;
  customTags: string;
  folder: string;
  visibility: PhotoVisibility;
  assignedUids: string[];
  lockDownload: boolean;
  proofingMode: boolean;
}

export interface UploadProgressState {
  totalFiles: number;
  completedFiles: number;
  failedFiles: number;
  currentFileIndex: number;
  currentFileName: string;
  overallProgress: number;
  statusLabel: string;
  isFinished: boolean;
}

export interface DownloadProgressState {
  photoId: string;
  title: string;
  progress: number;
  statusLabel: string;
}

export interface ToastMessage {
  id: number;
  title: string;
  subtitle?: string;
  accent?: boolean;
}
