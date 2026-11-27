-- V7: Laboratory Information System (LIS)

CREATE TABLE lab_tests (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    code VARCHAR(40) NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(100) NOT NULL,
    sample_type ENUM('BLOOD_EDTA','BLOOD_SERUM','BLOOD_FLUORIDE','URINE','STOOL','SWAB','SPUTUM','IMAGING','NONE') NOT NULL,
    turnaround_hours INT NOT NULL DEFAULT 6,
    base_price DECIMAL(12,2) NOT NULL,
    sac_code VARCHAR(12) NOT NULL DEFAULT '999316',
    gst_rate DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    is_panel TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_lt_public_id (public_id),
    UNIQUE KEY uk_lab_test_code (org_id, code),
    CONSTRAINT fk_lt_org FOREIGN KEY (org_id) REFERENCES organizations (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lab_test_parameters (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    lab_test_id BIGINT UNSIGNED NOT NULL,
    param_code VARCHAR(40) NOT NULL,
    param_name VARCHAR(150) NOT NULL,
    unit VARCHAR(40) NULL,
    result_type ENUM('NUMERIC','TEXT','OPTION_LIST') NOT NULL DEFAULT 'NUMERIC',
    ref_range_male VARCHAR(100) NULL,
    ref_range_female VARCHAR(100) NULL,
    ref_range_child VARCHAR(100) NULL,
    critical_low DECIMAL(12,3) NULL,
    critical_high DECIMAL(12,3) NULL,
    display_order INT NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    KEY idx_ltp_test (org_id, lab_test_id, display_order),
    CONSTRAINT fk_ltp_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ltp_test FOREIGN KEY (lab_test_id) REFERENCES lab_tests (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lab_orders (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    order_number VARCHAR(50) NOT NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NULL,
    admission_id BIGINT UNSIGNED NULL,
    ordering_doctor_id BIGINT UNSIGNED NULL,
    priority ENUM('ROUTINE','URGENT','STAT') NOT NULL DEFAULT 'ROUTINE',
    status ENUM('ORDERED','SAMPLE_COLLECTED','IN_PROGRESS','PARTIALLY_VERIFIED','VERIFIED','CANCELLED') NOT NULL DEFAULT 'ORDERED',
    clinical_notes VARCHAR(500) NULL,
    ordered_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_lo_public_id (public_id),
    UNIQUE KEY uk_lo_num (org_id, order_number),
    KEY idx_lo_patient (org_id, patient_id, ordered_at DESC),
    KEY idx_lo_worklist (org_id, branch_id, status),
    CONSTRAINT fk_lo_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_lo_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_lo_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_lo_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_lo_adm FOREIGN KEY (admission_id) REFERENCES ipd_admissions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lab_order_items (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    lab_order_id BIGINT UNSIGNED NOT NULL,
    lab_test_id BIGINT UNSIGNED NOT NULL,
    status ENUM('ORDERED','COLLECTED','RECEIVED','PROCESSING','ENTERED','VERIFIED','CANCELLED') NOT NULL DEFAULT 'ORDERED',
    verified_by BIGINT UNSIGNED NULL,
    verified_at DATETIME(6) NULL,
    report_pdf_s3_key VARCHAR(512) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_loi_public_id (public_id),
    KEY idx_loi_order (org_id, lab_order_id),
    CONSTRAINT fk_loi_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_loi_order FOREIGN KEY (lab_order_id) REFERENCES lab_orders (id),
    CONSTRAINT fk_loi_test FOREIGN KEY (lab_test_id) REFERENCES lab_tests (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lab_samples (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    lab_order_item_id BIGINT UNSIGNED NOT NULL,
    barcode VARCHAR(64) NOT NULL,
    sample_status ENUM('COLLECTED','RECEIVED_IN_LAB','REJECTED','DISPOSED') NOT NULL DEFAULT 'COLLECTED',
    rejection_reason VARCHAR(255) NULL,
    collected_by BIGINT UNSIGNED NOT NULL,
    collected_at DATETIME(6) NOT NULL,
    received_by BIGINT UNSIGNED NULL,
    received_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sample_item (lab_order_item_id),
    UNIQUE KEY uk_sample_barcode (org_id, barcode),
    CONSTRAINT fk_ls_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ls_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_ls_loi FOREIGN KEY (lab_order_item_id) REFERENCES lab_order_items (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE lab_results (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    lab_order_item_id BIGINT UNSIGNED NOT NULL,
    parameter_id BIGINT UNSIGNED NOT NULL,
    result_value VARCHAR(255) NOT NULL,
    numeric_value DECIMAL(12,3) NULL,
    abnormal_flag ENUM('NORMAL','LOW','HIGH','CRITICAL_LOW','CRITICAL_HIGH') NOT NULL DEFAULT 'NORMAL',
    tech_remarks VARCHAR(255) NULL,
    entered_by BIGINT UNSIGNED NOT NULL,
    entered_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_lr_item_param (lab_order_item_id, parameter_id),
    CONSTRAINT fk_lr_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_lr_loi FOREIGN KEY (lab_order_item_id) REFERENCES lab_order_items (id),
    CONSTRAINT fk_lr_param FOREIGN KEY (parameter_id) REFERENCES lab_test_parameters (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
