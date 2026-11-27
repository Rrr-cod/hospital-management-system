-- V9: Starter India ICD-10 Codes & Effective-Dated India GST Tax Rules

INSERT INTO tax_rules (org_id, rule_code, category, threshold_amount, gst_rate, cgst_rate, sgst_rate, igst_rate, effective_from, effective_to) VALUES
(NULL, 'INDIA_CONSULTATION_EXEMPT', 'CONSULTATION', NULL, 0.00, 0.00, 0.00, 0.00, '2022-07-18', NULL),
(NULL, 'INDIA_DIAGNOSTIC_EXEMPT', 'DIAGNOSTIC', NULL, 0.00, 0.00, 0.00, 0.00, '2022-07-18', NULL),
(NULL, 'INDIA_NON_ICU_ROOM_ABOVE_5000', 'ROOM_RENT_NON_ICU', 5000.00, 5.00, 2.50, 2.50, 5.00, '2022-07-18', NULL),
(NULL, 'INDIA_PHARMACY_12', 'PHARMACY', NULL, 12.00, 6.00, 6.00, 12.00, '2017-07-01', NULL),
(NULL, 'INDIA_COSMETIC_18', 'COSMETIC_PROCEDURE', NULL, 18.00, 9.00, 9.00, 18.00, '2017-07-01', NULL);

INSERT INTO icd10_codes (code, short_description, long_description, chapter) VALUES
('J00', 'Acute nasopharyngitis (common cold)', 'Acute viral rhinitis and upper respiratory tract infection', 'Diseases of the respiratory system'),
('J06.9', 'Acute upper respiratory infection, unspecified', 'Acute URI NOS', 'Diseases of the respiratory system'),
('A01.0', 'Typhoid fever', 'Infection due to Salmonella typhi', 'Certain infectious and parasitic diseases'),
('A09', 'Infectious gastroenteritis and colitis, unspecified', 'Acute viral or bacterial diarrhea', 'Certain infectious and parasitic diseases'),
('A90', 'Dengue fever [classical dengue]', 'Dengue viral fever without warning signs', 'Certain infectious and parasitic diseases'),
('B50.9', 'Plasmodium falciparum malaria, unspecified', 'Malaria fever', 'Certain infectious and parasitic diseases'),
('E11.9', 'Type 2 diabetes mellitus without complications', 'Non-insulin dependent diabetes mellitus', 'Endocrine, nutritional and metabolic diseases'),
('I10', 'Essential (primary) hypertension', 'High blood pressure essential', 'Diseases of the circulatory system'),
('I20.9', 'Angina pectoris, unspecified', 'Ischemic chest pain', 'Diseases of the circulatory system'),
('J45.909', 'Unspecified asthma, uncomplicated', 'Bronchial asthma', 'Diseases of the respiratory system'),
('K21.9', 'Gastro-esophageal reflux disease without esophagitis', 'GERD / Acid peptic dyspepsia', 'Diseases of the digestive system'),
('K35.80', 'Unspecified acute appendicitis', 'Acute appendicitis without perforation', 'Diseases of the digestive system'),
('M54.5', 'Low back pain', 'Lumbar spondylosis / mechanical backache', 'Diseases of the musculoskeletal system'),
('N39.0', 'Urinary tract infection, site not specified', 'UTI', 'Diseases of the genitourinary system'),
('O80', 'Encounter for full-term uncomplicated delivery', 'Normal vaginal delivery', 'Pregnancy, childbirth and the puerperium'),
('R50.9', 'Fever, unspecified', 'Pyrexia of unknown origin', 'Symptoms, signs and abnormal clinical findings'),
('R51', 'Headache', 'Cephalalgia / Migraine screening', 'Symptoms, signs and abnormal clinical findings');
