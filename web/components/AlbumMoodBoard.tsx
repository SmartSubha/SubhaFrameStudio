import React, { useState } from 'react';
import { CheckCircle2, Copy, FileText, Heart, Send, Sparkles } from 'lucide-react';
import {
  getDisplayPreviewSource,
  STUDIO_CONSTANTS,
  type AlbumSubmission,
  type VaultPhoto
} from '../types';
import { MagneticButton, StudioAsyncImage } from './StudioPrimitives';

export const AlbumMoodBoard: React.FC<{
  favoritedPhotos: VaultPhoto[];
  submissions: AlbumSubmission[];
  clientName: string;
  onPhotoClick: (photo: VaultPhoto) => void;
  onRemoveFavorite: (photo: VaultPhoto) => void;
  onSubmitToAdmin: (albumTitle: string, finishStyle: string, notes: string) => Promise<void>;
  onNotify: (title: string, subtitle?: string) => void;
}> = ({
  favoritedPhotos,
  submissions,
  clientName,
  onPhotoClick,
  onRemoveFavorite,
  onSubmitToAdmin,
  onNotify
}) => {
  const [albumTitle, setAlbumTitle] = useState('Wedding & Event Fine Art Album');
  const [finishStyle, setFinishStyle] = useState<string>(STUDIO_CONSTANTS.ALBUM_FINISH_STYLES[0]);
  const [notes, setNotes] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const buildTextSummary = () => {
    const lines = [
      `SUBHAFRAME STUDIO • ALBUM SELECTION LIST`,
      `Client: ${clientName}`,
      `Album: ${albumTitle || 'Wedding & Event Album'}`,
      `Finish: ${finishStyle}`,
      notes.trim() ? `Notes: ${notes.trim()}` : '',
      `Total Selected Frames: ${favoritedPhotos.length}`,
      '---',
      ...favoritedPhotos.map((p, i) => `${i + 1}. ${p.title} (${p.folder} • ${p.fileSizeLabel})`)
    ].filter(Boolean);
    return lines.join('\n');
  };

  const handleCopySummary = async () => {
    try {
      await navigator.clipboard.writeText(buildTextSummary());
      onNotify('Selection Copied', 'Album summary copied to clipboard.');
    } catch {
      onNotify('Ready to Share', `${favoritedPhotos.length} frames listed.`);
    }
  };

  const handlePrintPdf = () => {
    const w = window.open('', '_blank', 'width=820,height=900');
    if (!w) return;
    const safeTitle = (albumTitle || 'SubhaFrame Album').replace(/</g, '&lt;');
    const safeClient = clientName.replace(/</g, '&lt;');
    const safeNotes = notes.replace(/</g, '&lt;');
    const rows = favoritedPhotos
      .map(
        (p, i) =>
          `<tr><td style="padding:8px;border-bottom:1px solid #ddd">${i + 1}</td><td style="padding:8px;border-bottom:1px solid #ddd"><strong>${p.title.replace(/</g, '&lt;')}</strong></td><td style="padding:8px;border-bottom:1px solid #ddd">${p.folder}</td><td style="padding:8px;border-bottom:1px solid #ddd">${p.fileSizeLabel}</td></tr>`
      )
      .join('');
    w.document.write(`
      <html><head><title>${safeTitle} - SubhaFrame Studio</title></head>
      <body style="font-family:Inter,sans-serif;padding:32px;color:#111">
        <h1 style="margin:0 0 4px">SUBHAFRAME STUDIO — ALBUM PRINT SHEET</h1>
        <p style="color:#555;margin:0 0 18px">SMART SUBHA ® • Client: ${safeClient} • Finish: ${finishStyle}</p>
        ${safeNotes ? `<p style="background:#f5f5f5;padding:12px;border-radius:8px"><strong>Notes:</strong> ${safeNotes}</p>` : ''}
        <table style="width:100%;border-collapse:collapse;margin-top:16px">
          <thead><tr style="text-align:left;background:#111;color:#D4FF2A"><th style="padding:8px">#</th><th style="padding:8px">Frame Title</th><th style="padding:8px">Folder</th><th style="padding:8px">Size</th></tr></thead>
          <tbody>${rows}</tbody>
        </table>
      </body></html>
    `);
    w.document.close();
    w.print();
  };

  const handleSubmit = async () => {
    if (favoritedPhotos.length === 0) return;
    setSubmitting(true);
    try {
      await onSubmitToAdmin(albumTitle, finishStyle, notes);
      setNotes('');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto max-w-5xl px-4 pb-28 pt-2 space-y-5">
      {/* Controls Card */}
      <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 sm:p-6 space-y-4">
        <div className="flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-full bg-studioRed/15 text-studioRed">
            <Heart className="h-5 w-5 fill-current" />
          </div>
          <div>
            <h2 className="font-display text-lg sm:text-xl font-bold">Album Selection &amp; Mood Board</h2>
            <p className="text-xs text-zinc-500 dark:text-zinc-400">
              {favoritedPhotos.length} heart-favorited frames curated for luxury printing
            </p>
          </div>
        </div>

        <div className="grid sm:grid-cols-2 gap-3.5">
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1.5">
              Album / Event Title
            </label>
            <input
              type="text"
              value={albumTitle}
              onChange={(e) => setAlbumTitle(e.target.value)}
              className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
            />
          </div>
          <div>
            <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1.5">
              Luxury Print Finish
            </label>
            <div className="flex flex-wrap gap-2">
              {STUDIO_CONSTANTS.ALBUM_FINISH_STYLES.map((style) => (
                <button
                  key={style}
                  type="button"
                  onClick={() => setFinishStyle(style)}
                  className={`rounded-full px-3.5 py-2 text-xs font-bold transition-colors ${
                    finishStyle === style
                      ? 'bg-volt text-obsidian'
                      : 'border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite text-zinc-600 dark:text-zinc-300'
                  }`}
                >
                  {style}
                </button>
              ))}
            </div>
          </div>
        </div>

        <div>
          <label className="block font-mono text-[10px] uppercase tracking-wider text-zinc-500 mb-1.5">
            Cover Embossing / Layout Notes (Optional)
          </label>
          <textarea
            rows={2}
            value={notes}
            onChange={(e) => setNotes(e.target.value)}
            placeholder="e.g. Gold foil initials on cover, spread #1 bridal portrait"
            className="w-full rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-2.5 text-sm outline-none focus:border-volt"
          />
        </div>

        <div className="flex flex-wrap gap-2.5">
          <MagneticButton
            variant="carbon"
            shimmer={false}
            disabled={favoritedPhotos.length === 0}
            onClick={handlePrintPdf}
            className="flex-1 min-w-[140px]"
          >
            <FileText className="h-4 w-4" /> Export PDF Sheet
          </MagneticButton>
          <MagneticButton
            variant="carbon"
            shimmer={false}
            disabled={favoritedPhotos.length === 0}
            onClick={handleCopySummary}
            className="flex-1 min-w-[140px]"
          >
            <Copy className="h-4 w-4" /> Copy Text Summary
          </MagneticButton>
          <MagneticButton
            variant="volt"
            disabled={favoritedPhotos.length === 0 || submitting}
            onClick={handleSubmit}
            className="w-full sm:w-auto sm:flex-[1.4] py-3"
          >
            <Send className="h-4 w-4" />
            {submitting ? 'Submitting...' : 'Submit Final Album List to Admin'}
          </MagneticButton>
        </div>
      </div>

      {/* Curated Grid */}
      {favoritedPhotos.length === 0 ? (
        <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-10 text-center">
          <Sparkles className="mx-auto h-9 w-9 text-volt mb-2" />
          <h3 className="font-display text-base font-bold">Your Mood Board Is Empty</h3>
          <p className="mt-1 text-xs text-zinc-500 dark:text-zinc-400 max-w-sm mx-auto">
            Tap the heart icon on your favorite frames in the gallery to curate your wedding or event album here.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3.5">
          {favoritedPhotos.map((photo) => (
            <div
              key={photo.id}
              onClick={() => onPhotoClick(photo)}
              className="group cursor-pointer overflow-hidden rounded-2xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon"
            >
              <div className="relative aspect-[4/5] overflow-hidden">
                <StudioAsyncImage
                  source={getDisplayPreviewSource(photo)}
                  alt={photo.title}
                  className="h-full w-full transition-transform duration-500 group-hover:scale-105"
                />
                <button
                  type="button"
                  onClick={(e) => {
                    e.stopPropagation();
                    onRemoveFavorite(photo);
                  }}
                  className="absolute top-2.5 right-2.5 flex h-8 w-8 items-center justify-center rounded-full bg-black/70 text-studioRed"
                  aria-label="Remove from mood board"
                >
                  <Heart className="h-4 w-4 fill-current" />
                </button>
              </div>
              <div className="p-2.5">
                <div className="font-display text-xs font-bold truncate">{photo.title}</div>
                <div className="font-mono text-[10px] text-zinc-500 truncate">
                  {photo.shootInfo || photo.folder}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Submission History */}
      {submissions.length > 0 && (
        <div className="rounded-3xl border border-swissBorder dark:border-hairline bg-white dark:bg-carbon p-5 space-y-3">
          <h3 className="font-display text-sm font-bold">Submitted Print Lists ({submissions.length})</h3>
          {submissions.map((sub) => (
            <div
              key={sub.id}
              className="flex items-center justify-between gap-3 rounded-2xl bg-zinc-50 dark:bg-graphite p-3.5"
            >
              <div className="flex items-center gap-3 min-w-0">
                <CheckCircle2 className="h-5 w-5 text-studioGreen shrink-0" />
                <div className="min-w-0">
                  <div className="font-display text-sm font-bold truncate">{sub.albumTitle}</div>
                  <div className="text-xs text-zinc-500">
                    {sub.photoCount} frames • {sub.finishStyle}
                  </div>
                </div>
              </div>
              <span className="shrink-0 rounded-full bg-volt/15 px-3 py-1 font-mono text-[10px] font-bold uppercase text-volt">
                {sub.status.replace(/_/g, ' ')}
              </span>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
