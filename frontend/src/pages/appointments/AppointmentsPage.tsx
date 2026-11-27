import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import {
  Button,
  Card,
  Col,
  DatePicker,
  Form,
  Input,
  Modal,
  Row,
  Select,
  Space,
  Table,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd';
import { CheckCircleOutlined, PlayCircleOutlined, PlusOutlined } from '@ant-design/icons';
import dayjs from 'dayjs';
import { appointmentsApi, clinicalApi, patientsApi } from '../../api/hmsApi';
import type { AppointmentItem, QueueEntry } from '../../types/hms';

export function AppointmentsPage() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const [selectedDate, setSelectedDate] = useState(dayjs().format('YYYY-MM-DD'));
  const [selectedDoctorId, setSelectedDoctorId] = useState<string | undefined>();
  const [bookOpen, setBookOpen] = useState(false);
  const [selectedSlot, setSelectedSlot] = useState<string | null>(null);
  const [form] = Form.useForm();

  const { data: doctors = [] } = useQuery({ queryKey: ['doctors'], queryFn: appointmentsApi.listDoctors });
  const { data: patientsPage } = useQuery({ queryKey: ['patients-picker'], queryFn: () => patientsApi.search('', 0, 100) });

  const effectiveDoctor = selectedDoctorId ?? doctors[0]?.publicId;

  const { data: slots = [] } = useQuery({
    queryKey: ['slots', effectiveDoctor, selectedDate],
    queryFn: () => appointmentsApi.getSlots(effectiveDoctor!, selectedDate),
    enabled: !!effectiveDoctor,
  });

  const { data: appointments = [], isLoading: apptsLoading } = useQuery({
    queryKey: ['appointments', selectedDate],
    queryFn: () => appointmentsApi.listForDate(selectedDate),
  });

  const { data: queue = [], isLoading: queueLoading } = useQuery({
    queryKey: ['opd-queue', selectedDate],
    queryFn: () => appointmentsApi.getQueue(selectedDate),
  });

  const bookMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => appointmentsApi.book(payload),
    onSuccess: (res) => {
      message.success(res.tokenNumber ? `Walk-in checked in — Token #${res.tokenNumber}` : 'Appointment booked');
      queryClient.invalidateQueries({ queryKey: ['appointments'] });
      queryClient.invalidateQueries({ queryKey: ['slots'] });
      queryClient.invalidateQueries({ queryKey: ['opd-queue'] });
      setBookOpen(false);
      form.resetFields();
    },
    onError: (err: unknown) => {
      const detail = (err as { response?: { data?: { detail?: string } } })?.response?.data?.detail;
      message.error(detail ?? 'Booking failed');
    },
  });

  const statusMutation = useMutation({
    mutationFn: ({ id, status }: { id: string; status: string }) => appointmentsApi.updateStatus(id, status),
    onSuccess: () => {
      message.success('Appointment status updated');
      queryClient.invalidateQueries({ queryKey: ['appointments'] });
      queryClient.invalidateQueries({ queryKey: ['opd-queue'] });
      queryClient.invalidateQueries({ queryKey: ['slots'] });
    },
  });

  const queueMutation = useMutation({
    mutationFn: ({ id, queueStatus }: { id: string; queueStatus: string }) =>
      appointmentsApi.updateQueueStatus(id, queueStatus),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['opd-queue'] });
      queryClient.invalidateQueries({ queryKey: ['appointments'] });
    },
  });

  const startConsultationMutation = useMutation({
    mutationFn: (q: QueueEntry) =>
      clinicalApi.startEncounter({
        patientPublicId: q.patientPublicId,
        doctorPublicId: q.doctorPublicId,
        appointmentPublicId: q.appointmentPublicId,
        encounterType: 'OPD',
        mlc: false,
      }),
    onSuccess: (enc) => {
      queueMutation.mutate({ id: enc.publicId, queueStatus: 'IN_ROOM' });
      navigate(`/clinical?encounter=${enc.publicId}`);
    },
  });

  const apptColumns = [
    { title: 'Slot', render: (_: unknown, r: AppointmentItem) => `${r.slotStartTime.slice(0, 5)} - ${r.slotEndTime.slice(0, 5)}` },
    { title: 'Token', dataIndex: 'tokenNumber', render: (t: number | null) => (t ? <Tag color="purple">#{t}</Tag> : '—') },
    { title: 'Patient', render: (_: unknown, r: AppointmentItem) => `${r.patientName} (${r.patientUhid})` },
    { title: 'Doctor', dataIndex: 'doctorName' },
    { title: 'Type', dataIndex: 'bookingType', render: (t: string) => <Tag>{t}</Tag> },
    {
      title: 'Status',
      dataIndex: 'status',
      render: (s: string) => <Tag color={s === 'COMPLETED' ? 'green' : s === 'CANCELLED' ? 'red' : 'blue'}>{s}</Tag>,
    },
    {
      title: 'Actions',
      render: (_: unknown, r: AppointmentItem) => (
        <Space>
          {r.status === 'BOOKED' && (
            <Button size="small" type="primary" onClick={() => statusMutation.mutate({ id: r.publicId, status: 'CHECKED_IN' })}>
              Check In
            </Button>
          )}
          {r.status === 'BOOKED' && (
            <Button size="small" danger onClick={() => statusMutation.mutate({ id: r.publicId, status: 'CANCELLED' })}>
              Cancel
            </Button>
          )}
        </Space>
      ),
    },
  ];

  const queueColumns = [
    { title: 'Token', dataIndex: 'tokenNumber', render: (t: number) => <Tag color="geekblue">#{t}</Tag> },
    { title: 'Patient', render: (_: unknown, r: QueueEntry) => `${r.patientName} (${r.patientUhid})` },
    { title: 'Doctor', dataIndex: 'doctorName' },
    { title: 'Priority', dataIndex: 'priority', render: (p: string) => <Tag color={p === 'EMERGENCY' ? 'red' : 'default'}>{p}</Tag> },
    { title: 'Queue Status', dataIndex: 'queueStatus', render: (s: string) => <Tag color="cyan">{s}</Tag> },
    {
      title: 'Queue Controls',
      render: (_: unknown, r: QueueEntry) => (
        <Space>
          <Button size="small" onClick={() => queueMutation.mutate({ id: r.appointmentPublicId, queueStatus: 'CALLED' })}>
            Call
          </Button>
          <Button
            size="small"
            type="primary"
            icon={<PlayCircleOutlined />}
            onClick={() => startConsultationMutation.mutate(r)}
          >
            Consult
          </Button>
          <Button
            size="small"
            icon={<CheckCircleOutlined />}
            onClick={() => queueMutation.mutate({ id: r.appointmentPublicId, queueStatus: 'DONE' })}
          >
            Done
          </Button>
        </Space>
      ),
    },
  ];

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          Appointments &amp; Live OPD Token Queue
        </Typography.Title>
        <Space>
          <DatePicker
            value={dayjs(selectedDate)}
            allowClear={false}
            onChange={(d) => d && setSelectedDate(d.format('YYYY-MM-DD'))}
          />
          <Select
            style={{ width: 240 }}
            placeholder="Select Doctor"
            value={effectiveDoctor}
            onChange={setSelectedDoctorId}
            options={doctors.map((d) => ({ value: d.publicId, label: `${d.fullName} (₹${d.consultationFee})` }))}
          />
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => {
              setSelectedSlot(null);
              form.setFieldsValue({ bookingType: 'SCHEDULED', doctorPublicId: effectiveDoctor });
              setBookOpen(true);
            }}
          >
            Book Appointment
          </Button>
        </Space>
      </div>

      <Tabs
        items={[
          {
            key: 'appointments',
            label: `Appointments & Slots (${appointments.length})`,
            children: (
              <Space direction="vertical" size="middle" style={{ width: '100%' }}>
                <Card size="small" title="Available Slots (Click a free slot to book)">
                  <Row gutter={[8, 8]}>
                    {slots.map((s) => (
                      <Col key={s.startTime}>
                        <Button
                          size="small"
                          type={s.available ? 'default' : 'dashed'}
                          disabled={!s.available}
                          onClick={() => {
                            setSelectedSlot(s.startTime);
                            form.setFieldsValue({
                              bookingType: 'SCHEDULED',
                              doctorPublicId: effectiveDoctor,
                              slotStartTime: s.startTime,
                            });
                            setBookOpen(true);
                          }}
                        >
                          {s.startTime.slice(0, 5)}
                        </Button>
                      </Col>
                    ))}
                    {slots.length === 0 && <Typography.Text type="secondary">No active schedule for selected date.</Typography.Text>}
                  </Row>
                </Card>
                <Table rowKey="publicId" loading={apptsLoading} columns={apptColumns} dataSource={appointments} />
              </Space>
            ),
          },
          {
            key: 'queue',
            label: `Live OPD Queue (${queue.length})`,
            children: <Table rowKey="appointmentPublicId" loading={queueLoading} columns={queueColumns} dataSource={queue} />,
          },
        ]}
      />

      <Modal
        title="Book Appointment / Walk-in"
        open={bookOpen}
        onCancel={() => setBookOpen(false)}
        onOk={() => form.submit()}
        confirmLoading={bookMutation.isPending}
      >
        <Form
          form={form}
          layout="vertical"
          initialValues={{ bookingType: 'SCHEDULED', slotStartTime: selectedSlot ?? '10:00:00' }}
          onFinish={(vals) => {
            bookMutation.mutate({
              patientPublicId: vals.patientPublicId,
              doctorPublicId: vals.doctorPublicId,
              appointmentDate: selectedDate,
              slotStartTime: vals.slotStartTime.length === 5 ? vals.slotStartTime + ':00' : vals.slotStartTime,
              bookingType: vals.bookingType,
              chiefComplaint: vals.chiefComplaint,
            });
          }}
        >
          <Form.Item name="patientPublicId" label="Patient" rules={[{ required: true }]}>
            <Select
              showSearch
              optionFilterProp="label"
              options={(patientsPage?.items ?? []).map((p) => ({
                value: p.publicId,
                label: `${p.fullName} (${p.uhid})`,
              }))}
            />
          </Form.Item>
          <Form.Item name="doctorPublicId" label="Doctor" rules={[{ required: true }]}>
            <Select options={doctors.map((d) => ({ value: d.publicId, label: `${d.fullName} — ${d.specialization}` }))} />
          </Form.Item>
          <Space style={{ width: '100%' }}>
            <Form.Item name="bookingType" label="Booking Type" rules={[{ required: true }]} style={{ width: 170 }}>
              <Select
                options={[
                  { value: 'SCHEDULED', label: 'Scheduled' },
                  { value: 'WALK_IN', label: 'Walk-in (Auto Token)' },
                  { value: 'FOLLOW_UP', label: 'Follow-up' },
                  { value: 'EMERGENCY', label: 'Emergency' },
                ]}
              />
            </Form.Item>
            <Form.Item name="slotStartTime" label="Start Time (HH:mm:ss)" rules={[{ required: true }]} style={{ flex: 1 }}>
              <Input placeholder="10:30:00" />
            </Form.Item>
          </Space>
          <Form.Item name="chiefComplaint" label="Chief Complaint">
            <Input.TextArea rows={2} />
          </Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
