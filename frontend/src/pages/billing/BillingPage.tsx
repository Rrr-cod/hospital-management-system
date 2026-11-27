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
import { CreditCardOutlined, DollarOutlined, FilePdfOutlined, PlusOutlined } from '@ant-design/icons';
import { billingApi, openPdfInNewTab, patientsApi } from '../../api/hmsApi';
import type { InvoiceRecord } from '../../types/hms';

export function BillingPage() {
  const queryClient = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);
  const [payTarget, setPayTarget] = useState<InvoiceRecord | null>(null);
  const [creditTarget, setCreditTarget] = useState<InvoiceRecord | null>(null);
  const [rzpOrder, setRzpOrder] = useState<{
    invoice: InvoiceRecord;
    razorpayOrderId: string;
    amountPaise: number;
    razorpayKeyId: string;
  } | null>(null);

  const [invForm] = Form.useForm();
  const [payForm] = Form.useForm();
  const [cnForm] = Form.useForm();

  const { data: invoices = [], isLoading } = useQuery({ queryKey: ['invoices'], queryFn: billingApi.listInvoices });
  const { data: services = [] } = useQuery({ queryKey: ['billing-services'], queryFn: billingApi.listServices });
  const { data: tariffs = [] } = useQuery({ queryKey: ['billing-tariffs'], queryFn: billingApi.listTariffs });
  const { data: gstSummary = [] } = useQuery({ queryKey: ['gst-summary'], queryFn: billingApi.gstSummary });
  const { data: patientsPage } = useQuery({ queryKey: ['patients-picker'], queryFn: () => patientsApi.search('', 0, 100) });

  const createMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => billingApi.createInvoice(payload),
    onSuccess: () => {
      message.success('Draft invoice created');
      setCreateOpen(false);
      invForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
    },
  });

  const finalizeMutation = useMutation({
    mutationFn: (id: string) => billingApi.finalizeInvoice(id),
    onSuccess: (inv) => {
      message.success(`Finalized ${inv.invoiceNumber}`);
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      queryClient.invalidateQueries({ queryKey: ['gst-summary'] });
    },
  });

  const payMutation = useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: Record<string, unknown> }) => billingApi.collectPayment(id, payload),
    onSuccess: () => {
      message.success('Payment recorded');
      setPayTarget(null);
      payForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      queryClient.invalidateQueries({ queryKey: ['gst-summary'] });
    },
  });

  const creditMutation = useMutation({
    mutationFn: ({ id, payload }: { id: string; payload: Record<string, unknown> }) => billingApi.issueCreditNote(id, payload),
    onSuccess: () => {
      message.success('Credit note issued');
      setCreditTarget(null);
      cnForm.resetFields();
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      queryClient.invalidateQueries({ queryKey: ['gst-summary'] });
    },
  });

  const handleStartRazorpay = async (inv: InvoiceRecord) => {
    try {
      const order = await billingApi.createRazorpayOrder(inv.publicId);
      setRzpOrder({
        invoice: inv,
        razorpayOrderId: order.razorpayOrderId,
        amountPaise: order.amountPaise,
        razorpayKeyId: order.razorpayKeyId,
      });
    } catch {
      message.error('Failed to initiate Razorpay order');
    }
  };

  const handleCompleteRazorpay = async () => {
    if (!rzpOrder) return;
    try {
      await billingApi.verifyRazorpayPayment(rzpOrder.invoice.publicId, {
        razorpayOrderId: rzpOrder.razorpayOrderId,
        razorpayPaymentId: 'pay_sim_' + Date.now(),
        razorpaySignature: 'test_sig_ok',
        amount: rzpOrder.amountPaise / 100,
      });
      message.success('Razorpay payment verified & captured!');
      setRzpOrder(null);
      queryClient.invalidateQueries({ queryKey: ['invoices'] });
      queryClient.invalidateQueries({ queryKey: ['gst-summary'] });
    } catch {
      message.error('Razorpay verification failed');
    }
  };

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Billing, India GST &amp; Payments
        </Typography.Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setCreateOpen(true)}>
          New Invoice
        </Button>
      </div>

      <Tabs
        items={[
          {
            key: 'invoices',
            label: `Invoices (${invoices.length})`,
            children: (
              <Table
                rowKey="publicId"
                loading={isLoading}
                dataSource={invoices}
                columns={[
                  { title: 'Invoice #', render: (_, r: InvoiceRecord) => r.invoiceNumber ?? <Tag>DRAFT</Tag> },
                  { title: 'Patient', render: (_, r: InvoiceRecord) => `${r.patientName} (${r.patientUhid})` },
                  { title: 'Type', dataIndex: 'invoiceType' },
                  { title: 'Total (₹)', dataIndex: 'totalAmount' },
                  { title: 'GST (₹)', render: (_, r: InvoiceRecord) => (r.cgstAmount + r.sgstAmount).toFixed(2) },
                  { title: 'Paid (₹)', dataIndex: 'paidAmount' },
                  { title: 'Due (₹)', dataIndex: 'balanceDue' },
                  {
                    title: 'Status',
                    dataIndex: 'status',
                    render: (s: string) => (
                      <Tag color={s === 'PAID' ? 'green' : s === 'VOIDED_BY_CREDIT_NOTE' ? 'red' : 'blue'}>{s}</Tag>
                    ),
                  },
                  {
                    title: 'Actions',
                    render: (_, r: InvoiceRecord) => (
                      <Space>
                        {r.status === 'DRAFT' && (
                          <Button size="small" onClick={() => finalizeMutation.mutate(r.publicId)}>
                            Finalize
                          </Button>
                        )}
                        {r.status !== 'PAID' && r.status !== 'VOIDED_BY_CREDIT_NOTE' && (
                          <>
                            <Button
                              size="small"
                              type="primary"
                              icon={<DollarOutlined />}
                              onClick={() => {
                                setPayTarget(r);
                                payForm.setFieldsValue({ paymentMode: 'UPI', amount: r.balanceDue || r.patientPayableAmount });
                              }}
                            >
                              Collect
                            </Button>
                            <Button
                              size="small"
                              icon={<CreditCardOutlined />}
                              onClick={() => handleStartRazorpay(r)}
                            >
                              Razorpay
                            </Button>
                          </>
                        )}
                        <Button size="small" icon={<FilePdfOutlined />} onClick={() => openPdfInNewTab(`/billing/invoices/${r.publicId}/pdf`)}>
                          PDF
                        </Button>
                        {r.status !== 'DRAFT' && r.status !== 'VOIDED_BY_CREDIT_NOTE' && (
                          <Button size="small" danger onClick={() => setCreditTarget(r)}>
                            Credit Note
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
            key: 'gst',
            label: 'GSTR HSN / SAC Summary',
            children: (
              <Table
                rowKey={(r) => `${r.sacHsnCode}-${r.gstRate}`}
                dataSource={gstSummary}
                columns={[
                  { title: 'SAC / HSN Code', dataIndex: 'sacHsnCode' },
                  { title: 'GST Rate (%)', dataIndex: 'gstRate' },
                  { title: 'Taxable Value (₹)', dataIndex: 'taxableValue' },
                  { title: 'CGST (₹)', dataIndex: 'cgstAmount' },
                  { title: 'SGST (₹)', dataIndex: 'sgstAmount' },
                  { title: 'Total (₹)', dataIndex: 'totalValue' },
                ]}
              />
            ),
          },
        ]}
      />

      <Modal title="Create Invoice" open={createOpen} onCancel={() => setCreateOpen(false)} onOk={() => invForm.submit()} confirmLoading={createMutation.isPending}>
        <Form
          form={invForm}
          layout="vertical"
          initialValues={{ invoiceType: 'OPD', quantity: 1, discountAmount: 0, payerShareAmount: 0 }}
          onFinish={(v) => {
            createMutation.mutate({
              patientPublicId: v.patientPublicId,
              tariffPublicId: v.tariffPublicId || null,
              invoiceType: v.invoiceType,
              payerShareAmount: v.payerShareAmount ?? 0,
              items: [
                {
                  servicePublicId: v.servicePublicId,
                  itemType: 'SERVICE',
                  quantity: v.quantity,
                  discountAmount: v.discountAmount ?? 0,
                },
              ],
            });
          }}
        >
          <Form.Item name="patientPublicId" label="Patient" rules={[{ required: true }]}>
            <Select showSearch optionFilterProp="label" options={(patientsPage?.items ?? []).map((p) => ({ value: p.publicId, label: `${p.fullName} (${p.uhid})` }))} />
          </Form.Item>
          <Form.Item name="tariffPublicId" label="Payer / Tariff Rate Card">
            <Select allowClear options={tariffs.map((t) => ({ value: t.publicId, label: `${t.name} (${t.payerType})` }))} />
          </Form.Item>
          <Form.Item name="servicePublicId" label="Service / Procedure" rules={[{ required: true }]}>
            <Select options={services.map((s) => ({ value: s.publicId, label: `${s.name} — ₹${s.basePrice} (GST ${s.gstRate}%)` }))} />
          </Form.Item>
          <Space>
            <Form.Item name="quantity" label="Qty" rules={[{ required: true }]}><InputNumber min={1} /></Form.Item>
            <Form.Item name="discountAmount" label="Discount (₹)"><InputNumber min={0} /></Form.Item>
            <Form.Item name="payerShareAmount" label="Insurance/TPA Split (₹)"><InputNumber min={0} /></Form.Item>
          </Space>
        </Form>
      </Modal>

      <Modal
        title={payTarget ? `Collect Payment — Due ₹${payTarget.balanceDue}` : 'Collect Payment'}
        open={!!payTarget}
        onCancel={() => setPayTarget(null)}
        onOk={() => payForm.submit()}
        confirmLoading={payMutation.isPending}
      >
        <Form form={payForm} layout="vertical" onFinish={(v) => payTarget && payMutation.mutate({ id: payTarget.publicId, payload: v })}>
          <Form.Item name="paymentMode" label="Payment Mode" rules={[{ required: true }]}>
            <Select options={['CASH', 'UPI', 'CARD', 'RAZORPAY', 'NET_BANKING'].map((m) => ({ value: m, label: m }))} />
          </Form.Item>
          <Form.Item name="amount" label="Amount (INR)" rules={[{ required: true }]}><InputNumber min={1} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="externalReference" label="UPI Ref / Razorpay Payment ID"><Input /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title="Issue Credit Note / Refund"
        open={!!creditTarget}
        onCancel={() => setCreditTarget(null)}
        onOk={() => cnForm.submit()}
        confirmLoading={creditMutation.isPending}
      >
        <Form form={cnForm} layout="vertical" initialValues={{ refundMode: 'UPI', refundAmount: creditTarget?.paidAmount ?? 0 }} onFinish={(v) => creditTarget && creditMutation.mutate({ id: creditTarget.publicId, payload: v })}>
          <Form.Item name="reason" label="Reason" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="refundMode" label="Refund Mode" rules={[{ required: true }]}>
            <Select options={['CASH', 'UPI', 'RAZORPAY_REFUND', 'CREDIT_ADJUSTMENT'].map((m) => ({ value: m, label: m }))} />
          </Form.Item>
          <Form.Item name="refundAmount" label="Refund Amount (INR)" rules={[{ required: true }]}><InputNumber min={1} style={{ width: '100%' }} /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title="Razorpay Checkout"
        open={!!rzpOrder}
        onCancel={() => setRzpOrder(null)}
        onOk={handleCompleteRazorpay}
        okText="Simulate UPI / Card Success & Verify"
      >
        {rzpOrder && (
          <Space direction="vertical" style={{ width: '100%' }}>
            <Typography.Text>Order ID: <Tag color="blue">{rzpOrder.razorpayOrderId}</Tag></Typography.Text>
            <Typography.Text>Key ID: <Tag>{rzpOrder.razorpayKeyId}</Tag></Typography.Text>
            <Typography.Title level={4} style={{ margin: 0 }}>
              Amount: ₹{(rzpOrder.amountPaise / 100).toFixed(2)} INR
            </Typography.Title>
          </Space>
        )}
      </Modal>
    </Space>
  );
}
