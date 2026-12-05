CREATE TABLE road_nodes (
    id         UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    name       VARCHAR(120)     NOT NULL,
    latitude   DOUBLE PRECISION NOT NULL,
    longitude  DOUBLE PRECISION NOT NULL,
    created_at TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_road_nodes_name UNIQUE (name),
    CONSTRAINT chk_road_nodes_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_road_nodes_longitude CHECK (longitude BETWEEN -180 AND 180)
);

CREATE TABLE roads (
    id                    UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    code                  VARCHAR(20)      NOT NULL,
    name                  VARCHAR(150),
    source_node_id        UUID             NOT NULL REFERENCES road_nodes (id),
    destination_node_id   UUID             NOT NULL REFERENCES road_nodes (id),
    distance_km           DOUBLE PRECISION NOT NULL,
    base_travel_minutes   DOUBLE PRECISION NOT NULL,
    status                VARCHAR(10)      NOT NULL DEFAULT 'OPEN',
    risk_level            VARCHAR(10)      NOT NULL DEFAULT 'LOW',
    bidirectional         BOOLEAN          NOT NULL DEFAULT TRUE,
    created_at            TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_roads_code UNIQUE (code),
    CONSTRAINT uq_roads_source_destination UNIQUE (source_node_id, destination_node_id),
    CONSTRAINT chk_roads_different_nodes CHECK (source_node_id <> destination_node_id),
    CONSTRAINT chk_roads_distance CHECK (distance_km > 0),
    CONSTRAINT chk_roads_travel_minutes CHECK (base_travel_minutes > 0),
    CONSTRAINT chk_roads_status CHECK (status IN ('OPEN', 'BLOCKED')),
    CONSTRAINT chk_roads_risk CHECK (risk_level IN ('LOW', 'MEDIUM', 'HIGH'))
);

CREATE INDEX idx_roads_source      ON roads (source_node_id);
CREATE INDEX idx_roads_destination ON roads (destination_node_id);
