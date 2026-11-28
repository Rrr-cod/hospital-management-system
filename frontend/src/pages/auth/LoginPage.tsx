import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Controller, useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Alert, Button, Card, Col, Divider, Form, Input, Row, Space, Tag, Typography } from 'antd';
import {
  BankOutlined,
  CheckCircleFilled,
  LockOutlined,
  MedicineBoxOutlined,
  SafetyOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { useTranslation } from 'react-i18next';
import { authApi } from '../../api/authApi';
import { useAuthStore } from '../../store/authStore';
import { ThemeSwitcher } from '../../components/ThemeSwitcher';

const loginSchema = z.object({
  orgCode: z.string().min(2, 'Organization code is required').max(20),
  username: z.string().min(2, 'Username is required').max(100),
  password: z.string().min(8, 'Password must be at least 8 characters'),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export function LoginPage() {
  const { t, i18n } = useTranslation();
  const navigate = useNavigate();
  const setSession = useAuthStore((s) => s.setSession);

  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const [challengeToken, setChallengeToken] = useState<string | null>(null);
  const [totpCode, setTotpCode] = useState('');

  const {
    control,
    handleSubmit,
    setValue,
    formState: { errors },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { orgCode: 'SAHYADRI', username: '', password: '' },
  });

  const fillDemo = (username: string) => {
    setValue('orgCode', 'SAHYADRI');
    setValue('username', username);
    setValue('password', 'Password@123');
    setErrorMsg(null);
  };

  const onSubmitLogin = async (values: LoginFormValues) => {
    setErrorMsg(null);
    setLoading(true);
    try {
      const res = await authApi.login(values);
      if (res.status === 'MFA_REQUIRED' && res.challengeToken) {
        setChallengeToken(res.challengeToken);
      } else if (res.accessToken && res.user) {
        setSession(res.accessToken, res.user);
        i18n.changeLanguage(res.user.preferredLocale || 'en');
        navigate('/', { replace: true });
      }
    } catch (err: unknown) {
      const axiosErr = err as { response?: { status?: number; data?: { detail?: string } } };
      const status = axiosErr?.response?.status;
      const apiDetail = axiosErr?.response?.data?.detail;
      if (apiDetail) {
        setErrorMsg(apiDetail);
      } else if (!axiosErr?.response || status === 500 || status === 502 || status === 503 || status === 504) {
        setErrorMsg('Cannot reach the HMS backend API (localhost:8080). Please start the Spring Boot backend and database.');
      } else {
        setErrorMsg('Invalid organization code, username, or password.');
      }
    } finally {
      setLoading(false);
    }
  };

  const onVerifyMfa = async () => {
    if (!challengeToken) return;
    setErrorMsg(null);
    setLoading(true);
    try {
      const res = await authApi.verifyMfa({ challengeToken, code: totpCode.trim() });
      if (res.accessToken && res.user) {
        setSession(res.accessToken, res.user);
        navigate('/', { replace: true });
      }
    } catch (err: unknown) {
      const apiDetail = (err as { response?: { data?: { detail?: string } } })?.response?.data?.detail;
      setErrorMsg(apiDetail ?? 'Invalid or expired 6-digit verification code.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Row style={{ minHeight: '100vh' }}>
      <Col xs={0} md={12} className="hms-login-hero" style={{ display: 'flex', flexDirection: 'column', justifyContent: 'space-between', padding: '48px 56px' }}>
        <Space align="center">
          <MedicineBoxOutlined style={{ fontSize: 28, color: '#5eead4' }} />
          <Typography.Title level={3} style={{ color: '#fff', margin: 0 }}>
            SwasthyaHMS
          </Typography.Title>
          <Tag color="cyan">India Edition</Tag>
        </Space>

        <div style={{ maxWidth: 480 }}>
          <Typography.Title level={1} style={{ color: '#fff', fontSize: 36, lineHeight: 1.2, marginBottom: 16 }}>
            Clinical Precision. Built for Indian Hospitals &amp; Clinics.
          </Typography.Title>
          <Typography.Paragraph style={{ color: '#cbd5e1', fontSize: 16, marginBottom: 28 }}>
            End-to-end OPD/IPD EMR, FEFO Pharmacy POS, Laboratory LIS, India GST Billing, and ABDM-ready patient records in one unified platform.
          </Typography.Paragraph>
          <Space direction="vertical" size="small">
            {[
              'DPDP Act 2023 Consent Ledger & Immutable PHI Audit Trail',
              'AES-256-GCM Encrypted PII + HMAC Blind-Index Search',
              'Multi-Branch RBAC with RS256 JWT Rotation & TOTP 2FA',
              'Sequential FY Tax Invoicing, Razorpay & Schedule H1 Register',
            ].map((item) => (
              <Space key={item}>
                <CheckCircleFilled style={{ color: '#5eead4' }} />
                <Typography.Text style={{ color: '#e2e8f0' }}>{item}</Typography.Text>
              </Space>
            ))}
          </Space>
        </div>

        <Typography.Text style={{ color: '#94a3b8', fontSize: 12 }}>
          SwasthyaHMS Commercial Suite • English / हिन्दी / मराठी
        </Typography.Text>
      </Col>

      <Col xs={24} md={12} className="hms-auth-panel" style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', padding: 24, position: 'relative' }}>
        <div style={{ position: 'absolute', top: 18, right: 24 }}>
          <ThemeSwitcher size="small" />
        </div>
        <Card style={{ width: '100%', maxWidth: 440, borderRadius: 14, boxShadow: '0 12px 32px rgba(15, 23, 42, 0.12)' }}>
          <Space direction="vertical" size="middle" style={{ width: '100%' }}>
            <div>
              <Typography.Title level={3} style={{ marginBottom: 4 }}>
                {challengeToken ? t('auth.mfaTitle') : t('auth.title')}
              </Typography.Title>
              <Typography.Text type="secondary">
                {challengeToken ? t('auth.mfaPrompt') : t('auth.subtitle')}
              </Typography.Text>
            </div>

            {errorMsg && <Alert type="error" message={errorMsg} showIcon />}

            {!challengeToken ? (
              <Form layout="vertical" onFinish={handleSubmit(onSubmitLogin)}>
                <Form.Item
                  label={t('auth.orgCode')}
                  validateStatus={errors.orgCode ? 'error' : undefined}
                  help={errors.orgCode?.message}
                >
                  <Controller
                    name="orgCode"
                    control={control}
                    render={({ field }) => (
                      <Input {...field} size="large" prefix={<BankOutlined />} placeholder="SAHYADRI" />
                    )}
                  />
                </Form.Item>

                <Form.Item
                  label={t('auth.username')}
                  validateStatus={errors.username ? 'error' : undefined}
                  help={errors.username?.message}
                >
                  <Controller
                    name="username"
                    control={control}
                    render={({ field }) => (
                      <Input {...field} size="large" prefix={<UserOutlined />} placeholder="admin" />
                    )}
                  />
                </Form.Item>

                <Form.Item
                  label={t('auth.password')}
                  validateStatus={errors.password ? 'error' : undefined}
                  help={errors.password?.message}
                >
                  <Controller
                    name="password"
                    control={control}
                    render={({ field }) => (
                      <Input.Password {...field} size="large" prefix={<LockOutlined />} placeholder="••••••••" />
                    )}
                  />
                </Form.Item>

                <Button type="primary" htmlType="submit" block size="large" loading={loading}>
                  {t('auth.signIn')}
                </Button>

                <Divider plain style={{ margin: '18px 0 12px', fontSize: 12 }}>
                  Demo Quick-Fill (SAHYADRI)
                </Divider>
                <Space wrap style={{ width: '100%', justifyContent: 'center' }}>
                  <Button size="small" onClick={() => fillDemo('admin')}>Hospital Admin</Button>
                  <Button size="small" onClick={() => fillDemo('dr.deshmukh')}>Doctor</Button>
                  <Button size="small" onClick={() => fillDemo('reception')}>Receptionist</Button>
                </Space>

                <div style={{ textAlign: 'center', marginTop: 18 }}>
                  <Typography.Text type="secondary">Are you a patient? </Typography.Text>
                  <Link to="/portal">Open Patient Self-Service Portal →</Link>
                </div>
              </Form>
            ) : (
              <Space direction="vertical" style={{ width: '100%' }} size="middle">
                <Input
                  size="large"
                  maxLength={6}
                  prefix={<SafetyOutlined />}
                  placeholder="123456"
                  value={totpCode}
                  onChange={(e) => setTotpCode(e.target.value)}
                />
                <Button type="primary" block size="large" loading={loading} onClick={onVerifyMfa}>
                  {t('auth.verify')}
                </Button>
                <Button
                  type="link"
                  block
                  onClick={() => {
                    setChallengeToken(null);
                    setTotpCode('');
                    setErrorMsg(null);
                  }}
                >
                  {t('auth.backToLogin')}
                </Button>
              </Space>
            )}
          </Space>
        </Card>
      </Col>
    </Row>
  );
}
