import { create } from 'zustand';

export type AppThemeMode = 'light' | 'dark' | 'ocean';

const STORAGE_KEY = 'hms_theme_mode';

function getInitialTheme(): AppThemeMode {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    if (saved === 'light' || saved === 'dark' || saved === 'ocean') {
      return saved;
    }
  } catch {
    // Ignore storage access errors in SSR/test environments
  }
  return 'light';
}

interface ThemeState {
  mode: AppThemeMode;
  setMode: (mode: AppThemeMode) => void;
}

export const useThemeStore = create<ThemeState>((set) => {
  const initial = getInitialTheme();
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-theme', initial);
  }
  return {
    mode: initial,
    setMode: (mode) => {
      try {
        localStorage.setItem(STORAGE_KEY, mode);
      } catch {
        // Ignore storage errors
      }
      if (typeof document !== 'undefined') {
        document.documentElement.setAttribute('data-theme', mode);
      }
      set({ mode });
    },
  };
});
