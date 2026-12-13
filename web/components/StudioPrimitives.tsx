import React, { useEffect, useRef, useState } from 'react';
import { motion, useMotionValue, useSpring } from 'framer-motion';
import { ShieldAlert, Sparkles } from 'lucide-react';
import { resolveImageSourceUrl } from '../services/studioService';
import { STUDIO_CONSTANTS, type StudioConfig } from '../types';

interface MagneticButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'volt' | 'carbon' | 'danger' | 'ghost';
  shimmer?: boolean;
  children: React.ReactNode;
}

export const MagneticButton: React.FC<MagneticButtonProps> = ({
  variant = 'volt',
  shimmer = true,
  className = '',
  children,
  disabled,
  onClick,
  type = 'button',
  ...rest
}) => {
  const ref = useRef<HTMLButtonElement>(null);
  const x = useMotionValue(0);
  const y = useMotionValue(0);
  const springX = useSpring(x, { stiffness: 320, damping: 22 });
  const springY = useSpring(y, { stiffness: 320, damping: 22 });

  const handleMouseMove = (e: React.MouseEvent<HTMLButtonElement>) => {
    if (disabled || !ref.current) return;
    const rect = ref.current.getBoundingClientRect();
    const dx = e.clientX - (rect.left + rect.width / 2);
    const dy = e.clientY - (rect.top + rect.height / 2);
    x.set(dx * 0.14);
    y.set(dy * 0.14);
  };

  const handleMouseLeave = () => {
    x.set(0);
    y.set(0);
  };

  const variantClasses = {
    volt: 'bg-volt text-obsidian font-bold hover:brightness-105 shadow-[0_6px_28px_rgba(212,255,42,0.22)]',
    carbon:
      'bg-carbon dark:bg-carbon bg-white text-zinc-900 dark:text-[#F5F5F7] border border-swissBorder dark:border-hairline hover:border-volt/60 font-semibold',
    danger: 'bg-studioRed/15 text-studioRed border border-studioRed/40 hover:bg-studioRed/25 font-semibold',
    ghost: 'bg-transparent text-zinc-600 dark:text-zinc-300 hover:bg-zinc-200/60 dark:hover:bg-white/10 font-medium'
  }[variant];

  return (
    <motion.button
      ref={ref}
      type={type}
      disabled={disabled}
      onClick={onClick}
      onMouseMove={handleMouseMove}
      onMouseLeave={handleMouseLeave}
      style={{ x: springX, y: springY }}
      whileTap={disabled ? undefined : { scale: 0.95 }}
      className={`relative overflow-hidden inline-flex items-center justify-center gap-2 rounded-full px-5 py-2.5 text-sm transition-colors disabled:opacity-45 disabled:cursor-not-allowed select-none ${variantClasses} ${className}`}
      {...(rest as Record<string, unknown>)}
    >
      {shimmer && variant === 'volt' && !disabled && (
        <span className="pointer-events-none absolute inset-0 -translate-x-full animate-[shimmer_3.2s_infinite] bg-gradient-to-r from-transparent via-white/35 to-transparent" />
      )}
      {children}
    </motion.button>
  );
};

