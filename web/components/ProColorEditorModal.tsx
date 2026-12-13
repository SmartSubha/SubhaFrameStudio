import React, { useEffect, useRef, useState } from 'react';
import { Columns2, Download, RotateCcw, UploadCloud, X } from 'lucide-react';
import { getDisplayPreviewSource, type VaultPhoto } from '../types';
import { resolveImageSourceUrl, saveBlobToDevice } from '../services/studioService';
import { MagneticButton } from './StudioPrimitives';

interface GradeParams {
  exposure: number; // -50 to 50
  contrast: number; // -50 to 50
  saturation: number; // -100 to 100
  warmth: number; // -50 to 50
  tint: number; // -40 to 40
  sepia: number; // 0 to 100
  vignette: number; // 0 to 100
  fade: number; // 0 to 40
}

const DEFAULT_GRADE: GradeParams = {
  exposure: 0,
  contrast: 0,
  saturation: 0,
  warmth: 0,
  tint: 0,
  sepia: 0,
  vignette: 0,
  fade: 0
};

const PRO_LUTS: { name: string; params: Partial<GradeParams> }[] = [
  { name: 'Original', params: {} },
  { name: 'Royal Golden', params: { exposure: 6, contrast: 14, saturation: 18, warmth: 24, vignette: 24 } },
  { name: 'Teal & Orange', params: { contrast: 20, saturation: 22, warmth: 14, tint: -12, vignette: 32 } },
  { name: 'Editorial Matte', params: { exposure: 4, contrast: -10, saturation: -14, fade: 22, vignette: 18 } },
  { name: 'Leica B&W', params: { contrast: 28, saturation: -100, vignette: 38 } },
  { name: 'Volt Darkroom', params: { exposure: -4, contrast: 24, saturation: 10, warmth: -14, vignette: 42 } }
];

