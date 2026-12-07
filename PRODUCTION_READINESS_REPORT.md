# Derma Aline Aesthetics Skin Clinic — Production Readiness & Security Remediation Report

**Date:** December 7, 2026  
**Repository:** `derma-aline` (`main` base commit `e35d506` + local uncommitted remediation changes)  
**Assessor Role:** Senior Full-Stack Engineer, Application Security Engineer & DevSecOps Specialist  
**Final Verdict:** **CONDITIONALLY READY** *(Codebase remediation and automated test verification complete; manual credential rotation, Git history purge, and Render/Vercel production deployment are still required before public launch.)*

---

## 1. Executive Summary

A full-stack production-readiness audit and code remediation was performed across the React/Vite frontend, Spring Boot 3.4.13 / Spring Security backend, Flyway + Supabase PostgreSQL configuration, deployment manifests, and Git commit history for **Derma Aline Aesthetics Skin Clinic**.

All existing user portals (**Admin**, **Staff**, and **Customer**), editorial clinic UI/branding, responsive layouts, password visibility toggles, and automatic appointment booking workflows were preserved with zero breaking API changes.

Key remediations implemented in this session include:
- Enforcing **6-digit email OTP verification** (`PURPOSE_GUEST_BOOKING`) and strict rate limiting (`POST /api/appointments/request-otp`) on unauthenticated guest appointment bookings.
- Protecting irreversible destructive operations (`DELETE /api/admin/system/purge-all-data` and `DELETE /api/admin/clients`) with **administrator password re-verification and 2-minute action-bound short-lived step-up tokens** (`POST /api/admin/system/step-up-authorize`), audit logging, and transactional rollback.
- Consolidating runtime DDL previously in `DatabaseFixRunner.java` into versioned **Flyway migrations** (`V5` and `V6`), leaving Flyway + Hibernate `ddl-auto=validate` as the single schema source of truth.
- Eliminating unbounded `findAll()` queries, N+1 loops (such as `CustomerController` counting treatment records per customer and `ReportController` loading full tables), and raw JPA entity bindings/responses via **bounded Spring Data `Pageable` queries** (clamped to max size `100`) and dedicated request/response **DTOs**.
- Updating `Privacy.jsx` to remove the unverified HIPAA compliance claim and stale `admin@dermaaline.com` contact, replacing them with verified clinic contact details (`dermaalineaesthetics@gmail.com`, `+91 93195 44704`, Rajouri Garden, New Delhi) and explicit collection, retention, and deletion procedures.

---

## 2. Original Security & Engineering Issues Discovered

| ID | Severity | Category | Discovery Details |
| :--- | :--- | :--- | :--- |
| **F-01** | **Critical** | Secrets / Git History | Sensitive configuration and hardcoded credentials existed in historical Git commits (including `frontend/.env` tracked in `dac8e34`–`f4408c1`, Brevo key references `xkeysib-` in `dac8e34`/`f4408c1`, JWT/DB/mail properties in `application.properties` across `dac8e34`–`447d335`, and historical default passwords in `AdminBootstrap.java` such as `c24e904`). |
| **F-02** | **High** | Booking Security | Public `POST /api/appointments` accepted anonymous guest bookings without verifying email ownership, enabling spoofed/abusive slot reservations using third-party email addresses. |
| **F-03** | **High** | Destructive Admin Ops | `DELETE /api/admin/system/purge-all-data` (`SystemCleanupController`) and `DELETE /api/admin/clients` (`CustomerController`) required only static query parameter strings (`confirm=PURGE_ALL_PORTAL_DATA` / `DELETE_ALL_CLIENTS`) without password re-verification or short-lived step-up authorization, and `deleteAllCustomers` lacked `@Transactional`. |
| **F-04** | **High** | Privacy / Compliance | `frontend/src/pages/Privacy.jsx` contained an unsupported `"HIPAA-compliant database structure"` claim, listed an unverified email (`admin@dermaaline.com`), and omitted data retention and deletion procedures. |
| **F-05** | **Medium** | Database / Flyway | `DatabaseFixRunner.java` executed ~40+ runtime `CREATE TABLE` / `ALTER TABLE` / `CREATE INDEX` / `DROP CONSTRAINT` DDL statements on every application boot alongside Flyway migrations `V1`–`V4`, splitting schema authority. |
| **F-06** | **Medium** | Performance / Pagination | Unbounded `findAll()` queries and N+1 lookups existed in `AppointmentController.getAllAppointments`, `CustomerController.getAllCustomers` (per-customer query to count `treatment_records`), `ContactController.getAllContactMessages`, `ReportController.getOverviewReports` (loading entire `users`, `treatment_records`, and `contact_messages` tables), and `StaffPortalController` (`getCustomers`, `getEnquiries`, `getStaffAppointments`, `getTreatmentRecords`, `syncCompletedAppointments`). |
| **F-07** | **Medium** | Mass Assignment / Entity Exposure | `CustomerController.updateCustomer`, `TreatmentController.createTreatment` / `updateTreatment`, `ClinicSettingsController.updateSettings`, and `StaffPortalController.createCustomer` bound JPA entity types directly in `@RequestBody`; list endpoints also serialized raw JPA entities. |
| **F-08** | **Low** | Legacy Root Artifacts | Root-level legacy `package.json`, `package-lock.json`, `src/styles/global.css`, `src/styles/navbar.css`, and local `derma-aline-clean-release.zip` exist alongside `frontend/` and `backend/`. (Verified via ZIP entry scan that `derma-aline-clean-release.zip` contains no `.env` or credential files.) |