export const StudioBrandMark: React.FC<{ compact?: boolean; centered?: boolean }> = ({
  compact = false,
  centered = false
}) => {
  if (centered) {
    return (
      <div className="flex flex-col items-center text-center gap-3 select-none">
        <div className="relative h-24 w-24 rounded-full p-1 ring-2 ring-volt/80 shadow-[0_0_45px_rgba(212,255,42,0.24)] bg-obsidian">
          <img
            src="/subhaframe-logo-circle.png"
            alt="SubhaFrame Studio"
            className="h-full w-full rounded-full object-cover protected-media"
            draggable={false}
          />
        </div>
        <div>
          <div className="font-display text-2xl sm:text-3xl font-bold tracking-tight text-zinc-900 dark:text-[#F5F5F7]">
            SUBHA<span className="text-volt">FRAME</span> STUDIO
          </div>
          <div className="mt-1 font-mono text-[11px] tracking-[0.26em] uppercase text-volt font-semibold">
            {STUDIO_CONSTANTS.BRAND_TRADEMARK}
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex items-center gap-2.5 select-none">
      <div className="h-9 w-9 shrink-0 rounded-full p-[2px] ring-1 ring-volt/75 bg-obsidian overflow-hidden">
        <img
          src="/subhaframe-logo-circle.png"
          alt="SubhaFrame"
          className="h-full w-full rounded-full object-cover protected-media"
          draggable={false}
        />
      </div>
      <div className="leading-tight">
        <div className="font-display text-sm sm:text-base font-bold tracking-tight text-zinc-900 dark:text-[#F5F5F7]">
          SubhaFrame{!compact && <span className="text-volt"> Studio</span>}
        </div>
        <div className="font-mono text-[9px] tracking-[0.2em] uppercase text-zinc-500 dark:text-zinc-400">
          {STUDIO_CONSTANTS.BRAND_TRADEMARK}
        </div>
      </div>
    </div>
  );
};

export const WatermarkOverlay: React.FC<{
  config: StudioConfig;
  proofingOverride?: boolean;
}> = ({ config, proofingOverride }) => {
  const isProofing = proofingOverride !== undefined ? proofingOverride : config.proofingMode;
  const opacity = Math.max(0.08, Math.min(0.85, config.watermarkOpacity || 0.55));

  if (isProofing) {
    return (
      <div
        className="pointer-events-none absolute inset-0 overflow-hidden select-none flex items-center justify-center"
        style={{ opacity: opacity * 0.6 }}
      >
        <div className="flex flex-col items-center gap-1 -rotate-18 border border-white/25 bg-black/25 backdrop-blur-[1px] px-4 py-2 rounded-lg">
          <span className="font-display text-xs sm:text-sm font-bold tracking-[0.22em] text-white uppercase">
            {config.studioName || 'SUBHAFRAME STUDIO'}
          </span>
          <span className="font-mono text-[9px] tracking-[0.28em] text-volt uppercase">
            {STUDIO_CONSTANTS.BRAND_TRADEMARK}
          </span>
        </div>
      </div>
    );
  }

  return (
    <div
      className="pointer-events-none absolute select-none"
      style={{
        left: `${Math.max(10, Math.min(90, (config.watermarkX ?? 0.5) * 100))}%`,
        top: `${Math.max(10, Math.min(90, (config.watermarkY ?? 0.5) * 100))}%`,
        transform: `translate(-50%, -50%) scale(${Math.max(0.45, Math.min(1.5, (config.watermarkScale ?? 0.34) * 2.2))})`,
        opacity
      }}
    >
      <span className="font-mono text-[10px] tracking-[0.2em] uppercase text-white/90 drop-shadow-[0_1px_4px_rgba(0,0,0,0.9)]">
        {config.studioName || 'SubhaFrame'}
      </span>
    </div>
  );
};

export const StudioAsyncImage: React.FC<{
  source: string;
  alt: string;
  className?: string;
  fit?: 'cover' | 'contain';
}> = ({ source, alt, className = '', fit = 'cover' }) => {
  const [resolvedUrl, setResolvedUrl] = useState<string | null>(() =>
    source.startsWith('http') || source.startsWith('data:') ? source : null
  );
  const [loading, setLoading] = useState(!resolvedUrl && !!source);

  useEffect(() => {
    let active = true;
    if (!source) {
      setResolvedUrl(null);
      setLoading(false);
      return;
    }
    if (source.startsWith('http') || source.startsWith('data:')) {
      setResolvedUrl(source);
      setLoading(false);
      return;
    }
    setLoading(true);
    resolveImageSourceUrl(source).then((url) => {
      if (!active) return;
      setResolvedUrl(url);
      setLoading(false);
    });
    return () => {
      active = false;
    };
  }, [source]);

  if (loading) {
    return (
      <div className={`animate-pulse bg-zinc-200 dark:bg-graphite flex items-center justify-center ${className}`}>
        <Sparkles className="h-5 w-5 text-volt/50" />
      </div>
    );
  }

  if (!resolvedUrl) {
    return (
      <div className={`bg-zinc-200 dark:bg-graphite flex items-center justify-center text-xs text-zinc-500 ${className}`}>
        Media Syncing
      </div>
    );
  }

  return (
    <img
      src={resolvedUrl}
      alt={alt}
      loading="lazy"
      draggable={false}
      onContextMenu={(e) => e.preventDefault()}
      onDragStart={(e) => e.preventDefault()}
      className={`protected-media ${fit === 'contain' ? 'object-contain' : 'object-cover'} ${className}`}
    />
  );
};

export const BeforeAfterSlider: React.FC<{
  beforeSource: string;
  afterSource: string;
  config: StudioConfig;
}> = ({ beforeSource, afterSource, config }) => {
  const [splitPct, setSplitPct] = useState(50);
  const containerRef = useRef<HTMLDivElement>(null);

  const updateSplit = (clientX: number) => {
    if (!containerRef.current) return;
    const rect = containerRef.current.getBoundingClientRect();
    const pct = ((clientX - rect.left) / rect.width) * 100;
    setSplitPct(Math.max(4, Math.min(96, pct)));
  };

  return (
    <div
      ref={containerRef}
      onPointerDown={(e) => {
        e.currentTarget.setPointerCapture(e.pointerId);
        updateSplit(e.clientX);
      }}
      onPointerMove={(e) => {
        if (e.buttons > 0) updateSplit(e.clientX);
      }}
      className="relative h-full w-full overflow-hidden rounded-2xl bg-black select-none cursor-ew-resize touch-none"
    >
      <StudioAsyncImage source={afterSource} alt="After edit" fit="contain" className="h-full w-full" />
      <div
        className="absolute inset-0 overflow-hidden"
        style={{ clipPath: `inset(0 ${100 - splitPct}% 0 0)` }}
      >
        <StudioAsyncImage source={beforeSource} alt="Before edit" fit="contain" className="h-full w-full" />
      </div>
      <WatermarkOverlay config={config} proofingOverride={false} />

      <div
        className="pointer-events-none absolute top-0 bottom-0 w-0.5 bg-volt shadow-[0_0_16px_#D4FF2A]"
        style={{ left: `${splitPct}%` }}
      >
        <div className="absolute top-1/2 -translate-x-1/2 -translate-y-1/2 h-9 w-9 rounded-full bg-volt text-obsidian font-mono text-xs font-bold flex items-center justify-center shadow-lg">
          ⇄
        </div>
      </div>

      <span className="pointer-events-none absolute top-3 left-3 rounded-full bg-black/75 px-3 py-1 font-mono text-[10px] font-semibold text-white">
        BEFORE
      </span>
      <span className="pointer-events-none absolute top-3 right-3 rounded-full bg-volt px-3 py-1 font-mono text-[10px] font-bold text-obsidian">
        AFTER (GRADED)
      </span>
    </div>
  );
};

export const ContentProtectionShield: React.FC<{ active: boolean; onDismiss: () => void }> = ({
  active,
  onDismiss
}) => {
  if (!active) return null;
  return (
    <div
      onClick={onDismiss}
      className="fixed inset-0 z-[100] flex flex-col items-center justify-center bg-obsidian/92 backdrop-blur-2xl p-6 text-center cursor-pointer"
    >
      <div className="rounded-3xl border border-hairline bg-carbon/90 p-8 max-w-sm shadow-2xl">
        <div className="mx-auto mb-4 flex h-14 w-14 items-center justify-center rounded-full bg-volt/15 text-volt">
          <ShieldAlert className="h-7 w-7" />
        </div>
        <h3 className="font-display text-xl font-bold text-white">Protected Content</h3>
        <p className="mt-2 text-sm text-zinc-400">
          SubhaFrame Studio galleries are protected against screen capture and unauthorized copying.
        </p>
        <p className="mt-4 font-mono text-[11px] uppercase tracking-widest text-volt">
          Click anywhere to resume viewing
        </p>
      </div>
    </div>
  );
};
