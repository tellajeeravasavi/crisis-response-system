CREATE TABLE incidents (
    id            UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    title         VARCHAR(200)     NOT NULL,
    description   TEXT,
    disaster_type VARCHAR(20)      NOT NULL,
    severity      VARCHAR(20)      NOT NULL,
    latitude      DOUBLE PRECISION NOT NULL,
    longitude     DOUBLE PRECISION NOT NULL,
    status        VARCHAR(30)      NOT NULL,
    reported_at   TIMESTAMPTZ      NOT NULL,
    started_at    TIMESTAMPTZ,
    created_by    UUID             NOT NULL REFERENCES users (id),
    created_at    TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT chk_incidents_disaster_type CHECK (disaster_type IN ('FLOOD', 'CYCLONE', 'EARTHQUAKE', 'FIRE', 'LANDSLIDE', 'OTHER')),
    CONSTRAINT chk_incidents_severity CHECK (severity IN ('LOW', 'MODERATE', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_incidents_status CHECK (status IN ('REPORTED', 'ASSESSING', 'ACTIVE', 'RESPONSE_IN_PROGRESS', 'CONTAINED', 'RESOLVED', 'ARCHIVED')),
    CONSTRAINT chk_incidents_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_incidents_longitude CHECK (longitude BETWEEN -180 AND 180)
);

CREATE INDEX idx_incidents_status        ON incidents (status);
CREATE INDEX idx_incidents_disaster_type ON incidents (disaster_type);
CREATE INDEX idx_incidents_severity      ON incidents (severity);
CREATE INDEX idx_incidents_reported_at   ON incidents (reported_at DESC);
CREATE INDEX idx_incidents_created_by    ON incidents (created_by);

-- Timeline of what happened to an incident (status changes, edits, zones added...).
CREATE TABLE incident_events (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    incident_id UUID         NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    event_type  VARCHAR(40)  NOT NULL,
    message     VARCHAR(500) NOT NULL,
    actor_id    UUID         REFERENCES users (id),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_incident_events_incident ON incident_events (incident_id, created_at);
