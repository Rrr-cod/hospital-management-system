import { useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Alert,
  Button,
  Card,
  Descriptions,
  Form,
  Input,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd';
import { FilePdfOutlined, LoginOutlined, MedicineBoxOutlined, SafetyOutlined } from '@ant-design/icons';
import { portalApi } from '../../api/hmsApi';
import type { EncounterDetail, InvoiceRecord } from '../../types/hms';
import { ThemeSwitcher } from '../../components/ThemeSwitcher';

export function PortalPage() {
  const [orgCode, setOrgCode] = useState('SAHYADRI');
  const [phone, setPhone] = useState('9823012345');
  const [otpRequested, setOtpRequested] = useState(false);
  const [devOtp, setDevOtp] = useState<string | null>(null);
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);

  const [session, setSession] = useState<{
    token: string;
    orgName: string;
    profiles: Array<{ publicId: string; uhid: string; fullName: string; gender: string }>;
  } | null>(null);
  const [selectedProfileId, setSelectedProfileId] = useState<string | null>(null);
  const [encounters, setEncounters] = useState<EncounterDetail[]>([]);
  const [invoices, setInvoices] = useState<InvoiceRecord[]>([]);

  const handleRequestOtp = async () => {
    setLoading(true);
    try {
      const res = await portalApi.requestOtp(orgCode, phone);
      setOtpRequested(true);
      setDevOtp(res.devOtpPreview);
      if (res.devOtpPreview) setOtp(res.devOtpPreview);
      message.success(res.message);
    } catch (err: unknown) {
      const detail = (err as { response?: { data?: { detail?: string } } })?.response?.data?.detail;
      message.error(detail ?? 'Failed to request OTP');
    } finally {
      setLoading(false);
    }
  };

  const loadProfileData = async (profileId: string, token: string) => {
    const [encs, invs] = await Promise.all([
      portalApi.myEncounters(profileId, token),
      portalApi.myInvoices(profileId, token),
    ]);
    setEncounters(encs);
    setInvoices(invs);
  };

  const handleVerifyOtp = async () => {
    setLoading(true);
    try {
      const res = await portalApi.verifyOtp(orgCode, phone, otp);
      setSession({ token: res.accessToken, orgName: res.orgName, profiles: res.profiles });
      const primary = res.profiles[0]?.publicId ?? null;
      setSelectedProfileId(primary);
      if (primary) {
        await loadProfileData(primary, res.accessToken);
      }
    } catch {
      message.error('Invalid or expired OTP');
    } finally {
      setLoading(false);
    }
  };

  const activeProfile = session?.profiles.find((p) => p.publicId === selectedProfileId);

  return (
    <div style={{ minHeight: '100vh', background: 'var(--hms-bg)', padding: '32px 16px' }}>
      <div style={{ maxWidth: 980, margin: '0 auto' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 20 }}>
          <Space>
            <MedicineBoxOutlined style={{ fontSize: 24, color: 'var(--hms-teal)' }} />
            <Typography.Title level={3} style={{ margin: 0 }}>
              SwasthyaHMS Patient Portal
            </Typography.Title>
          </Space>
          <Space>
            <ThemeSwitcher size="small" />
            <Link to="/login">Staff Sign In →</Link>
          </Space>
        </div>

        {!session ? (
          <Card style={{ maxWidth: 460, margin: '48px auto', borderRadius: 14 }}>
            <Space direction="vertical" size="middle" style={{ width: '100%' }}>
              <Typography.Title level={4} style={{ margin: 0 }}>
                Sign In with Registered Mobile (OTP)
              </Typography.Title>
              <Typography.Text type="secondary">
                Access prescriptions, lab reports, family profiles, and bills for your registered hospital.
              </Typography.Text>

              <Form layout="vertical">
                <Form.Item label="Hospital Code">
                  <Input value={orgCode} onChange={(e) => setOrgCode(e.target.value)} />
                </Form.Item>
                <Form.Item label="10-Digit Mobile Number (Sample: 9823012345)">
                  <Input value={phone} onChange={(e) => setPhone(e.target.value)} maxLength={10} />
                </Form.Item>

                {!otpRequested ? (
                  <Button type="primary" block size="large" loading={loading} onClick={handleRequestOtp}>
                    Send Login OTP
                  </Button>
                ) : (
                  <Space direction="vertical" style={{ width: '100%' }}>
                    {devOtp && (
                      <Alert type="info" message={`Dev Mode OTP Preview: ${devOtp}`} showIcon />
                    )}
                    <Input
                      size="large"
                      prefix={<SafetyOutlined />}
                      placeholder="Enter 6-digit OTP"
                      value={otp}
                      onChange={(e) => setOtp(e.target.value)}
                      maxLength={6}
                    />
                    <Button type="primary" block size="large" icon={<LoginOutlined />} loading={loading} onClick={handleVerifyOtp}>
                      Verify &amp; View Health Records
                    </Button>
                  </Space>
                )}
              </Form>
            </Space>
          </Card>
        ) : (
          <Space direction="vertical" size="large" style={{ width: '100%' }}>
            <Card>
              <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 12, alignItems: 'center' }}>
                <div>
                  <Typography.Title level={4} style={{ margin: 0 }}>{session.orgName}</Typography.Title>
                  <Typography.Text type="secondary">Logged in via OTP • Family Profiles Supported</Typography.Text>
                </div>
                <Space>
                  <Select
                    style={{ width: 260 }}
                    value={selectedProfileId ?? undefined}
                    onChange={(pid) => {
                      setSelectedProfileId(pid);
                      loadProfileData(pid, session.token);
                    }}
                    options={session.profiles.map((p) => ({
                      value: p.publicId,
                      label: `${p.fullName} (${p.uhid})`,
                    }))}
                  />
                  <Button onClick={() => setSession(null)}>Sign Out</Button>
                </Space>
              </div>
              {activeProfile && (
                <Descriptions size="small" style={{ marginTop: 12 }} column={3}>
                  <Descriptions.Item label="Patient">{activeProfile.fullName}</Descriptions.Item>
                  <Descriptions.Item label="UHID"><Tag color="cyan">{activeProfile.uhid}</Tag></Descriptions.Item>
                  <Descriptions.Item label="Gender">{activeProfile.gender}</Descriptions.Item>
                </Descriptions>
              )}
            </Card>

            <Card>
              <Tabs
                items={[
                  {
                    key: 'visits',
                    label: `Visits & e-Prescriptions (${encounters.length})`,
                    children: (
                      <Table
                        rowKey="publicId"
                        dataSource={encounters}
                        columns={[
                          { title: 'Type', dataIndex: 'encounterType', render: (t: string) => <Tag color="blue">{t}</Tag> },
                          { title: 'Doctor', dataIndex: 'doctorName' },
                          { title: 'Status', dataIndex: 'status', render: (s: string) => <Tag color="green">{s}</Tag> },
                          {
                            title: 'e-Prescription',
                            render: (_, e) =>
                              e.prescription ? (
                                <Button
                                  size="small"
                                  icon={<FilePdfOutlined />}
                                  onClick={async () => {
                                    const res = await fetch(`/api/v1/prescriptions/${e.prescription!.publicId}/pdf`, {
                                      headers: { Authorization: `Bearer ${session.token}` },
                                    });
                                    const blob = await res.blob();
                                    window.open(URL.createObjectURL(blob), '_blank');
                                  }}
                                >
                                  {e.prescription.rxNumber}
                                </Button>
                              ) : (
                                '—'
                              ),
                          },
                        ]}
                      />
                    ),
                  },
                  {
                    key: 'bills',
                    label: `Invoices & Receipts (${invoices.length})`,
                    children: (
                      <Table
                        rowKey="publicId"
                        dataSource={invoices}
                        columns={[
                          { title: 'Invoice #', render: (_, r) => r.invoiceNumber ?? 'DRAFT' },
                          { title: 'Total (₹)', dataIndex: 'totalAmount' },
                          { title: 'Paid (₹)', dataIndex: 'paidAmount' },
                          { title: 'Due (₹)', dataIndex: 'balanceDue' },
                          { title: 'Status', dataIndex: 'status', render: (s: string) => <Tag color={s === 'PAID' ? 'green' : 'gold'}>{s}</Tag> },
                        ]}
                      />
                    ),
                  },
                ]}
              />
            </Card>
          </Space>
        )}
      </div>
    </div>
  );
}
