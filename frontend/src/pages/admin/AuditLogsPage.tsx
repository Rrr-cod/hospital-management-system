import { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { Table, Tag, Typography } from 'antd';
import { adminApi } from '../../api/hmsApi';

export function AuditLogsPage() {
  const [page, setPage] = useState(0);
  const { data, isLoading } = useQuery({
    queryKey: ['audit-logs', page],
    queryFn: () => adminApi.listAuditLogs(page, 25),
  });

  return (
    <div>
      <Typography.Title level={4}>Immutable PHI &amp; Security Audit Trail</Typography.Title>
      <Table
        rowKey="id"
        loading={isLoading}
        dataSource={data?.items ?? []}
        pagination={{
          current: page + 1,
          total: data?.totalElements ?? 0,
          pageSize: 25,
          onChange: (p) => setPage(p - 1),
        }}
        columns={[
          { title: 'Timestamp (UTC)', dataIndex: 'occurredAt' },
          { title: 'Action', dataIndex: 'action', render: (a: string) => <Tag color={a === 'SECURITY_ALERT' || a === 'LOGIN_FAILED' ? 'red' : 'blue'}>{a}</Tag> },
          { title: 'Resource Type', dataIndex: 'resourceType' },
          { title: 'Resource ID', dataIndex: 'resourceId' },
          { title: 'Actor Role', dataIndex: 'actorRole' },
          { title: 'IP Address', dataIndex: 'ipAddress' },
        ]}
      />
    </div>
  );
}
