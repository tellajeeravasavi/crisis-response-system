-- Migration V108: Email OTP Verification, 2FA, and Password Reset Tables

-- 1. Add email_verified column to users table if not already present
ALTER TABLE users ADD COLUMN IF NOT EXISTS email_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Ensure all existing users are marked as email_verified so existing accounts remain active
UPDATE users SET email_verified = TRUE WHERE email_verified = FALSE;

-- 2. Create email_otps table
CREATE TABLE IF NOT EXISTS email_otps (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    otp_hash      VARCHAR(100) NOT NULL,
    purpose       VARCHAR(30)  NOT NULL,
    expires_at    TIMESTAMPTZ  NOT NULL,
    attempts      INT          NOT NULL DEFAULT 0,
    resend_count  INT          NOT NULL DEFAULT 0,
    last_sent_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    verified_at   TIMESTAMPTZ,
    consumed_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_email_otps_purpose CHECK (purpose IN ('EMAIL_VERIFICATION', 'LOGIN_2FA', 'PASSWORD_RESET'))
);

CREATE INDEX IF NOT EXISTS idx_email_otps_user_purpose ON email_otps (user_id, purpose);
CREATE INDEX IF NOT EXISTS idx_email_otps_expires_at ON email_otps (expires_at);
