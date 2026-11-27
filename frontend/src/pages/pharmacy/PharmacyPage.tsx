import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Alert,
  Button,
  Card,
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
import { MedicineBoxOutlined, PlusOutlined } from '@ant-design/icons';
import { patientsApi, pharmacyApi } from '../../api/hmsApi';
import type { BatchStockItem, DispenseResponse, DrugItem } from '../../types/hms';

export function PharmacyPage() {
  const queryClient = useQueryClient();
  const [cart, setCart] = useState<Array<{ drugPublicId: string; brandName: string; quantity: number }>>([]);
  const [selectedDrugId, setSelectedDrugId] = useState<string | undefined>();
  const [qty, setQty] = useState<number>(2);
  const [lastDispense, setLastDispense] = useState<DispenseResponse | null>(null);
  const [grnOpen, setGrnOpen] = useState(false);

  const [posForm] = Form.useForm();
  const [grnForm] = Form.useForm();

  const { data: drugs = [] } = useQuery({ queryKey: ['pharmacy-drugs'], queryFn: () => pharmacyApi.listDrugs() });
  const { data: batches = [] } = useQuery({ queryKey: ['pharmacy-batches'], queryFn: pharmacyApi.listBatches });
  const { data: h1Entries = [] } = useQuery({ queryKey: ['schedule-h1'], queryFn: pharmacyApi.scheduleH1 });
  const { data: patientsPage } = useQuery({ queryKey: ['patients-picker'], queryFn: () => patientsApi.search('', 0, 100) });

  const dispenseMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => pharmacyApi.dispense(payload),
    onSuccess: (res) => {
      message.success(`Dispensed ${res.dispenseNumber} (₹${res.grandTotal})`);
      setLastDispense(res);
      setCart([]);
      posForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['pharmacy-drugs'] });
      queryClient.invalidateQueries({ queryKey: ['pharmacy-batches'] });
      queryClient.invalidateQueries({ queryKey: ['schedule-h1'] });
    },
    onError: (err: unknown) => {
      const detail = (err as { response?: { data?: { detail?: string } } })?.response?.data?.detail;
      message.error(detail ?? 'Dispense failed');
    },
  });

  const grnMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => pharmacyApi.receiveBatch(payload),
    onSuccess: () => {
      message.success('Batch stock received (GRN)');
      setGrnOpen(false);
      grnForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['pharmacy-drugs'] });
      queryClient.invalidateQueries({ queryKey: ['pharmacy-batches'] });
    },
  });

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Pharmacy POS &amp; FEFO Batch Inventory
        </Typography.Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setGrnOpen(true)}>
          Receive Batch (GRN)
        </Button>
      </div>

      <Tabs
        items={[
          {
            key: 'pos',
            label: 'POS Dispense (FEFO)',
            children: (
              <Space direction="vertical" size="middle" style={{ width: '100%' }}>
                <Card size="small" title="Add Medicines to Dispense Basket">
                  <Space wrap>
                    <Select
                      showSearch
                      placeholder="Select Medicine..."
                      style={{ width: 300 }}
                      value={selectedDrugId}
                      onChange={setSelectedDrugId}
                      optionFilterProp="label"
                      options={drugs.map((d) => ({
                        value: d.publicId,
                        label: `${d.brandName} [${d.scheduleCategory}] — Stock: ${d.totalAvailableStock}`,
                      }))}
                    />
                    <InputNumber min={1} max={500} value={qty} onChange={(v) => setQty(v ?? 1)} />
                    <Button
                      icon={<MedicineBoxOutlined />}
                      onClick={() => {
                        const drug = drugs.find((d) => d.publicId === selectedDrugId);
                        if (!drug) return;
                        setCart((prev) => [...prev, { drugPublicId: drug.publicId, brandName: drug.brandName, quantity: qty }]);
                      }}
                    >
                      Add to Basket
                    </Button>
                  </Space>
                </Card>

                <Table
                  size="small"
                  rowKey="drugPublicId"
                  pagination={false}
                  dataSource={cart}
                  columns={[
                    { title: 'Medicine', dataIndex: 'brandName' },
                    { title: 'Qty', dataIndex: 'quantity' },
                    {
                      title: 'Remove',
                      render: (_, r) => (
                        <Button size="small" danger onClick={() => setCart((p) => p.filter((x) => x.drugPublicId !== r.drugPublicId))}>
                          Remove
                        </Button>
                      ),
                    },
                  ]}
                />

                <Card size="small">
                  <Form
                    form={posForm}
                    layout="inline"
                    onFinish={(vals) => {
                      if (cart.length === 0) {
                        message.warning('Add at least one medicine');
                        return;
                      }
                      dispenseMutation.mutate({
                        patientPublicId: vals.patientPublicId || null,
                        walkinCustomerName: vals.walkinCustomerName || null,
                        prescribingDoctorName: vals.prescribingDoctorName || null,
                        items: cart.map((c) => ({ drugPublicId: c.drugPublicId, quantity: c.quantity })),
                      });
                    }}
                  >
                    <Form.Item name="patientPublicId">
                      <Select
                        allowClear
                        showSearch
                        placeholder="Registered Patient (optional)"
                        style={{ width: 240 }}
                        optionFilterProp="label"
                        options={(patientsPage?.items ?? []).map((p) => ({
                          value: p.publicId,
                          label: `${p.fullName} (${p.uhid})`,
                        }))}
                      />
                    </Form.Item>
                    <Form.Item name="walkinCustomerName">
                      <Input placeholder="Or Walk-in Customer Name" />
                    </Form.Item>
                    <Form.Item name="prescribingDoctorName">
                      <Input placeholder="Prescribing Doctor (Req for H1/X)" />
                    </Form.Item>
                    <Button type="primary" htmlType="submit" loading={dispenseMutation.isPending}>
                      Dispense (FEFO Auto-Pick)
                    </Button>
                  </Form>
                </Card>

                {lastDispense && (
                  <Alert
                    type="success"
                    showIcon
                    message={`Dispensed ${lastDispense.dispenseNumber} — Grand Total ₹${lastDispense.grandTotal} (GST ₹${lastDispense.totalGst})`}
                    description={lastDispense.allocations
                      .map((a) => `${a.drugName} [Batch ${a.batchNumber}, Exp ${a.expiryDate}] x ${a.quantity} = ₹${a.lineTotal}`)
                      .join(' | ')}
                  />
                )}
              </Space>
            ),
          },
          {
            key: 'batches',
            label: `Batch Stock & Expiry (${batches.length})`,
            children: (
              <Table
                rowKey="publicId"
                dataSource={batches}
                columns={[
                  { title: 'Medicine', dataIndex: 'brandName' },
                  { title: 'Schedule', dataIndex: 'scheduleCategory', render: (s: string) => <Tag color={s === 'H1' || s === 'X' ? 'red' : 'blue'}>{s}</Tag> },
                  { title: 'Batch #', dataIndex: 'batchNumber' },
                  {
                    title: 'Expiry Date',
                    render: (_, r: BatchStockItem) => (
                      <Tag color={r.expiringSoon ? 'orange' : 'green'}>{r.expiryDate}{r.expiringSoon ? ' (Expiring Soon)' : ''}</Tag>
                    ),
                  },
                  { title: 'MRP (₹)', dataIndex: 'mrp' },
                  { title: 'GST %', dataIndex: 'gstRate' },
                  { title: 'Available Qty', dataIndex: 'qtyAvailable' },
                ]}
              />
            ),
          },
          {
            key: 'catalog',
            label: `Drug Master (${drugs.length})`,
            children: (
              <Table
                rowKey="publicId"
                dataSource={drugs}
                columns={[
                  { title: 'SKU', dataIndex: 'sku' },
                  { title: 'Brand', dataIndex: 'brandName' },
                  { title: 'Composition', dataIndex: 'genericComposition' },
                  { title: 'HSN', dataIndex: 'hsnCode' },
                  { title: 'GST %', dataIndex: 'gstRate' },
                  { title: 'Schedule', dataIndex: 'scheduleCategory', render: (s: string) => <Tag>{s}</Tag> },
                  {
                    title: 'Stock',
                    render: (_, d: DrugItem) => (
                      <Tag color={d.totalAvailableStock <= d.reorderLevel ? 'red' : 'green'}>
                        {d.totalAvailableStock}
                      </Tag>
                    ),
                  },
                ]}
              />
            ),
          },
          {
            key: 'h1',
            label: `Schedule H / H1 / X Register (${h1Entries.length})`,
            children: (
              <Table
                rowKey={(r) => `${r.dispenseNumber}-${r.batchNumber}`}
                dataSource={h1Entries}
                columns={[
                  { title: 'Dispense #', dataIndex: 'dispenseNumber' },
                  { title: 'Patient / Customer', dataIndex: 'patientOrCustomer' },
                  { title: 'Prescribing Doctor', dataIndex: 'prescribingDoctorName' },
                  { title: 'Medicine', dataIndex: 'drugName' },
                  { title: 'Schedule', dataIndex: 'scheduleCategory', render: (s: string) => <Tag color="red">{s}</Tag> },
                  { title: 'Batch #', dataIndex: 'batchNumber' },
                  { title: 'Qty', dataIndex: 'quantity' },
                ]}
              />
            ),
          },
        ]}
      />

      <Modal title="Receive Stock Batch (GRN)" open={grnOpen} onCancel={() => setGrnOpen(false)} onOk={() => grnForm.submit()} confirmLoading={grnMutation.isPending}>
        <Form form={grnForm} layout="vertical" onFinish={(vals) => grnMutation.mutate(vals)}>
          <Form.Item name="drugPublicId" label="Drug" rules={[{ required: true }]}>
            <Select options={drugs.map((d) => ({ value: d.publicId, label: `${d.brandName} (${d.sku})` }))} />
          </Form.Item>
          <Form.Item name="batchNumber" label="Batch Number" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="expiryDate" label="Expiry Date" rules={[{ required: true }]}><Input type="date" /></Form.Item>
          <Space>
            <Form.Item name="purchaseRate" label="Purchase Rate" rules={[{ required: true }]}><InputNumber min={0.1} /></Form.Item>
            <Form.Item name="mrp" label="MRP" rules={[{ required: true }]}><InputNumber min={0.1} /></Form.Item>
            <Form.Item name="sellingPrice" label="Selling Price" rules={[{ required: true }]}><InputNumber min={0.1} /></Form.Item>
            <Form.Item name="quantity" label="Quantity" rules={[{ required: true }]}><InputNumber min={1} /></Form.Item>
          </Space>
        </Form>
      </Modal>
    </Space>
  );
}
