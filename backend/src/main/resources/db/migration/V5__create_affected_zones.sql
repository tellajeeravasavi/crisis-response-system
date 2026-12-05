CREATE TABLE affected_zones (
    id                    UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    incident_id           UUID             NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    name                  VARCHAR(120)     NOT NULL,
    latitude              DOUBLE PRECISION NOT NULL,
    longitude             DOUBLE PRECISION NOT NULL,
    population            INTEGER          NOT NULL,
    vulnerable_population INTEGER          NOT NULL,
    severity              VARCHAR(20)      NOT NULL,
    road_accessibility    VARCHAR(20)      NOT NULL,
    nearby_hospitals      INTEGER          NOT NULL DEFAULT 0,
    nearby_shelters       INTEGER          NOT NULL DEFAULT 0,
    medical_requirement   INTEGER          NOT NULL DEFAULT 0,
    rescue_requirement    INTEGER          NOT NULL DEFAULT 0,
    food_requirement      INTEGER          NOT NULL DEFAULT 0,
    water_requirement     INTEGER          NOT NULL DEFAULT 0,

    -- Priority score and its explainable breakdown (see docs/priority-scoring.md)
    severity_points       DOUBLE PRECISION NOT NULL DEFAULT 0,
    population_points     DOUBLE PRECISION NOT NULL DEFAULT 0,
    vulnerability_points  DOUBLE PRECISION NOT NULL DEFAULT 0,
    accessibility_points  DOUBLE PRECISION NOT NULL DEFAULT 0,
    facility_points       DOUBLE PRECISION NOT NULL DEFAULT 0,
    priority_score        DOUBLE PRECISION NOT NULL DEFAULT 0,
    priority_class        VARCHAR(10)      NOT NULL DEFAULT 'LOW',

    created_at            TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ      NOT NULL DEFAULT now(),

    CONSTRAINT uq_zone_name_per_incident UNIQUE (incident_id, name),
    CONSTRAINT chk_zone_population CHECK (population > 0),
    CONSTRAINT chk_zone_vulnerable_nonneg CHECK (vulnerable_population >= 0),
    CONSTRAINT chk_zone_vulnerable_le_population CHECK (vulnerable_population <= population),
    CONSTRAINT chk_zone_severity CHECK (severity IN ('LOW', 'MODERATE', 'HIGH', 'CRITICAL')),
    CONSTRAINT chk_zone_road_accessibility CHECK (road_accessibility IN ('GOOD', 'LIMITED', 'POOR', 'CUT_OFF')),
    CONSTRAINT chk_zone_priority_class CHECK (priority_class IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW')),
    CONSTRAINT chk_zone_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_zone_longitude CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT chk_zone_counts_nonneg CHECK (
        nearby_hospitals >= 0 AND nearby_shelters >= 0 AND medical_requirement >= 0
        AND rescue_requirement >= 0 AND food_requirement >= 0 AND water_requirement >= 0)
);

CREATE INDEX idx_zones_incident_priority ON affected_zones (incident_id, priority_score DESC);
