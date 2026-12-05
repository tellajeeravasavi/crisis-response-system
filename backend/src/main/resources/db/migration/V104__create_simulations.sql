CREATE TABLE simulations (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    incident_id       UUID NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    name              VARCHAR(150) NOT NULL,
    description       TEXT,
    status            VARCHAR(20) NOT NULL DEFAULT 'CREATED',
    base_plan_id      UUID REFERENCES response_plans (id) ON DELETE SET NULL,
    result_plan_id    UUID REFERENCES response_plans (id) ON DELETE SET NULL,
    comparison_json   TEXT,
    created_by        UUID,
    created_by_name   VARCHAR(150),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_simulations_status CHECK (status IN ('CREATED', 'RUNNING', 'COMPLETED', 'FAILED'))
);

CREATE INDEX idx_simulations_incident ON simulations (incident_id, created_at DESC);

CREATE TABLE simulation_changes (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    simulation_id     UUID NOT NULL REFERENCES simulations (id) ON DELETE CASCADE,
    change_type       VARCHAR(50) NOT NULL,
    target_id         UUID,
    target_name       VARCHAR(150),
    parameters_json   TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_sim_change_type CHECK (change_type IN (
        'BLOCK_ROAD', 'UNBLOCK_ROAD', 'REMOVE_AMBULANCE', 'REMOVE_RESCUE_TEAM',
        'REDUCE_HOSPITAL_BEDS', 'CHANGE_ZONE_SEVERITY', 'INCREASE_ZONE_POPULATION'
    ))
);

CREATE INDEX idx_simulation_changes_sim ON simulation_changes (simulation_id);
