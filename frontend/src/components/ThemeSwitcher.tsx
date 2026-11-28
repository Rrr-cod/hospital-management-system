import { Select } from 'antd';
import { BgColorsOutlined } from '@ant-design/icons';
import { useThemeStore, type AppThemeMode } from '../store/themeStore';

interface ThemeSwitcherProps {
  size?: 'small' | 'middle' | 'large';
}

export function ThemeSwitcher({ size = 'middle' }: ThemeSwitcherProps) {
  const { mode, setMode } = useThemeStore();

  return (
    <Select<AppThemeMode>
      aria-label="Theme"
      size={size}
      value={mode}
      onChange={setMode}
      style={{ minWidth: 175 }}
      suffixIcon={<BgColorsOutlined />}
      options={[
        { value: 'light', label: '☀️ Clinical Light' },
        { value: 'dark', label: '🌙 Dark Slate' },
        { value: 'ocean', label: '🌊 Midnight Ocean' },
      ]}
    />
  );
}
