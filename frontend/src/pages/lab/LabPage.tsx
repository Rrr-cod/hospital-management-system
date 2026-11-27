import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Button,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd';
import { CheckOutlined, ExperimentOutlined, FilePdfOutlined, PlusOutlined } from '@ant-design/icons';
import { labApi, openPdfInNewTab, patientsApi } from '../../api/hmsApi';
import type { LabOrderItem } from '../../types/hms';

export function LabPage() {
  const queryClient = useQueryClient();
  const [orderOpen, setOrderOpen] = useState(false);
  const [resultTarget, setResultTarget] = useState<{ itemPublicId: string; testCode: string; testName: string } | null>(null);
  const [orderForm] = Form.useForm();
  const [resultForm] = Form.useForm();

  const { data: tests = [] } = useQuery({ queryKey: ['lab-tests'], queryFn: labApi.listTests });
  const { data: worklist = [], isLoading } = useQuery({ queryKey: ['lab-worklist'], queryFn: labApi.listWorklist });
  const { data: patientsPage } = useQuery({ queryKey: ['patients-picker'], queryFn: () => patientsApi.search('', 0, 100) });

  const orderMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => labApi.createOrder(payload),
    onSuccess: () => {
      message.success('Lab order created');
      setOrderOpen(false);
      orderForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['lab-worklist'] });
    },
  });

  const collectMutation = useMutation({
    mutationFn: (itemId: string) => labApi.collectSample(itemId),
    onSuccess: () => {
      message.success('Sample collected & barcoded');
      queryClient.invalidateQueries({ queryKey: ['lab-worklist'] });
    },
  });

  const resultsMutation = useMutation({
    mutationFn: ({ itemId, results }: { itemId: string; results: Array<Record<string, unknown>> }) =>
      labApi.enterResults(itemId, results),
    onSuccess: () => {
      message.success('Lab results saved');
      setResultTarget(null);
      resultForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['lab-worklist'] });
    },
  });

  const verifyMutation = useMutation({
    mutationFn: (itemId: string) => labApi.verifyItem(itemId),
    onSuccess: () => {
      message.success('Report verified & signed by Pathologist');
      queryClient.invalidateQueries({ queryKey: ['lab-worklist'] });
    },
  });

  const targetTest = tests.find((t) => t.code === resultTarget?.testCode);

  const flattenedItems = worklist.flatMap((o: LabOrderItem) =>
    o.items.map((it) => ({
      ...it,
      orderNumber: o.orderNumber,
      patientName: o.patientName,
      patientUhid: o.patientUhid,
      priority: o.priority,
    }))
  );

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Laboratory Information System (LIS)
        </Typography.Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setOrderOpen(true)}>
          New Lab Order
        </Button>
      </div>

      <Tabs
        items={[
          {
            key: 'worklist',
            label: `Lab Worklist (${flattenedItems.length})`,
            children: (
              <Table
                rowKey="publicId"
                loading={isLoading}
                dataSource={flattenedItems}
                columns={[
                  { title: 'Order #', dataIndex: 'orderNumber' },
                  { title: 'Patient', render: (_, r) => `${r.patientName} (${r.patientUhid})` },
                  { title: 'Test', dataIndex: 'testName' },
                  { title: 'Priority', dataIndex: 'priority', render: (p: string) => <Tag color={p === 'STAT' ? 'red' : 'blue'}>{p}</Tag> },
                  { title: 'Barcode', dataIndex: 'sampleBarcode', render: (b: string | null) => b ?? '—' },
                  { title: 'Status', dataIndex: 'status', render: (s: string) => <Tag color={s === 'VERIFIED' ? 'green' : 'gold'}>{s}</Tag> },
                  {
                    title: 'Actions',
                    render: (_, r) => (
                      <Space>
                        {r.status === 'ORDERED' && (
                          <Button size="small" onClick={() => collectMutation.mutate(r.publicId)}>
                            Collect Sample
                          </Button>
                        )}
                        {(r.status === 'COLLECTED' || r.status === 'ENTERED') && (
                          <Button
                            size="small"
                            icon={<ExperimentOutlined />}
                            onClick={() => setResultTarget({ itemPublicId: r.publicId, testCode: r.testCode, testName: r.testName })}
                          >
                            Enter Results
                          </Button>
                        )}
                        {r.status === 'ENTERED' && (
                          <Button size="small" type="primary" icon={<CheckOutlined />} onClick={() => verifyMutation.mutate(r.publicId)}>
                            Verify
                          </Button>
                        )}
                        {r.status === 'VERIFIED' && (
                          <Button size="small" icon={<FilePdfOutlined />} onClick={() => openPdfInNewTab(`/lab/order-items/${r.publicId}/report-pdf`)}>
                            PDF Report
                          </Button>
                        )}
                      </Space>
                    ),
                  },
                ]}
              />
            ),
          },
          {
            key: 'catalog',
            label: `Test Catalog (${tests.length})`,
            children: (
              <Table
                rowKey="publicId"
                dataSource={tests}
                columns={[
                  { title: 'Code', dataIndex: 'code' },
                  { title: 'Test Name', dataIndex: 'name' },
                  { title: 'Category', dataIndex: 'category' },
                  { title: 'Sample', dataIndex: 'sampleType' },
                  { title: 'TAT (hrs)', dataIndex: 'turnaroundHours' },
                  { title: 'Price (₹)', dataIndex: 'basePrice' },
                ]}
              />
            ),
          },
        ]}
      />

      <Modal title="Create Lab Order" open={orderOpen} onCancel={() => setOrderOpen(false)} onOk={() => orderForm.submit()} confirmLoading={orderMutation.isPending}>
        <Form form={orderForm} layout="vertical" initialValues={{ priority: 'ROUTINE' }} onFinish={(vals) => orderMutation.mutate(vals)}>
          <Form.Item name="patientPublicId" label="Patient" rules={[{ required: true }]}>
            <Select showSearch optionFilterProp="label" options={(patientsPage?.items ?? []).map((p) => ({ value: p.publicId, label: `${p.fullName} (${p.uhid})` }))} />
          </Form.Item>
          <Form.Item name="testPublicIds" label="Lab Tests" rules={[{ required: true }]}>
            <Select mode="multiple" options={tests.map((t) => ({ value: t.publicId, label: `${t.name} (₹${t.basePrice})` }))} />
          </Form.Item>
          <Form.Item name="priority" label="Priority" rules={[{ required: true }]}>
            <Select options={['ROUTINE', 'URGENT', 'STAT'].map((p) => ({ value: p, label: p }))} />
          </Form.Item>
          <Form.Item name="clinicalNotes" label="Clinical Notes"><Input /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title={resultTarget ? `Enter Results — ${resultTarget.testName}` : 'Enter Results'}
        open={!!resultTarget}
        onCancel={() => setResultTarget(null)}
        onOk={() => resultForm.submit()}
        confirmLoading={resultsMutation.isPending}
      >
        <Form
          form={resultForm}
          layout="vertical"
          onFinish={(vals) => {
            if (!resultTarget || !targetTest) return;
            const results = targetTest.parameters.map((p) => {
              const raw = vals[`p_${p.id}`];
              return {
                parameterId: p.id,
                resultValue: String(raw),
                numericValue: Number.isFinite(Number(raw)) ? Number(raw) : null,
              };
            });
            resultsMutation.mutate({ itemId: resultTarget.itemPublicId, results });
          }}
        >
          {targetTest?.parameters.map((p) => (
            <Form.Item
              key={p.id}
              name={`p_${p.id}`}
              label={`${p.paramName} (${p.unit || ''}) — Ref: ${p.refRangeMale || 'N/A'}`}
              rules={[{ required: true }]}
            >
              <InputNumber style={{ width: '100%' }} step={0.1} />
            </Form.Item>
          ))}
        </Form>
      </Modal>
    </Space>
  );
}
