# SwasthyaHMS — Backend API (Spring Boot 3 / Java 21)

Multi-tenant Healthcare Management System backend built as a **Modular Monolith** with package-by-feature boundaries, Flyway migrations (`V1`–`V9`), RS256 JWT rotation, TOTP 2FA, AES-256-GCM PII encryption, HMAC-SHA256 blind indexing, and immutable PHI audit logging.

## Modules
- `auth` — Login, TOTP 2FA, Refresh token family rotation + reuse detection, RBAC
- `tenant` — Organizations, branches, departments, audit log viewer
- `patient` — Registration, atomic UHID, DPDP Act 2023 consent ledger, ABDM M1, documents
- `appointment` — Doctor profiles, schedules, slot booking, live OPD token queue
- `clinical` — OPD encounters, vitals/BMI, ICD-10 search, e-Prescription PDF, IPD wards/beds/MAR/discharge
- `pharmacy` — Drug catalog, GRN batches, FEFO dispensing, Schedule H1/X register
- `lab` — Test catalog, orders, sample barcodes, result entry, pathologist verification & PDF
- `billing` — Payer tariffs, effective-dated India GST, sequential FY invoices, Razorpay & Credit Notes
- `portal` — Patient OTP login, family profile switcher, self-service records & bills
- `analytics` — Executive KPI & 7-day revenue/OPD aggregations

## Quick Start
```bash
# Requires Java 21, Maven 3.9+, MySQL 8.0
mvn test -Dtest="!AuthIntegrationTest"
mvn spring-boot:run
```
Swagger UI: `http://localhost:8080/swagger-ui.html`
