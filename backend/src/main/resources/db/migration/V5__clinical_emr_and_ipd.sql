-- V5: OPD Consultation, Vitals, ICD-10, e-Prescription & IPD Ward/Bed/MAR

CREATE TABLE icd10_codes (
    code VARCHAR(16) NOT NULL,
    short_description VARCHAR(255) NOT NULL,
    long_description TEXT NULL,
    chapter VARCHAR(150) NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (code),
    FULLTEXT KEY ft_icd10_desc (short_description, long_description)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE encounters (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    doctor_id BIGINT UNSIGNED NOT NULL,
    appointment_id BIGINT UNSIGNED NULL,
    encounter_type ENUM('OPD','IPD','EMERGENCY','DAYCARE') NOT NULL,
    status ENUM('OPEN','SIGNED_LOCKED','VOIDED') NOT NULL DEFAULT 'OPEN',
    is_mlc TINYINT(1) NOT NULL DEFAULT 0,
    mlc_number VARCHAR(64) NULL,
    chief_complaints TEXT NULL,
    history_of_present_illness TEXT NULL,
    clinical_examination TEXT NULL,
    clinical_notes TEXT NULL,
    advice TEXT NULL,
    followup_date DATE NULL,
    signed_at DATETIME(6) NULL,
    signed_by BIGINT UNSIGNED NULL,
    started_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ended_at DATETIME(6) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_enc_public_id (public_id),
    KEY idx_enc_patient_timeline (org_id, patient_id, started_at DESC),
    KEY idx_enc_appt (appointment_id),
    CONSTRAINT fk_enc_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_enc_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_enc_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_enc_doc FOREIGN KEY (doctor_id) REFERENCES doctor_profiles (id),
    CONSTRAINT fk_enc_appt FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE clinical_addendums (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NOT NULL,
    author_user_id BIGINT UNSIGNED NOT NULL,
    reason VARCHAR(255) NOT NULL,
    addendum_text TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_addendum_enc (org_id, encounter_id),
    CONSTRAINT fk_add_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_add_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_add_author FOREIGN KEY (author_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE patient_vitals (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NOT NULL,
    recorded_by BIGINT UNSIGNED NOT NULL,
    recorded_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    systolic_bp INT NULL,
    diastolic_bp INT NULL,
    pulse_bpm INT NULL,
    temperature_celsius DECIMAL(4,1) NULL,
    spo2_percent INT NULL,
    respiratory_rate INT NULL,
    weight_kg DECIMAL(5,2) NULL,
    height_cm DECIMAL(5,2) NULL,
    bmi DECIMAL(4,1) GENERATED ALWAYS AS (
        CASE WHEN weight_kg IS NOT NULL AND height_cm > 0
             THEN ROUND(weight_kg / POW(height_cm / 100, 2), 1)
             ELSE NULL END
    ) STORED,
    blood_glucose_mgdl INT NULL,
    notes VARCHAR(255) NULL,
    PRIMARY KEY (id),
    KEY idx_vitals_patient (org_id, patient_id, recorded_at DESC),
    KEY idx_vitals_enc (encounter_id),
    CONSTRAINT fk_vit_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_vit_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_vit_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE encounter_diagnoses (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NOT NULL,
    icd10_code VARCHAR(16) NULL,
    diagnosis_text VARCHAR(255) NOT NULL,
    diagnosis_type ENUM('PROVISIONAL','PRIMARY','SECONDARY','RULED_OUT') NOT NULL DEFAULT 'PRIMARY',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_ed_enc (org_id, encounter_id),
    CONSTRAINT fk_ed_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ed_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_ed_icd FOREIGN KEY (icd10_code) REFERENCES icd10_codes (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE prescriptions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NOT NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    doctor_id BIGINT UNSIGNED NOT NULL,
    rx_number VARCHAR(50) NOT NULL,
    status ENUM('DRAFT','SIGNED','PARTIALLY_DISPENSED','DISPENSED','CANCELLED') NOT NULL DEFAULT 'DRAFT',
    general_instructions TEXT NULL,
    pdf_s3_key VARCHAR(512) NULL,
    signed_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_rx_public_id (public_id),
    UNIQUE KEY uk_rx_number (org_id, rx_number),
    KEY idx_rx_enc (encounter_id),
    KEY idx_rx_patient (org_id, patient_id, created_at DESC),
    CONSTRAINT fk_rx_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_rx_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_rx_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_rx_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_rx_doc FOREIGN KEY (doctor_id) REFERENCES doctor_profiles (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE prescription_items (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    prescription_id BIGINT UNSIGNED NOT NULL,
    drug_id BIGINT UNSIGNED NULL,
    drug_name_display VARCHAR(200) NOT NULL,
    dosage VARCHAR(60) NOT NULL,
    frequency VARCHAR(40) NOT NULL,
    route ENUM('ORAL','IV','IM','SC','TOPICAL','INHALATION','OPHTHALMIC','OTIC','NASAL','RECTAL','OTHER') NOT NULL DEFAULT 'ORAL',
    timing ENUM('BEFORE_FOOD','AFTER_FOOD','WITH_FOOD','EMPTY_STOMACH','BEDTIME','ANYTIME') NOT NULL DEFAULT 'AFTER_FOOD',
    duration_days INT NOT NULL,
    quantity_prescribed DECIMAL(10,2) NOT NULL,
    instructions VARCHAR(255) NULL,
    PRIMARY KEY (id),
    KEY idx_rxi_rx (org_id, prescription_id),
    CONSTRAINT fk_rxi_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_rxi_rx FOREIGN KEY (prescription_id) REFERENCES prescriptions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE wards (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(120) NOT NULL,
    ward_type ENUM('GENERAL','SEMI_PRIVATE','PRIVATE','DELUXE','ICU','NICU','PICU','MATERNITY','ISOLATION') NOT NULL,
    floor_label VARCHAR(50) NULL,
    daily_bed_charge DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    daily_nursing_charge DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    is_icu TINYINT(1) NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ward_public_id (public_id),
    UNIQUE KEY uk_ward_code (org_id, branch_id, code),
    CONSTRAINT fk_ward_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ward_branch FOREIGN KEY (branch_id) REFERENCES branches (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE beds (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    ward_id BIGINT UNSIGNED NOT NULL,
    bed_number VARCHAR(30) NOT NULL,
    status ENUM('AVAILABLE','OCCUPIED','CLEANING','MAINTENANCE','RESERVED') NOT NULL DEFAULT 'AVAILABLE',
    version INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_bed_public_id (public_id),
    UNIQUE KEY uk_bed_num (org_id, branch_id, ward_id, bed_number),
    KEY idx_bed_status (org_id, branch_id, status),
    CONSTRAINT fk_bed_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_bed_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_bed_ward FOREIGN KEY (ward_id) REFERENCES wards (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE ipd_admissions (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    branch_id BIGINT UNSIGNED NOT NULL,
    admission_number VARCHAR(40) NOT NULL,
    patient_id BIGINT UNSIGNED NOT NULL,
    encounter_id BIGINT UNSIGNED NOT NULL,
    admitting_doctor_id BIGINT UNSIGNED NOT NULL,
    current_bed_id BIGINT UNSIGNED NULL,
    admission_type ENUM('PLANNED','EMERGENCY','OPD_TRANSFER') NOT NULL DEFAULT 'OPD_TRANSFER',
    status ENUM('ADMITTED','DISCHARGED','TRANSFERRED_OUT','LAMA','DECEASED','CANCELLED') NOT NULL DEFAULT 'ADMITTED',
    is_mlc TINYINT(1) NOT NULL DEFAULT 0,
    payer_type ENUM('SELF_PAY','INSURANCE','CORPORATE','GOVT_SCHEME') NOT NULL DEFAULT 'SELF_PAY',
    admitted_at DATETIME(6) NOT NULL,
    expected_discharge_at DATETIME(6) NULL,
    discharged_at DATETIME(6) NULL,
    provisional_diagnosis VARCHAR(500) NULL,
    version INT NOT NULL DEFAULT 0,
    created_by BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_ipd_public_id (public_id),
    UNIQUE KEY uk_ipd_adm_num (org_id, admission_number),
    KEY idx_ipd_active (org_id, branch_id, status),
    KEY idx_ipd_patient (org_id, patient_id, admitted_at DESC),
    CONSTRAINT fk_ipd_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ipd_branch FOREIGN KEY (branch_id) REFERENCES branches (id),
    CONSTRAINT fk_ipd_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_ipd_enc FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_ipd_doc FOREIGN KEY (admitting_doctor_id) REFERENCES doctor_profiles (id),
    CONSTRAINT fk_ipd_bed FOREIGN KEY (current_bed_id) REFERENCES beds (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE bed_transfers (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    admission_id BIGINT UNSIGNED NOT NULL,
    from_bed_id BIGINT UNSIGNED NULL,
    to_bed_id BIGINT UNSIGNED NOT NULL,
    reason VARCHAR(255) NULL,
    transferred_by BIGINT UNSIGNED NOT NULL,
    started_at DATETIME(6) NOT NULL,
    ended_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    KEY idx_bt_adm (org_id, admission_id, started_at),
    CONSTRAINT fk_bt_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_bt_adm FOREIGN KEY (admission_id) REFERENCES ipd_admissions (id),
    CONSTRAINT fk_bt_from FOREIGN KEY (from_bed_id) REFERENCES beds (id),
    CONSTRAINT fk_bt_to FOREIGN KEY (to_bed_id) REFERENCES beds (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE nursing_notes (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    admission_id BIGINT UNSIGNED NOT NULL,
    nurse_user_id BIGINT UNSIGNED NOT NULL,
    shift ENUM('MORNING','EVENING','NIGHT') NOT NULL,
    note_text TEXT NOT NULL,
    intake_output_ml JSON NULL,
    recorded_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_nn_adm (org_id, admission_id, recorded_at DESC),
    CONSTRAINT fk_nn_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_nn_adm FOREIGN KEY (admission_id) REFERENCES ipd_admissions (id),
    CONSTRAINT fk_nn_user FOREIGN KEY (nurse_user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE medication_administrations (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    org_id BIGINT UNSIGNED NOT NULL,
    admission_id BIGINT UNSIGNED NOT NULL,
    prescription_item_id BIGINT UNSIGNED NULL,
    drug_name_display VARCHAR(200) NOT NULL,
    dose_given VARCHAR(100) NOT NULL,
    scheduled_at DATETIME(6) NOT NULL,
    administered_at DATETIME(6) NULL,
    status ENUM('SCHEDULED','GIVEN','REFUSED','HELD','MISSED') NOT NULL DEFAULT 'SCHEDULED',
    administered_by BIGINT UNSIGNED NULL,
    remarks VARCHAR(255) NULL,
    PRIMARY KEY (id),
    KEY idx_mar_adm_sched (org_id, admission_id, scheduled_at),
    CONSTRAINT fk_mar_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_mar_adm FOREIGN KEY (admission_id) REFERENCES ipd_admissions (id),
    CONSTRAINT fk_mar_rxi FOREIGN KEY (prescription_item_id) REFERENCES prescription_items (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE discharge_summaries (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    public_id CHAR(36) NOT NULL,
    org_id BIGINT UNSIGNED NOT NULL,
    admission_id BIGINT UNSIGNED NOT NULL,
    discharge_condition ENUM('IMPROVED','CURED','UNCHANGED','REFERRED','LAMA','EXPIRED') NOT NULL,
    final_diagnosis TEXT NOT NULL,
    hospital_course TEXT NOT NULL,
    procedures_performed TEXT NULL,
    investigations_summary TEXT NULL,
    discharge_medications_text TEXT NULL,
    followup_instructions TEXT NULL,
    emergency_warning_signs TEXT NULL,
    pdf_s3_key VARCHAR(512) NULL,
    is_finalized TINYINT(1) NOT NULL DEFAULT 0,
    finalized_by BIGINT UNSIGNED NULL,
    finalized_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_ds_public_id (public_id),
    UNIQUE KEY uk_ds_adm (org_id, admission_id),
    CONSTRAINT fk_ds_org FOREIGN KEY (org_id) REFERENCES organizations (id),
    CONSTRAINT fk_ds_adm FOREIGN KEY (admission_id) REFERENCES ipd_admissions (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
