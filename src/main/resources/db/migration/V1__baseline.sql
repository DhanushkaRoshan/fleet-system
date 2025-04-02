-- Fleet Management System - baseline schema (v2 rewrite).
--
-- Replaces the 2016 hbm2ddl-generated schema. Changes of note:
--   * surrogate BIGINT AUTO_INCREMENT keys everywhere (the legacy app minted
--     integer ids from a timestamp in application code, which collided under
--     concurrent inserts and made composite keys necessary);
--   * money is DECIMAL, dates are DATE/DATETIME (the legacy schema kept prices,
--     dimensions and timestamps in VARCHAR(45) columns);
--   * misspelled tables/columns renamed (catogory/fule/maintaince/shedule,
--     DISCRIPTION, LONGETIUDE, EXPITE_DATE, CHASI_NUM);
--   * passwords are BCrypt hashes, not unsalted MD5;
--   * utf8mb4 throughout instead of latin1.
--
-- Soft deletes: rows carry status ACTIVE/INACTIVE/DELETED and are never removed.
-- Natural keys (employee_number, registration_number, ...) stay UNIQUE across all
-- rows including deleted ones - these identify real-world things and are not recycled.

SET NAMES utf8mb4;

CREATE TABLE organization (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(32)  NOT NULL,
    name        VARCHAR(150) NOT NULL,
    address     VARCHAR(255),
    email       VARCHAR(120),
    telephone   VARCHAR(32),
    telephone2  VARCHAR(32),
    fax         VARCHAR(32),
    website     VARCHAR(120),
    comment     VARCHAR(500),
    status      VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)  NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_organization_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE employee (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    organization_id     BIGINT       NOT NULL,
    employee_number     VARCHAR(45)  NOT NULL,
    name                VARCHAR(150) NOT NULL,
    nic                 VARCHAR(24),
    gender              VARCHAR(16),
    birth_date          DATE,
    joined_date         DATE,
    email               VARCHAR(120),
    mobile              VARCHAR(32),
    telephone           VARCHAR(32),
    permanent_address   VARCHAR(255),
    temporary_address   VARCHAR(255),
    licence_number      VARCHAR(45),
    licence_expiry_date DATE,
    epf_number          VARCHAR(45),
    basic_salary        DECIMAL(12, 2),
    role                VARCHAR(24)  NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    photo               LONGBLOB,
    photo_content_type  VARCHAR(100),
    description         VARCHAR(500),
    status              VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at          DATETIME(6)  NOT NULL,
    created_by          VARCHAR(64),
    updated_at          DATETIME(6),
    updated_by          VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_number (employee_number),
    KEY ix_employee_organization (organization_id),
    KEY ix_employee_status (status),
    KEY ix_employee_licence_expiry (licence_expiry_date),
    CONSTRAINT fk_employee_organization FOREIGN KEY (organization_id) REFERENCES organization (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE category (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(80)  NOT NULL,
    description VARCHAR(255),
    status      VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)  NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE brand (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(80)  NOT NULL,
    description VARCHAR(255),
    status      VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)  NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_brand_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE fuel_type (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    name        VARCHAR(60)    NOT NULL,
    description VARCHAR(255),
    unit_price  DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status      VARCHAR(16)    NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)    NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_fuel_type_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE fuel_price_history (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    fuel_type_id   BIGINT         NOT NULL,
    unit_price     DECIMAL(10, 2) NOT NULL,
    effective_from DATE           NOT NULL,
    created_at     DATETIME(6)    NOT NULL,
    created_by     VARCHAR(64),
    PRIMARY KEY (id),
    KEY ix_fuel_price_history_type (fuel_type_id, effective_from),
    CONSTRAINT fk_fuel_price_history_type FOREIGN KEY (fuel_type_id) REFERENCES fuel_type (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE vendor (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(120) NOT NULL,
    address     VARCHAR(255),
    email       VARCHAR(120),
    telephone   VARCHAR(32),
    hotline     VARCHAR(32),
    fax         VARCHAR(32),
    website     VARCHAR(120),
    comment     VARCHAR(500),
    status      VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)  NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_vendor_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE vehicle (
    id                     BIGINT         NOT NULL AUTO_INCREMENT,
    organization_id        BIGINT         NOT NULL,
    registration_number    VARCHAR(45)    NOT NULL,
    make                   VARCHAR(60),
    model                  VARCHAR(60),
    class_type             VARCHAR(60),
    category_id            BIGINT,
    fuel_type_id           BIGINT,
    capacity               VARCHAR(45),
    engine_number          VARCHAR(45),
    chassis_number         VARCHAR(45),
    year_manufactured      SMALLINT,
    imported_on            DATE,
    registered_on          DATE,
    number_of_wheels       SMALLINT,
    tyre_size              VARCHAR(45),
    length_mm              INT,
    width_mm               INT,
    height_mm              INT,
    purchase_price         DECIMAL(14, 2),
    depreciation_per_year  DECIMAL(6, 2),
    insurance_company      VARCHAR(120),
    insurance_expiry_date  DATE,
    licence_number         VARCHAR(45),
    licence_expiry_date    DATE,
    odometer_km            INT            NOT NULL DEFAULT 0,
    status                 VARCHAR(16)    NOT NULL DEFAULT 'ACTIVE',
    created_at             DATETIME(6)    NOT NULL,
    created_by             VARCHAR(64),
    updated_at             DATETIME(6),
    updated_by             VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_vehicle_registration (registration_number),
    KEY ix_vehicle_organization (organization_id),
    KEY ix_vehicle_status (status),
    KEY ix_vehicle_insurance_expiry (insurance_expiry_date),
    KEY ix_vehicle_licence_expiry (licence_expiry_date),
    CONSTRAINT fk_vehicle_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_vehicle_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT fk_vehicle_fuel_type FOREIGN KEY (fuel_type_id) REFERENCES fuel_type (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE accessory (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    name        VARCHAR(120)   NOT NULL,
    brand_id    BIGINT,
    category_id BIGINT,
    units       VARCHAR(32),
    unit_price  DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    discount    DECIMAL(6, 2)  NOT NULL DEFAULT 0.00,
    comment     VARCHAR(500),
    status      VARCHAR(16)    NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)    NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    UNIQUE KEY uk_accessory_name (name),
    KEY ix_accessory_brand (brand_id),
    KEY ix_accessory_category (category_id),
    CONSTRAINT fk_accessory_brand FOREIGN KEY (brand_id) REFERENCES brand (id),
    CONSTRAINT fk_accessory_category FOREIGN KEY (category_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE accessory_price_history (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    accessory_id   BIGINT         NOT NULL,
    unit_price     DECIMAL(12, 2) NOT NULL,
    effective_from DATE           NOT NULL,
    created_at     DATETIME(6)    NOT NULL,
    created_by     VARCHAR(64),
    PRIMARY KEY (id),
    KEY ix_accessory_price_history_accessory (accessory_id, effective_from),
    CONSTRAINT fk_accessory_price_history_accessory FOREIGN KEY (accessory_id) REFERENCES accessory (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE accessory_vendor (
    accessory_id BIGINT NOT NULL,
    vendor_id    BIGINT NOT NULL,
    PRIMARY KEY (accessory_id, vendor_id),
    KEY ix_accessory_vendor_vendor (vendor_id),
    CONSTRAINT fk_accessory_vendor_accessory FOREIGN KEY (accessory_id) REFERENCES accessory (id),
    CONSTRAINT fk_accessory_vendor_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- One row per cost event against a vehicle. `type` replaces the legacy trick of
-- overloading tbl_maintaince.COMMENT as the category discriminator.
CREATE TABLE maintenance (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    vehicle_id       BIGINT         NOT NULL,
    type             VARCHAR(24)    NOT NULL,
    accessory_id     BIGINT,
    vendor_id        BIGINT,
    reference_number VARCHAR(64),
    description      VARCHAR(500),
    quantity         DECIMAL(12, 2) NOT NULL DEFAULT 1.00,
    unit_price       DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    discount         DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    total_price      DECIMAL(14, 2) NOT NULL DEFAULT 0.00,
    odometer_km      INT,
    performed_on     DATE           NOT NULL,
    expires_on       DATE,
    status           VARCHAR(16)    NOT NULL DEFAULT 'ACTIVE',
    created_at       DATETIME(6)    NOT NULL,
    created_by       VARCHAR(64),
    updated_at       DATETIME(6),
    updated_by       VARCHAR(64),
    PRIMARY KEY (id),
    KEY ix_maintenance_vehicle (vehicle_id),
    KEY ix_maintenance_type_date (type, performed_on),
    KEY ix_maintenance_expires (expires_on),
    CONSTRAINT fk_maintenance_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id),
    CONSTRAINT fk_maintenance_accessory FOREIGN KEY (accessory_id) REFERENCES accessory (id),
    CONSTRAINT fk_maintenance_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE schedule (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    title           VARCHAR(150) NOT NULL,
    start_from      VARCHAR(150),
    end_to          VARCHAR(150),
    start_at        DATETIME     NOT NULL,
    end_at          DATETIME     NOT NULL,
    schedule_status VARCHAR(16)  NOT NULL DEFAULT 'PLANNED',
    description     VARCHAR(500),
    comment         VARCHAR(500),
    status          VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at      DATETIME(6)  NOT NULL,
    created_by      VARCHAR(64),
    updated_at      DATETIME(6),
    updated_by      VARCHAR(64),
    PRIMARY KEY (id),
    KEY ix_schedule_window (start_at, end_at),
    KEY ix_schedule_status (schedule_status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE schedule_vehicle (
    schedule_id BIGINT NOT NULL,
    vehicle_id  BIGINT NOT NULL,
    PRIMARY KEY (schedule_id, vehicle_id),
    KEY ix_schedule_vehicle_vehicle (vehicle_id),
    CONSTRAINT fk_schedule_vehicle_schedule FOREIGN KEY (schedule_id) REFERENCES schedule (id),
    CONSTRAINT fk_schedule_vehicle_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE schedule_employee (
    schedule_id BIGINT NOT NULL,
    employee_id BIGINT NOT NULL,
    PRIMARY KEY (schedule_id, employee_id),
    KEY ix_schedule_employee_employee (employee_id),
    CONSTRAINT fk_schedule_employee_schedule FOREIGN KEY (schedule_id) REFERENCES schedule (id),
    CONSTRAINT fk_schedule_employee_employee FOREIGN KEY (employee_id) REFERENCES employee (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE gps_track (
    id          BIGINT         NOT NULL AUTO_INCREMENT,
    vehicle_id  BIGINT         NOT NULL,
    latitude    DECIMAL(10, 7) NOT NULL,
    longitude   DECIMAL(10, 7) NOT NULL,
    speed_kph   DECIMAL(6, 2),
    heading_deg DECIMAL(6, 2),
    recorded_at DATETIME(6)    NOT NULL,
    PRIMARY KEY (id),
    KEY ix_gps_track_vehicle_time (vehicle_id, recorded_at),
    CONSTRAINT fk_gps_track_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE vehicle_log (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    vehicle_id  BIGINT      NOT NULL,
    employee_id BIGINT,
    log_type    VARCHAR(24) NOT NULL,
    odometer_km INT,
    logged_at   DATETIME    NOT NULL,
    note        VARCHAR(500),
    status      VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6) NOT NULL,
    created_by  VARCHAR(64),
    updated_at  DATETIME(6),
    updated_by  VARCHAR(64),
    PRIMARY KEY (id),
    KEY ix_vehicle_log_vehicle_time (vehicle_id, logged_at),
    CONSTRAINT fk_vehicle_log_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicle (id),
    CONSTRAINT fk_vehicle_log_employee FOREIGN KEY (employee_id) REFERENCES employee (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE document (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    owner_type    VARCHAR(32)  NOT NULL,
    owner_id      BIGINT       NOT NULL,
    file_name     VARCHAR(255) NOT NULL,
    content_type  VARCHAR(120),
    size_bytes    BIGINT       NOT NULL DEFAULT 0,
    data          LONGBLOB     NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    created_by    VARCHAR(64),
    PRIMARY KEY (id),
    KEY ix_document_owner (owner_type, owner_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE activity_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(64),
    action      VARCHAR(32)  NOT NULL,
    entity_type VARCHAR(64)  NOT NULL,
    entity_id   BIGINT,
    detail      VARCHAR(500),
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY ix_activity_log_created (created_at),
    KEY ix_activity_log_entity (entity_type, entity_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE app_setting (
    setting_key   VARCHAR(64)  NOT NULL,
    setting_value VARCHAR(500),
    updated_at    DATETIME(6),
    updated_by    VARCHAR(64),
    PRIMARY KEY (setting_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE password_reset_token (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    token_hash VARCHAR(100) NOT NULL,
    employee_id BIGINT      NOT NULL,
    expires_at DATETIME(6)  NOT NULL,
    used_at    DATETIME(6),
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_password_reset_token_hash (token_hash),
    KEY ix_password_reset_token_employee (employee_id),
    CONSTRAINT fk_password_reset_token_employee FOREIGN KEY (employee_id) REFERENCES employee (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