export const ProColorEditorModal: React.FC<{
  photo: VaultPhoto;
  onClose: () => void;
  onPublishGraded: (photo: VaultPhoto, gradedBase64: string) => Promise<void>;
}> = ({ photo, onClose, onPublishGraded }) => {
  const [params, setParams] = useState<GradeParams>(DEFAULT_GRADE);
  const [activeLut, setActiveLut] = useState('Original');
  const [showOriginal, setShowOriginal] = useState(false);
  const [imgEl, setImgEl] = useState<HTMLImageElement | null>(null);
  const [publishing, setPublishing] = useState(false);
  const canvasRef = useRef<HTMLCanvasElement>(null);

  useEffect(() => {
    let active = true;
    resolveImageSourceUrl(photo.thumbnailSource || getDisplayPreviewSource(photo)).then((url) => {
      if (!active || !url) return;
      const image = new Image();
      image.crossOrigin = 'anonymous';
      image.onload = () => {
        if (active) setImgEl(image);
      };
      image.src = url;
    });
    return () => {
      active = false;
    };
  }, [photo]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas || !imgEl) return;
    const maxEdge = 1280;
    const scale = Math.min(1, maxEdge / Math.max(imgEl.naturalWidth, imgEl.naturalHeight));
    const w = Math.max(1, Math.round(imgEl.naturalWidth * scale));
    const h = Math.max(1, Math.round(imgEl.naturalHeight * scale));
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    if (showOriginal) {
      ctx.filter = 'none';
      ctx.drawImage(imgEl, 0, 0, w, h);
      return;
    }

    const brightness = 100 + params.exposure;
    const contrast = 100 + params.contrast;
    const saturate = 100 + params.saturation;
    const sepia = Math.max(0, params.sepia + (params.warmth > 0 ? params.warmth * 0.65 : 0));
    const hueRotate = params.tint + (params.warmth < 0 ? params.warmth * 0.5 : 0);

    ctx.filter = `brightness(${brightness}%) contrast(${contrast}%) saturate(${saturate}%) sepia(${sepia}%) hue-rotate(${hueRotate}deg)`;
    ctx.drawImage(imgEl, 0, 0, w, h);
    ctx.filter = 'none';

    if (params.fade > 0) {
      ctx.fillStyle = `rgba(24, 24, 30, ${params.fade / 140})`;
      ctx.fillRect(0, 0, w, h);
    }

    if (params.vignette > 0) {
      const grad = ctx.createRadialGradient(w / 2, h / 2, Math.min(w, h) * 0.25, w / 2, h / 2, Math.max(w, h) * 0.72);
      grad.addColorStop(0, 'rgba(0,0,0,0)');
      grad.addColorStop(1, `rgba(0,0,0,${(params.vignette / 100) * 0.8})`);
      ctx.fillStyle = grad;
      ctx.fillRect(0, 0, w, h);
    }
  }, [imgEl, params, showOriginal]);

  const handlePublish = async () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    setPublishing(true);
    try {
      const dataUrl = canvas.toDataURL('image/jpeg', 0.88);
      await onPublishGraded(photo, dataUrl);
      onClose();
    } finally {
      setPublishing(false);
    }
  };

  const handleLocalExport = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    canvas.toBlob(
      (blob) => {
        if (blob) saveBlobToDevice(blob, `${photo.title}_Graded.jpg`);
      },
      'image/jpeg',
      0.95
    );
  };

  const sliders: { key: keyof GradeParams; label: string; min: number; max: number }[] = [
    { key: 'exposure', label: 'Exposure', min: -50, max: 50 },
    { key: 'contrast', label: 'Contrast', min: -50, max: 50 },
    { key: 'saturation', label: 'Saturation', min: -100, max: 100 },
    { key: 'warmth', label: 'Temperature', min: -50, max: 50 },
    { key: 'tint', label: 'Tint / Hue', min: -40, max: 40 },
    { key: 'fade', label: 'Matte Fade', min: 0, max: 40 },
    { key: 'vignette', label: 'Vignette', min: 0, max: 100 }
  ];

  return (
    <div className="fixed inset-0 z-[60] flex flex-col bg-obsidian text-white safe-top safe-bottom">
      <div className="flex items-center justify-between border-b border-hairline bg-carbon px-4 py-3">
        <div>
          <div className="font-mono text-[10px] uppercase tracking-widest text-volt font-bold">
            PRO COLOR GRADING STUDIO
          </div>
          <div className="font-display text-sm sm:text-base font-bold truncate">{photo.title}</div>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onPointerDown={() => setShowOriginal(true)}
            onPointerUp={() => setShowOriginal(false)}
            onPointerLeave={() => setShowOriginal(false)}
            className="inline-flex items-center gap-1.5 rounded-full border border-hairline bg-graphite px-3 py-2 text-xs font-semibold hover:border-volt"
          >
            <Columns2 className="h-3.5 w-3.5 text-volt" /> Hold Original
          </button>
          <button
            type="button"
            onClick={() => {
              setParams(DEFAULT_GRADE);
              setActiveLut('Original');
            }}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-graphite hover:bg-white/10"
            aria-label="Reset adjustments"
          >
            <RotateCcw className="h-4 w-4" />
          </button>
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-graphite hover:bg-white/10"
            aria-label="Close Pro Editor"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
      </div>

      <div className="flex-1 grid lg:grid-cols-[1.4fr_1fr] overflow-hidden">
        {/* Live Canvas Viewport */}
        <div className="flex items-center justify-center bg-black p-4 overflow-hidden">
          {imgEl ? (
            <canvas ref={canvasRef} className="max-h-full max-w-full rounded-2xl shadow-2xl object-contain" />
          ) : (
            <div className="font-mono text-xs text-volt animate-pulse">LOADING MASTER CANVAS...</div>
          )}
        </div>

        {/* Grading Panel */}
        <div className="flex flex-col border-t lg:border-t-0 lg:border-l border-hairline bg-carbon overflow-y-auto p-5 space-y-5">
          <div>
            <div className="font-mono text-[10px] uppercase tracking-wider text-zinc-400 mb-2">
              Pro Cinema LUT Presets
            </div>
            <div className="flex flex-wrap gap-2">
              {PRO_LUTS.map((lut) => (
                <button
                  key={lut.name}
                  type="button"
                  onClick={() => {
                    setActiveLut(lut.name);
                    setParams({ ...DEFAULT_GRADE, ...lut.params });
                  }}
                  className={`rounded-full px-3 py-1.5 text-xs font-bold transition-colors ${
                    activeLut === lut.name
                      ? 'bg-volt text-obsidian'
                      : 'border border-hairline bg-graphite text-zinc-300 hover:border-volt/50'
                  }`}
                >
                  {lut.name}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-3.5">
            {sliders.map((s) => (
              <div key={s.key}>
                <div className="flex justify-between text-xs mb-1">
                  <span className="text-zinc-300 font-medium">{s.label}</span>
                  <span className="font-mono text-volt">{params[s.key]}</span>
                </div>
                <input
                  type="range"
                  min={s.min}
                  max={s.max}
                  value={params[s.key]}
                  onChange={(e) => {
                    setActiveLut('Custom');
                    setParams((prev) => ({ ...prev, [s.key]: Number(e.target.value) }));
                  }}
                  className="w-full accent-volt"
                />
              </div>
            ))}
          </div>

          <div className="pt-2 mt-auto flex flex-col gap-2.5">
            <MagneticButton variant="volt" disabled={!imgEl || publishing} onClick={handlePublish} className="w-full py-3.5">
              <UploadCloud className="h-4 w-4" />
              {publishing ? 'Publishing Graded Frame...' : 'Publish to Client Vault (Before/After)'}
            </MagneticButton>
            <MagneticButton variant="carbon" shimmer={false} disabled={!imgEl} onClick={handleLocalExport} className="w-full py-2.5">
              <Download className="h-4 w-4" /> Save Graded Master Locally
            </MagneticButton>
          </div>
        </div>
      </div>
    </div>
  );
};
