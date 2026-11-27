import { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import {
  Alert,
  Button,
  Card,
  Col,
  Descriptions,
  Divider,
  Drawer,
  Form,
  Input,
  InputNumber,
  Modal,
  Row,
  Select,
  Space,
  Switch,
  Table,
  Tabs,
  Tag,
  Typography,
  message,
} from 'antd';
import { FilePdfOutlined, LockOutlined, PlusOutlined } from '@ant-design/icons';
import { appointmentsApi, clinicalApi, openPdfInNewTab, patientsApi } from '../../api/hmsApi';
import type { BedBoardItem, PrescriptionItemDto } from '../../types/hms';

export function ClinicalPage() {
  const queryClient = useQueryClient();
  const [searchParams] = useSearchParams();
  const [selectedEncounterId, setSelectedEncounterId] = useState<string | null>(searchParams.get('encounter'));
  const [startModalOpen, setStartModalOpen] = useState(false);
  const [admitBed, setAdmitBed] = useState<BedBoardItem | null>(null);
  const [notesDrawerAdmId, setNotesDrawerAdmId] = useState<string | null>(null);
  const [dischargeAdmId, setDischargeAdmId] = useState<string | null>(null);
  const [addendumOpen, setAddendumOpen] = useState(false);

  const [icdQuery, setIcdQuery] = useState('');
  const [selectedDiagnoses, setSelectedDiagnoses] = useState<Array<{ icd10Code?: string; diagnosisText: string; diagnosisType: string }>>([]);
  const [rxItems, setRxItems] = useState<PrescriptionItemDto[]>([]);

  const [startForm] = Form.useForm();
  const [vitalsForm] = Form.useForm();
  const [notesForm] = Form.useForm();
  const [rxItemForm] = Form.useForm();
  const [admitForm] = Form.useForm();
  const [nurseForm] = Form.useForm();
  const [dischargeForm] = Form.useForm();
  const [addendumForm] = Form.useForm();

  const { data: encounters = [] } = useQuery({ queryKey: ['encounters'], queryFn: () => clinicalApi.listEncounters() });
  const { data: patientsPage } = useQuery({ queryKey: ['patients-picker'], queryFn: () => patientsApi.search('', 0, 100) });
  const { data: doctors = [] } = useQuery({ queryKey: ['doctors'], queryFn: appointmentsApi.listDoctors });
  const { data: icdResults = [] } = useQuery({
    queryKey: ['icd10', icdQuery],
    queryFn: () => clinicalApi.searchIcd10(icdQuery),
  });
  const { data: bedBoard = [] } = useQuery({ queryKey: ['ipd-beds'], queryFn: clinicalApi.getBedBoard });
  const { data: admissions = [] } = useQuery({ queryKey: ['ipd-admissions'], queryFn: clinicalApi.listAdmissions });
  const { data: nursingNotes = [] } = useQuery({
    queryKey: ['nursing-notes', notesDrawerAdmId],
    queryFn: () => clinicalApi.listNursingNotes(notesDrawerAdmId!),
    enabled: !!notesDrawerAdmId,
  });

  const activeEncounter = encounters.find((e) => e.publicId === selectedEncounterId) ?? encounters[0] ?? null;

  useEffect(() => {
    if (activeEncounter) {
      notesForm.setFieldsValue({
        chiefComplaints: activeEncounter.chiefComplaints ?? '',
        clinicalExamination: activeEncounter.clinicalExamination ?? '',
        clinicalNotes: activeEncounter.clinicalNotes ?? '',
        advice: activeEncounter.advice ?? '',
      });
      setSelectedDiagnoses(activeEncounter.diagnoses.map((d) => ({ icd10Code: d.icd10Code ?? undefined, diagnosisText: d.diagnosisText, diagnosisType: d.diagnosisType })));
      setRxItems(activeEncounter.prescription?.items ?? []);
    }
  }, [activeEncounter?.publicId]);

  const startMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => clinicalApi.startEncounter(payload),
    onSuccess: (enc) => {
      message.success('Consultation started');
      queryClient.invalidateQueries({ queryKey: ['encounters'] });
      setSelectedEncounterId(enc.publicId);
      setStartModalOpen(false);
    },
  });

  const vitalsMutation = useMutation({
    mutationFn: ({ id, vals }: { id: string; vals: Record<string, unknown> }) => clinicalApi.recordVitals(id, vals),
    onSuccess: () => {
      message.success('Vitals recorded');
      queryClient.invalidateQueries({ queryKey: ['encounters'] });
      vitalsForm.resetFields();
    },
  });

  const saveNotesMutation = useMutation({
    mutationFn: async (vals: Record<string, unknown>) => {
      if (!activeEncounter) return;
      await clinicalApi.updateNotes(activeEncounter.publicId, { ...vals, diagnoses: selectedDiagnoses });
      if (rxItems.length > 0) {
        await clinicalApi.upsertPrescription(activeEncounter.publicId, {
          generalInstructions: vals.advice || '',
          items: rxItems,
        });
      }
    },
    onSuccess: () => {
      message.success('Clinical notes & e-Prescription saved');
      queryClient.invalidateQueries({ queryKey: ['encounters'] });
    },
  });

  const signLockMutation = useMutation({
    mutationFn: (id: string) => clinicalApi.signLock(id),
    onSuccess: () => {
      message.success('Encounter & e-Prescription signed and locked');
      queryClient.invalidateQueries({ queryKey: ['encounters'] });
    },
  });

  const addendumMutation = useMutation({
    mutationFn: ({ id, vals }: { id: string; vals: { reason: string; addendumText: string } }) =>
      clinicalApi.addAddendum(id, vals),
    onSuccess: () => {
      message.success('Addendum appended');
      queryClient.invalidateQueries({ queryKey: ['encounters'] });
      setAddendumOpen(false);
      addendumForm.resetFields();
    },
  });

  const admitMutation = useMutation({
    mutationFn: (payload: Record<string, unknown>) => clinicalApi.admitPatient(payload),
    onSuccess: () => {
      message.success('Patient admitted to IPD bed');
      queryClient.invalidateQueries({ queryKey: ['ipd-beds'] });
      queryClient.invalidateQueries({ queryKey: ['ipd-admissions'] });
      setAdmitBed(null);
      admitForm.resetFields();
    },
  });

  const nurseMutation = useMutation({
    mutationFn: ({ id, vals }: { id: string; vals: { shift: string; noteText: string } }) =>
      clinicalApi.addNursingNote(id, vals),
    onSuccess: () => {
      message.success('Nursing note added');
      queryClient.invalidateQueries({ queryKey: ['nursing-notes', notesDrawerAdmId] });
      nurseForm.resetFields();
    },
  });

  const dischargeMutation = useMutation({
    mutationFn: ({ id, vals }: { id: string; vals: Record<string, unknown> }) => clinicalApi.discharge(id, vals),
    onSuccess: () => {
      message.success('Patient discharged & bed released');
      queryClient.invalidateQueries({ queryKey: ['ipd-beds'] });
      queryClient.invalidateQueries({ queryKey: ['ipd-admissions'] });
      setDischargeAdmId(null);
      dischargeForm.resetFields();
    },
  });

  const isLocked = activeEncounter?.status === 'SIGNED_LOCKED';

  return (
    <Space direction="vertical" size="large" style={{ width: '100%' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
        <Typography.Title level={4} style={{ margin: 0 }}>
          OPD Consultation, EMR &amp; IPD Ward Management
        </Typography.Title>
        <Button type="primary" icon={<PlusOutlined />} onClick={() => setStartModalOpen(true)}>
          Start OPD / ER Consultation
        </Button>
      </div>

      <Tabs
        items={[
          {
            key: 'opd',
            label: `OPD Consultation & e-Rx (${encounters.length})`,
            children: (
              <Row gutter={16}>
                <Col xs={24} lg={7}>
                  <Card size="small" title="Recent Encounters">
                    <Space direction="vertical" style={{ width: '100%' }}>
                      {encounters.map((e) => (
                        <Card
                          key={e.publicId}
                          size="small"
                          hoverable
                          style={{
                            borderColor: activeEncounter?.publicId === e.publicId ? 'var(--hms-teal)' : undefined,
                            background: activeEncounter?.publicId === e.publicId ? 'rgba(20, 184, 166, 0.14)' : undefined,
                          }}
                          onClick={() => setSelectedEncounterId(e.publicId)}
                        >
                          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                            <strong>{e.patientName}</strong>
                            <Tag color={e.status === 'SIGNED_LOCKED' ? 'green' : 'blue'}>{e.status}</Tag>
                          </div>
                          <Typography.Text type="secondary" style={{ fontSize: 12 }}>
                            {e.patientUhid} • {e.doctorName}
                          </Typography.Text>
                        </Card>
                      ))}
                      {encounters.length === 0 && <Typography.Text type="secondary">No encounters yet. Start one above.</Typography.Text>}
                    </Space>
                  </Card>
                </Col>

                <Col xs={24} lg={17}>
                  {activeEncounter ? (
                    <Space direction="vertical" size="middle" style={{ width: '100%' }}>
                      <Card size="small">
                        <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
                          <div>
                            <Typography.Title level={5} style={{ margin: 0 }}>
                              {activeEncounter.patientName} ({activeEncounter.patientUhid})
                            </Typography.Title>
                            <Typography.Text type="secondary">
                              {activeEncounter.doctorName} • {activeEncounter.encounterType}
                            </Typography.Text>
                          </div>
                          <Space>
                            {activeEncounter.prescription && (
                              <Button
                                icon={<FilePdfOutlined />}
                                onClick={() => openPdfInNewTab(`/prescriptions/${activeEncounter.prescription!.publicId}/pdf`)}
                              >
                                Print e-Rx PDF
                              </Button>
                            )}
                            {!isLocked ? (
                              <Button
                                type="primary"
                                icon={<LockOutlined />}
                                loading={signLockMutation.isPending}
                                onClick={() => signLockMutation.mutate(activeEncounter.publicId)}
                              >
                                Sign &amp; Lock
                              </Button>
                            ) : (
                              <Button onClick={() => setAddendumOpen(true)}>Add Addendum</Button>
                            )}
                          </Space>
                        </div>
                      </Card>

                      {isLocked && (
                        <Alert
                          type="success"
                          showIcon
                          message="Encounter Signed & Locked"
                          description="Clinical notes are immutable for legal compliance. Use Add Addendum for post-sign updates."
                        />
                      )}

                      <Card size="small" title="Vitals & BMI">
                        <Form
                          form={vitalsForm}
                          layout="inline"
                          onFinish={(vals) => vitalsMutation.mutate({ id: activeEncounter.publicId, vals })}
                        >
                          <Form.Item name="systolicBp"><InputNumber placeholder="Sys BP" min={50} max={260} /></Form.Item>
                          <Form.Item name="diastolicBp"><InputNumber placeholder="Dia BP" min={30} max={180} /></Form.Item>
                          <Form.Item name="pulseBpm"><InputNumber placeholder="Pulse" min={30} max={220} /></Form.Item>
                          <Form.Item name="temperatureCelsius"><InputNumber placeholder="Temp °C" step={0.1} /></Form.Item>
                          <Form.Item name="spo2Percent"><InputNumber placeholder="SpO2 %" min={50} max={100} /></Form.Item>
                          <Form.Item name="weightKg"><InputNumber placeholder="Wt (kg)" step={0.5} /></Form.Item>
                          <Form.Item name="heightCm"><InputNumber placeholder="Ht (cm)" /></Form.Item>
                          <Button type="primary" htmlType="submit" loading={vitalsMutation.isPending}>
                            Record
                          </Button>
                        </Form>
                        {activeEncounter.vitals.length > 0 && (
                          <div style={{ marginTop: 10 }}>
                            {activeEncounter.vitals.map((v) => (
                              <Tag key={v.id} color="cyan">
                                BP {v.systolicBp}/{v.diastolicBp} • Pulse {v.pulseBpm} • Temp {v.temperatureCelsius}°C • SpO₂ {v.spo2Percent}% • BMI {v.bmi ?? '—'}
                              </Tag>
                            ))}
                          </div>
                        )}
                      </Card>

                      <Card size="small" title="Clinical Notes, ICD-10 Diagnosis & e-Prescription">
                        <Form
                          form={notesForm}
                          layout="vertical"
                          onFinish={(vals) => saveNotesMutation.mutate(vals)}
                          disabled={isLocked}
                        >
                          <Row gutter={12}>
                            <Col span={12}>
                              <Form.Item name="chiefComplaints" label="Chief Complaints">
                                <Input.TextArea rows={2} />
                              </Form.Item>
                            </Col>
                            <Col span={12}>
                              <Form.Item name="clinicalExamination" label="Clinical Examination">
                                <Input.TextArea rows={2} />
                              </Form.Item>
                            </Col>
                          </Row>

                          <Form.Item label="Add ICD-10 Diagnosis">
                            <Select
                              showSearch
                              placeholder="Search ICD-10 (e.g. Fever, Dengue, Diabetes)..."
                              filterOption={false}
                              onSearch={setIcdQuery}
                              onSelect={(_, opt: { label: string; value: string }) => {
                                setSelectedDiagnoses((prev) => [
                                  ...prev,
                                  { icd10Code: opt.value, diagnosisText: opt.label, diagnosisType: 'PRIMARY' },
                                ]);
                              }}
                              options={icdResults.map((c) => ({ value: c.code, label: `${c.code} — ${c.shortDescription}` }))}
                            />
                            <div style={{ marginTop: 8 }}>
                              {selectedDiagnoses.map((d, idx) => (
                                <Tag
                                  key={idx}
                                  closable={!isLocked}
                                  color="geekblue"
                                  onClose={() => setSelectedDiagnoses((prev) => prev.filter((_, i) => i !== idx))}
                                >
                                  {d.diagnosisText}
                                </Tag>
                              ))}
                            </div>
                          </Form.Item>

                          <Form.Item name="advice" label="General Advice / Follow-up">
                            <Input.TextArea rows={2} />
                          </Form.Item>

                          <Divider orientation="left">e-Prescription Medicines</Divider>
                          {!isLocked && (
                            <Space wrap style={{ marginBottom: 12 }}>
                              <Form
                                form={rxItemForm}
                                layout="inline"
                                initialValues={{ dosage: '1 Tab', frequency: '1-0-1', route: 'ORAL', timing: 'AFTER_FOOD', durationDays: 5, quantityPrescribed: 10 }}
                              >
                                <Form.Item name="drugNameDisplay" rules={[{ required: true }]}>
                                  <Input placeholder="Medicine (e.g. Dolo 650mg)" style={{ width: 200 }} />
                                </Form.Item>
                                <Form.Item name="dosage"><Input placeholder="1 Tab" style={{ width: 85 }} /></Form.Item>
                                <Form.Item name="frequency">
                                  <Select style={{ width: 95 }} options={['1-0-1', '1-1-1', '1-0-0', '0-0-1', 'SOS'].map((f) => ({ value: f, label: f }))} />
                                </Form.Item>
                                <Form.Item name="timing">
                                  <Select style={{ width: 130 }} options={['AFTER_FOOD', 'BEFORE_FOOD', 'BEDTIME', 'ANYTIME'].map((t) => ({ value: t, label: t }))} />
                                </Form.Item>
                                <Form.Item name="durationDays"><InputNumber min={1} max={90} placeholder="Days" style={{ width: 70 }} /></Form.Item>
                                <Form.Item name="quantityPrescribed"><InputNumber min={1} max={200} placeholder="Qty" style={{ width: 70 }} /></Form.Item>
                                <Button
                                  onClick={() => {
                                    const vals = rxItemForm.getFieldsValue();
                                    if (!vals.drugNameDisplay) return;
                                    setRxItems((prev) => [...prev, { ...vals, route: 'ORAL' }]);
                                    rxItemForm.resetFields(['drugNameDisplay']);
                                  }}
                                >
                                  + Add Med
                                </Button>
                              </Form>
                            </Space>
                          )}

                          <Table
                            size="small"
                            rowKey={(_, idx) => String(idx)}
                            pagination={false}
                            dataSource={rxItems}
                            columns={[
                              { title: 'Medicine', dataIndex: 'drugNameDisplay' },
                              { title: 'Dosage', dataIndex: 'dosage' },
                              { title: 'Frequency', dataIndex: 'frequency' },
                              { title: 'Timing', dataIndex: 'timing' },
                              { title: 'Days', dataIndex: 'durationDays' },
                              { title: 'Qty', dataIndex: 'quantityPrescribed' },
                            ]}
                          />

                          {!isLocked && (
                            <Button type="primary" htmlType="submit" style={{ marginTop: 16 }} loading={saveNotesMutation.isPending}>
                              Save Clinical Sheet &amp; e-Rx
                            </Button>
                          )}
                        </Form>

                        {activeEncounter.addendums.length > 0 && (
                          <div style={{ marginTop: 16 }}>
                            <Divider>Clinical Addendums</Divider>
                            {activeEncounter.addendums.map((a) => (
                              <Alert key={a.id} type="info" message={a.reason} description={a.addendumText} style={{ marginBottom: 8 }} />
                            ))}
                          </div>
                        )}
                      </Card>
                    </Space>
                  ) : (
                    <Card>Select or start an OPD encounter to begin consultation.</Card>
                  )}
                </Col>
              </Row>
            ),
          },
          {
            key: 'ipd',
            label: `IPD Ward & Bed Board (${bedBoard.filter((b) => b.status === 'OCCUPIED').length}/${bedBoard.length} Occupied)`,
            children: (
              <Space direction="vertical" size="large" style={{ width: '100%' }}>
                <Row gutter={[12, 12]}>
                  {bedBoard.map((bed) => (
                    <Col xs={24} sm={12} md={8} lg={6} key={bed.publicId}>
                      <Card
                        size="small"
                        title={`${bed.wardName} — ${bed.bedNumber}`}
                        extra={
                          <Tag color={bed.status === 'AVAILABLE' ? 'green' : 'volcano'}>{bed.status}</Tag>
                        }
                      >
                        <Descriptions size="small" column={1}>
                          <Descriptions.Item label="Type">{bed.wardType} (₹{bed.dailyBedCharge}/day)</Descriptions.Item>
                          <Descriptions.Item label="Patient">
                            {bed.activePatientName ? `${bed.activePatientName} (${bed.activePatientUhid})` : 'Vacant'}
                          </Descriptions.Item>
                        </Descriptions>
                        <Space style={{ marginTop: 8 }}>
                          {bed.status === 'AVAILABLE' && (
                            <Button size="small" type="primary" onClick={() => setAdmitBed(bed)}>
                              Admit Here
                            </Button>
                          )}
                          {bed.activeAdmissionPublicId && (
                            <>
                              <Button size="small" onClick={() => setNotesDrawerAdmId(bed.activeAdmissionPublicId)}>
                                Nursing Notes
                              </Button>
                              <Button size="small" danger onClick={() => setDischargeAdmId(bed.activeAdmissionPublicId)}>
                                Discharge
                              </Button>
                            </>
                          )}
                        </Space>
                      </Card>
                    </Col>
                  ))}
                </Row>

                <Table
                  rowKey="publicId"
                  dataSource={admissions}
                  columns={[
                    { title: 'Admission #', dataIndex: 'admissionNumber' },
                    { title: 'Patient', render: (_, a) => `${a.patientName} (${a.patientUhid})` },
                    { title: 'Ward / Bed', render: (_, a) => `${a.wardName} / ${a.bedNumber}` },
                    { title: 'Doctor', dataIndex: 'doctorName' },
                    { title: 'Payer', dataIndex: 'payerType' },
                    { title: 'Status', dataIndex: 'status', render: (s: string) => <Tag color={s === 'ADMITTED' ? 'blue' : 'green'}>{s}</Tag> },
                  ]}
                />
              </Space>
            ),
          },
        ]}
      />

      <Modal title="Start New Consultation" open={startModalOpen} onCancel={() => setStartModalOpen(false)} onOk={() => startForm.submit()} confirmLoading={startMutation.isPending}>
        <Form form={startForm} layout="vertical" initialValues={{ encounterType: 'OPD', mlc: false }} onFinish={(v) => startMutation.mutate(v)}>
          <Form.Item name="patientPublicId" label="Patient" rules={[{ required: true }]}>
            <Select showSearch optionFilterProp="label" options={(patientsPage?.items ?? []).map((p) => ({ value: p.publicId, label: `${p.fullName} (${p.uhid})` }))} />
          </Form.Item>
          <Form.Item name="doctorPublicId" label="Doctor" rules={[{ required: true }]}>
            <Select options={doctors.map((d) => ({ value: d.publicId, label: d.fullName }))} />
          </Form.Item>
          <Form.Item name="encounterType" label="Encounter Type" rules={[{ required: true }]}>
            <Select options={['OPD', 'EMERGENCY', 'DAYCARE'].map((t) => ({ value: t, label: t }))} />
          </Form.Item>
          <Form.Item name="mlc" label="Medico-Legal Case (MLC)" valuePropName="checked">
            <Switch />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={admitBed ? `Admit Patient to ${admitBed.wardName} — ${admitBed.bedNumber}` : 'Admit'}
        open={!!admitBed}
        onCancel={() => setAdmitBed(null)}
        onOk={() => admitForm.submit()}
        confirmLoading={admitMutation.isPending}
      >
        <Form
          form={admitForm}
          layout="vertical"
          initialValues={{ admissionType: 'OPD_TRANSFER', payerType: 'SELF_PAY', mlc: false }}
          onFinish={(v) => admitBed && admitMutation.mutate({ ...v, bedPublicId: admitBed.publicId })}
        >
          <Form.Item name="patientPublicId" label="Patient" rules={[{ required: true }]}>
            <Select showSearch optionFilterProp="label" options={(patientsPage?.items ?? []).map((p) => ({ value: p.publicId, label: `${p.fullName} (${p.uhid})` }))} />
          </Form.Item>
          <Form.Item name="doctorPublicId" label="Admitting Doctor" rules={[{ required: true }]}>
            <Select options={doctors.map((d) => ({ value: d.publicId, label: d.fullName }))} />
          </Form.Item>
          <Form.Item name="payerType" label="Payer Type" rules={[{ required: true }]}>
            <Select options={['SELF_PAY', 'INSURANCE', 'CORPORATE', 'GOVT_SCHEME'].map((t) => ({ value: t, label: t }))} />
          </Form.Item>
          <Form.Item name="provisionalDiagnosis" label="Provisional Diagnosis">
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer title="IPD Nursing Notes" width={480} open={!!notesDrawerAdmId} onClose={() => setNotesDrawerAdmId(null)}>
        <Form form={nurseForm} layout="vertical" initialValues={{ shift: 'MORNING' }} onFinish={(v) => notesDrawerAdmId && nurseMutation.mutate({ id: notesDrawerAdmId, vals: v })}>
          <Form.Item name="shift" label="Shift" rules={[{ required: true }]}>
            <Select options={['MORNING', 'EVENING', 'NIGHT'].map((s) => ({ value: s, label: s }))} />
          </Form.Item>
          <Form.Item name="noteText" label="Observation / Intake-Output" rules={[{ required: true }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={nurseMutation.isPending}>Add Note</Button>
        </Form>
        <Divider />
        <Space direction="vertical" style={{ width: '100%' }}>
          {nursingNotes.map((n) => (
            <Card key={n.id} size="small">
              <Tag color="blue">{n.shift}</Tag>
              <Typography.Paragraph style={{ marginTop: 6, marginBottom: 0 }}>{n.noteText}</Typography.Paragraph>
            </Card>
          ))}
        </Space>
      </Drawer>

      <Modal title="Finalize Discharge Summary" open={!!dischargeAdmId} onCancel={() => setDischargeAdmId(null)} onOk={() => dischargeForm.submit()} confirmLoading={dischargeMutation.isPending}>
        <Form form={dischargeForm} layout="vertical" initialValues={{ dischargeCondition: 'IMPROVED' }} onFinish={(v) => dischargeAdmId && dischargeMutation.mutate({ id: dischargeAdmId, vals: v })}>
          <Form.Item name="dischargeCondition" label="Condition at Discharge" rules={[{ required: true }]}>
            <Select options={['IMPROVED', 'CURED', 'UNCHANGED', 'REFERRED', 'LAMA'].map((c) => ({ value: c, label: c }))} />
          </Form.Item>
          <Form.Item name="finalDiagnosis" label="Final Diagnosis" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="hospitalCourse" label="Hospital Course" rules={[{ required: true }]}><Input.TextArea rows={3} /></Form.Item>
          <Form.Item name="dischargeMedicationsText" label="Discharge Medications"><Input.TextArea rows={2} /></Form.Item>
          <Form.Item name="followupInstructions" label="Follow-up Instructions"><Input /></Form.Item>
        </Form>
      </Modal>

      <Modal title="Add Clinical Addendum" open={addendumOpen} onCancel={() => setAddendumOpen(false)} onOk={() => addendumForm.submit()} confirmLoading={addendumMutation.isPending}>
        <Form form={addendumForm} layout="vertical" onFinish={(v) => activeEncounter && addendumMutation.mutate({ id: activeEncounter.publicId, vals: v })}>
          <Form.Item name="reason" label="Reason for Addendum" rules={[{ required: true }]}><Input /></Form.Item>
          <Form.Item name="addendumText" label="Addendum Note" rules={[{ required: true }]}><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>
    </Space>
  );
}