---

## 3. Issues Fixed

1. **Guest Appointment Booking Email Ownership OTP (`F-02`)**
   - Added `OtpService.PURPOSE_GUEST_BOOKING` (`generateAndSendGuestBookingOtp`) enforcing 5-minute OTP expiration, BCrypt OTP hashing, 60-second resend cooldown, and 5-attempt lockout.
   - Added `POST /api/appointments/request-otp` in `AppointmentController` with server-side email/name sanitization and honeypot validation.
   - Added `/api/appointments/request-otp` to `RateLimitingFilter` under the `otp-dispatch` bucket (`6 requests/minute` per client IP) and permitted it cleanly in `SecurityConfig`.
   - Updated `AppointmentController.createAppointment` so unauthenticated guest bookings (or bookings whose email differs from an authenticated principal without `STAFF`/`ADMIN` authority) require a valid 6-digit OTP (`requiresOtp: true` on `400` if omitted/invalid), while preserving authenticated Client Portal bookings, slot lock concurrency (`AppointmentSlotLock`), and automatic confirmation workflows.
   - Updated `Booking.jsx` inline UI (preserving existing visual design) to prompt guests for the 6-digit email verification code with resend countdown before final confirmation.

2. **Destructive Operations Protection & Step-Up Authorization (`F-03`)**
   - Added `JwtTokenProvider.generateStepUpToken` and `validateStepUpToken` issuing **2-minute (`120_000L` ms)** JWT tokens scoped to `(actorEmail, tokenVersion, "STEP_UP:" + action)`.
   - Created shared `StepUpAuthorizationService` verifying active `ADMIN`/`SUPER_ADMIN` role, BCrypt password re-verification, and step-up token validation, with audit events (`ADMIN_STEP_UP_GRANTED` / `ADMIN_STEP_UP_FAILED`).
   - Added `POST /api/admin/system/step-up-authorize` (rate-limited via `RateLimitingFilter`) and enforced step-up token or `X-Admin-Password` header verification on both `DELETE /api/admin/system/purge-all-data` and `DELETE /api/admin/clients` (now annotated `@Transactional(rollbackFor = Exception.class)`).
   - Added `X-StepUp-Token` and `X-Admin-Password` to `SecurityConfig` CORS `allowedHeaders`.
   - Replaced `window.confirm` in `AdminDashboard.jsx` (`handleDeleteAllClients` and `handlePurgeAllPortalData`) with a password re-verification modal with eye visibility toggle.

3. **Flyway Single Source of Truth (`F-05`)**
   - Created `V5__normalize_legacy_columns_and_indexes.sql` (`db/migration/`) for portable column-default normalization and query indexes.
   - Created `V6__postgresql_legacy_constraints_and_indexes.sql` (`db/postgresql/`) consolidating legacy PostgreSQL column nullable cleanups and lowercase expression indexes.
   - Removed all `CREATE TABLE`, `ALTER TABLE`, `CREATE INDEX`, and `DROP CONSTRAINT` statements from `DatabaseFixRunner.java`, retaining only optional `SUPER_ADMIN` role sync when `app.admin.email` is configured.

