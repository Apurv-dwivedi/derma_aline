-- V5: Single-source Flyway normalization & query-performance indexes (H2 PostgreSQL-mode & PostgreSQL compatible)

-- Normalize legacy NULL defaults safely
UPDATE users SET status = 'ACTIVE' WHERE status IS NULL;
UPDATE users SET role = 'CUSTOMER' WHERE role IS NULL;
UPDATE users SET token_version = 0 WHERE token_version IS NULL;

UPDATE appointments SET customer_name = patient_name WHERE customer_name IS NULL AND patient_name IS NOT NULL;
UPDATE appointments SET patient_name = customer_name WHERE patient_name IS NULL AND customer_name IS NOT NULL;
UPDATE appointments SET customer_email = email WHERE customer_email IS NULL AND email IS NOT NULL;
UPDATE appointments SET email = customer_email WHERE email IS NULL AND customer_email IS NOT NULL;
UPDATE appointments SET customer_phone = phone WHERE customer_phone IS NULL AND phone IS NOT NULL;
UPDATE appointments SET phone = customer_phone WHERE phone IS NULL AND customer_phone IS NOT NULL;

UPDATE contact_messages SET status = 'UNREAD' WHERE status IS NULL;

-- Performance indexes for paginated listings, client portal lookups, and CRM counts
CREATE INDEX IF NOT EXISTS idx_treatment_records_customer_email ON treatment_records (customer_email);
CREATE INDEX IF NOT EXISTS idx_treatment_records_date ON treatment_records (treatment_date);
CREATE INDEX IF NOT EXISTS idx_contact_messages_created ON contact_messages (created_at);
CREATE INDEX IF NOT EXISTS idx_appointments_created_at ON appointments (created_at);
CREATE INDEX IF NOT EXISTS idx_appointments_email ON appointments (email);
CREATE INDEX IF NOT EXISTS idx_users_role_status ON users (role, status);
