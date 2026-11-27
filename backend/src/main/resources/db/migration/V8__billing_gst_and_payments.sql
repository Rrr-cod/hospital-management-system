-- V8: Billing, Payer Tariffs, Effective-Dated GST, Sequential FY Invoices, Payments & Notifications

CREATE TABLE payer_tariffs (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    payer_type ENUM('SELF_PAY','INSURANCE_TPA','CORPORATE','GOVT_SCHEME') NOT NULL,
    is_default TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pt_public_id (public_id),
    UNIQUE KEY uk_tariff_code (org_id, code),
    CONSTRAINT fk_pt_org FOREIGN KEY (org_id) REFERENCES organizations (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_catalog (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category ENUM('CONSULTATION','PROCEDURE','BED_CHARGE','NURSING','LAB','PHARMACY','PACKAGE','OTHER') NOT NULL,
    sac_hsn_code VARCHAR(12) NOT NULL DEFAULT '999312',
    base_price DECIMAL(12,2) NOT NULL,
    gst_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_svc_public_id (public_id),
    UNIQUE KEY uk_svc_code (org_id, code),
    CONSTRAINT fk_svc_org FOREIGN KEY (org_id) REFERENCES organizations (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE service_tariff_rates (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    tariff_id BIGINT UNSIGNED NOT NULL,
    service_id BIGINT UNSIGNED NOT NULL,
    rate DECIMAL(12,2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    PRIMARY KEY (id),
    KEY idx_str_lookup (org_id, tariff_id, service_id, effective_from),
    CONSTRAINT fk_str_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_str_tariff FOREIGN KEY (tariff_id) REFERENCES payer_tariffs (id),
    CONSTRAINT fk_str_svc FOREIGN KEY (service_id) REFERENCES service_catalog (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE tax_rules (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NULL,
    rule_code VARCHAR(60) NOT NULL,
    category ENUM('PHARMACY','ROOM_RENT_NON_ICU','COSMETIC_PROCEDURE','DIAGNOSTIC','CONSULTATION') NOT NULL,
    threshold_amount DECIMAL(12,2) NULL,
    gst_rate DECIMAL(5,2) NOT NULL,
    cgst_rate DECIMAL(5,2) NOT NULL,
    sgst_rate DECIMAL(5,2) NOT NULL,
    igst_rate DECIMAL(5,2) NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE NULL,
    PRIMARY KEY (id),
    KEY idx_tax_rule_eff (category, effective_from, effective_to)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE invoice_sequences (
    branch_id BIGINT UNSIGNED NOT NULL,
    financial_year VARCHAR(9) NOT NULL,
    doc_type ENUM('INVOICE','CREDIT_NOTE','RECEIPT') NOT NULL,
    last_val BIGINT UNSIGNED NOT NULL DEFAULT 0,
    PRIMARY KEY (branch_id, financial_year, doc_type),
    CONSTRAINT fk_invseq_branch FOREIGN KEY (branch_id) REFERENCES branches (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE invoices (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    invoice_number VARCHAR(50) NULL,
    financial_year VARCHAR(9) NOT NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NULL,
    admission_id BIGINT UNSIGNED NULL,
    tariff_id BIGINT UNSIGNED NULL,
    invoice_type ENUM('OPD','IPD_INTERIM','IPD_FINAL','PHARMACY_ONLY','LAB_ONLY') NOT NULL,
    status ENUM('DRAFT','FINALIZED','PARTIALLY_PAID','PAID','VOIDED_BY_CREDIT_NOTE') NOT NULL DEFAULT 'DRAFT',
    subtotal_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    cgst_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    sgst_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    igst_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    patient_payable_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    payer_payable_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    balance_due DECIMAL(12,2) GENERATED ALWAYS AS (GREATEST(patient_payable_amount - paid_amount, 0.00)) STORED,
    pdf_s3_key VARCHAR(512) NULL,
    finalized_at DATETIME(6) NULL,
    finalized_by BIGINT UNSIGNED NULL,
    version INT NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_inv_public_id (public_id),
    UNIQUE KEY uk_inv_num (org_id, branch_id, invoice_number),
    KEY idx_inv_patient (org_id, patient_id, created_at DESC),
    KEY idx_inv_status (org_id, branch_id, status, created_at),
    CONSTRAINT fk_inv_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_inv_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_inv_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_inv_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_inv_adm FOREIGN KEY (admission_id) REFERENCES ipd_admissions (id),
    CONSTRAINT fk_inv_tariff FOREIGN KEY (tariff_id) REFERENCES payer_tariffs (id),
    CONSTRAINT chk_inv_amounts CHECK (total_amount >= 0 AND paid_amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE invoice_items (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    invoice_id BIGINT UNSIGNED NOT NULL,
    item_type ENUM('CONSULTATION','SERVICE','BED','PHARMACY','LAB','PACKAGE') NOT NULL,
    reference_id BIGINT UNSIGNED NULL,
    description VARCHAR(255) NOT NULL,
    sac_hsn_code VARCHAR(12) NOT NULL,
    quantity DECIMAL(10,2) NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    taxable_amount DECIMAL(12,2) NOT NULL,
    gst_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    cgst_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    sgst_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    line_total DECIMAL(12,2) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_ii_inv (org_id, invoice_id),
    CONSTRAINT fk_ii_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ii_inv FOREIGN KEY (invoice_id) REFERENCES invoices (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE payments (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    invoice_id BIGINT UNSIGNED NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    admission_id BIGINT UNSIGNED NULL,
    receipt_number VARCHAR(50) NOT NULL,
    payment_mode ENUM('CASH','UPI','CARD','NET_BANKING','CHEQUE','RAZORPAY','INSURANCE_SETTLEMENT') NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    status ENUM('PENDING','CAPTURED','FAILED','REFUNDED','PARTIALLY_REFUNDED') NOT NULL DEFAULT 'CAPTURED',
    razorpay_order_id VARCHAR(100) NULL,
    razorpay_payment_id VARCHAR(100) NULL,
    external_reference VARCHAR(150) NULL,
    paid_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    collected_by BIGINT UNSIGNED NULL,
    remarks VARCHAR(255) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_pay_public_id (public_id),
    UNIQUE KEY uk_pay_receipt (org_id, receipt_number),
    UNIQUE KEY uk_pay_rzp_id (razorpay_payment_id),
    KEY idx_pay_inv (org_id, invoice_id),
    KEY idx_pay_daily (org_id, branch_id, paid_at, payment_mode),
    CONSTRAINT fk_pay_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_pay_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_pay_inv FOREIGN KEY (invoice_id) REFERENCES invoices (id),
    CONSTRAINT fk_pay_patient FOREIGN KEY (patient_id) REFERENCES patients (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE razorpay_webhooks (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    event_id VARCHAR(100) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    razorpay_order_id VARCHAR(100) NULL,
    payload JSON NOT NULL,
    signature_verified TINYINT(1) NOT NULL,
    processed TINYINT(1) NOT NULL DEFAULT 0,
    received_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_rzp_event (event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE credit_notes (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    credit_note_number VARCHAR(50) NOT NULL,
    original_invoice_id BIGINT UNSIGNED NOT NULL,
    reason VARCHAR(255) NOT NULL,
    refund_amount DECIMAL(12,2) NOT NULL,
    refund_mode ENUM('CASH','UPI','RAZORPAY_REFUND','CREDIT_ADJUSTMENT') NOT NULL,
    razorpay_refund_id VARCHAR(100) NULL,
    issued_by BIGINT UNSIGNED NOT NULL,
    issued_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_cn_public_id (public_id),
    UNIQUE KEY uk_cn_num (org_id, credit_note_number),
    CONSTRAINT fk_cn_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_cn_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_cn_inv FOREIGN KEY (original_invoice_id) REFERENCES invoices (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE notification_logs (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    patient_id BIGINT UNSIGNED NULL,
    channel ENUM('SMS_MSG91','EMAIL_SMTP','WHATSAPP') NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    recipient_masked VARCHAR(100) NOT NULL,
    provider_message_id VARCHAR(150) NULL,
    status ENUM('QUEUED','SENT','DELIVERED','FAILED','SKIPPED_NO_CONSENT') NOT NULL,
    error_message VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_notif_org (org_id, created_at DESC),
    CONSTRAINT fk_nl_org FOREIGN KEY (org_id) REFERENCES organizations (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
