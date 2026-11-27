import { create } from 'zustand';
import type { UserProfile } from '../types/auth';

interface AuthState {
  accessToken: string | null;
  user: UserProfile | null;
  activeBranchPublicId: string | null;
  isHydrated: boolean;
  setSession: (accessToken: string, user: UserProfile) => void;
  setActiveBranch: (branchPublicId: string) => void;
  clearSession: () => void;
  markHydrated: () => void;
  hasPermission: (permission: string) => boolean;
}

export const useAuthStore = create<AuthState>((set, get) => ({
  accessToken: null,
  user: null,
  activeBranchPublicId: null,
  isHydrated: false,

  setSession: (accessToken, user) => {
    const currentBranch = get().activeBranchPublicId;
    const validCurrent = user.branches.some((b) => b.branchPublicId === currentBranch);
    const defaultBranch =
      user.branches.find((b) => b.defaultBranch)?.branchPublicId ??
      user.branches[0]?.branchPublicId ??
      null;

    set({
      accessToken,
      user,
      activeBranchPublicId: validCurrent ? currentBranch : defaultBranch,
      isHydrated: true,
    });
  },

  setActiveBranch: (branchPublicId) => set({ activeBranchPublicId: branchPublicId }),

  clearSession: () =>
    set({
      accessToken: null,
      user: null,
      activeBranchPublicId: null,
      isHydrated: true,
    }),

  markHydrated: () => set({ isHydrated: true }),

  hasPermission: (permission) => {
    const perms = get().user?.permissions ?? [];
    return perms.includes(permission);
  },
}));
