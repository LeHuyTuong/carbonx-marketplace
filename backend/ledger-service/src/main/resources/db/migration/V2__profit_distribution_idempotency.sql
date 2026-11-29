-- Profit distribution replays must be recognised by the caller-supplied idempotency key,
-- not guessed from a source report id. Backfill existing rows with the same deterministic
-- key the command service generates, then enforce uniqueness.
ALTER TABLE profit_distributions ADD COLUMN idempotency_key VARCHAR(128) NULL;

UPDATE profit_distributions
SET idempotency_key = CONCAT('DIST-', company_id, '-', source_report_id)
WHERE idempotency_key IS NULL;

ALTER TABLE profit_distributions MODIFY COLUMN idempotency_key VARCHAR(128) NOT NULL;

ALTER TABLE profit_distributions ADD CONSTRAINT uk_profit_distribution_idempotency UNIQUE (idempotency_key);