4. **Pagination, Query Efficiency, and Mass-Assignment DTOs (`F-06`, `F-07`)**
   - Created `PaginationUtils` enforcing bounded page sizes (`DEFAULT_PAGE_SIZE = 50`, `MAX_PAGE_SIZE = 100`), setting `X-Total-Count`, `X-Total-Pages`, `X-Page-Number`, and `X-Page-Size` headers (exposed in CORS), preserving existing JSON array responses by default while supporting optional `?paged=true` envelopes.
   - Added aggregate/grouped repository methods (`UserRepository.countByRole`, `ContactRepository.countByStatus` / `countByStatusIn`, `TreatmentRecordRepository.countRecordsByCustomerEmails` / `countGroupedByTreatmentName`, `CustomerRepository.searchCustomers`, `AppointmentRepository.findByStatusIgnoreCase`).
   - Replaced `CustomerController` N+1 loop with one `GROUP BY` query across the current customer page, and replaced `ReportController` full-table loads with SQL count/group aggregations.
   - Replaced bounded/raw entity usages across `AppointmentController`, `ClientPortalController`, `ContactController`, `CustomerController`, `StaffPortalController`, `TreatmentController`, and `ClinicSettingsController` using `AppointmentResponse`, `ContactMessageResponse`, `CustomerSummaryResponse`, `CustomerCreateRequest`, `CustomerUpdateRequest`, `TreatmentRequest`, and `ClinicSettingsRequest`.

5. **Privacy Policy & Contact Accuracy (`F-04`)**
   - Rewrote `frontend/src/pages/Privacy.jsx` to remove `"HIPAA-compliant"`, reflect clinic address (`First Floor, F-121, near Roshan di Kulfi, Main Market, Block F, Rajouri Garden, New Delhi, 110027`), email (`dermaalineaesthetics@gmail.com`), phone (`+91 93195 44704`), data collection purposes, accurate technical safeguards, and data retention/deletion request procedures.

---

## 4. Files Modified & Created

### Modified Files (`30` audited changes + `3` pre-existing CSS modifications in `frontend/src/styles/`)
- `backend/src/main/java/com/dermaaline/backend/config/DatabaseFixRunner.java`
- `backend/src/main/java/com/dermaaline/backend/config/SecurityConfig.java`
- `backend/src/main/java/com/dermaaline/backend/controller/AppointmentController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/ClientPortalController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/ClinicSettingsController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/ContactController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/CustomerController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/ReportController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/StaffPortalController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/SystemCleanupController.java`
- `backend/src/main/java/com/dermaaline/backend/controller/TreatmentController.java`
- `backend/src/main/java/com/dermaaline/backend/entity/ContactMessage.java`
- `backend/src/main/java/com/dermaaline/backend/repository/AppointmentRepository.java`
- `backend/src/main/java/com/dermaaline/backend/repository/ContactRepository.java`
- `backend/src/main/java/com/dermaaline/backend/repository/CustomerRepository.java`
- `backend/src/main/java/com/dermaaline/backend/repository/TreatmentRecordRepository.java`
- `backend/src/main/java/com/dermaaline/backend/repository/UserRepository.java`
- `backend/src/main/java/com/dermaaline/backend/security/JwtTokenProvider.java`
- `backend/src/main/java/com/dermaaline/backend/security/RateLimitingFilter.java`
- `backend/src/main/java/com/dermaaline/backend/service/OtpService.java`
- `backend/src/test/java/com/dermaaline/backend/controller/AppointmentControllerTest.java`
- `backend/src/test/java/com/dermaaline/backend/controller/StaffPortalControllerTest.java`
- `backend/src/test/java/com/dermaaline/backend/controller/SystemCleanupAndAuditIntegrationTest.java`
- `backend/src/test/java/com/dermaaline/backend/security/RateLimitingFilterTest.java`
- `backend/src/test/java/com/dermaaline/backend/security/SecurityAuthorizationTest.java`
- `backend/src/test/java/com/dermaaline/securitytest/SecurityTestConfig.java`
- `backend/src/test/java/derma_aline/BackendApplicationTests.java`
- `frontend/src/pages/AdminDashboard.jsx`
- `frontend/src/pages/Booking.jsx`
- `frontend/src/pages/Privacy.jsx`
- Pre-existing working-tree CSS modifications present before this audit: `frontend/src/styles/booking.css`, `frontend/src/styles/footer.css`, `frontend/src/styles/home.css`.

