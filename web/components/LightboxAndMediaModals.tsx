import React, { useEffect, useRef, useState } from 'react';
import {
  Camera,
  ChevronLeft,
  ChevronRight,
  Columns2,
  Download,
  Edit3,
  Heart,
  Lock,
  Palette,
  Pause,
  Play,
  Sparkles,
  Video,
  Volume2,
  VolumeX,
  X,
  ZoomIn,
  ZoomOut
} from 'lucide-react';
import {
  getDisplayPreviewSource,
  isVideoAsset,
  type StudioConfig,
  type VaultPhoto
} from '../types';
import { loadReassembledBlob } from '../services/studioService';
import {
  BeforeAfterSlider,
  MagneticButton,
  StudioAsyncImage,
  WatermarkOverlay
} from './StudioPrimitives';

export const PhotoLightboxModal: React.FC<{
  photo: VaultPhoto;
  studioConfig: StudioConfig;
  isFavorited: boolean;
  isSuperAdminBypass: boolean;
  onClose: () => void;
  onToggleFavorite: () => void;
  onRequestUnlock: () => void;
  onRequestEdit: () => void;
  onDownloadOriginal: () => void;
  onOpenProEditor?: () => void;
}> = ({
  photo,
  studioConfig,
  isFavorited,
  isSuperAdminBypass,
  onClose,
  onToggleFavorite,
  onRequestUnlock,
  onRequestEdit,
  onDownloadOriginal,
  onOpenProEditor
}) => {
  const [compareMode, setCompareMode] = useState(
    Boolean(photo.hasEditedVersion && photo.editedImageSource)
  );
  const [zoom, setZoom] = useState(1);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const tags = (photo.customTags || '')
    .split(/[,|\n]/)
    .map((t) => t.trim())
    .filter(Boolean);

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto bg-obsidian/96 backdrop-blur-xl text-white safe-top safe-bottom">
      <div className="mx-auto max-w-4xl px-4 py-4 sm:py-6 space-y-4">
        {/* Top Bar */}
        <div className="flex items-center justify-between gap-3">
          <div className="min-w-0">
            <h2 className="font-display text-lg sm:text-xl font-bold truncate">{photo.title}</h2>
            <p className="font-mono text-[11px] text-zinc-400">
              {photo.folder} • {photo.widthPx}×{photo.heightPx} • {photo.fileSizeLabel}
            </p>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            {photo.hasEditedVersion && photo.editedImageSource && (
              <button
                type="button"
                onClick={() => setCompareMode((v) => !v)}
                className={`inline-flex items-center gap-1.5 rounded-full px-3.5 py-2 text-xs font-bold transition-colors ${
                  compareMode ? 'bg-volt text-obsidian' : 'bg-graphite text-white border border-hairline'
                }`}
              >
                <Columns2 className="h-3.5 w-3.5" />
                Before/After
              </button>
            )}
            {!compareMode && (
              <button
                type="button"
                onClick={() => setZoom((z) => (z > 1 ? 1 : 2))}
                className="flex h-10 w-10 items-center justify-center rounded-full bg-graphite border border-hairline hover:border-volt"
                aria-label="Toggle Zoom"
              >
                {zoom > 1 ? <ZoomOut className="h-4 w-4" /> : <ZoomIn className="h-4 w-4" />}
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              className="flex h-10 w-10 items-center justify-center rounded-full bg-graphite border border-hairline hover:border-volt"
              aria-label="Close Lightbox"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </div>

        {/* Viewport */}
        <div className="relative w-full aspect-[4/5] sm:aspect-[16/11] overflow-hidden rounded-3xl border border-hairline bg-black">
          {compareMode && photo.hasEditedVersion && photo.editedImageSource ? (
            <BeforeAfterSlider
              beforeSource={photo.thumbnailSource || photo.imageSource}
              afterSource={photo.editedImageSource}
              config={studioConfig}
            />
          ) : (
            <div
              onClick={() => setZoom((z) => (z > 1 ? 1 : 1.75))}
              className="relative h-full w-full overflow-hidden flex items-center justify-center cursor-zoom-in"
            >
              <div
                className="relative h-full w-full transition-transform duration-300"
                style={{ transform: `scale(${zoom})` }}
              >
                <StudioAsyncImage
                  source={getDisplayPreviewSource(photo)}
                  alt={photo.title}
                  fit="contain"
                  className="h-full w-full"
                />
                <WatermarkOverlay config={studioConfig} proofingOverride={photo.proofingMode} />
              </div>
            </div>
          )}
        </div>

        {/* Custom Studio Notes & Info Card */}
        {(photo.shootInfo || photo.description || tags.length > 0) && (
          <div className="rounded-2xl border border-hairline bg-carbon p-4 space-y-2">
            <div className="font-mono text-[10px] font-bold uppercase tracking-widest text-volt">
              Studio Notes &amp; Info
            </div>
            {photo.shootInfo && <div className="font-display text-sm font-bold text-white">{photo.shootInfo}</div>}
            {photo.description && (
              <p className="text-sm text-zinc-300 leading-relaxed whitespace-pre-line">{photo.description}</p>
            )}
            {tags.length > 0 && (
              <div className="flex flex-wrap gap-1.5 pt-1">
                {tags.map((tag) => (
                  <span
                    key={tag}
                    className="rounded-full border border-volt/35 bg-graphite px-2.5 py-1 font-mono text-[10px] text-volt"
                  >
                    {tag}
                  </span>
                ))}
              </div>
            )}
          </div>
        )}

        {/* EXIF Camera Specifications */}
        <div className="flex items-center gap-3.5 rounded-2xl border border-hairline bg-carbon p-4">
          <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-volt/15 text-volt">
            <Camera className="h-5 w-5" />
          </div>
          <div className="min-w-0">
            <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">
              EXIF Camera Specifications
            </div>
            <div className="font-display text-sm font-bold text-white truncate">
              {photo.exifCamera} • {photo.exifLens}
            </div>
            <div className="font-mono text-[11px] text-zinc-400">
              Aperture {photo.exifAperture} • Shutter {photo.exifShutter} • {photo.exifIso}
            </div>
          </div>
        </div>

        {/* Quick Actions */}
        <div className="grid grid-cols-2 gap-3">
          <MagneticButton
            variant={isFavorited ? 'danger' : 'carbon'}
            shimmer={false}
            onClick={onToggleFavorite}
            className="w-full py-3"
          >
            <Heart className={`h-4 w-4 ${isFavorited ? 'fill-current' : ''}`} />
            {isFavorited ? 'In Album' : 'Add to Album'}
          </MagneticButton>
          <MagneticButton variant="carbon" shimmer={false} onClick={onRequestEdit} className="w-full py-3">
            <Edit3 className="h-4 w-4" />
            Need Edit
          </MagneticButton>
        </div>

        {isSuperAdminBypass && !isVideoAsset(photo) && onOpenProEditor && (
          <MagneticButton
            variant="carbon"
            shimmer={false}
            onClick={onOpenProEditor}
            className="w-full py-3 border-volt/50 text-volt"
          >
            <Palette className="h-4 w-4" />
            Open in Pro Color Grading Studio
          </MagneticButton>
        )}

        {/* Primary Download / Request Access CTA */}
        {!photo.allowDownload ? (
          <div className="space-y-2.5">
            <MagneticButton
              variant="carbon"
              shimmer={false}
              onClick={onRequestUnlock}
              className="w-full py-3.5 border-volt/50"
            >
              <Lock className="h-4 w-4 text-volt" />
              Downloads Off • Request Access
            </MagneticButton>
            {isSuperAdminBypass && (
              <MagneticButton variant="volt" onClick={onDownloadOriginal} className="w-full py-3.5">
                <Sparkles className="h-4 w-4" />
                Admin: Save Original to Device
              </MagneticButton>
            )}
          </div>
        ) : (
          <MagneticButton variant="volt" onClick={onDownloadOriginal} className="w-full py-3.5 text-base">
            <Download className="h-4 w-4" />
            Save Original to Device (100% Lossless)
          </MagneticButton>
        )}
      </div>
    </div>
  );
};

export const NeedEditModal: React.FC<{
  photo: VaultPhoto;
  onClose: () => void;
  onSubmit: (message: string) => Promise<void>;
}> = ({ photo, onClose, onSubmit }) => {
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  const handleSend = async (e: React.FormEvent) => {
    e.preventDefault();
    if (message.trim().length < 3) {
      setErr('Please enter at least 3 characters describing your requested edit.');
      return;
    }
    setBusy(true);
    setErr(null);
    try {
      await onSubmit(message.trim());
      onClose();
    } catch (error) {
      setErr(error instanceof Error ? error.message : 'Failed to send request.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/75 backdrop-blur-sm p-4" onClick={onClose}>
      <form
        onClick={(e) => e.stopPropagation()}
        onSubmit={handleSend}
        className="w-full max-w-md rounded-3xl border border-hairline bg-carbon p-6 text-white space-y-4 shadow-2xl"
      >
        <div className="flex items-center justify-between">
          <h3 className="font-display text-lg font-bold">Request Retouching Edit</h3>
          <button type="button" onClick={onClose} className="rounded-full p-1.5 hover:bg-white/10">
            <X className="h-4 w-4" />
          </button>
        </div>
        <p className="text-xs text-zinc-400 leading-relaxed">
          Describe the color grade or retouching adjustments for <span className="text-volt font-semibold">&quot;{photo.title}&quot;</span>.
          Once published, you can compare Before &amp; After live.
        </p>
        <textarea
          rows={4}
          value={message}
          onChange={(e) => {
            setMessage(e.target.value);
            setErr(null);
          }}
          placeholder="e.g. Warm up golden highlights, smooth skin tones, and remove background distraction"
          className="w-full rounded-2xl border border-hairline bg-graphite p-3.5 text-sm text-white outline-none focus:border-volt"
        />
        {err && <div className="text-xs text-studioRed">{err}</div>}
        <div className="flex justify-end gap-2">
          <button type="button" onClick={onClose} className="rounded-full px-4 py-2 text-xs text-zinc-400 hover:text-white">
            Cancel
          </button>
          <MagneticButton type="submit" variant="volt" disabled={busy}>
            {busy ? 'Sending...' : 'Send Edit Request'}
          </MagneticButton>
        </div>
      </form>
    </div>
  );
};

export const LosslessVideoModal: React.FC<{
  photo: VaultPhoto;
  isSuperAdminBypass: boolean;
  onClose: () => void;
  onRequestUnlock: () => void;
  onDownloadOriginal: () => void;
}> = ({ photo, isSuperAdminBypass, onClose, onRequestUnlock, onDownloadOriginal }) => {
  const [videoUrl, setVideoUrl] = useState<string | null>(
    photo.imageSource.startsWith('http') ? photo.imageSource : null
  );
  const [loading, setLoading] = useState(!photo.imageSource.startsWith('http'));
  const [progress, setProgress] = useState(0);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    let createdObjUrl: string | null = null;
    if (photo.imageSource.startsWith('http')) {
      setVideoUrl(photo.imageSource);
      setLoading(false);
      return;
    }
    setLoading(true);
    setError(null);
    loadReassembledBlob(photo, (p) => {
      if (active) setProgress(Math.round(p * 100));
    })
      .then((blob) => {
        if (!active) return;
        if (!blob) {
          setError('Unable to stream lossless video. Check your connection.');
        } else {
          createdObjUrl = URL.createObjectURL(blob);
          setVideoUrl(createdObjUrl);
        }
        setLoading(false);
      })
      .catch(() => {
        if (active) {
          setError('Unable to stream lossless video.');
          setLoading(false);
        }
      });

    return () => {
      active = false;
      if (createdObjUrl) URL.revokeObjectURL(createdObjUrl);
    };
  }, [photo]);

  const tags = (photo.customTags || '')
    .split(/[,|\n]/)
    .map((t) => t.trim())
    .filter(Boolean);

  return (
    <div className="fixed inset-0 z-50 flex flex-col bg-obsidian text-white safe-top safe-bottom">
      <div className="flex items-center justify-between border-b border-hairline bg-carbon px-4 py-3">
        <div className="flex items-center gap-3 min-w-0">
          <Video className="h-5 w-5 text-volt shrink-0" />
          <div className="min-w-0">
            <div className="font-display text-sm sm:text-base font-bold truncate">{photo.title}</div>
            <div className="font-mono text-[10px] text-volt">
              {photo.videoDurationLabel || 'LOSSLESS'} • {photo.fileSizeLabel}
            </div>
          </div>
        </div>
        <button
          type="button"
          onClick={onClose}
          className="flex h-9 w-9 items-center justify-center rounded-full bg-graphite hover:bg-white/10"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      <div className="flex-1 flex items-center justify-center bg-black p-4 overflow-hidden">
        {loading ? (
          <div className="text-center space-y-3">
            <div className="mx-auto h-10 w-10 animate-spin rounded-full border-2 border-volt border-t-transparent" />
            <div className="font-mono text-xs text-volt">STREAMING LOSSLESS VIDEO • {progress}%</div>
          </div>
        ) : error ? (
          <div className="text-sm text-zinc-300 text-center max-w-sm">{error}</div>
        ) : videoUrl ? (
          <video
            src={videoUrl}
            controls
            autoPlay
            playsInline
            controlsList={photo.allowDownload || isSuperAdminBypass ? undefined : 'nodownload'}
            onContextMenu={(e) => e.preventDefault()}
            className="max-h-full max-w-full rounded-2xl shadow-2xl"
          />
        ) : null}
      </div>

      <div className="border-t border-hairline bg-carbon p-4 space-y-3">
        {(photo.shootInfo || photo.description || tags.length > 0) && (
          <div className="rounded-2xl border border-hairline bg-obsidian/70 p-3 space-y-1">
            {photo.shootInfo && <div className="font-display text-xs font-bold text-white">{photo.shootInfo}</div>}
            {photo.description && <p className="text-xs text-zinc-400 line-clamp-2">{photo.description}</p>}
            {tags.length > 0 && (
              <div className="flex flex-wrap gap-1.5 pt-1">
                {tags.map((t) => (
                  <span key={t} className="rounded-full border border-volt/35 px-2 py-0.5 font-mono text-[10px] text-volt">
                    {t}
                  </span>
                ))}
              </div>
            )}
          </div>
        )}

        <div className="mx-auto max-w-xl flex flex-col sm:flex-row gap-2.5">
          {!photo.allowDownload ? (
            <>
              <MagneticButton variant="carbon" shimmer={false} onClick={onRequestUnlock} className="flex-1 py-3">
                <Lock className="h-4 w-4 text-volt" /> Downloads Off • Request Access
              </MagneticButton>
              {isSuperAdminBypass && (
                <MagneticButton variant="volt" onClick={onDownloadOriginal} className="flex-1 py-3">
                  <Download className="h-4 w-4" /> Admin: Save Lossless Video
                </MagneticButton>
              )}
            </>
          ) : (
            <MagneticButton variant="volt" onClick={onDownloadOriginal} className="w-full py-3.5">
              <Download className="h-4 w-4" /> Download Lossless Video Original
            </MagneticButton>
          )}
        </div>
      </div>
    </div>
  );
};

export const CinematicSlideshowModal: React.FC<{
  photos: VaultPhoto[];
  studioConfig: StudioConfig;
  onClose: () => void;
}> = ({ photos, studioConfig, onClose }) => {
  const frames = photos.filter((p) => !isVideoAsset(p));
  const [index, setIndex] = useState(0);
  const [playing, setPlaying] = useState(true);
  const [musicOn, setMusicOn] = useState(false);
  const audioCtxRef = useRef<AudioContext | null>(null);

  useEffect(() => {
    if (!playing || frames.length <= 1) return;
    const id = window.setInterval(() => {
      setIndex((i) => (i + 1) % frames.length);
    }, 4500);
    return () => window.clearInterval(id);
  }, [playing, frames.length]);

  useEffect(() => {
    if (!musicOn) {
      audioCtxRef.current?.close().catch(() => {});
      audioCtxRef.current = null;
      return;
    }
    try {
      const ctx = new AudioContext();
      audioCtxRef.current = ctx;
      const gain = ctx.createGain();
      gain.gain.value = 0.03;
      gain.connect(ctx.destination);
      [220, 277.18, 329.63].forEach((freq) => {
        const osc = ctx.createOscillator();
        osc.type = 'sine';
        osc.frequency.value = freq;
        osc.connect(gain);
        osc.start();
      });
    } catch {
      // AudioContext blocked until gesture
    }
    return () => {
      audioCtxRef.current?.close().catch(() => {});
      audioCtxRef.current = null;
    };
  }, [musicOn]);

  if (frames.length === 0) return null;
  const current = frames[index % frames.length];

  return (
    <div className="fixed inset-0 z-50 bg-black text-white safe-top safe-bottom flex flex-col">
      <div className="absolute top-0 inset-x-0 z-10 flex items-center justify-between bg-gradient-to-b from-black/80 to-transparent px-5 py-4 safe-top">
        <div>
          <div className="font-display text-base font-bold">{current.title}</div>
          <div className="font-mono text-[11px] text-volt">
            Frame {(index % frames.length) + 1} of {frames.length} • {current.exifCamera}
          </div>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setMusicOn((m) => !m)}
            className="flex h-10 w-10 items-center justify-center rounded-full bg-white/10 hover:bg-white/20"
            aria-label="Toggle Ambient Sound"
          >
            {musicOn ? <Volume2 className="h-5 w-5 text-volt" /> : <VolumeX className="h-5 w-5" />}
          </button>
          <button
            type="button"
            onClick={onClose}
            className="flex h-10 w-10 items-center justify-center rounded-full bg-white/10 hover:bg-white/20"
            aria-label="Close Slideshow"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
      </div>

      <div className="relative flex-1 overflow-hidden">
        <div
          key={current.id}
          className="h-full w-full animate-[pulse_12s_ease-in-out_infinite] transition-all duration-1000"
        >
          <StudioAsyncImage
            source={getDisplayPreviewSource(current)}
            alt={current.title}
            fit="contain"
            className="h-full w-full"
          />
        </div>
        <WatermarkOverlay config={studioConfig} proofingOverride={false} />
      </div>

      <div className="absolute bottom-6 left-1/2 -translate-x-1/2 z-10 flex items-center gap-3 rounded-full border border-white/15 bg-carbon/85 backdrop-blur-xl px-4 py-2">
        <button
          type="button"
          onClick={() => setIndex((i) => (i === 0 ? frames.length - 1 : i - 1))}
          className="p-2 hover:text-volt"
        >
          <ChevronLeft className="h-5 w-5" />
        </button>
        <button
          type="button"
          onClick={() => setPlaying((p) => !p)}
          className="flex h-11 w-11 items-center justify-center rounded-full bg-volt text-obsidian"
        >
          {playing ? <Pause className="h-5 w-5" /> : <Play className="h-5 w-5 ml-0.5" />}
        </button>
        <button
          type="button"
          onClick={() => setIndex((i) => (i + 1) % frames.length)}
          className="p-2 hover:text-volt"
        >
          <ChevronRight className="h-5 w-5" />
        </button>
      </div>
    </div>
  );
};
