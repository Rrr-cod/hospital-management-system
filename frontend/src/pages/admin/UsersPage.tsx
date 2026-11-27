import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Button, Form, Input, Modal, Select, Space, Table, Tag, Typography, message } from 'antd';
import { PlusOutlined } from '@ant-design/icons';
import { useTranslation } from 'react-i18next';
import { authApi, type CreateUserPayload } from '../../api/authApi';
import { useAuthStore } from '../../store/authStore';
import type { UserSummary } from '../../types/auth';

const SYSTEM_ROLES = [
  'HOSPITAL_ADMIN',
  'DOCTOR',
  'NURSE',
  'RECEPTIONIST',
  'PHARMACIST',
  'LAB_TECH',
  'ACCOUNTANT',
];

export function UsersPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();
  const currentUser = useAuthStore((s) => s.user);
  const [page, setPage] = useState(0);
  const [modalOpen, setModalOpen] = useState(false);
  const [form] = Form.useForm();

  const { data, isLoading } = useQuery({
    queryKey: ['users', page],
    queryFn: () => authApi.listUsers(page, 20),
  });

  const createMutation = useMutation({
    mutationFn: (payload: CreateUserPayload) => authApi.createUser(payload),
    onSuccess: () => {
      message.success('Staff member created');
      queryClient.invalidateQueries({ queryKey: ['users'] });
      setModalOpen(false);
      form.resetFields();
    },
    onError: (err: unknown) => {
      const detail = (err as { response?: { data?: { detail?: string } } })?.response?.data?.detail;
      message.error(detail ?? 'Failed to create staff member');
    },
  });

  const columns = [
    { title: t('users.fullName'), dataIndex: 'fullName', key: 'fullName' },
    { title: t('users.username'), dataIndex: 'username', key: 'username' },
    { title: t('users.email'), dataIndex: 'emailMasked', key: 'emailMasked' },
    { title: t('users.phone'), dataIndex: 'phoneMasked', key: 'phoneMasked' },
    {
      title: t('users.status'),
      dataIndex: 'status',
      key: 'status',
      render: (status: UserSummary['status']) => (
        <Tag color={status === 'ACTIVE' ? 'green' : 'red'}>{status}</Tag>
      ),
    },
    {
      title: t('users.mfa'),
      dataIndex: 'mfaEnabled',
      key: 'mfaEnabled',
      render: (enabled: boolean) => <Tag color={enabled ? 'blue' : 'default'}>{enabled ? 'Enabled' : 'Off'}</Tag>,
    },
    {
      title: t('users.branches'),
      key: 'branches',
      render: (_: unknown, row: UserSummary) =>
        row.branches.map((b) => (
          <Tag key={b.branchPublicId}>
            {b.branchCode}: {b.roles.join(', ')}
          </Tag>
        )),
    },
  ];

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          {t('users.title')}
        </Typography.Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setModalOpen(true)}>
          {t('users.addStaff')}
        </Button>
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

      <Modal
        title={t('users.addStaff')}
        open={modalOpen}
        onCancel={() => setModalOpen(false)}
        onOk={() => form.submit()}
        confirmLoading={createMutation.isPending}
      >
        <Form
          form={form}
          layout="vertical"
          onFinish={(vals) => {
            createMutation.mutate({
              username: vals.username,
              email: vals.email,
              phone: vals.phone,
              password: vals.password,
              fullName: vals.fullName,
              preferredLocale: 'en',
              branchRoles: [
                {
                  branchPublicId: vals.branchPublicId,
                  roleCode: vals.roleCode,
                  defaultBranch: true,
                },
              ],
            });
          }}
        >
          <Form.Item name="fullName" label={t('users.fullName')} rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="username" label={t('users.username')} rules={[{ required: true, min: 3 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="email" label={t('users.email')} rules={[{ required: true, type: 'email' }]}>
            <Input />
          </Form.Item>
          <Form.Item
            name="phone"
            label={t('users.phone')}
            rules={[{ required: true, pattern: /^[6-9]\d{9}$/, message: '10-digit Indian mobile' }]}
          >
            <Input />
          </Form.Item>
          <Form.Item name="password" label="Temporary Password" rules={[{ required: true, min: 8 }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="branchPublicId" label="Branch" rules={[{ required: true }]}>
            <Select
              options={(currentUser?.branches ?? []).map((b) => ({
                value: b.branchPublicId,
                label: `${b.branchCode} — ${b.branchName}`,
              }))}
            />
          </Form.Item>
          <Form.Item name="roleCode" label="Role" rules={[{ required: true }]}>
            <Select options={SYSTEM_ROLES.map((r) => ({ value: r, label: r }))} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
