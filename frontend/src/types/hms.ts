export type Gender = 'MALE' | 'FEMALE' | 'OTHER' | 'UNKNOWN';
export type BloodGroup = 'A_POS' | 'A_NEG' | 'B_POS' | 'B_NEG' | 'AB_POS' | 'AB_NEG' | 'O_POS' | 'O_NEG' | 'UNKNOWN';

export interface PatientSummary {
  publicId: string;
  uhid: string;
  fullName: string;
  ageDisplay: string;
  gender: Gender;
  bloodGroup: BloodGroup;
  phoneMasked: string;
  city: string | null;
  abhaAddress: string | null;
  abhaVerificationStatus: string;
  createdAt: string;
}

export interface PatientConsentItem {
  id: number;
  purpose: 'TREATMENT_CARE' | 'SMS_REMINDERS' | 'WHATSAPP_REMINDERS' | 'ABDM_HEALTH_EXCHANGE' | 'TELEMEDICINE' | 'RESEARCH_ANONYMIZED';
  policyVersion: string;
  granted: boolean;
  channel: string;
  grantedAt: string;
  revokedAt: string | null;
}

export interface PatientDocumentItem {
  publicId: string;
  documentType: string;
  title: string;
  contentType: string;
  fileSizeBytes: number;
  createdAt: string;
}

export interface PatientDetail {
  publicId: string;
  uhid: string;
  firstName: string;
  middleName: string | null;
  lastName: string | null;
  fullName: string;
  dateOfBirth: string | null;
  ageYearsApprox: number | null;
  ageDisplay: string;
  gender: Gender;
  bloodGroup: BloodGroup;
  phone: string;
  email: string | null;
  address: string | null;
  city: string | null;
  state: string | null;
  pincode: string | null;
  allergiesSummary: string | null;
  chronicConditionsSummary: string | null;
  preferredLocale: string;
  abhaAddress: string | null;
  abhaVerificationStatus: string;
  consents: PatientConsentItem[];
  documents: PatientDocumentItem[];
  createdAt: string;
}

export interface DoctorDto {
  publicId: string;
  fullName: string;
  specialization: string;
  qualification: string;
  registrationNumber: string;
  departmentName: string;
  defaultSlotMinutes: number;
  consultationFee: number;
  followupFee: number;
}

export interface ScheduleSlot {
  startTime: string;
  endTime: string;
  available: boolean;
}

export interface AppointmentItem {
  publicId: string;
  patientPublicId: string;
  patientUhid: string;
  patientName: string;
  doctorPublicId: string;
  doctorName: string;
  departmentName: string;
  appointmentDate: string;
  slotStartTime: string;
  slotEndTime: string;
  bookingType: 'SCHEDULED' | 'WALK_IN' | 'FOLLOW_UP' | 'EMERGENCY';
  status: 'BOOKED' | 'CHECKED_IN' | 'IN_VITALS' | 'IN_CONSULTATION' | 'COMPLETED' | 'CANCELLED' | 'NO_SHOW';
  chiefComplaint: string | null;
  consultationFee: number;
  tokenNumber: number | null;
  queueStatus: string | null;
}

export interface QueueEntry {
  appointmentPublicId: string;
  patientPublicId: string;
  patientUhid: string;
  patientName: string;
  doctorPublicId: string;
  doctorName: string;
  tokenNumber: number;
  priority: 'NORMAL' | 'SENIOR_CITIZEN' | 'EMERGENCY';
  queueStatus: 'WAITING' | 'VITALS_DONE' | 'CALLED' | 'IN_ROOM' | 'DONE' | 'SKIPPED';
  appointmentStatus: string;
  slotStartTime: string;
  calledAt: string | null;
}

export interface Icd10CodeItem {
  code: string;
  shortDescription: string;
  chapter: string | null;
}

export interface VitalsItem {
  id: number;
  systolicBp: number | null;
  diastolicBp: number | null;
  pulseBpm: number | null;
  temperatureCelsius: number | null;
  spo2Percent: number | null;
  weightKg: number | null;
  heightCm: number | null;
  bmi: number | null;
  bloodGlucoseMgdl: number | null;
  recordedAt: string;
}

export interface PrescriptionItemDto {
  id?: number;
  drugId?: number | null;
  drugNameDisplay: string;
  dosage: string;
  frequency: string;
  route: string;
  timing: string;
  durationDays: number;
  quantityPrescribed: number;
  instructions?: string | null;
}

export interface EncounterDetail {
  publicId: string;
  patientPublicId: string;
  patientUhid: string;
  patientName: string;
  doctorPublicId: string;
  doctorName: string;
  encounterType: 'OPD' | 'IPD' | 'EMERGENCY' | 'DAYCARE';
  status: 'OPEN' | 'SIGNED_LOCKED' | 'VOIDED';
  mlc: boolean;
  chiefComplaints: string | null;
  clinicalExamination: string | null;
  clinicalNotes: string | null;
  advice: string | null;
  followupDate: string | null;
  startedAt: string;
  signedAt: string | null;
  vitals: VitalsItem[];
  diagnoses: Array<{ icd10Code?: string | null; diagnosisText: string; diagnosisType: string }>;
  prescription: {
    publicId: string;
    rxNumber: string;
    status: string;
    generalInstructions: string | null;
    items: PrescriptionItemDto[];
  } | null;
  addendums: Array<{ id: number; reason: string; addendumText: string; createdAt: string }>;
}

