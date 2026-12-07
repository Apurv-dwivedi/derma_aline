-- V6: PostgreSQL-specific expression indexes and legacy OTP column constraint cleanup
-- Consolidates legacy schema fixes previously executed at runtime in DatabaseFixRunner.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'email_verification_otps'
          AND column_name = 'last_sent_at'
          AND is_nullable = 'NO'
    ) THEN
        ALTER TABLE public.email_verification_otps ALTER COLUMN last_sent_at DROP NOT NULL;
    END IF;

    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'email_verification_otps'
          AND column_name = 'hashed_otp'
          AND is_nullable = 'NO'
    ) THEN
        ALTER TABLE public.email_verification_otps ALTER COLUMN hashed_otp DROP NOT NULL;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_users_email_lower ON public.users (LOWER(email));
CREATE INDEX IF NOT EXISTS idx_appointments_customer_email_lower ON public.appointments (LOWER(customer_email));
CREATE INDEX IF NOT EXISTS idx_otps_email_lower_created ON public.email_verification_otps (LOWER(email), created_at DESC);
CREATE INDEX IF NOT EXISTS idx_treatment_records_email_lower ON public.treatment_records (LOWER(customer_email));
