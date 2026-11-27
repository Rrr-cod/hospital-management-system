import { apiClient } from './client';
import type { PageResponse } from '../types/auth';
import type {
  AdmissionItem,
  AppointmentItem,
  AuditLogItem,
  BatchStockItem,
  BedBoardItem,
  DispenseResponse,
  DoctorDto,
  DrugItem,
  EncounterDetail,
  ExecutiveDashboard,
  GstSummaryRow,
  Icd10CodeItem,
  InvoiceRecord,
  LabOrderItem,
  LabTestItem,
  PatientDetail,
  PatientSummary,
  PayerTariffItem,
  QueueEntry,
  ScheduleH1Entry,
  ScheduleSlot,
  ServiceCatalogItem,
} from '../types/hms';

export async function openPdfInNewTab(path: string) {
  const res = await apiClient.get(path, { responseType: 'blob' });
  const blob = new Blob([res.data], { type: 'application/pdf' });
  const url = URL.createObjectURL(blob);
  window.open(url, '_blank', 'noopener,noreferrer');
}

export const patientsApi = {
  search: async (q = '', page = 0, size = 20) => {
    const { data } = await apiClient.get<PageResponse<PatientSummary>>('/patients', { params: { q, page, size } });
    return data;
  },
  register: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<PatientSummary>('/patients', payload);
    return data;
  },
  getDetail: async (publicId: string) => {
    const { data } = await apiClient.get<PatientDetail>(`/patients/${publicId}`);
    return data;
  },
  recordConsent: async (publicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.post(`/patients/${publicId}/consents`, payload);
    return data;
  },
  linkAbdm: async (publicId: string, payload: { abhaNumber?: string; abhaAddress: string }) => {
    await apiClient.post(`/patients/${publicId}/abdm/link`, payload);
  },
};

export const appointmentsApi = {
  listDoctors: async () => {
    const { data } = await apiClient.get<DoctorDto[]>('/doctors');
    return data;
  },
  getSlots: async (doctorPublicId: string, date: string) => {
    const { data } = await apiClient.get<ScheduleSlot[]>('/appointments/slots', {
      params: { doctorPublicId, date },
    });
    return data;
  },
  listForDate: async (date?: string) => {
    const { data } = await apiClient.get<AppointmentItem[]>('/appointments', { params: date ? { date } : {} });
    return data;
  },
  book: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<AppointmentItem>('/appointments', payload);
    return data;
  },
  updateStatus: async (publicId: string, status: string, reason?: string) => {
    const { data } = await apiClient.patch<AppointmentItem>(`/appointments/${publicId}/status`, { status, reason });
    return data;
  },
  getQueue: async (date?: string) => {
    const { data } = await apiClient.get<QueueEntry[]>('/opd-queue', { params: date ? { date } : {} });
    return data;
  },
  updateQueueStatus: async (appointmentPublicId: string, queueStatus: string) => {
    const { data } = await apiClient.patch<QueueEntry>(`/opd-queue/${appointmentPublicId}/call`, { queueStatus });
    return data;
  },
};

export const clinicalApi = {
  searchIcd10: async (q: string) => {
    const { data } = await apiClient.get<Icd10CodeItem[]>('/icd10/search', { params: { q } });
    return data;
  },
  listEncounters: async (patientPublicId?: string) => {
    const { data } = await apiClient.get<EncounterDetail[]>('/encounters', {
      params: patientPublicId ? { patientPublicId } : {},
    });
    return data;
  },
  startEncounter: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<EncounterDetail>('/encounters', payload);
    return data;
  },
  recordVitals: async (publicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.post(`/encounters/${publicId}/vitals`, payload);
    return data;
  },
  updateNotes: async (publicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.put<EncounterDetail>(`/encounters/${publicId}/clinical-notes`, payload);
    return data;
  },
  upsertPrescription: async (publicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.post(`/encounters/${publicId}/prescriptions`, payload);
    return data;
  },
  signLock: async (publicId: string) => {
    const { data } = await apiClient.post<EncounterDetail>(`/encounters/${publicId}/sign-lock`);
    return data;
  },
  addAddendum: async (publicId: string, payload: { reason: string; addendumText: string }) => {
    const { data } = await apiClient.post(`/encounters/${publicId}/addendums`, payload);
    return data;
  },
  getBedBoard: async () => {
    const { data } = await apiClient.get<BedBoardItem[]>('/ipd/beds');
    return data;
  },
  listAdmissions: async () => {
    const { data } = await apiClient.get<AdmissionItem[]>('/ipd/admissions');
    return data;
  },
  admitPatient: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<AdmissionItem>('/ipd/admissions', payload);
    return data;
  },
  listNursingNotes: async (admissionPublicId: string) => {
    const { data } = await apiClient.get<Array<{ id: number; shift: string; noteText: string; recordedAt: string }>>(
      `/ipd/admissions/${admissionPublicId}/nursing-notes`
    );
    return data;
  },
  addNursingNote: async (admissionPublicId: string, payload: { shift: string; noteText: string }) => {
    const { data } = await apiClient.post(`/ipd/admissions/${admissionPublicId}/nursing-notes`, payload);
    return data;
  },
  discharge: async (admissionPublicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<AdmissionItem>(`/ipd/admissions/${admissionPublicId}/discharge`, payload);
    return data;
  },
};