### Newly Created Files (`11` source/migration files + this report)
- `backend/src/main/java/com/dermaaline/backend/dto/AppointmentResponse.java`
- `backend/src/main/java/com/dermaaline/backend/dto/ClinicSettingsRequest.java`
- `backend/src/main/java/com/dermaaline/backend/dto/ContactMessageResponse.java`
- `backend/src/main/java/com/dermaaline/backend/dto/CustomerCreateRequest.java`
- `backend/src/main/java/com/dermaaline/backend/dto/CustomerSummaryResponse.java`
- `backend/src/main/java/com/dermaaline/backend/dto/CustomerUpdateRequest.java`
- `backend/src/main/java/com/dermaaline/backend/dto/PaginationUtils.java`
- `backend/src/main/java/com/dermaaline/backend/dto/TreatmentRequest.java`
- `backend/src/main/java/com/dermaaline/backend/security/StepUpAuthorizationService.java`
- `backend/src/main/resources/db/migration/V5__normalize_legacy_columns_and_indexes.sql`
- `backend/src/main/resources/db/postgresql/V6__postgresql_legacy_constraints_and_indexes.sql`
- `PRODUCTION_READINESS_REPORT.md`

---

## 5. Database Migrations Created

| Location | Version | Purpose |
| :--- | :--- | :--- |
| `backend/src/main/resources/db/migration/V5__normalize_legacy_columns_and_indexes.sql` | `V5` | Non-destructive legacy NULL default synchronization (`users`, `appointments`, `contact_messages`) and standard indexes on `treatment_records`, `contact_messages`, `appointments`, and `users (role, status)`. Compatible with H2 `MODE=PostgreSQL` and Supabase PostgreSQL. |
| `backend/src/main/resources/db/postgresql/V6__postgresql_legacy_constraints_and_indexes.sql` | `V6` | PostgreSQL-only conditional `DROP NOT NULL` cleanup for legacy `email_verification_otps` columns (`last_sent_at`, `hashed_otp`) plus lowercase expression indexes (`idx_users_email_lower`, `idx_appointments_customer_email_lower`, `idx_otps_email_lower_created`, `idx_treatment_records_email_lower`). |

*Note:* Existing `V1`–`V4` migrations already applied in production were left unmodified.

---

## 6. API Changes

| Endpoint | Change Summary | Compatibility |
| :--- | :--- | :--- |
| `POST /api/appointments/request-otp` *(New)* | Dispatches a 6-digit email verification OTP (`GUEST_BOOKING` purpose) for anonymous booking emails. Rate-limited to `6/min` per IP + `60s` email resend cooldown. | Additive |
| `POST /api/appointments` | Unauthenticated guest bookings now require a valid 6-digit `otp` matching `email` (returns `400` with `requiresOtp: true` if absent/invalid). Authenticated session bookings matching principal email (or Staff/Admin) proceed directly. | Preserved for signed-in clients; updated in `Booking.jsx` for guests |
| `POST /api/admin/system/step-up-authorize` *(New)* | Re-verifies Admin password and issues a 2-minute action-bound JWT (`stepUpToken`) for `DELETE_ALL_CLIENTS` or `PURGE_ALL_PORTAL_DATA`. Rate-limited. | Additive |
| `DELETE /api/admin/system/purge-all-data` | Now requires `confirm=PURGE_ALL_PORTAL_DATA` **and** either `X-StepUp-Token` or `X-Admin-Password` header; returns `403` (`requiresStepUp: true`) otherwise. | Synced with `AdminDashboard.jsx` |
| `DELETE /api/admin/clients` | Now requires `confirm=DELETE_ALL_CLIENTS` **and** either `X-StepUp-Token` or `X-Admin-Password` header; wrapped in `@Transactional(rollbackFor = Exception.class)`. | Synced with `AdminDashboard.jsx` |
| `GET /api/appointments`, `GET /api/contact`, `GET /api/admin/clients`, `GET /api/customers`, `GET /api/staff/customers`, `GET /api/staff/enquiries`, `GET /api/staff/appointments`, `GET /api/staff/treatments/records` | Accept `?page=0&size=50&paged=false` (`size` clamped to `1..100`), use sorted `Pageable` queries, expose `X-Total-Count`, `X-Total-Pages`, `X-Page-Number`, `X-Page-Size` headers, and return clean DTOs. `?paged=true` returns `{ content, page, size, totalElements, totalPages }`. | Backward-compatible array response by default |
| `PUT /api/admin/clients/{id}`, `POST/PUT /api/treatments`, `PUT /api/admin/settings`, `POST /api/staff/customers` | Switched `@RequestBody` from JPA entities to explicit request DTOs (`CustomerUpdateRequest`, `TreatmentRequest`, `ClinicSettingsRequest`, `CustomerCreateRequest`). | Backward-compatible JSON fields |

