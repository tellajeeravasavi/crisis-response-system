CREATE TABLE ambulances (
    id                UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    vehicle_number    VARCHAR(30)      NOT NULL,
    type              VARCHAR(30)      NOT NULL,
    capacity          INTEGER          NOT NULL,
    medical_equipment VARCHAR(500),
    latitude          DOUBLE PRECISION NOT NULL,
    longitude         DOUBLE PRECISION NOT NULL,
    status            VARCHAR(20)      NOT NULL DEFAULT 'AVAILABLE',
    current_zone_id   UUID             REFERENCES affected_zones (id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_ambulances_vehicle_number UNIQUE (vehicle_number),
    CONSTRAINT chk_ambulances_type CHECK (type IN ('BASIC_LIFE_SUPPORT', 'ADVANCED_LIFE_SUPPORT', 'MOBILE_ICU')),
    CONSTRAINT chk_ambulances_capacity CHECK (capacity > 0),
    CONSTRAINT chk_ambulances_status CHECK (status IN ('AVAILABLE', 'ASSIGNED', 'IN_TRANSIT', 'BUSY', 'MAINTENANCE', 'OFFLINE')),
    CONSTRAINT chk_ambulances_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_ambulances_longitude CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX idx_ambulances_status ON ambulances (status);

CREATE TABLE rescue_teams (
    id              UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(120)     NOT NULL,
    specialization  VARCHAR(30)      NOT NULL,
    members         INTEGER          NOT NULL,
    latitude        DOUBLE PRECISION NOT NULL,
    longitude       DOUBLE PRECISION NOT NULL,
    status          VARCHAR(20)      NOT NULL DEFAULT 'AVAILABLE',
    current_zone_id UUID             REFERENCES affected_zones (id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_rescue_teams_name UNIQUE (name),
    CONSTRAINT chk_rescue_teams_specialization CHECK (specialization IN
        ('SEARCH_AND_RESCUE', 'WATER_RESCUE', 'FIRE_RESCUE', 'STRUCTURAL_COLLAPSE', 'MEDICAL_FIRST_RESPONSE')),
    CONSTRAINT chk_rescue_teams_members CHECK (members > 0),
    CONSTRAINT chk_rescue_teams_status CHECK (status IN ('AVAILABLE', 'ASSIGNED', 'IN_TRANSIT', 'BUSY', 'MAINTENANCE', 'OFFLINE')),
    CONSTRAINT chk_rescue_teams_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_rescue_teams_longitude CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX idx_rescue_teams_status ON rescue_teams (status);

-- Stock lines of relief supplies (medicines, first aid, equipment, food, water).
CREATE TABLE medical_supplies (
    id             UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    name           VARCHAR(150)     NOT NULL,
    category       VARCHAR(20)      NOT NULL,
    quantity       INTEGER          NOT NULL,
    unit           VARCHAR(20)      NOT NULL,
    location_name  VARCHAR(120)     NOT NULL,
    latitude       DOUBLE PRECISION NOT NULL,
    longitude      DOUBLE PRECISION NOT NULL,
    min_threshold  INTEGER          NOT NULL DEFAULT 0,
    expiry_date    DATE,
    created_at     TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_medical_supplies_name_location UNIQUE (name, location_name),
    CONSTRAINT chk_medical_supplies_category CHECK (category IN ('MEDICINE', 'FIRST_AID', 'EQUIPMENT', 'FOOD', 'WATER')),
    CONSTRAINT chk_medical_supplies_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_medical_supplies_threshold CHECK (min_threshold >= 0),
    CONSTRAINT chk_medical_supplies_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_medical_supplies_longitude CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX idx_medical_supplies_category ON medical_supplies (category);
