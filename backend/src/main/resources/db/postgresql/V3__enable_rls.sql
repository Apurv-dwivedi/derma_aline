-- ============================================================================
-- V3 (PostgreSQL): Enforce Row Level Security (RLS) on All Clinical Tables
-- Executed in PostgreSQL / Supabase environments (Spring Boot Flyway location
-- classpath:db/migration/postgresql). Blocks anonymous/client browser PostgREST
-- access via VITE_SUPABASE_ANON_KEY while allowing the backend database role
-- (which connects as postgres / service owner with BYPASSRLS) full access.
-- ============================================================================

ALTER TABLE IF EXISTS users ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS customers ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS treatments ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS appointments ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS appointment_slot_locks ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS treatment_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS contact_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS staff_invitations ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS email_verification_otps ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS notifications ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS audit_logs ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS clinic_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE IF EXISTS rate_limit_buckets ENABLE ROW LEVEL SECURITY;