---

## 7. Tests Executed & Actual Results

All tests below were run **after** the final code edits:

1. **Frontend Lint & Production Build** (`npm --prefix frontend run lint` + `npm --prefix frontend run build`):
   - **Result:** **PASSED** (`0` ESLint errors; Vite 8.3.8 production bundle compiled cleanly in `2.06s`, `2220 modules transformed`).
2. **Frontend Dependency Security Audit** (`npm --prefix frontend audit --json`):
   - **Result:** **PASSED** (`0` vulnerabilities reported across `217` total dependencies: `48` prod, `167` dev, `32` optional, `11` peer).
3. **Backend Test Suite** (`mvn -f backend/pom.xml clean test` with `@ActiveProfiles("test")` on H2 `MODE=PostgreSQL` + Flyway `V1, V2, V5` + Hibernate `ddl-auto=validate`):
   - **Result:** **PASSED — `Tests run: 99, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)** across 19 test classes:
     - `AppointmentControllerTest`: 9 passed (includes guest OTP dispatch, missing-OTP `requiresOtp: true` rejection, valid-OTP booking, `size=500` page-size clamp to `100`, conflict, past-slot validation, honeypot rejection).
     - `AuthControllerTest`: 31 passed (login, OTP verify/cooldown/fail-closed behavior, disabled account lockout & `/account-status` verification, token version invalidation, staff reset, Supabase token verification).
     - `ClientPortalControllerTest`: 4 passed (IDOR cross-customer cancellation block, past appointment cancellation block, profile updates).
     - `ContactControllerTest`: 3 passed (XSS sanitization, validation, honeypot).
     - `HealthControllerTest`: 1 passed.
     - `StaffManagementControllerTest`: 4 passed (onboarding temp password, disable/enable toggle revoking active tokens, admin privilege escalation guard).
     - `StaffPortalControllerTest`: 2 passed (`Pageable` appointments + completion workflow).
     - `SystemCleanupAndAuditIntegrationTest`: 2 passed (real DB cleanup requiring step-up password verification/token, audit log preservation & delete block, SQL failure full transaction rollback). *(Executed safely against isolated in-memory H2, never production.)*
     - `TreatmentControllerTest`: 3 passed.
     - `JwtTokenProviderTest`: 4 passed (issuer/secret enforcement, invalid/expired rejection).
     - `RateLimitingFilterTest`: 3 passed (XFF spoof immunity on OTP/booking routes, `POST /api/appointments/request-otp` 429 lockout).
     - `RateLimitingPersistenceIntegrationTest`: 1 passed (DB-backed shared rate limit bucket durability).
     - `SecurityAuthorizationTest`: 7 passed (unauthenticated 403s, pending/disabled JWT revocation, customer/staff RBAC isolation, token-version invalidation, missing confirmation & missing step-up authorization 403s).
     - `AppointmentBookingServiceTest`: 9 passed (duplicate prevention, slot hours, inactive treatment guard, future validation).
     - `AppointmentConcurrencyIntegrationTest`: 7 passed (concurrent multi-thread booking race lock preventing overbooking).
     - `EmailServiceTest`: 4 passed.
     - `OtpServiceTest`: 4 passed (5-attempt lockout, 5-min expiry, cooldown, cleanup on failed send).
     - `BackendApplicationTests`: 1 passed (`flyway_schema_history` verified `>= 3` migrations matching JPA `ddl-auto=validate`).

*Scope caveat:* Backend tests execute against in-memory H2 `MODE=PostgreSQL` (`V1`, `V2`, `V5`); PostgreSQL-specific migration `V6` and Render/Supabase network integrations should be smoke-tested on staging/production startup after deployment.

---

## 8. Remaining Security & Operational Concerns

1. **Critical (External / History):** Historical commits on `origin/main` (`dac8e34`, `b733897`, `c24e904`, `27bb1fa`, `f4408c1`, etc.) still contain previously committed `.env` / default password / key material in Git history until scrubbed with `git-filter-repo` and force-pushed intentionally.
2. **High (External / Credentials):** If any credential that appeared in pre-hardening Git history has not yet been rotated since `f4408c1`, treat it as potentially compromised and rotate immediately (Database password, `JWT_SECRET`, `BREVO_API_KEY`, `SPRING_MAIL_PASSWORD`, Supabase `JWT_SECRET`/`anon` key if exposed, and initial Admin password).
3. **Medium (Supabase RLS vs Backend Role):** Ensure Supabase PostgreSQL RLS remains enabled on all clinic tables (`V3__enable_rls.sql`) so `anon` PostgREST access cannot read PII. Remember that direct JDBC connections from Render via the `postgres` role bypass RLS; authorization depends on Spring Security RBAC and parameterized JPA/Spring Data queries.
4. **Low (Cleanup / Hygiene):** Untracked `SECURITY_AUDIT_REPORT.md` (pre-existing) and legacy root tracked files (`package.json`, `package-lock.json`, `src/styles/global.css`, `src/styles/navbar.css`) can be tidied in a dedicated hygiene commit if desired (only after confirming Vercel Root Directory is strictly `frontend`).

---

## 9. Environment Variables Required

### Render (Backend Web Service — Root Directory `backend`)
- `SPRING_DATASOURCE_URL`: `jdbc:postgresql://db.<PROJECT_REF>.supabase.co:5432/postgres?prepareThreshold=0&preparedStatementCacheQueries=0&preferQueryMode=simple`
- `SPRING_DATASOURCE_USERNAME`: `postgres` (or dedicated least-privilege DB role)
- `SPRING_DATASOURCE_PASSWORD`: Strong rotated PostgreSQL password
- `JWT_SECRET`: High-entropy HS256 secret (`>= 32` characters, recommended 64 hex chars)
- `JWT_EXPIRATION_MS`: `86400000` (24 hours)
- `FRONTEND_URL`: `https://derma-aline.vercel.app`
- `CORS_ALLOWED_ORIGINS`: `https://derma-aline.vercel.app` (comma-separated exact origins, no `*`)
- `APPOINTMENTS_MAX_PER_SLOT`: `1`
- `APPOINTMENTS_OPEN_HOUR`: `10`
- `APPOINTMENTS_CLOSE_HOUR`: `20`
- `CLINIC_TIMEZONE`: `Asia/Kolkata`
- `BREVO_API_KEY` & `BREVO_SENDER_EMAIL`: HTTPS Port 443 email dispatch (required for Render outbound SMTP restrictions)
- `RESEND_API_KEY`: Optional secondary HTTPS email provider
- `SPRING_MAIL_USERNAME` & `SPRING_MAIL_PASSWORD`: Gmail SMTP fallback (`16`-char Google App Password)
- `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_JWT_SECRET`: Supabase Google SSO & token verification
- `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `STAFF_EMAIL`, `STAFF_PASSWORD`: Leave **blank** once accounts exist in PostgreSQL.

### Vercel (Frontend Static Site — Root Directory `frontend`)
- `VITE_API_BASE_URL`: `https://derma-aline.onrender.com/api`
- `VITE_SUPABASE_URL`: `https://<PROJECT_REF>.supabase.co`
- `VITE_SUPABASE_ANON_KEY`: Public Supabase anon key (**never** place `service_role`, `JWT_SECRET`, `BREVO_API_KEY`, or DB passwords in `frontend/.env`).

