-- Safe migration for existing flowpay_db.idempotency_keys table
-- Precondition check before running on a populated database:
--   SELECT COUNT(*) FROM idempotency_keys;
-- If rows exist, delete only expired rows or backfill sender_id from demo_transactions
-- before adding NOT NULL and uk_idempotency_sender_key. Never silently truncate active keys.

USE flowpay_db;

ALTER TABLE idempotency_keys
    DROP INDEX idempotency_key,
    DROP INDEX idx_key,
    ADD COLUMN sender_id BIGINT NOT NULL AFTER id,
    ADD CONSTRAINT fk_idempotency_sender FOREIGN KEY (sender_id) REFERENCES users(id),
    ADD CONSTRAINT uk_idempotency_sender_key UNIQUE (sender_id, idempotency_key);
