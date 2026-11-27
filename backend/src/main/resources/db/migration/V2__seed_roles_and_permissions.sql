-- V2: System Roles & Granular Permissions Seed

INSERT INTO roles (org_id, code, name, is_system_role) VALUES
(NULL, 'SUPER_ADMIN', 'SaaS Super Administrator', 1),
(NULL, 'HOSPITAL_ADMIN', 'Hospital Administrator', 1),
(NULL, 'DOCTOR', 'Doctor / Consultant', 1),
(NULL, 'NURSE', 'Staff Nurse', 1),
(NULL, 'RECEPTIONIST', 'Front Desk Receptionist', 1),
(NULL, 'PHARMACIST', 'Pharmacist', 1),
(NULL, 'LAB_TECH', 'Lab Technician', 1),
(NULL, 'ACCOUNTANT', 'Accountant / Billing Manager', 1),
(NULL, 'PATIENT', 'Patient Portal User', 1);

INSERT INTO permissions (code, module, description) VALUES
-- IAM & Admin
('ORG_MANAGE', 'ADMIN', 'Manage organization settings and branches'),
('USER_READ', 'IAM', 'View staff user directory'),
('USER_WRITE', 'IAM', 'Create, update, lock, and assign roles to staff'),
('MASTER_WRITE', 'ADMIN', 'Manage departments, doctors, wards, and catalogs'),
('AUDIT_READ', 'AUDIT', 'View immutable PHI and security audit logs'),
-- Patient
('PATIENT_READ', 'PATIENT', 'View patient demographics and search directory'),
('PATIENT_WRITE', 'PATIENT', 'Register and update patient demographics and DPDP consents'),
-- Appointments & Queue
('SCHEDULE_WRITE', 'APPOINTMENT', 'Configure doctor schedules and leaves'),
('APPT_READ', 'APPOINTMENT', 'View appointment calendar and slots'),
('APPT_WRITE', 'APPOINTMENT', 'Book, reschedule, and cancel appointments'),
('QUEUE_READ', 'APPOINTMENT', 'View live OPD token board'),
('QUEUE_WRITE', 'APPOINTMENT', 'Call, skip, and advance OPD tokens'),
-- Clinical & IPD
('EMR_READ', 'CLINICAL', 'View full clinical encounters, diagnoses, and timeline'),
('VITALS_WRITE', 'CLINICAL', 'Record patient vitals'),
('CLINICAL_WRITE', 'CLINICAL', 'Document clinical notes and diagnoses'),
('RX_WRITE', 'CLINICAL', 'Create and update e-prescriptions'),
('CLINICAL_SIGN', 'CLINICAL', 'Sign-lock encounters, prescriptions, and addendums'),
('IPD_READ', 'IPD', 'View bed board and IPD admissions'),
('IPD_ADMIT', 'IPD', 'Admit and transfer IPD patients'),
('IPD_DISCHARGE', 'IPD', 'Finalize IPD discharge'),
('NURSE_WRITE', 'IPD', 'Document nursing notes, MAR, and pharmacy indents'),
-- Pharmacy
('PHARM_READ', 'PHARMACY', 'View drug catalog, batches, and Schedule H1 register'),
('PHARM_WRITE', 'PHARMACY', 'Manage suppliers, POs, and GRN batches'),
('PHARM_DISPENSE', 'PHARMACY', 'Dispense medicines and process returns'),
-- Laboratory
('LAB_READ', 'LAB', 'View lab orders and verified reports'),
('LAB_ORDER', 'LAB', 'Create lab orders'),
('LAB_PROCESS', 'LAB', 'Collect samples and enter lab results'),
('LAB_VERIFY', 'LAB', 'Pathologist sign-off of lab reports'),
-- Billing & Reports
('TARIFF_READ', 'BILLING', 'View service rates, tariffs, and GST rules'),
('TARIFF_WRITE', 'BILLING', 'Configure service rates and payer tariffs'),
('BILLING_READ', 'BILLING', 'View invoices and payment receipts'),
('BILLING_WRITE', 'BILLING', 'Create draft invoices and add items'),
('BILLING_FINALIZE', 'BILLING', 'Finalize tax invoices'),
('PAYMENT_COLLECT', 'BILLING', 'Record payments and initiate Razorpay orders'),
('BILLING_REFUND', 'BILLING', 'Issue credit notes and refunds'),
('REPORT_READ', 'ANALYTICS', 'View operational and financial dashboards');

-- HOSPITAL_ADMIN gets all non-clinical-sign org management + billing + reports + audit
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'HOSPITAL_ADMIN'
  AND p.code IN (
    'ORG_MANAGE','USER_READ','USER_WRITE','MASTER_WRITE','AUDIT_READ',
    'PATIENT_READ','PATIENT_WRITE','SCHEDULE_WRITE','APPT_READ','APPT_WRITE',
    'QUEUE_READ','IPD_READ','PHARM_READ','LAB_READ','TARIFF_READ','TARIFF_WRITE',
    'BILLING_READ','BILLING_WRITE','BILLING_FINALIZE','PAYMENT_COLLECT','BILLING_REFUND','REPORT_READ'
  );

-- SUPER_ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'SUPER_ADMIN'
  AND p.code IN ('ORG_MANAGE','USER_READ','USER_WRITE','AUDIT_READ','REPORT_READ');

-- DOCTOR
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'DOCTOR'
  AND p.code IN (
    'PATIENT_READ','PATIENT_WRITE','APPT_READ','QUEUE_READ','QUEUE_WRITE',
    'EMR_READ','VITALS_WRITE','CLINICAL_WRITE','RX_WRITE','CLINICAL_SIGN',
    'IPD_READ','IPD_ADMIT','IPD_DISCHARGE','PHARM_READ','LAB_READ','LAB_ORDER','LAB_VERIFY',
    'REPORT_READ'
  );

-- NURSE
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'NURSE'
  AND p.code IN (
    'PATIENT_READ','APPT_READ','QUEUE_READ','QUEUE_WRITE',
    'EMR_READ','VITALS_WRITE','IPD_READ','IPD_ADMIT','NURSE_WRITE',
    'LAB_READ','LAB_PROCESS'
  );

-- RECEPTIONIST (Minimum Necessary PHI: no EMR_READ / CLINICAL_WRITE)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'RECEPTIONIST'
  AND p.code IN (
    'PATIENT_READ','PATIENT_WRITE','SCHEDULE_WRITE','APPT_READ','APPT_WRITE',
    'QUEUE_READ','QUEUE_WRITE','IPD_READ','TARIFF_READ',
    'BILLING_READ','BILLING_WRITE','BILLING_FINALIZE','PAYMENT_COLLECT'
  );

-- PHARMACIST
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'PHARMACIST'
  AND p.code IN (
    'PATIENT_READ','PHARM_READ','PHARM_WRITE','PHARM_DISPENSE',
    'TARIFF_READ','BILLING_READ','BILLING_WRITE','BILLING_FINALIZE','PAYMENT_COLLECT'
  );

-- LAB_TECH
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'LAB_TECH'
  AND p.code IN (
    'PATIENT_READ','LAB_READ','LAB_ORDER','LAB_PROCESS',
    'TARIFF_READ','BILLING_READ','BILLING_WRITE','PAYMENT_COLLECT'
  );

-- ACCOUNTANT
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ACCOUNTANT'
  AND p.code IN (
    'PATIENT_READ','PHARM_READ','TARIFF_READ','TARIFF_WRITE',
    'BILLING_READ','BILLING_WRITE','BILLING_FINALIZE','PAYMENT_COLLECT','BILLING_REFUND','REPORT_READ'
  );
