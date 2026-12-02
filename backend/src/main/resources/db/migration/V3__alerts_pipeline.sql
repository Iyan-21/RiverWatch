-- Increment 3: flood zones, households, rainfall thresholds, forecast snapshots, alerts and deliveries.
-- Names follow SRS Section 5.1. New tables store times as TIMESTAMPTZ (UTC).

CREATE TABLE flood_zone (
    zone_id      BIGSERIAL PRIMARY KEY,
    barangay_id  BIGINT NOT NULL REFERENCES barangay (barangay_id),
    name         VARCHAR(100) NOT NULL,
    risk_level   VARCHAR(10) NOT NULL,
    latitude     NUMERIC(9,6),
    longitude    NUMERIC(9,6),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_zone_risk CHECK (risk_level IN ('LOW', 'MODERATE', 'HIGH'))
);
CREATE UNIQUE INDEX uq_zone_name ON flood_zone (barangay_id, lower(name));

CREATE TABLE household (
    household_id          BIGSERIAL PRIMARY KEY,
    user_id               BIGINT NOT NULL UNIQUE REFERENCES user_account (user_id) ON DELETE CASCADE,
    barangay_id           BIGINT NOT NULL REFERENCES barangay (barangay_id),
    zone_id               BIGINT NOT NULL REFERENCES flood_zone (zone_id),
    household_name        VARCHAR(120) NOT NULL,
    address_description   VARCHAR(255) NOT NULL,
    member_count          INTEGER NOT NULL,
    contact_number        VARCHAR(20) NOT NULL,
    telegram_chat_id      BIGINT,
    notify_enabled        BOOLEAN NOT NULL DEFAULT TRUE,
    link_code             VARCHAR(8),
    link_code_expires_at  TIMESTAMPTZ,
    verification_status   VARCHAR(10) NOT NULL DEFAULT 'PENDING',
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_household_members CHECK (member_count BETWEEN 1 AND 50),
    CONSTRAINT chk_household_status CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED'))
);
CREATE UNIQUE INDEX uq_household_chat ON household (telegram_chat_id) WHERE telegram_chat_id IS NOT NULL;
CREATE UNIQUE INDEX uq_household_link_code ON household (link_code) WHERE link_code IS NOT NULL;
CREATE INDEX ix_household_barangay ON household (barangay_id);

CREATE TABLE rainfall_threshold (
    threshold_id  BIGSERIAL PRIMARY KEY,
    barangay_id   BIGINT NOT NULL REFERENCES barangay (barangay_id),
    created_by    BIGINT REFERENCES user_account (user_id) ON DELETE SET NULL,
    name          VARCHAR(100) NOT NULL,
    rainfall_mm   NUMERIC(6,1) NOT NULL,
    window_hours  INTEGER NOT NULL,
    severity      VARCHAR(10) NOT NULL,
    is_active     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_threshold_mm CHECK (rainfall_mm > 0 AND rainfall_mm <= 500),
    CONSTRAINT chk_threshold_window CHECK (window_hours BETWEEN 1 AND 72),
    CONSTRAINT chk_threshold_severity CHECK (severity IN ('ADVISORY', 'WARNING', 'CRITICAL'))
);
CREATE UNIQUE INDEX uq_threshold_name ON rainfall_threshold (barangay_id, lower(name));

CREATE TABLE forecast_snapshot (
    snapshot_id       BIGSERIAL PRIMARY KEY,
    barangay_id       BIGINT NOT NULL REFERENCES barangay (barangay_id),
    fetched_at        TIMESTAMPTZ NOT NULL,
    period_start      TIMESTAMPTZ NOT NULL,
    period_end        TIMESTAMPTZ NOT NULL,
    hourly_precip_mm  JSONB NOT NULL,
    source            VARCHAR(30) NOT NULL
);
CREATE INDEX ix_snapshot_barangay_time ON forecast_snapshot (barangay_id, fetched_at DESC);

-- Alerts are never edited or deleted by users (FR-054). The threshold values are copied so history stays
-- correct even if the threshold is later changed or deleted.
CREATE TABLE alert (
    alert_id              BIGSERIAL PRIMARY KEY,
    barangay_id           BIGINT NOT NULL REFERENCES barangay (barangay_id),
    threshold_id          BIGINT REFERENCES rainfall_threshold (threshold_id) ON DELETE SET NULL,
    snapshot_id           BIGINT REFERENCES forecast_snapshot (snapshot_id),
    threshold_name        VARCHAR(100) NOT NULL,
    threshold_mm          NUMERIC(6,1) NOT NULL,
    window_hours          INTEGER NOT NULL,
    severity              VARCHAR(10) NOT NULL,
    forecast_rainfall_mm  NUMERIC(6,1) NOT NULL,
    message               TEXT NOT NULL,
    status                VARCHAR(12) NOT NULL,
    triggered_at          TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_alert_status CHECK (status IN ('DISPATCHING', 'COMPLETED', 'FAILED'))
);
CREATE INDEX ix_alert_barangay_time ON alert (barangay_id, triggered_at DESC);

CREATE TABLE alert_delivery (
    delivery_id    BIGSERIAL PRIMARY KEY,
    alert_id       BIGINT NOT NULL REFERENCES alert (alert_id),
    household_id   BIGINT REFERENCES household (household_id) ON DELETE SET NULL,
    channel        VARCHAR(10) NOT NULL,
    status         VARCHAR(10) NOT NULL,
    attempt_count  INTEGER NOT NULL DEFAULT 0,
    last_attempt_at TIMESTAMPTZ,
    sent_at        TIMESTAMPTZ,
    error_message  VARCHAR(255),
    CONSTRAINT chk_delivery_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);
CREATE INDEX ix_delivery_alert ON alert_delivery (alert_id);
CREATE INDEX ix_delivery_pending ON alert_delivery (status) WHERE status = 'PENDING';

-- Starting flood-prone zones so residents can register right away; officers can add, edit or delete them.
INSERT INTO flood_zone (barangay_id, name, risk_level) SELECT barangay_id, 'Riverbank area', 'HIGH' FROM barangay;
INSERT INTO flood_zone (barangay_id, name, risk_level) SELECT barangay_id, 'Low-lying area', 'MODERATE' FROM barangay;

-- Same protection as V2: block Supabase's public REST API; the backend (table owner) is not affected.
ALTER TABLE flood_zone          ENABLE ROW LEVEL SECURITY;
ALTER TABLE household           ENABLE ROW LEVEL SECURITY;
ALTER TABLE rainfall_threshold  ENABLE ROW LEVEL SECURITY;
ALTER TABLE forecast_snapshot   ENABLE ROW LEVEL SECURITY;
ALTER TABLE alert               ENABLE ROW LEVEL SECURITY;
ALTER TABLE alert_delivery      ENABLE ROW LEVEL SECURITY;
