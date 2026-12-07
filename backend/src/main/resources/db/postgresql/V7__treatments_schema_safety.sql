-- ============================================================================
-- V7 (PostgreSQL): Treatments & audit_logs legacy schema/sequence safety
-- Ensures pre-Flyway Supabase tables never fail INSERT/UPDATE due to stale
-- Hibernate CHECK constraints, NULL active defaults, or out-of-sync sequences.
-- ============================================================================

DO $$
DECLARE
    rec RECORD;
    seq_name TEXT;
    max_id BIGINT;
BEGIN
    -- 1. Drop any stale CHECK constraints on treatments and audit_logs
    FOR rec IN
        SELECT n.nspname AS schema_name, c.relname AS table_name, con.conname AS constraint_name
        FROM pg_constraint con
        JOIN pg_class c ON c.oid = con.conrelid
        JOIN pg_namespace n ON n.oid = c.relnamespace
        WHERE con.contype = 'c'
          AND n.nspname = 'public'
          AND c.relname IN ('treatments', 'audit_logs')
    LOOP
        EXECUTE format('ALTER TABLE %I.%I DROP CONSTRAINT IF EXISTS %I', rec.schema_name, rec.table_name, rec.constraint_name);
    END LOOP;

    -- 2. Normalize active column on treatments
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'treatments'
          AND column_name = 'active'
    ) THEN
        UPDATE public.treatments SET active = TRUE WHERE active IS NULL;
        ALTER TABLE public.treatments ALTER COLUMN active SET DEFAULT TRUE;
        ALTER TABLE public.treatments ALTER COLUMN active SET NOT NULL;
    END IF;

    -- 3. Drop unexpected NOT NULL on nullable metadata columns if left by legacy schemas
    FOR rec IN
        SELECT column_name
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'treatments'
          AND is_nullable = 'NO'
          AND column_name IN ('category', 'description', 'price', 'duration_minutes', 'image_url', 'created_at')
    LOOP
        EXECUTE format('ALTER TABLE public.treatments ALTER COLUMN %I DROP NOT NULL', rec.column_name);
    END LOOP;

    -- 4. Resynchronize primary-key sequences safely
    seq_name := pg_get_serial_sequence('public.treatments', 'id');
    IF seq_name IS NOT NULL THEN
        SELECT COALESCE(MAX(id), 0) INTO max_id FROM public.treatments;
        IF max_id > 0 THEN
            PERFORM setval(seq_name, max_id, true);
        ELSE
            PERFORM setval(seq_name, 1, false);
        END IF;
    END IF;

    seq_name := pg_get_serial_sequence('public.audit_logs', 'id');
    IF seq_name IS NOT NULL THEN
        SELECT COALESCE(MAX(id), 0) INTO max_id FROM public.audit_logs;
        IF max_id > 0 THEN
            PERFORM setval(seq_name, max_id, true);
        ELSE
            PERFORM setval(seq_name, 1, false);
        END IF;
    END IF;
END $$;
