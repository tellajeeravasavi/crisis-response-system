CREATE TABLE response_plans (
    id                       UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    incident_id              UUID             NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    version                  INTEGER          NOT NULL,
    status                   VARCHAR(20)      NOT NULL,
    algorithm                VARCHAR(40)      NOT NULL,
    generated_by             UUID,
    generated_by_name        VARCHAR(150),
    approved_by              UUID,
    approved_by_name         VARCHAR(150),
    approved_at              TIMESTAMPTZ,
    zones_count              INTEGER          NOT NULL DEFAULT 0,
    shortfall_zones          INTEGER          NOT NULL DEFAULT 0,
    average_response_minutes DOUBLE PRECISION,
    worst_response_minutes   DOUBLE PRECISION,
    warnings_json            TEXT,
    simulation_id            UUID,
    created_at               TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at               TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_response_plans_incident_version UNIQUE (incident_id, version),
    CONSTRAINT chk_response_plans_status CHECK (status IN ('DRAFT', 'APPROVED', 'SUPERSEDED', 'CANCELLED'))
);
CREATE INDEX idx_response_plans_incident_status ON response_plans (incident_id, status);

-- One row per zone in a plan. Resource/facility names are snapshots, so plan history
-- stays readable even if a resource is renamed or deleted later.
CREATE TABLE response_plan_items (
    id                         UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id                    UUID             NOT NULL REFERENCES response_plans (id) ON DELETE CASCADE,
    zone_id                    UUID             REFERENCES affected_zones (id) ON DELETE SET NULL,
    zone_name                  VARCHAR(120)     NOT NULL,
    zone_rank                  INTEGER          NOT NULL,
    priority_score             DOUBLE PRECISION NOT NULL,
    priority_class             VARCHAR(10)      NOT NULL,
    required_ambulances        INTEGER          NOT NULL DEFAULT 0,
    required_rescue_teams      INTEGER          NOT NULL DEFAULT 0,
    required_medical_units     INTEGER          NOT NULL DEFAULT 0,
    hospital_id                UUID,
    hospital_name              VARCHAR(150),
    hospital_score             DOUBLE PRECISION,
    hospital_coverage_percent  INTEGER,
    hospital_travel_minutes    DOUBLE PRECISION,
    shelter_id                 UUID,
    shelter_name               VARCHAR(150),
    shelter_score              DOUBLE PRECISION,
    shelter_coverage_percent   INTEGER,
    shelter_travel_minutes     DOUBLE PRECISION,
    estimated_response_minutes DOUBLE PRECISION,
    responder_route_nodes      TEXT,
    evacuation_route_nodes     TEXT,
    warnings_json              TEXT,
    rationale_json             TEXT,
    created_at                 TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at                 TIMESTAMPTZ      NOT NULL DEFAULT now()
);
CREATE INDEX idx_response_plan_items_plan ON response_plan_items (plan_id, zone_rank);

CREATE TABLE plan_assignments (
    id              UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    item_id         UUID             NOT NULL REFERENCES response_plan_items (id) ON DELETE CASCADE,
    assignment_type VARCHAR(20)      NOT NULL,
    resource_id     UUID             NOT NULL,
    label           VARCHAR(150)     NOT NULL,
    detail          VARCHAR(100),
    quantity        INTEGER          NOT NULL DEFAULT 1,
    travel_minutes  DOUBLE PRECISION,
    score           DOUBLE PRECISION,
    allocation_round INTEGER,
    created_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT chk_plan_assignments_type CHECK (assignment_type IN ('AMBULANCE', 'RESCUE_TEAM', 'SUPPLY')),
    CONSTRAINT chk_plan_assignments_quantity CHECK (quantity > 0)
);
CREATE INDEX idx_plan_assignments_item ON plan_assignments (item_id);
