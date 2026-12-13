import React from 'react';
import {
  Bell,
  ExternalLink,
  Globe,
  LogOut,
  MessageCircle,
  Moon,
  RefreshCw,
  Shield,
  Sun,
  User,
  X
} from 'lucide-react';
import {
  STUDIO_CONSTANTS,
  type AdminExperienceMode,
  type StudioConfig,
  type StudioNotification,
  type UserProfile
} from '../types';
import { MagneticButton, StudioBrandMark } from './StudioPrimitives';

export const PortfolioModal: React.FC<{ open: boolean; onClose: () => void }> = ({ open, onClose }) => {
  const [reloadKey, setReloadKey] = React.useState(0);
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex flex-col bg-obsidian text-white safe-top safe-bottom">
      <div className="flex items-center justify-between border-b border-hairline bg-carbon px-4 py-3">
        <div className="flex items-center gap-3 min-w-0">
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-graphite hover:bg-white/10"
            aria-label="Close Portfolio"
          >
            <X className="h-4 w-4" />
          </button>
          <div className="min-w-0">
            <div className="font-display text-sm font-bold truncate">Meet SMART SUBHA</div>
            <div className="font-mono text-[10px] text-volt truncate">
              smartsubha.ai.studio • {STUDIO_CONSTANTS.BRAND_TRADEMARK}
            </div>
          </div>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setReloadKey((k) => k + 1)}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-graphite hover:bg-white/10"
            aria-label="Reload Portfolio"
          >
            <RefreshCw className="h-4 w-4" />
          </button>
          <a
            href={STUDIO_CONSTANTS.PORTFOLIO_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 rounded-full bg-volt px-3.5 py-2 text-xs font-bold text-obsidian"
          >
            Open Tab <ExternalLink className="h-3.5 w-3.5" />
          </a>
        </div>
      </div>
      <div className="relative flex-1 bg-black">
        <iframe
          key={reloadKey}
          src={STUDIO_CONSTANTS.PORTFOLIO_URL}
          title="Meet SMART SUBHA Portfolio"
          className="h-full w-full border-0"
          allow="fullscreen"
        />
      </div>
    </div>
  );
};