export interface BedBoardItem {
  publicId: string;
  wardPublicId: string;
  wardName: string;
  wardType: string;
  bedNumber: string;
  status: 'AVAILABLE' | 'OCCUPIED' | 'CLEANING' | 'MAINTENANCE' | 'RESERVED';
  dailyBedCharge: number;
  activeAdmissionPublicId: string | null;
  activePatientName: string | null;
  activePatientUhid: string | null;
}

export interface AdmissionItem {
  publicId: string;
  admissionNumber: string;
  patientPublicId: string;
  patientUhid: string;
  patientName: string;
  doctorName: string;
  wardName: string;
  bedNumber: string;
  status: string;
  payerType: string;
  mlc: boolean;
  provisionalDiagnosis: string | null;
  admittedAt: string;
  dischargedAt: string | null;
}

export interface DrugItem {
  id: number;
  publicId: string;
  sku: string;
  brandName: string;
  genericComposition: string;
  dosageForm: string;
  hsnCode: string;
  gstRate: number;
  scheduleCategory: string;
  reorderLevel: number;
  totalAvailableStock: number;
}

export interface BatchStockItem {
  publicId: string;
  drugPublicId: string;
  brandName: string;
  sku: string;
  scheduleCategory: string;
  batchNumber: string;
  expiryDate: string;
  mrp: number;
  sellingPrice: number;
  gstRate: number;
  qtyAvailable: number;
  expiringSoon: boolean;
}

export interface DispenseResponse {
  publicId: string;
  dispenseNumber: string;
  patientName: string;
  prescribingDoctorName: string | null;
  grandTotal: number;
  totalGst: number;
  dispensedAt: string;
  allocations: Array<{
    drugName: string;
    batchNumber: string;
    expiryDate: string;
    quantity: number;
    mrp: number;
    unitPrice: number;
    gstRate: number;
    gstAmount: number;
    lineTotal: number;
  }>;
}

export interface ScheduleH1Entry {
  dispenseNumber: string;
  dispensedAt: string;
  patientOrCustomer: string;
  prescribingDoctorName: string | null;
  drugName: string;
  scheduleCategory: string;
  batchNumber: string;
  quantity: number;
}

export interface LabTestItem {
  publicId: string;
  code: string;
  name: string;
  category: string;
  sampleType: string;
  turnaroundHours: number;
  basePrice: number;
  parameters: Array<{
    id: number;
    paramCode: string;
    paramName: string;
    unit: string | null;
    refRangeMale: string | null;
    refRangeFemale: string | null;
  }>;
}

export interface LabOrderItem {
  publicId: string;
  orderNumber: string;
  patientPublicId: string;
  patientUhid: string;
  patientName: string;
  priority: 'ROUTINE' | 'URGENT' | 'STAT';
  status: string;
  clinicalNotes: string | null;
  orderedAt: string;
  items: Array<{
    publicId: string;
    testName: string;
    testCode: string;
    sampleType: string;
    status: string;
    sampleBarcode: string | null;
    verifiedAt: string | null;
    results: Array<{
      parameterId: number;
      paramName: string;
      unit: string;
      refRange: string;
      resultValue: string;
      abnormalFlag: string;
    }>;
  }>;
}

export interface ServiceCatalogItem {
  publicId: string;
  code: string;
  name: string;
  category: string;
  sacHsnCode: string;
  basePrice: number;
  gstRate: number;
}

export interface PayerTariffItem {
  publicId: string;
  code: string;
  name: string;
  payerType: string;
  defaultTariff: boolean;
}

export interface InvoiceRecord {
  publicId: string;
  invoiceNumber: string | null;
  financialYear: string;
  patientPublicId: string;
  patientUhid: string;
  patientName: string;
  invoiceType: string;
  status: string;
  subtotalAmount: number;
  discountAmount: number;
  cgstAmount: number;
  sgstAmount: number;
  totalAmount: number;
  patientPayableAmount: number;
  payerPayableAmount: number;
  paidAmount: number;
  balanceDue: number;
  finalizedAt: string | null;
  createdAt: string;
  items: Array<{
    id: number;
    description: string;
    sacHsnCode: string;
    quantity: number;
    unitPrice: number;
    gstRate: number;
    cgstAmount: number;
    sgstAmount: number;
    lineTotal: number;
  }>;
  payments: Array<{
    publicId: string;
    receiptNumber: string;
    paymentMode: string;
    amount: number;
    paidAt: string;
  }>;
}

export interface GstSummaryRow {
  sacHsnCode: string;
  gstRate: number;
  taxableValue: number;
  cgstAmount: number;
  sgstAmount: number;
  totalValue: number;
}

export interface ExecutiveDashboard {
  totalPatients: number;
  todaysAppointments: number;
  occupiedBeds: number;
  totalBeds: number;
  pendingLabOrders: number;
  lowStockDrugsCount: number;
  todaysRevenue: number;
  last7Days: Array<{ date: string; revenue: number; visits: number }>;
  paymentModes: Array<{ mode: string; amount: number }>;
}

export interface AuditLogItem {
  id: number;
  actorUserId: number | null;
  actorRole: string | null;
  action: string;
  resourceType: string;
  resourceId: string;
  ipAddress: string | null;
  occurredAt: string;
}
