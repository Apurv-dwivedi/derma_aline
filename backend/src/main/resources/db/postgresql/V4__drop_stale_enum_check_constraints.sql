-- ============================================================================
-- V4 (PostgreSQL): Drop stale Hibernate-generated enum CHECK constraints
-- Older Supabase schemas created via hbm2ddl.auto=update enforced enum CHECK
-- constraints from earlier entity versions (e.g., staff_invitations_status_check
-- before DISABLED was added), causing 500 constraint errors on status toggles.
-- ============================================================================

DO $$
DECLARE
    rec RECORD;
BEGIN
    FOR rec IN
        SELECT n.nspname AS schema_name, c.relname AS table_name, con.conname AS constraint_name
        FROM pg_constraint con
        JOIN pg_class c ON c.oid = con.conrelid
        JOIN pg_namespace n ON n.oid = c.relnamespace
        WHERE con.contype = 'c'
          AND n.nspname = 'public'
          AND c.relname IN (
              'users',
              'staff_invitations',
              'appointments',
              'contact_messages'
          )
    LOOP
        EXECUTE format('ALTER TABLE %I.%I DROP CONSTRAINT IF EXISTS %I', rec.schema_name, rec.table_name, rec.constraint_name);
    END LOOP;
END $$;
