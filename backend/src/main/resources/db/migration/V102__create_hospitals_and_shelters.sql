CREATE TABLE hospitals (
    id                   UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    name                 VARCHAR(150)     NOT NULL,
    latitude             DOUBLE PRECISION NOT NULL,
    longitude            DOUBLE PRECISION NOT NULL,
    total_beds           INTEGER          NOT NULL,
    available_beds       INTEGER          NOT NULL,
    icu_beds             INTEGER          NOT NULL DEFAULT 0,
    available_icu_beds   INTEGER          NOT NULL DEFAULT 0,
    emergency_capacity   INTEGER          NOT NULL DEFAULT 0,
    specialization       VARCHAR(30)      NOT NULL,
    ambulance_accessible BOOLEAN          NOT NULL DEFAULT TRUE,
    status               VARCHAR(20)      NOT NULL DEFAULT 'OPERATIONAL',
    created_at           TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_hospitals_name UNIQUE (name),
    CONSTRAINT chk_hospitals_beds CHECK (total_beds >= 0 AND available_beds >= 0 AND available_beds <= total_beds),
    CONSTRAINT chk_hospitals_icu CHECK (icu_beds >= 0 AND available_icu_beds >= 0 AND available_icu_beds <= icu_beds),
    CONSTRAINT chk_hospitals_emergency CHECK (emergency_capacity >= 0),
    CONSTRAINT chk_hospitals_specialization CHECK (specialization IN
        ('GENERAL', 'TRAUMA', 'BURNS', 'PEDIATRIC', 'CARDIAC', 'INFECTIOUS_DISEASE')),
    CONSTRAINT chk_hospitals_status CHECK (status IN ('OPERATIONAL', 'LIMITED', 'FULL', 'CLOSED')),
    CONSTRAINT chk_hospitals_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_hospitals_longitude CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX idx_hospitals_status ON hospitals (status);

CREATE TABLE shelters (
    id                 UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    name               VARCHAR(150)     NOT NULL,
    latitude           DOUBLE PRECISION NOT NULL,
    longitude          DOUBLE PRECISION NOT NULL,
    total_capacity     INTEGER          NOT NULL,
    available_capacity INTEGER          NOT NULL,
    road_accessibility VARCHAR(20)      NOT NULL,
    status             VARCHAR(20)      NOT NULL DEFAULT 'OPERATIONAL',
    created_at         TIMESTAMPTZ      NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_shelters_name UNIQUE (name),
    CONSTRAINT chk_shelters_capacity CHECK (total_capacity >= 0 AND available_capacity >= 0 AND available_capacity <= total_capacity),
    CONSTRAINT chk_shelters_accessibility CHECK (road_accessibility IN ('GOOD', 'LIMITED', 'POOR', 'CUT_OFF')),
    CONSTRAINT chk_shelters_status CHECK (status IN ('OPERATIONAL', 'LIMITED', 'FULL', 'CLOSED')),
    CONSTRAINT chk_shelters_latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_shelters_longitude CHECK (longitude BETWEEN -180 AND 180)
);

CREATE TABLE shelter_facilities (
    shelter_id UUID        NOT NULL REFERENCES shelters (id) ON DELETE CASCADE,
    facility   VARCHAR(30) NOT NULL,
    PRIMARY KEY (shelter_id, facility),
    CONSTRAINT chk_shelter_facilities_facility CHECK (facility IN
        ('WATER', 'FOOD', 'MEDICAL', 'SANITATION', 'POWER', 'BEDDING', 'CHILD_CARE'))
);