export const NotificationsDrawer: React.FC<{
  open: boolean;
  notifications: StudioNotification[];
  onClose: () => void;
}> = ({ open, notifications, onClose }) => {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex justify-end bg-black/65 backdrop-blur-sm" onClick={onClose}>
      <div
        onClick={(e) => e.stopPropagation()}
        className="flex h-full w-full max-w-md flex-col border-l border-swissBorder dark:border-hairline bg-white dark:bg-carbon text-zinc-900 dark:text-[#F5F5F7] safe-top safe-bottom"
      >
        <div className="flex items-center justify-between border-b border-swissBorder dark:border-hairline px-5 py-4">
          <div className="flex items-center gap-2.5">
            <Bell className="h-5 w-5 text-volt" />
            <div>
              <h2 className="font-display text-base font-bold">Studio Alerts</h2>
              <p className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                Real-Time Broadcasts & Direct Messages
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-zinc-100 dark:bg-graphite"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-4 space-y-3">
          {notifications.length === 0 ? (
            <div className="rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite/60 p-8 text-center">
              <Bell className="mx-auto h-8 w-8 text-zinc-400 mb-2" />
              <div className="font-display text-sm font-bold">No Alerts Yet</div>
              <p className="mt-1 text-xs text-zinc-500">
                Direct messages and studio announcements from {STUDIO_CONSTANTS.BRAND_TRADEMARK} appear here live.
              </p>
            </div>
          ) : (
            notifications.map((n) => (
              <div
                key={n.id}
                className={`rounded-2xl border p-4 ${
                  n.priority === 'URGENT'
                    ? 'border-volt/60 bg-volt/10'
                    : 'border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite/70'
                }`}
              >
                <div className="flex items-center justify-between gap-2 mb-1.5">
                  <span className="font-mono text-[10px] uppercase tracking-wider text-volt font-bold">
                    {n.priority === 'URGENT' ? '● URGENT STUDIO ALERT' : n.broadcastAll ? 'STUDIO BROADCAST' : 'DIRECT MESSAGE'}
                  </span>
                  <span className="font-mono text-[10px] text-zinc-500">{n.senderName}</span>
                </div>
                <div className="font-display text-sm font-bold">{n.title}</div>
                <p className="mt-1 text-xs text-zinc-600 dark:text-zinc-300 leading-relaxed whitespace-pre-line">
                  {n.message}
                </p>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};

export const ProfileDrawer: React.FC<{
  open: boolean;
  userProfile: UserProfile | null;
  studioConfig: StudioConfig;
  isSuperAdmin: boolean;
  adminMode: AdminExperienceMode;
  isDarkTheme: boolean;
  onClose: () => void;
  onSwitchAdminMode: (mode: AdminExperienceMode) => void;
  onToggleTheme: () => void;
  onOpenPortfolio: () => void;
  onSignOut: () => void;
}> = ({
  open,
  userProfile,
  studioConfig,
  isSuperAdmin,
  adminMode,
  isDarkTheme,
  onClose,
  onSwitchAdminMode,
  onToggleTheme,
  onOpenPortfolio,
  onSignOut
}) => {
  if (!open) return null;

  const whatsappUrl = studioConfig.whatsappUrl || STUDIO_CONSTANTS.DEFAULT_WHATSAPP_URL;

  return (
    <div className="fixed inset-0 z-50 flex justify-end bg-black/65 backdrop-blur-sm" onClick={onClose}>
      <div
        onClick={(e) => e.stopPropagation()}
        className="flex h-full w-full max-w-sm flex-col border-l border-swissBorder dark:border-hairline bg-white dark:bg-carbon text-zinc-900 dark:text-[#F5F5F7] safe-top safe-bottom"
      >
        <div className="flex items-center justify-between border-b border-swissBorder dark:border-hairline px-5 py-4">
          <StudioBrandMark compact />
          <button
            type="button"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full bg-zinc-100 dark:bg-graphite"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-5 space-y-5">
          {/* User Identity Card */}
          <div className="flex items-center gap-3.5 rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite p-4">
            {userProfile?.avatarUrl ? (
              <img
                src={userProfile.avatarUrl}
                alt={userProfile.displayName}
                className="h-12 w-12 rounded-full object-cover ring-2 ring-volt"
              />
            ) : (
              <div className="flex h-12 w-12 items-center justify-center rounded-full bg-volt/15 text-volt">
                <User className="h-6 w-6" />
              </div>
            )}
            <div className="min-w-0 flex-1">
              <div className="font-display text-base font-bold truncate">
                {userProfile?.displayName || 'Studio Member'}
              </div>
              <div className="text-xs text-zinc-500 truncate">{userProfile?.email}</div>
              {isSuperAdmin && (
                <span className="mt-1 inline-flex items-center gap-1 rounded-full bg-volt/15 px-2 py-0.5 font-mono text-[9px] font-bold uppercase text-volt">
                  <Shield className="h-2.5 w-2.5" /> Super Admin
                </span>
              )}
            </div>
          </div>

          {/* Dual Admin Mode Switcher */}
          {isSuperAdmin && (
            <div className="rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite p-3.5 space-y-2.5">
              <div className="font-mono text-[10px] uppercase tracking-wider text-zinc-500">
                Experience Mode
              </div>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => {
                    onSwitchAdminMode('ADMIN_COMMAND');
                    onClose();
                  }}
                  className={`rounded-xl py-2.5 text-xs font-bold transition-colors ${
                    adminMode === 'ADMIN_COMMAND'
                      ? 'bg-volt text-obsidian'
                      : 'bg-zinc-200/70 dark:bg-carbon text-zinc-600 dark:text-zinc-300'
                  }`}
                >
                  Admin Studio
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onSwitchAdminMode('NORMAL_USER_VIEW');
                    onClose();
                  }}
                  className={`rounded-xl py-2.5 text-xs font-bold transition-colors ${
                    adminMode === 'NORMAL_USER_VIEW'
                      ? 'bg-volt text-obsidian'
                      : 'bg-zinc-200/70 dark:bg-carbon text-zinc-600 dark:text-zinc-300'
                  }`}
                >
                  Client View
                </button>
              </div>
            </div>
          )}

          {/* Quick Actions */}
          <div className="space-y-2">
            <button
              type="button"
              onClick={onToggleTheme}
              className="w-full flex items-center justify-between rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-3.5 text-sm font-medium hover:border-volt/60 transition-colors"
            >
              <span className="flex items-center gap-3">
                {isDarkTheme ? <Sun className="h-4 w-4 text-volt" /> : <Moon className="h-4 w-4 text-zinc-700" />}
                {isDarkTheme ? 'Switch to Swiss Light' : 'Switch to Obsidian Dark'}
              </span>
              <span className="font-mono text-[10px] uppercase text-zinc-500">
                {isDarkTheme ? 'DARK' : 'LIGHT'}
              </span>
            </button>

            <button
              type="button"
              onClick={() => {
                onClose();
                onOpenPortfolio();
              }}
              className="w-full flex items-center justify-between rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-3.5 text-sm font-medium hover:border-volt/60 transition-colors"
            >
              <span className="flex items-center gap-3">
                <Globe className="h-4 w-4 text-volt" />
                Meet SMART SUBHA Portfolio
              </span>
              <ExternalLink className="h-3.5 w-3.5 text-zinc-400" />
            </button>

            <a
              href={whatsappUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="w-full flex items-center justify-between rounded-2xl border border-swissBorder dark:border-hairline bg-zinc-50 dark:bg-graphite px-4 py-3.5 text-sm font-medium hover:border-volt/60 transition-colors"
            >
              <span className="flex items-center gap-3">
                <MessageCircle className="h-4 w-4 text-studioGreen" />
                WhatsApp Studio ({STUDIO_CONSTANTS.DEFAULT_WHATSAPP_NUMBER})
              </span>
              <ExternalLink className="h-3.5 w-3.5 text-zinc-400" />
            </a>
          </div>
        </div>

        <div className="border-t border-swissBorder dark:border-hairline p-5">
          <MagneticButton variant="danger" onClick={onSignOut} className="w-full py-3">
            <LogOut className="h-4 w-4" /> Sign Out
          </MagneticButton>
        </div>
      </div>
    </div>
  );
};
