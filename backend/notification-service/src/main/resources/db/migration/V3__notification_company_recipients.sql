-- Forward-fix only: V1 and V2 stay untouched. Canonical integration events identify recipients by
-- company (buyerCompanyId / sellerCompanyId / issuerCompanyId), so the log must accept a company
-- row without a user id. One event can produce two rows (buyer + seller), so the redundant unique
-- index on notifications.event_id is dropped; processed_events(event_id PK) stays the idempotency gate.
ALTER TABLE notifications
    MODIFY COLUMN user_id BIGINT NULL,
    ADD COLUMN company_id BIGINT NULL AFTER user_id,
    DROP INDEX event_id;

CREATE INDEX idx_notifications_company_id ON notifications (company_id, id);
