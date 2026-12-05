-- Append-only. user_id is intentionally NOT a foreign key so history survives user changes;
-- user_email is a snapshot taken at the time of the action.
CREATE TABLE audit_logs (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID,
    user_email  VARCHAR(255),
    action      VARCHAR(60)  NOT NULL,
    entity_type VARCHAR(60),
    entity_id   UUID,
    ip_address  VARCHAR(64),
    details     TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_created_at ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_entity     ON audit_logs (entity_type, entity_id);
CREATE INDEX idx_audit_logs_user       ON audit_logs (user_id);
CREATE INDEX idx_audit_logs_action     ON audit_logs (action);
