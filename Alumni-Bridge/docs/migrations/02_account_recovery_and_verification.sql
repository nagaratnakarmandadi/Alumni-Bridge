-- =============================================================================
-- Migration: 02_account_recovery_and_verification.sql
-- Description: Non-destructive schema migration for Account Recovery & Email Verification
-- Target Database: alumni_db (MySQL 8.0+)
-- Safety Guarantee: NON-DESTRUCTIVE.
--                   - Uses ALTER TABLE ADD COLUMN IF NOT EXISTS or conditional check.
--                   - Uses CREATE TABLE IF NOT EXISTS.
--                   - Preserves all existing records in 'users' and associated tables.
-- =============================================================================

-- 1. Add email_verified flag to users table (defaulting to 1/TRUE for all existing users)
-- MySQL 8.0.29+ natively supports IF NOT EXISTS on ADD COLUMN
ALTER TABLE users ADD COLUMN IF NOT EXISTS email_verified TINYINT(1) NOT NULL DEFAULT 1;

-- Backfill existing users to TRUE in case column existed without default
UPDATE users SET email_verified = 1 WHERE email_verified IS NULL;

-- 2. Create password_reset_token table
CREATE TABLE IF NOT EXISTS password_reset_token (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token VARCHAR(255) NOT NULL,
    user_id BIGINT NOT NULL,
    expiry_date DATETIME(6) NOT NULL,
    used TINYINT(1) NOT NULL DEFAULT 0,
    CONSTRAINT uq_password_reset_token UNIQUE (token),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC;

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_prt_token ON password_reset_token (token);
CREATE INDEX IF NOT EXISTS idx_prt_user_id ON password_reset_token (user_id);

-- 3. Create email_verification_token table
CREATE TABLE IF NOT EXISTS email_verification_token (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token VARCHAR(255) NOT NULL,
    user_id BIGINT NOT NULL,
    expiry_date DATETIME(6) NOT NULL,
    used TINYINT(1) NOT NULL DEFAULT 0,
    CONSTRAINT uq_email_verification_token UNIQUE (token),
    CONSTRAINT fk_email_verify_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC;

-- Indexes for performance
CREATE INDEX IF NOT EXISTS idx_evt_token ON email_verification_token (token);
CREATE INDEX IF NOT EXISTS idx_evt_user_id ON email_verification_token (user_id);
