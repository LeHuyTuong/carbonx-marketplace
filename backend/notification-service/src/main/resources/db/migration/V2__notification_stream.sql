-- Forward-fix only: V1__init_notification.sql is already applied and must not be edited.
-- Align the notification log with the SSE contract (user_id / message / payload_json) and add
-- the idempotency ledger plus the mobile push token table owned by notification-service.
ALTER TABLE notifications
    CHANGE COLUMN recipient_user_id user_id BIGINT NOT NULL,
    CHANGE COLUMN body message TEXT NULL,
    MODIFY COLUMN event_id VARCHAR(64) NULL,
    ADD COLUMN payload_json TEXT NULL AFTER message;

CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at);

CREATE TABLE IF NOT EXISTS processed_events (
    event_id      VARCHAR(64) NOT NULL PRIMARY KEY,
    processed_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS device_tokens (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    provider     VARCHAR(16)  NOT NULL,
    token        VARCHAR(512) NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_device_token (provider, token),
    INDEX idx_device_token_user (user_id)
);