---

## 10. Manual Deployment & Verification Instructions

No commits, pushes, or deployments were executed automatically. After reviewing the working tree diff:

1. **Rotate Any Unrotated Credentials First** in Supabase, Brevo, Google App Passwords, and Render Environment Settings.
2. **Database Backup Before Deploying Backend:**
   ```bash
   pg_dump "$DATABASE_URL" --format=custom --no-owner --no-acl -f "derma_aline_pre_v5_v6_$(date +%Y%m%d_%H%M%S).dump"
   ```
3. **Review, Stage, Commit, and Push Code Manually:**
   ```powershell
   git status
   git diff
   git add -A
   git commit -m "Harden security, guest booking OTP, Flyway migrations V5/V6, step-up destructive auth, and pagination"
   git push origin main
   ```
4. **Verify Render Backend Deploy:**
   - Confirm Root Directory = `backend` (Docker build via `backend/Dockerfile`, non-root user, health check enabled).
   - Inspect Render boot logs to confirm Flyway applies `V5` and `V6` cleanly and `GET https://derma-aline.onrender.com/api/health` returns HTTP `200`.
5. **Verify Vercel Frontend Deploy:**
   - Confirm Root Directory = `frontend`, Build Command = `npm run build`, Output = `dist`, and `vercel.json` headers (`CSP`, `HSTS`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`) are present in HTTP response headers.
   - Smoke-test: `/privacy` content, `/booking` guest OTP send + booking flow, `/client/login`, `/staff/login`, `/owner/login` step-up password modal (cancel without executing purge!).

---

## 11. Git History Cleanup Instructions (Requires Explicit Owner Execution)

Because secrets/credentials (`frontend/.env`, legacy `application.properties`, historical default passwords in `AdminBootstrap.java`) existed in earlier commits on `origin/main`:

1. **Create an Offline Mirror Backup First:**
   ```bash
   git clone --mirror https://github.com/Apurv-dwivedi/derma_aline.git derma-aline-backup.git
   ```
2. **Rotate Every Exposed Secret** (mandatory before or immediately alongside cleanup; rewriting Git history alone does not revoke already-fetched keys).
3. **Rewrite History Safely in a Fresh Clone Using `git-filter-repo`:**
   ```bash
   pip install git-filter-repo
   git clone --mirror https://github.com/Apurv-dwivedi/derma_aline.git derma-aline-clean.git
   cd derma-aline-clean.git

   # Remove tracked secret files from all history
   git filter-repo --invert-paths \
     --path frontend/.env \
     --path backend/.env \
     --path creds.txt

   # Optional: replace literal exposed strings using an expressions file (one "literal==>REDACTED" per line, kept outside git)
   git filter-repo --replace-text ../secrets-to-redact.txt
   ```
4. **Verify Cleanliness Locally Before Force-Pushing:**
   ```bash
   git log --all -S "xkeysib-" --oneline
   git log --all -S "DermaAline#" --oneline
   git log --all --stat -- "frontend/.env" "backend/.env" "creds.txt"
   ```
   *(All three commands must return empty output before declaring history clean.)*
5. **Push Rewritten History Manually (Only After Backup & Verification):**
   ```bash
   git remote add origin https://github.com/Apurv-dwivedi/derma_aline.git
   git push --force --all origin
   git push --force --tags origin
   ```
6. **Collaborator Resynchronization:**
   Every developer/machine must reset or re-clone rather than merging old commits:
   ```bash
   git fetch origin
   git checkout main
   git reset --hard origin/main
   ```

---

## 12. Rollback Procedures

1. **Application Rollback (Render / Vercel):**
   - In **Vercel Dashboard -> Deployments**, promote the previous working deployment (`e35d506`) with one click.
   - In **Render Dashboard -> Deploys**, roll back to the previous Docker build (`e35d506`).
2. **Database Rollback (Additive Migrations V5/V6):**
   - `V5` and `V6` only add indexes and normalize null columns/legacy OTP nullability non-destructively; they do **not** drop tables or delete data.
   - If rolling back schema metadata strictly requires restoring prior state, restore the pre-deployment `pg_dump` snapshot via:
     ```bash
     pg_restore --clean --if-exists --no-owner --no-acl -d "$TARGET_DATABASE_URL" derma_aline_pre_v5_v6_YYYYMMDD_HHMMSS.dump
     ```
3. **Code-Only Local Undo:**
   - All changes in this audit remain uncommitted locally until you review and push; individual files can be inspected with `git diff` or restored selectively via `git checkout -- <path>`.

---

## 13. Final Production-Readiness Assessment

- **Assessment:** **CONDITIONALLY READY**
- **Justification:**
  - Every **Critical** and **High** codebase vulnerability identified during the audit (guest booking email verification + rate limiting, destructive admin password re-verification + short-lived step-up authorization, Flyway single source of truth via `V5`/`V6`, N+1 & unbounded query remediation, DTO mass-assignment protection, and accurate Privacy Policy disclosures) has been fixed in code and verified with **`99/99` passing backend JUnit/MockMvc/integration tests**, clean Vite/ESLint production builds, and `0` frontend dependency vulnerabilities.
  - Because `PRODUCTION READY` requires external credentials and remote history to be cleaned and deployed/verified in production—actions explicitly prohibited from automated execution in Section 12—the system reaches **CONDITIONALLY READY** pending completion of Sections 10 and 11 by the repository owner.
