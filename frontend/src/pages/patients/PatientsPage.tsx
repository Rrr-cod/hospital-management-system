import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Checkbox,
  Descriptions,
  Divider,
  Drawer,
  Form,
  Input,
  Modal,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  message,
} from 'antd';
import { EyeOutlined, LinkOutlined, PlusOutlined, SearchOutlined } from '@ant-design/icons';
import { clinicalApi, patientsApi } from '../../api/hmsApi';
import type { PatientDetail, PatientSummary } from '../../types/hms';

export function PatientsPage() {
  const queryClient = useQueryClient();
  const [searchText, setSearchText] = useState('');
  const [page, setPage] = useState(0);
  const [registerOpen, setRegisterOpen] = useState(false);
  const [detailId, setDetailId] = useState<string | null>(null);
  const [abdmModalPatient, setAbdmModalPatient] = useState<PatientDetail | null>(null);
  const [form] = Form.useForm();
  const [abdmForm] = Form.useForm();

  const { data, isLoading } = useQuery({
    queryKey: ['patients', searchText, page],
    queryFn: () => patientsApi.search(searchText, page, 20),
  });

  const { data: detail, isFetching: detailLoading } = useQuery({
    queryKey: ['patient-detail', detailId],
    queryFn: () => patientsApi.getDetail(detailId!),
    enabled: !!detailId,
  });

  const { data: timeline = [] } = useQuery({
    queryKey: ['patient-timeline', detailId],
    queryFn: () => clinicalApi.listEncounters(detailId!),
    enabled: !!detailId,
  });

  const registerMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => patientsApi.register(payload),
    onSuccess: (created) => {
      message.success(`Registered patient ${created.uhid}`);
      queryClient.invalidateQueries({ queryKey: ['patients'] });
      setRegisterOpen(false);
      form.resetFields();
    },
    onError: (err: unknown) => {
      const detailMsg = (err as { response?: { data?: { detail?: string } } })?.response?.data?.detail;
      message.error(detailMsg ?? 'Failed to register patient');
    },
  });

  const linkAbdmMutation = useMutation({
    mutationFn: ({ publicId, values }: { publicId: string; values: { abhaNumber?: string; abhaAddress: string } }) =>
      patientsApi.linkAbdm(publicId, values),
    onSuccess: () => {
      message.success('ABHA linked & verified');
      queryClient.invalidateQueries({ queryKey: ['patient-detail', detailId] });
      queryClient.invalidateQueries({ queryKey: ['patients'] });
      setAbdmModalPatient(null);
      abdmForm.resetFields();
    },
  });

  const consentMutation = useMutation({
    mutationFn: ({ publicId, purpose, granted }: { publicId: string; purpose: string; granted: boolean }) =>
      patientsApi.recordConsent(publicId, {
        purpose,
        policyVersion: 'v1.2',
        granted,
        captureChannel: 'RECEPTION_TABLET',
      }),
    onSuccess: () => {
      message.success('DPDP consent updated');
      queryClient.invalidateQueries({ queryKey: ['patient-detail', detailId] });
    },
  });

  const columns = [
    { title: 'UHID', dataIndex: 'uhid', key: 'uhid', render: (u: string) => <Tag color="cyan">{u}</Tag> },
    { title: 'Patient Name', dataIndex: 'fullName', key: 'fullName' },
    { title: 'Age / Gender', key: 'age', render: (_: unknown, r: PatientSummary) => `${r.ageDisplay} / ${r.gender}` },
    { title: 'Mobile', dataIndex: 'phoneMasked', key: 'phoneMasked' },
    { title: 'Blood', dataIndex: 'bloodGroup', key: 'bloodGroup' },
    { title: 'City', dataIndex: 'city', key: 'city' },
    {
      title: 'ABHA Status',
      key: 'abha',
      render: (_: unknown, r: PatientSummary) =>
        r.abhaAddress ? (
          <Tag color={r.abhaVerificationStatus.startsWith('VERIFIED') ? 'green' : 'blue'}>{r.abhaAddress}</Tag>
        ) : (
          <Tag>Not Linked</Tag>
        ),
    },
    {
      title: 'Action',
      key: 'action',
      render: (_: unknown, r: PatientSummary) => (
        <Button size="small" icon={<EyeOutlined />} onClick={() => setDetailId(r.publicId)}>
          360° View
        </Button>
      ),
    },
  ];

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Patient Registry &amp; DPDP Consent
        </Typography.Title>
        <Space>
          <Input.Search
            placeholder="Search UHID, 10-digit mobile, or name..."
            allowClear
            enterButton={<SearchOutlined />}
            style={{ width: 320 }}
            onSearch={(val) => {
              setPage(0);
              setSearchText(val);
            }}
          />
          <Button type="primary" icon={<PlusOutlined />} onClick={() => setRegisterOpen(true)}>
            Register Patient
          </Button>
        </Space>
      </div>

      <Table
        rowKey="publicId"
        loading={isLoading}
        columns={columns}
        dataSource={data?.items ?? []}
        pagination={{
          current: page + 1,
          total: data?.totalElements ?? 0,
          pageSize: 20,
          onChange: (p) => setPage(p - 1),
        }}
      />

      <Drawer
        title="Register New Patient"
        width={540}
        open={registerOpen}
        onClose={() => setRegisterOpen(false)}
        extra={
          <Button type="primary" loading={registerMutation.isPending} onClick={() => form.submit()}>
            Save &amp; Generate UHID
          </Button>
        }
      >
        <Form
          form={form}
          layout="vertical"
          initialValues={{ gender: 'MALE', bloodGroup: 'UNKNOWN', consentTreatment: true, consentSms: true }}
          onFinish={(vals) => {
            const consents = [
              { purpose: 'TREATMENT_CARE', policyVersion: 'v1.2', granted: !!vals.consentTreatment, captureChannel: 'RECEPTION_TABLET' },
              { purpose: 'SMS_REMINDERS', policyVersion: 'v1.2', granted: !!vals.consentSms, captureChannel: 'RECEPTION_TABLET' },
              { purpose: 'WHATSAPP_REMINDERS', policyVersion: 'v1.2', granted: !!vals.consentWhatsapp, captureChannel: 'RECEPTION_TABLET' },
            ];
            registerMutation.mutate({
              firstName: vals.firstName,
              lastName: vals.lastName,
              dateOfBirth: vals.dateOfBirth || null,
              ageYearsApprox: vals.ageYearsApprox ? Number(vals.ageYearsApprox) : null,
              gender: vals.gender,
              bloodGroup: vals.bloodGroup,
              phone: vals.phone,
              email: vals.email,
              address: vals.address,
              city: vals.city,
              state: vals.state,
              pincode: vals.pincode,
              allergiesSummary: vals.allergiesSummary,
              chronicConditionsSummary: vals.chronicConditionsSummary,
              abhaAddress: vals.abhaAddress,
              preferredLocale: vals.preferredLocale || 'en',
              consents,
            });
          }}
        >
          <Space style={{ width: '100%' }} size="middle">
            <Form.Item name="firstName" label="First Name" rules={[{ required: true }]} style={{ flex: 1 }}>
              <Input />
            </Form.Item>
            <Form.Item name="lastName" label="Last Name" style={{ flex: 1 }}>
              <Input />
            </Form.Item>
          </Space>
          <Space style={{ width: '100%' }} size="middle">
            <Form.Item name="gender" label="Gender" rules={[{ required: true }]} style={{ width: 140 }}>
              <Select
                options={[
                  { value: 'MALE', label: 'Male' },
                  { value: 'FEMALE', label: 'Female' },
                  { value: 'OTHER', label: 'Other' },
                ]}
              />
            </Form.Item>
            <Form.Item name="dateOfBirth" label="Date of Birth" style={{ flex: 1 }}>
              <Input type="date" />
            </Form.Item>
            <Form.Item name="ageYearsApprox" label="Or Approx Age" style={{ width: 120 }}>
              <Input type="number" />
            </Form.Item>
          </Space>
          <Space style={{ width: '100%' }} size="middle">
            <Form.Item
              name="phone"
              label="Mobile (10-digit India)"
              rules={[{ required: true, pattern: /^[6-9]\d{9}$/, message: 'Valid 10-digit mobile' }]}
              style={{ flex: 1 }}
            >
              <Input />
            </Form.Item>
            <Form.Item name="bloodGroup" label="Blood Group" style={{ width: 140 }}>
              <Select
                options={['UNKNOWN', 'A_POS', 'A_NEG', 'B_POS', 'B_NEG', 'AB_POS', 'AB_NEG', 'O_POS', 'O_NEG'].map(
                  (bg) => ({ value: bg, label: bg.replace('_POS', '+').replace('_NEG', '-') })
                )}
              />
            </Form.Item>
          </Space>
          <Form.Item name="email" label="Email" rules={[{ type: 'email' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="address" label="Address">
            <Input />
          </Form.Item>
          <Space style={{ width: '100%' }} size="middle">
            <Form.Item name="city" label="City" style={{ flex: 1 }}>
              <Input />
            </Form.Item>
            <Form.Item name="state" label="State" style={{ flex: 1 }}>
              <Input />
            </Form.Item>
            <Form.Item name="pincode" label="Pincode" style={{ width: 110 }}>
              <Input maxLength={6} />
            </Form.Item>
          </Space>
          <Form.Item name="abhaAddress" label="ABHA Address (Optional)">
            <Input placeholder="name@abdm" />
          </Form.Item>
          <Form.Item name="allergiesSummary" label="Known Allergies">
            <Input placeholder="e.g. Penicillin, Sulfa" />
          </Form.Item>
          <Form.Item name="chronicConditionsSummary" label="Chronic Conditions">
            <Input placeholder="e.g. Type 2 Diabetes, Hypertension" />
          </Form.Item>
          <Divider>DPDP Act 2023 Explicit Consent</Divider>
          <Form.Item name="consentTreatment" valuePropName="checked" style={{ marginBottom: 4 }}>
            <Checkbox>Consent for Clinical Care &amp; Electronic Medical Records (Policy v1.2)</Checkbox>
          </Form.Item>
          <Form.Item name="consentSms" valuePropName="checked" style={{ marginBottom: 4 }}>
            <Checkbox>Consent for SMS Appointment &amp; Lab Alerts</Checkbox>
          </Form.Item>
          <Form.Item name="consentWhatsapp" valuePropName="checked">
            <Checkbox>Consent for WhatsApp Reminders</Checkbox>
          </Form.Item>
        </Form>
      </Drawer>

      <Drawer
        title={detail ? `${detail.fullName} — ${detail.uhid}` : 'Patient 360°'}
        width={640}
        open={!!detailId}
        loading={detailLoading}
        onClose={() => setDetailId(null)}
        extra={
          detail && (
            <Button icon={<LinkOutlined />} onClick={() => setAbdmModalPatient(detail)}>
              Link ABHA
            </Button>
          )
        }
      >
        {detail && (
          <Space direction="vertical" size="large" style={{ width: '100%' }}>
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="UHID">{detail.uhid}</Descriptions.Item>
              <Descriptions.Item label="Age / Gender">{detail.ageDisplay} / {detail.gender}</Descriptions.Item>
              <Descriptions.Item label="Mobile">{detail.phone}</Descriptions.Item>
              <Descriptions.Item label="Blood Group">{detail.bloodGroup}</Descriptions.Item>
              <Descriptions.Item label="Address" span={2}>
                {[detail.address, detail.city, detail.state, detail.pincode].filter(Boolean).join(', ') || '—'}
              </Descriptions.Item>
              <Descriptions.Item label="Allergies" span={2}>{detail.allergiesSummary || 'None recorded'}</Descriptions.Item>
              <Descriptions.Item label="ABHA Address" span={2}>
                {detail.abhaAddress ? `${detail.abhaAddress} (${detail.abhaVerificationStatus})` : 'Not linked'}
              </Descriptions.Item>
            </Descriptions>

            <div>
              <Typography.Title level={5}>Clinical Visit Timeline ({timeline.length})</Typography.Title>
              <Table
                size="small"
                rowKey="publicId"
                pagination={false}
                dataSource={timeline}
                columns={[
                  { title: 'Type', dataIndex: 'encounterType', render: (v: string) => <Tag color="blue">{v}</Tag> },
                  { title: 'Doctor', dataIndex: 'doctorName' },
                  { title: 'Status', dataIndex: 'status', render: (s: string) => <Tag color={s === 'SIGNED_LOCKED' ? 'green' : 'gold'}>{s}</Tag> },
                  { title: 'Rx', render: (_, e) => e.prescription?.rxNumber ?? '—' },
                ]}
              />
            </div>

            <div>
              <Typography.Title level={5}>DPDP Consent Ledger</Typography.Title>
              <Table
                size="small"
                rowKey="id"
                pagination={false}
                dataSource={detail.consents}
                columns={[
                  { title: 'Purpose', dataIndex: 'purpose' },
                  {
                    title: 'Status',
                    render: (_, c) => <Tag color={c.granted && !c.revokedAt ? 'green' : 'red'}>{c.granted && !c.revokedAt ? 'GRANTED' : 'REVOKED'}</Tag>,
                  },
                  {
                    title: 'Toggle',
                    render: (_, c) => (
                      <Button
                        size="small"
                        onClick={() =>
                          consentMutation.mutate({
                            publicId: detail.publicId,
                            purpose: c.purpose,
                            granted: !(c.granted && !c.revokedAt),
                          })
                        }
                      >
                        {c.granted && !c.revokedAt ? 'Revoke' : 'Grant'}
                      </Button>
                    ),
                  },
                ]}
              />
            </div>
          </Space>
        )}
      </Drawer>

      <Modal
        title="Link / Verify ABHA (ABDM M1)"
        open={!!abdmModalPatient}
        onCancel={() => setAbdmModalPatient(null)}
        onOk={() => abdmForm.submit()}
        confirmLoading={linkAbdmMutation.isPending}
      >
        <Form
          form={abdmForm}
          layout="vertical"
          onFinish={(values) => {
            if (!abdmModalPatient) return;
            linkAbdmMutation.mutate({ publicId: abdmModalPatient.publicId, values });
          }}
        >
          <Form.Item name="abhaNumber" label="14-Digit ABHA Number" rules={[{ pattern: /^\d{14}$/, message: '14 digits required' }]}>
            <Input maxLength={14} placeholder="91234567890123" />
          </Form.Item>
          <Form.Item name="abhaAddress" label="ABHA Address" rules={[{ required: true }]}>
            <Input placeholder="patient@abdm" />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
