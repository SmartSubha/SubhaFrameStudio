import React, { useState } from 'react';
import { motion } from 'framer-motion';
import { CheckCircle2, Globe, Lock, MapPin, ShieldCheck, Sparkles } from 'lucide-react';
import { MagneticButton, StudioBrandMark } from './StudioPrimitives';
import { STUDIO_CONSTANTS } from '../types';

export const LoginGateScreen: React.FC<{
  isSigningIn: boolean;
  authError: string | null;
  onSignInWithGoogle: () => void;
}> = ({ isSigningIn, authError, onSignInWithGoogle }) => {
  const currentHost = typeof window !== 'undefined' ? window.location.hostname : '';

  return (
    <div className="relative min-h-[100dvh] w-full overflow-hidden bg-obsidian text-[#F5F5F7] flex flex-col items-center justify-center px-5 py-10 safe-top safe-bottom">
      {/* Subtle naux.party ambient radial glow */}
      <div className="pointer-events-none absolute -top-32 left-1/2 -translate-x-1/2 h-[420px] w-[420px] rounded-full bg-volt/10 blur-[130px]" />
      <div className="pointer-events-none absolute bottom-0 right-0 h-[300px] w-[300px] rounded-full bg-emerald-500/5 blur-[120px]" />

      <motion.div
        initial={{ opacity: 0, y: 20, scale: 0.98 }}
        animate={{ opacity: 1, y: 0, scale: 1 }}
        transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
        className="relative z-10 w-full max-w-md rounded-[28px] border border-hairline bg-carbon/90 backdrop-blur-xl p-8 sm:p-10 shadow-[0_24px_80px_rgba(0,0,0,0.65)]"
      >
        <div className="flex justify-center mb-5">
          <span className="inline-flex items-center gap-2 rounded-full border border-hairline bg-graphite px-3.5 py-1.5 font-mono text-[10px] tracking-[0.2em] uppercase text-volt">
            <span className="h-1.5 w-1.5 rounded-full bg-volt animate-pulse" />
            High Quality Photo Delivery
          </span>
        </div>

        <StudioBrandMark centered />

        <p className="mt-5 text-center text-sm text-zinc-400 leading-relaxed">
          Sign in with your Google account to access your private lossless photos, 4K videos, and album mood board.
        </p>

        <div className="mt-7">
          <MagneticButton
            variant="volt"
            disabled={isSigningIn}
            onClick={onSignInWithGoogle}
            className="w-full py-3.5 text-base"
          >
            <svg className="h-5 w-5" viewBox="0 0 24 24" aria-hidden="true">
              <path
                fill="currentColor"
                d="M21.35 11.1h-9.18v2.92h5.27c-.23 1.46-1.69 4.29-5.27 4.29-3.17 0-5.76-2.62-5.76-5.85s2.59-5.85 5.76-5.85c1.81 0 3.02.77 3.71 1.43l2.53-2.44C16.79 4.08 14.69 3.1 12.17 3.1 7.21 3.1 3.2 7.11 3.2 12.06s4.01 8.96 8.97 8.96c5.18 0 8.61-3.64 8.61-8.77 0-.59-.06-1.04-.14-1.15z"
              />
            </svg>
            {isSigningIn ? 'Authenticating...' : 'Sign in with Google'}
          </MagneticButton>
        </div>

        {authError && (
          <div className="mt-4 rounded-2xl border border-studioRed/40 bg-studioRed/10 p-3.5 text-xs text-red-200 leading-relaxed">
            <div className="font-semibold text-studioRed mb-1">Sign-in notice</div>
            <div>{authError}</div>
            {authError.toLowerCase().includes('unauthorized-domain') && currentHost && (
              <div className="mt-2 font-mono text-[11px] text-volt">
                Add &quot;{currentHost}&quot; in Firebase Console → Authentication → Settings → Authorized domains.
              </div>
            )}
          </div>
        )}

        <div className="mt-7 grid grid-cols-3 gap-2 border-t border-hairline pt-5 text-center">
          <div className="rounded-xl bg-graphite/70 p-2.5">
            <ShieldCheck className="mx-auto h-4 w-4 text-volt mb-1" />
            <div className="font-mono text-[9px] uppercase text-zinc-400">Encrypted</div>
          </div>
          <div className="rounded-xl bg-graphite/70 p-2.5">
            <Sparkles className="mx-auto h-4 w-4 text-volt mb-1" />
            <div className="font-mono text-[9px] uppercase text-zinc-400">100% Lossless</div>
          </div>
          <div className="rounded-xl bg-graphite/70 p-2.5">
            <Lock className="mx-auto h-4 w-4 text-volt mb-1" />
            <div className="font-mono text-[9px] uppercase text-zinc-400">Private Vault</div>
          </div>
        </div>

        <div className="mt-5 flex items-center justify-center gap-2 text-[11px] text-zinc-500">
          <Globe className="h-3.5 w-3.5 text-volt/70" />
          <a
            href={STUDIO_CONSTANTS.PORTFOLIO_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="hover:text-volt transition-colors"
          >
            Meet {STUDIO_CONSTANTS.BRAND_TRADEMARK} • smartsubha.ai.studio
          </a>
        </div>
      </motion.div>
    </div>
  );
};

export const ClientOnboardingScreen: React.FC<{
  initialName: string;
  email: string;
  onComplete: (name: string, phone: string, lat: number, lng: number, locationLabel: string) => Promise<void>;
  onSignOut: () => void;
}> = ({ initialName, email, onComplete, onSignOut }) => {
  const [name, setName] = useState(initialName || '');
  const [phone, setPhone] = useState('');
  const [lat, setLat] = useState(22.5726);
  const [lng, setLng] = useState(88.3639);
  const [locationLabel, setLocationLabel] = useState('Web Vault Verified');
  const [gpsCaptured, setGpsCaptured] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [err, setErr] = useState<string | null>(null);

  const captureLocation = () => {
    if (!navigator.geolocation) {
      setLocationLabel('Browser Location Unavailable');
      setGpsCaptured(true);
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLat(pos.coords.latitude);
        setLng(pos.coords.longitude);
        setLocationLabel(`${pos.coords.latitude.toFixed(4)}, ${pos.coords.longitude.toFixed(4)} • Live GPS`);
        setGpsCaptured(true);
      },
      () => {
        setLocationLabel('Standard Web Verification');
        setGpsCaptured(true);
      },
      { timeout: 6000 }
    );
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (name.trim().length < 2) {
      setErr('Please enter your full name.');
      return;
    }
    setSubmitting(true);
    setErr(null);
    try {
      await onComplete(name.trim(), phone.trim(), lat, lng, locationLabel);
    } catch (error) {
      setErr(error instanceof Error ? error.message : 'Unable to save profile.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-[100dvh] w-full bg-obsidian text-[#F5F5F7] flex items-center justify-center px-5 py-10 safe-top safe-bottom">
      <div className="w-full max-w-md rounded-[28px] border border-hairline bg-carbon p-7 sm:p-9 shadow-2xl">
        <StudioBrandMark compact />
        <h1 className="mt-5 font-display text-2xl font-bold text-white">Complete Client Profile</h1>
        <p className="mt-1 text-sm text-zinc-400">
          Signed in as <span className="text-volt">{email}</span>
        </p>

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <div>
            <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-400 mb-1.5">
              Full Name
            </label>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Rahul & Priya"
              className="w-full rounded-2xl border border-hairline bg-graphite px-4 py-3 text-sm text-white outline-none focus:border-volt"
            />
          </div>

          <div>
            <label className="block font-mono text-[11px] uppercase tracking-wider text-zinc-400 mb-1.5">
              WhatsApp / Phone Number
            </label>
            <input
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="+91 98XXXXXXXX"
              className="w-full rounded-2xl border border-hairline bg-graphite px-4 py-3 text-sm text-white outline-none focus:border-volt"
            />
          </div>

          <button
            type="button"
            onClick={captureLocation}
            className="w-full flex items-center justify-between rounded-2xl border border-hairline bg-graphite px-4 py-3 text-left text-xs hover:border-volt/60 transition-colors"
          >
            <span className="flex items-center gap-2.5 text-zinc-200">
              <MapPin className="h-4 w-4 text-volt" />
              <span>{gpsCaptured ? locationLabel : 'Verify Live Location (Optional)'}</span>
            </span>
            {gpsCaptured && <CheckCircle2 className="h-4 w-4 text-studioGreen" />}
          </button>

          {err && <div className="text-xs text-studioRed">{err}</div>}

          <MagneticButton type="submit" variant="volt" disabled={submitting} className="w-full py-3.5">
            {submitting ? 'Entering Vault...' : 'Enter Private Vault →'}
          </MagneticButton>

          <button
            type="button"
            onClick={onSignOut}
            className="w-full py-2 text-xs text-zinc-500 hover:text-zinc-300 transition-colors"
          >
            Switch Google Account
          </button>
        </form>
      </div>
    </div>
  );
};
