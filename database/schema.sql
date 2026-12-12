-- API Health Monitoring & Predictive Incident Management System
-- MySQL 8.0 Schema

CREATE DATABASE IF NOT EXISTS api_health_monitor
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE api_health_monitor;

-- 1. Users table
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'USER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role),
    INDEX idx_users_active (active)
) ENGINE=InnoDB;

-- 2. Monitored Services table
CREATE TABLE IF NOT EXISTS services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    service_url VARCHAR(500) NOT NULL,
    environment VARCHAR(32) NOT NULL,
    description VARCHAR(500) NULL,
    health_status VARCHAR(32) NOT NULL DEFAULT 'HEALTHY',
    current_risk_score INT NOT NULL DEFAULT 0,
    latest_response_time_ms DOUBLE NOT NULL DEFAULT 0.0,
    latest_db_connection_usage_pct DOUBLE NOT NULL DEFAULT 0.0,
    latest_timeout_rate_pct DOUBLE NOT NULL DEFAULT 0.0,
    latest_failure_rate_pct DOUBLE NOT NULL DEFAULT 0.0,
    last_monitored_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_services_name_env UNIQUE (name, environment),
    INDEX idx_services_env (environment),
    INDEX idx_services_status (health_status),
    INDEX idx_services_risk (current_risk_score)
) ENGINE=InnoDB;

-- 3. Service Metrics table
CREATE TABLE IF NOT EXISTS service_metrics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    service_id BIGINT NOT NULL,
    response_time_ms DOUBLE NOT NULL,
    db_connection_usage_pct DOUBLE NOT NULL,
    timeout_rate_pct DOUBLE NOT NULL,
    failure_rate_pct DOUBLE NOT NULL,
    request_count BIGINT NOT NULL DEFAULT 0,
    calculated_risk_score INT NOT NULL DEFAULT 0,
    health_status VARCHAR(32) NOT NULL,
    is_simulated BOOLEAN NOT NULL DEFAULT FALSE,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_metrics_service FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE,
    INDEX idx_metrics_service_recorded (service_id, recorded_at),
    INDEX idx_metrics_recorded (recorded_at)
) ENGINE=InnoDB;

-- 4. Risk Thresholds Configuration table
CREATE TABLE IF NOT EXISTS risk_thresholds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_name VARCHAR(100) NOT NULL,
    max_response_time_ms DOUBLE NOT NULL DEFAULT 500.0,
    max_db_connection_usage_pct DOUBLE NOT NULL DEFAULT 80.0,
    max_timeout_rate_pct DOUBLE NOT NULL DEFAULT 5.0,
    max_failure_rate_pct DOUBLE NOT NULL DEFAULT 5.0,
    weight_response_time INT NOT NULL DEFAULT 25,
    weight_db_connection INT NOT NULL DEFAULT 25,
    weight_timeout_rate INT NOT NULL DEFAULT 30,
    weight_failure_rate INT NOT NULL DEFAULT 20,
    incident_risk_threshold INT NOT NULL DEFAULT 50,
    critical_risk_threshold INT NOT NULL DEFAULT 90,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_thresholds_name UNIQUE (config_name),
    INDEX idx_thresholds_active (is_active)
) ENGINE=InnoDB;

-- 5. Incidents table
CREATE TABLE IF NOT EXISTS incidents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_code VARCHAR(40) NOT NULL,
    service_id BIGINT NOT NULL,
    risk_score INT NOT NULL,
    severity VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    title VARCHAR(255) NOT NULL,
    condition_signature VARCHAR(255) NOT NULL,
    triggered_rules VARCHAR(500) NOT NULL,
    observed_response_time_ms DOUBLE NOT NULL,
    observed_db_connection_usage_pct DOUBLE NOT NULL,
    observed_timeout_rate_pct DOUBLE NOT NULL,
    observed_failure_rate_pct DOUBLE NOT NULL,
    summary TEXT NOT NULL,
    possible_causes TEXT NOT NULL,
    recommended_actions TEXT NOT NULL,
    is_simulated BOOLEAN NOT NULL DEFAULT FALSE,
    acknowledged_at TIMESTAMP NULL,
    resolved_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_incidents_code UNIQUE (incident_code),
    CONSTRAINT fk_incidents_service FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE CASCADE,
    INDEX idx_incidents_service_status (service_id, status),
    INDEX idx_incidents_severity (severity),
    INDEX idx_incidents_status (status),
    INDEX idx_incidents_created (created_at)
) ENGINE=InnoDB;

-- 6. Incident Evidence table
CREATE TABLE IF NOT EXISTS incident_evidence (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    evidence_type VARCHAR(40) NOT NULL,
    metric_name VARCHAR(80) NOT NULL,
    observed_value VARCHAR(120) NOT NULL,
    threshold_or_baseline VARCHAR(120) NOT NULL,
    description TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_evidence_incident FOREIGN KEY (incident_id) REFERENCES incidents(id) ON DELETE CASCADE,
    INDEX idx_evidence_incident (incident_id)
) ENGINE=InnoDB;
