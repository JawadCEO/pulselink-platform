-- ============================================================
-- PulseLink Clinical Event Streaming Platform
-- Database Schema V1
-- ============================================================

-- Clinical Events (core table)
CREATE TABLE IF NOT EXISTS clinical_events (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id              VARCHAR(100) NOT NULL,
    fhir_resource_type      VARCHAR(50)  NOT NULL,
    fhir_payload            TEXT         NOT NULL,
    event_status            VARCHAR(30)  NOT NULL DEFAULT 'RECEIVED',
    urgency_level           VARCHAR(20)  NOT NULL DEFAULT 'ROUTINE',
    target_physician_id     VARCHAR(100),
    kafka_partition         INTEGER,
    kafka_topic             VARCHAR(100),
    routing_latency_nanos   BIGINT,
    retry_count             INTEGER      NOT NULL DEFAULT 0,
    ingested_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    routed_at               TIMESTAMPTZ,
    physician_alerted_at    TIMESTAMPTZ
);

-- Indexes for clinical_events
CREATE INDEX IF NOT EXISTS idx_ce_patient    ON clinical_events (patient_id);
CREATE INDEX IF NOT EXISTS idx_ce_status     ON clinical_events (event_status);
CREATE INDEX IF NOT EXISTS idx_ce_physician  ON clinical_events (target_physician_id);
CREATE INDEX IF NOT EXISTS idx_ce_ingested   ON clinical_events (ingested_at DESC);
CREATE INDEX IF NOT EXISTS idx_ce_urgency    ON clinical_events (urgency_level, event_status);

-- Users
CREATE TABLE IF NOT EXISTS pulselink_users (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    display_name  VARCHAR(100),
    active        BOOLEAN      NOT NULL DEFAULT TRUE
);

-- User Roles (join table for @ElementCollection)
CREATE TABLE IF NOT EXISTS clinical_event_user_roles (
    clinical_event_user_id  UUID        NOT NULL REFERENCES pulselink_users(id) ON DELETE CASCADE,
    roles                   VARCHAR(50) NOT NULL,
    PRIMARY KEY (clinical_event_user_id, roles)
);

-- Audit Trail (HIPAA compliance)
CREATE TABLE IF NOT EXISTS audit_trail (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    clinical_event_id   UUID         NOT NULL,
    actor_username      VARCHAR(50)  NOT NULL,
    action              VARCHAR(30)  NOT NULL,
    previous_status     VARCHAR(30),
    new_status          VARCHAR(30),
    actor_ip_address    VARCHAR(45),
    occurred_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_event_id  ON audit_trail (clinical_event_id);
CREATE INDEX IF NOT EXISTS idx_audit_actor     ON audit_trail (actor_username);
CREATE INDEX IF NOT EXISTS idx_audit_timestamp ON audit_trail (occurred_at DESC);

-- ============================================================
-- Seed Users (password: PulseLink2024!)
-- BCrypt hash of "PulseLink2024!"
-- ============================================================
INSERT INTO pulselink_users (id, username, password_hash, email, display_name, active) VALUES
    (gen_random_uuid(), 'sysadmin',   '$2a$12$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'sysadmin@pulselink.health',  'System Administrator',  TRUE),
    (gen_random_uuid(), 'dr.johnson', '$2a$12$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'johnson@pulselink.health',   'Dr. Marcus Johnson',    TRUE),
    (gen_random_uuid(), 'dr.patel',   '$2a$12$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'patel@pulselink.health',     'Dr. Priya Patel',       TRUE),
    (gen_random_uuid(), 'nurse.chen', '$2a$12$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'chen@pulselink.health',      'Charge Nurse Wei Chen', TRUE)
ON CONFLICT (username) DO NOTHING;

-- Assign roles
INSERT INTO clinical_event_user_roles (clinical_event_user_id, roles)
    SELECT id, 'ROLE_SYSTEM_ADMIN'        FROM pulselink_users WHERE username = 'sysadmin'   ON CONFLICT DO NOTHING;
INSERT INTO clinical_event_user_roles (clinical_event_user_id, roles)
    SELECT id, 'ROLE_ATTENDING_PHYSICIAN' FROM pulselink_users WHERE username = 'dr.johnson' ON CONFLICT DO NOTHING;
INSERT INTO clinical_event_user_roles (clinical_event_user_id, roles)
    SELECT id, 'ROLE_ATTENDING_PHYSICIAN' FROM pulselink_users WHERE username = 'dr.patel'   ON CONFLICT DO NOTHING;
INSERT INTO clinical_event_user_roles (clinical_event_user_id, roles)
    SELECT id, 'ROLE_CHARGE_NURSE'        FROM pulselink_users WHERE username = 'nurse.chen' ON CONFLICT DO NOTHING;
