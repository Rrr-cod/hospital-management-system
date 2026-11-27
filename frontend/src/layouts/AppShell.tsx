import { useMemo } from 'react';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useQueryClient } from '@tanstack/react-query';
import {
  CalendarOutlined,
  DashboardOutlined,
  ExperimentOutlined,
  FileTextOutlined,
  LogoutOutlined,
  MedicineBoxOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  UserOutlined,
  AuditOutlined,
} from '@ant-design/icons';
import { Avatar, Button, Layout, Menu, Select, Space, Tag, Typography } from 'antd';
import { useTranslation } from 'react-i18next';
import { useAuthStore } from '../store/authStore';
import { authApi } from '../api/authApi';

const { Header, Sider, Content } = Layout;

export function AppShell() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const location = useLocation();
  const queryClient = useQueryClient();
  const { user, activeBranchPublicId, setActiveBranch, clearSession, hasPermission } = useAuthStore();

  const navItems = useMemo(() => {
    const items = [
      { key: '/', icon: <DashboardOutlined />, label: t('nav.dashboard'), perm: undefined },
      { key: '/patients', icon: <UserOutlined />, label: t('nav.patients'), perm: 'PATIENT_READ' },
      { key: '/appointments', icon: <CalendarOutlined />, label: t('nav.appointments'), perm: 'APPT_READ' },
      { key: '/clinical', icon: <FileTextOutlined />, label: t('nav.clinical'), perm: 'EMR_READ' },
      { key: '/pharmacy', icon: <MedicineBoxOutlined />, label: t('nav.pharmacy'), perm: 'PHARM_READ' },
      { key: '/lab', icon: <ExperimentOutlined />, label: t('nav.lab'), perm: 'LAB_READ' },
      { key: '/billing', icon: <SafetyCertificateOutlined />, label: t('nav.billing'), perm: 'BILLING_READ' },
      { key: '/admin/users', icon: <TeamOutlined />, label: t('nav.users'), perm: 'USER_READ' },
      { key: '/admin/audit-logs', icon: <AuditOutlined />, label: 'PHI Audit Logs', perm: 'AUDIT_READ' },
    ];
    return items
      .filter((item) => !item.perm || hasPermission(item.perm))
      .map(({ key, icon, label }) => ({ key, icon, label }));
  }, [hasPermission, t]);

  const handleLogout = async () => {
    try {
      await authApi.logout();
    } finally {
      queryClient.clear();
      clearSession();
      navigate('/login', { replace: true });
    }
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider breakpoint="lg" collapsedWidth="64" theme="dark" width={240}>
        <div style={{ display: 'flex', flexDirection: 'column', height: '100%' }}>
          <div style={{ padding: '16px', color: '#fff', fontWeight: 700, fontSize: 18 }}>
            {t('appTitle')}
            <div style={{ fontSize: 11, fontWeight: 400, opacity: 0.75 }}>{user?.orgName}</div>
          </div>
          <Menu
            theme="dark"
            mode="inline"
            style={{ flex: 1 }}
            selectedKeys={[location.pathname]}
            items={navItems}
            onClick={({ key }) => navigate(key)}
          />
          <div style={{ padding: 12, borderTop: '1px solid rgba(255,255,255,0.12)' }}>
            <Button
              block
              danger
              type="primary"
              ghost
              icon={<LogoutOutlined />}
              onClick={handleLogout}
            >
              {t('nav.logout')}
            </Button>
          </div>
        </div>
      </Sider>
      <Layout>
        <Header
          style={{
            background: '#fff',
            padding: '0 24px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            borderBottom: '1px solid #f0f0f0',
          }}
        >
          <Space>
            {user && user.branches.length > 0 && (
              <Select
                value={activeBranchPublicId ?? undefined}
                style={{ width: 220 }}
                onChange={(val) => setActiveBranch(val)}
                options={user.branches.map((b) => ({
                  value: b.branchPublicId,
                  label: `${b.branchCode} — ${b.branchName}`,
                }))}
              />
            )}
          </Space>

          <Space size="middle">
            <Select
              value={i18n.language}
              style={{ width: 110 }}
              onChange={(lng) => i18n.changeLanguage(lng)}
              options={[
                { value: 'en', label: 'English' },
                { value: 'hi', label: 'हिन्दी' },
                { value: 'mr', label: 'मराठी' },
              ]}
            />
            <Tag color="blue">{user?.orgCode}</Tag>
            <Space>
              <Avatar size="small" icon={<UserOutlined />} />
              <Typography.Text strong>{user?.fullName}</Typography.Text>
            </Space>
            <Button
              danger
              size="small"
              icon={<LogoutOutlined />}
              onClick={handleLogout}
            >
              {t('nav.logout')}
            </Button>
          </Space>
        </Header>
        <Content className="hms-shell-content">
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  );
}