export const pharmacyApi = {
  listDrugs: async (q = '') => {
    const { data } = await apiClient.get<DrugItem[]>('/pharmacy/drugs', { params: { q } });
    return data;
  },
  createDrug: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<DrugItem>('/pharmacy/drugs', payload);
    return data;
  },
  listBatches: async () => {
    const { data } = await apiClient.get<BatchStockItem[]>('/pharmacy/batches/stock');
    return data;
  },
  receiveBatch: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<BatchStockItem>('/pharmacy/grn', payload);
    return data;
  },
  dispense: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<DispenseResponse>('/pharmacy/dispenses', payload);
    return data;
  },
  scheduleH1: async () => {
    const { data } = await apiClient.get<ScheduleH1Entry[]>('/pharmacy/reports/schedule-h1');
    return data;
  },
};

export const labApi = {
  listTests: async () => {
    const { data } = await apiClient.get<LabTestItem[]>('/lab/tests');
    return data;
  },
  listWorklist: async () => {
    const { data } = await apiClient.get<LabOrderItem[]>('/lab/worklist');
    return data;
  },
  createOrder: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<LabOrderItem>('/lab/orders', payload);
    return data;
  },
  collectSample: async (itemPublicId: string, barcode?: string) => {
    const { data } = await apiClient.post(`/lab/order-items/${itemPublicId}/collect-sample`, null, {
      params: barcode ? { barcode } : {},
    });
    return data;
  },
  enterResults: async (itemPublicId: string, results: Array<Record<string, unknown>>) => {
    const { data } = await apiClient.put(`/lab/order-items/${itemPublicId}/results`, { results });
    return data;
  },
  verifyItem: async (itemPublicId: string) => {
    const { data } = await apiClient.post(`/lab/order-items/${itemPublicId}/verify`);
    return data;
  },
};

export const billingApi = {
  listTariffs: async () => {
    const { data } = await apiClient.get<PayerTariffItem[]>('/billing/tariffs');
    return data;
  },
  listServices: async () => {
    const { data } = await apiClient.get<ServiceCatalogItem[]>('/billing/services');
    return data;
  },
  listInvoices: async () => {
    const { data } = await apiClient.get<InvoiceRecord[]>('/billing/invoices');
    return data;
  },
  createInvoice: async (payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<InvoiceRecord>('/billing/invoices', payload);
    return data;
  },
  finalizeInvoice: async (publicId: string) => {
    const { data } = await apiClient.post<InvoiceRecord>(`/billing/invoices/${publicId}/finalize`);
    return data;
  },
  collectPayment: async (publicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.post<InvoiceRecord>(`/billing/invoices/${publicId}/payments`, payload);
    return data;
  },
  issueCreditNote: async (publicId: string, payload: Record<string, unknown>) => {
    const { data } = await apiClient.post(`/billing/invoices/${publicId}/credit-notes`, payload);
    return data;
  },
  gstSummary: async () => {
    const { data } = await apiClient.get<GstSummaryRow[]>('/billing/gst-summary');
    return data;
  },
  createRazorpayOrder: async (publicId: string) => {
    const { data } = await apiClient.post<{
      razorpayKeyId: string;
      razorpayOrderId: string;
      amountPaise: number;
      currency: string;
      invoiceNumber: string;
      testSimulationMode: boolean;
    }>(`/billing/invoices/${publicId}/razorpay-order`);
    return data;
  },
  verifyRazorpayPayment: async (
    publicId: string,
    payload: { razorpayOrderId: string; razorpayPaymentId: string; razorpaySignature: string; amount: number }
  ) => {
    const { data } = await apiClient.post<InvoiceRecord>(`/billing/invoices/${publicId}/razorpay-verify`, payload);
    return data;
  },
};

export const portalApi = {
  requestOtp: async (orgCode: string, phone: string) => {
    const { data } = await apiClient.post<{ message: string; expiresInSeconds: number; devOtpPreview: string | null }>(
      '/portal/auth/otp/request',
      { orgCode, phone }
    );
    return data;
  },
  verifyOtp: async (orgCode: string, phone: string, otp: string) => {
    const { data } = await apiClient.post<{
      accessToken: string;
      expiresInSeconds: number;
      orgName: string;
      profiles: Array<{ publicId: string; uhid: string; fullName: string; gender: string }>;
    }>('/portal/auth/otp/verify', { orgCode, phone, otp });
    return data;
  },
  myEncounters: async (patientPublicId: string, token: string) => {
    const { data } = await apiClient.get<EncounterDetail[]>(`/portal/profiles/${patientPublicId}/encounters`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    return data;
  },
  myInvoices: async (patientPublicId: string, token: string) => {
    const { data } = await apiClient.get<InvoiceRecord[]>(`/portal/profiles/${patientPublicId}/invoices`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    return data;
  },
};

export const analyticsApi = {
  executive: async () => {
    const { data } = await apiClient.get<ExecutiveDashboard>('/analytics/dashboard/executive');
    return data;
  },
};

export const adminApi = {
  listAuditLogs: async (page = 0, size = 25) => {
    const { data } = await apiClient.get<PageResponse<AuditLogItem>>('/admin/audit-logs', {
      params: { page, size },
    });
    return data;
  },
};
