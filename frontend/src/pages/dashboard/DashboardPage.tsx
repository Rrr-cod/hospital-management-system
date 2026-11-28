import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { Button, Card, Col, Input, Modal, Progress, Row, Space, Statistic, Tag, Typography, message } from 'antd';
import {
  CalendarOutlined,
  DollarOutlined,
  ExperimentOutlined,
  HomeOutlined,
  MedicineBoxOutlined,
  PlusOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  UserAddOutlined,
} from '@ant-design/icons';
import {
  Area,
  AreaChart,
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { useAuthStore } from '../../store/authStore';
import { useThemeStore } from '../../store/themeStore';
import { analyticsApi } from '../../api/hmsApi';
import { authApi } from '../../api/authApi';

const PIE_COLORS = ['#0f766e', '#0284c7', '#7c3aed', '#d97706', '#dc2626'];

export function DashboardPage() {
  const user = useAuthStore((s) => s.user);
  const activeBranchId = useAuthStore((s) => s.activeBranchPublicId);
  const hasPermission = useAuthStore((s) => s.hasPermission);
  const themeMode = useThemeStore((s) => s.mode);
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [mfaModalOpen, setMfaModalOpen] = useState(false);
  const [mfaSetup, setMfaSetup] = useState<{ secret: string; qrCodeDataUri: string } | null>(null);
  const [totpCode, setTotpCode] = useState('');
  const [mfaLoading, setMfaLoading] = useState(false);

  const activeBranch = user?.branches.find((b) => b.branchPublicId === activeBranchId);

  const { data: metrics } = useQuery({
    queryKey: ['executive-dashboard', activeBranchId],
    queryFn: analyticsApi.executive,
    enabled: hasPermission('REPORT_READ'),
  });

  const handleOpen2fa = async () => {
    try {
      const setup = await authApi.setupTotp();
      setMfaSetup(setup);
      setMfaModalOpen(true);
    } catch {
      message.error('Failed to initiate 2FA setup');
    }
  };

  const handleConfirm2fa = async () => {
    setMfaLoading(true);
    try {
      await authApi.confirmTotp(totpCode.trim());
      message.success('Two-Factor Authentication enabled!');
      setMfaModalOpen(false);
      setTotpCode('');
      queryClient.invalidateQueries();
    } catch {
      message.error('Invalid 6-digit TOTP code');
    } finally {
      setMfaLoading(false);
    }
  };

  const bedPct = metrics && metrics.totalBeds > 0
    ? Math.round((metrics.occupiedBeds / metrics.totalBeds) * 100)
    : 0;

  const isDarkSurface = themeMode === 'dark' || themeMode === 'ocean';
  const gridStroke = isDarkSurface ? 'rgba(148, 163, 184, 0.16)' : '#e2e8f0';
  const axisTick = { fill: isDarkSurface ? '#94a3b8' : '#64748b', fontSize: 11 };
  const primaryChartColor = themeMode === 'ocean' ? '#38bdf8' : themeMode === 'dark' ? '#14b8a6' : '#0f766e';
  const secondaryChartColor = themeMode === 'ocean' ? '#2dd4bf' : '#0284c7';
  const tooltipStyle = {
    backgroundColor: isDarkSurface ? '#0f172a' : '#ffffff',
    borderColor: isDarkSurface ? '#334155' : '#e2e8f0',
    color: isDarkSurface ? '#f8fafc' : '#0f172a',
    borderRadius: 8,
  };

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <div>
          <Typography.Title level={3} style={{ margin: 0 }}>
            Command Center — {user?.fullName}
          </Typography.Title>
          <Typography.Text type="secondary">
            Active Branch: <strong>{activeBranch?.branchName}</strong> ({activeBranch?.roles.join(', ')})
          </Typography.Text>
        </div>
        <Space wrap>
          <Tag color={user?.mfaEnabled ? 'green' : 'gold'} icon={<SafetyCertificateOutlined />}>
            {user?.mfaEnabled ? '2FA Protected' : 'Password Only'}
          </Tag>
          {!user?.mfaEnabled && (
            <Button type="default" size="small" onClick={handleOpen2fa}>
              Enable 2FA (TOTP)
            </Button>
          )}
        </Space>
      </div>

      <Card size="small" className="hms-quick-bar">
        <Space wrap>
          <Typography.Text strong style={{ marginRight: 8 }}>Quick Actions:</Typography.Text>
          {hasPermission('PATIENT_WRITE') && (
            <Button type="primary" icon={<UserAddOutlined />} onClick={() => navigate('/patients')}>
              Register Patient
            </Button>
          )}
          {hasPermission('APPT_WRITE') && (
            <Button icon={<CalendarOutlined />} onClick={() => navigate('/appointments')}>
              Book OPD / Queue
            </Button>
          )}
          {hasPermission('PHARM_DISPENSE') && (
            <Button icon={<MedicineBoxOutlined />} onClick={() => navigate('/pharmacy')}>
              Pharmacy POS
            </Button>
          )}
          {hasPermission('LAB_ORDER') && (
            <Button icon={<ExperimentOutlined />} onClick={() => navigate('/lab')}>
              Order Lab Test
            </Button>
          )}
          {hasPermission('BILLING_WRITE') && (
            <Button icon={<PlusOutlined />} onClick={() => navigate('/billing')}>
              Create Invoice
            </Button>
          )}
        </Space>
      </Card>

      {hasPermission('REPORT_READ') && metrics && (
        <>
          <Row gutter={[16, 16]} align="stretch">
            <Col xs={24} sm={12} lg={4} style={{ display: 'flex' }}>
              <Card className="hms-kpi-card" style={{ width: '100%' }}>
                <Statistic className="tabular-nums" title="Registered Patients" value={metrics.totalPatients} prefix={<TeamOutlined style={{ color: primaryChartColor }} />} />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={4} style={{ display: 'flex' }}>
              <Card className="hms-kpi-card" style={{ width: '100%' }}>
                <Statistic className="tabular-nums" title="Today's OPD" value={metrics.todaysAppointments} prefix={<CalendarOutlined style={{ color: secondaryChartColor }} />} />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={4} style={{ display: 'flex' }}>
              <Card className="hms-kpi-card" style={{ width: '100%' }}>
                <Statistic
                  className="tabular-nums"
                  title="IPD Bed Occupancy"
                  value={metrics.occupiedBeds}
                  suffix={`/ ${metrics.totalBeds}`}
                  prefix={<HomeOutlined style={{ color: '#a855f7' }} />}
                />
                <Progress percent={bedPct} size="small" showInfo={false} strokeColor="#a855f7" style={{ marginTop: 6, marginBottom: 0 }} />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={4} style={{ display: 'flex' }}>
              <Card className="hms-kpi-card" style={{ width: '100%' }}>
                <Statistic className="tabular-nums" title="Today's Revenue" value={metrics.todaysRevenue} prefix={<DollarOutlined style={{ color: '#22c55e' }} />} precision={2} />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={4} style={{ display: 'flex' }}>
              <Card className="hms-kpi-card" style={{ width: '100%' }}>
                <Statistic className="tabular-nums" title="Pending Lab Orders" value={metrics.pendingLabOrders} prefix={<ExperimentOutlined style={{ color: '#f59e0b' }} />} />
              </Card>
            </Col>
            <Col xs={24} sm={12} lg={4} style={{ display: 'flex' }}>
              <Card className="hms-kpi-card" style={{ width: '100%' }}>
                <Statistic
                  className="tabular-nums"
                  title="Low Stock Alerts"
                  value={metrics.lowStockDrugsCount}
                  prefix={<MedicineBoxOutlined />}
                  valueStyle={{ color: metrics.lowStockDrugsCount > 0 ? '#ef4444' : primaryChartColor }}
                />
              </Card>
            </Col>
          </Row>

          <Row gutter={[16, 16]}>
            <Col xs={24} lg={10}>
              <Card className="hms-kpi-card" title="7-Day Collection Trend (INR)">
                <div style={{ width: '100%', height: 270 }}>
                  <ResponsiveContainer>
                    <AreaChart data={metrics.last7Days}>
                      <defs>
                        <linearGradient id="revGrad" x1="0" y1="0" x2="0" y2="1">
                          <stop offset="5%" stopColor={primaryChartColor} stopOpacity={0.35} />
                          <stop offset="95%" stopColor={primaryChartColor} stopOpacity={0} />
                        </linearGradient>
                      </defs>
                      <CartesianGrid strokeDasharray="3 3" stroke={gridStroke} />
                      <XAxis dataKey="date" tick={axisTick} stroke={gridStroke} />
                      <YAxis tick={axisTick} stroke={gridStroke} />
                      <Tooltip contentStyle={tooltipStyle} />
                      <Area type="monotone" dataKey="revenue" stroke={primaryChartColor} fill="url(#revGrad)" strokeWidth={2.5} name="Revenue (INR)" />
                    </AreaChart>
                  </ResponsiveContainer>
                </div>
              </Card>
            </Col>
            <Col xs={24} lg={8}>
              <Card className="hms-kpi-card" title="7-Day OPD Footfall">
                <div style={{ width: '100%', height: 270 }}>
                  <ResponsiveContainer>
                    <BarChart data={metrics.last7Days}>
                      <CartesianGrid strokeDasharray="3 3" stroke={gridStroke} />
                      <XAxis dataKey="date" tick={axisTick} stroke={gridStroke} />
                      <YAxis allowDecimals={false} tick={axisTick} stroke={gridStroke} />
                      <Tooltip contentStyle={tooltipStyle} />
                      <Bar dataKey="visits" fill={secondaryChartColor} name="OPD Visits" radius={[6, 6, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              </Card>
            </Col>
            <Col xs={24} lg={6}>
              <Card className="hms-kpi-card" title="Collection by Mode">
                <div style={{ width: '100%', height: 270 }}>
                  <ResponsiveContainer>
                    <PieChart>
                      <Pie
                        data={metrics.paymentModes.length > 0 ? metrics.paymentModes : [{ mode: 'No Collections', amount: 1 }]}
                        dataKey="amount"
                        nameKey="mode"
                        cx="50%"
                        cy="50%"
                        innerRadius={45}
                        outerRadius={78}
                        stroke="none"
                      >
                        {(metrics.paymentModes.length > 0 ? metrics.paymentModes : [{ mode: 'None', amount: 1 }]).map(
                          (_, idx) => (
                            <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                          )
                        )}
                      </Pie>
                      <Tooltip contentStyle={tooltipStyle} />
                      <Legend wrapperStyle={{ fontSize: 12 }} />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              </Card>
            </Col>
          </Row>
        </>
      )}

      <Modal
        title="Setup Two-Factor Authentication (TOTP)"
        open={mfaModalOpen}
        onCancel={() => setMfaModalOpen(false)}
        onOk={handleConfirm2fa}
        confirmLoading={mfaLoading}
        okText="Verify & Activate"
      >
        {mfaSetup && (
          <Space direction="vertical" style={{ width: '100%', textAlign: 'center' }}>
            <Typography.Text>Scan this QR code with Google Authenticator or Microsoft Authenticator:</Typography.Text>
            <img src={mfaSetup.qrCodeDataUri} alt="TOTP QR" style={{ width: 180, height: 180, margin: '0 auto' }} />
            <Typography.Text copyable code>{mfaSetup.secret}</Typography.Text>
            <Input
              placeholder="Enter 6-digit code"
              maxLength={6}
              value={totpCode}
              onChange={(e) => setTotpCode(e.target.value)}
            />
          </Space>
        )}
      </Modal>
    </Space>
  );
}
