import { StrictMode, useMemo } from 'react';
import { createRoot } from 'react-dom/client';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { ConfigProvider, theme as antdTheme } from 'antd';
import './styles/theme.css';
import './i18n';
import App from './App';
import { useThemeStore } from './store/themeStore';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
    },
  },
});

function ThemedRoot() {
  const mode = useThemeStore((s) => s.mode);

  const themeConfig = useMemo(() => {
    if (mode === 'dark') {
      return {
        algorithm: antdTheme.darkAlgorithm,
        token: {
          colorPrimary: '#14b8a6',
          colorInfo: '#38bdf8',
          colorBgLayout: '#0b1120',
          colorBgContainer: '#111827',
          colorBgElevated: '#1e293b',
          borderRadius: 8,
          fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif",
        },
        components: {
          Table: { headerBg: '#1e293b' },
          Card: { borderRadiusLG: 12 },
        },
      };
    }

    if (mode === 'ocean') {
      return {
        algorithm: antdTheme.darkAlgorithm,
        token: {
          colorPrimary: '#38bdf8',
          colorInfo: '#2dd4bf',
          colorBgLayout: '#06141f',
          colorBgContainer: '#0c2233',
          colorBgElevated: '#122d42',
          borderRadius: 8,
          fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif",
        },
        components: {
          Table: { headerBg: '#122d42' },
          Card: { borderRadiusLG: 12 },
        },
      };
    }

    return {
      algorithm: antdTheme.defaultAlgorithm,
      token: {
        colorPrimary: '#0f766e',
        colorInfo: '#0284c7',
        colorBgLayout: '#f1f5f9',
        colorBgContainer: '#ffffff',
        borderRadius: 8,
        fontFamily: "'Inter', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif",
      },
      components: {
        Table: { headerBg: '#f8fafc', headerColor: '#334155' },
        Card: { borderRadiusLG: 12 },
      },
    };
  }, [mode]);

  return (
    <ConfigProvider theme={themeConfig}>
      <App />
    </ConfigProvider>
  );
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <ThemedRoot />
    </QueryClientProvider>
  </StrictMode>
);
