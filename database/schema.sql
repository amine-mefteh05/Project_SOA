-- =====================================================================
--  ParkSmart AI - Schéma de la base de données MySQL (8.x) / MariaDB (10.4+)
--  Exécution : mysql -u root -p < database/schema.sql
--  Les entités JPA (backend/.../model) sont VALIDÉES contre ce schéma au
--  démarrage (hibernate.hbm2ddl.auto = validate).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS parksmart
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE parksmart;

SET FOREIGN_KEY_CHECKS = 0;
DROP VIEW IF EXISTS v_reservation_details;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS reservation;
DROP TABLE IF EXISTS parking_spot;
DROP TABLE IF EXISTS parking;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- USERS : comptes ADMIN et DRIVER (mot de passe haché BCrypt)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(150) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    phone          VARCHAR(20)  NULL,
    role           VARCHAR(10)  NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN', 'DRIVER'))
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- PARKING : un parking et sa grille tarifaire
-- ---------------------------------------------------------------------
CREATE TABLE parking (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    code           VARCHAR(10)   NOT NULL,
    name           VARCHAR(100)  NOT NULL,
    address        VARCHAR(200)  NOT NULL,
    city           VARCHAR(60)   NOT NULL,
    zone           VARCHAR(60)   NOT NULL,
    latitude       DOUBLE        NULL,
    longitude      DOUBLE        NULL,
    hourly_rate    DECIMAL(8, 2) NOT NULL,
    daily_rate     DECIMAL(8, 2) NOT NULL,
    opening_hours  VARCHAR(60)   NULL,
    covered        BOOLEAN       NOT NULL DEFAULT FALSE,
    ev_charging    BOOLEAN       NOT NULL DEFAULT FALSE,
    description    VARCHAR(500)  NULL,
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_parking PRIMARY KEY (id),
    CONSTRAINT uk_parking_code UNIQUE (code),
    CONSTRAINT ck_parking_rates CHECK (hourly_rate > 0 AND daily_rate >= hourly_rate)
) ENGINE = InnoDB;

CREATE INDEX idx_parking_city_zone ON parking (city, zone);

-- ---------------------------------------------------------------------
-- PARKING_SPOT : places d'un parking (1 parking -> N places)
-- ---------------------------------------------------------------------
CREATE TABLE parking_spot (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    code         VARCHAR(10) NOT NULL,
    parking_id   BIGINT      NOT NULL,
    floor_level  INT         NOT NULL DEFAULT 0,
    type         VARCHAR(15) NOT NULL DEFAULT 'STANDARD',
    status       VARCHAR(15) NOT NULL DEFAULT 'EN_SERVICE',
    CONSTRAINT pk_parking_spot PRIMARY KEY (id),
    CONSTRAINT uk_spot_parking_code UNIQUE (parking_id, code),
    CONSTRAINT fk_spot_parking FOREIGN KEY (parking_id) REFERENCES parking (id) ON DELETE CASCADE,
    CONSTRAINT ck_spot_type CHECK (type IN ('STANDARD', 'COMPACT', 'ELECTRIQUE', 'PMR')),
    CONSTRAINT ck_spot_status CHECK (status IN ('EN_SERVICE', 'HORS_SERVICE'))
) ENGINE = InnoDB;

CREATE INDEX idx_spot_parking_status ON parking_spot (parking_id, status);

-- ---------------------------------------------------------------------
-- RESERVATION : une place sur une période [start_time, end_time[
-- Les réservations annulées restent dans la table (statut ANNULEE).
-- ---------------------------------------------------------------------
CREATE TABLE reservation (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    reference       VARCHAR(40)    NOT NULL,
    user_id         BIGINT         NOT NULL,
    spot_id         BIGINT         NOT NULL,
    start_time      DATETIME(6)    NOT NULL,
    end_time        DATETIME(6)    NOT NULL,
    duration_hours  INT            NOT NULL,
    price           DECIMAL(10, 2) NOT NULL,
    status          VARCHAR(15)    NOT NULL DEFAULT 'CONFIRMEE',
    vehicle_plate   VARCHAR(20)    NULL,
    created_at      DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    cancelled_at    DATETIME(6)    NULL,
    version         INT            NOT NULL DEFAULT 0,
    CONSTRAINT pk_reservation PRIMARY KEY (id),
    CONSTRAINT uk_reservation_reference UNIQUE (reference),
    CONSTRAINT fk_reservation_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_reservation_spot FOREIGN KEY (spot_id) REFERENCES parking_spot (id),
    CONSTRAINT ck_reservation_status CHECK (status IN ('CONFIRMEE', 'ANNULEE', 'TERMINEE')),
    CONSTRAINT ck_reservation_duration CHECK (duration_hours BETWEEN 1 AND 72),
    CONSTRAINT ck_reservation_period CHECK (end_time > start_time),
    CONSTRAINT ck_reservation_price CHECK (price >= 0)
) ENGINE = InnoDB;

-- Index de la requête de détection des chevauchements (règle métier n°4)
CREATE INDEX idx_reservation_spot_period ON reservation (spot_id, status, start_time, end_time);
CREATE INDEX idx_reservation_user ON reservation (user_id, start_time);

-- ---------------------------------------------------------------------
-- TICKET : 1 ticket <-> 1 réservation confirmée
-- ---------------------------------------------------------------------
CREATE TABLE ticket (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    ticket_number   VARCHAR(30) NOT NULL,
    reservation_id  BIGINT      NOT NULL,
    qr_token        VARCHAR(64) NOT NULL,
    issued_at       DATETIME(6) NOT NULL,
    valid_until     DATETIME(6) NOT NULL,
    CONSTRAINT pk_ticket PRIMARY KEY (id),
    CONSTRAINT uk_ticket_number UNIQUE (ticket_number),
    CONSTRAINT uk_ticket_reservation UNIQUE (reservation_id),
    CONSTRAINT uk_ticket_qr_token UNIQUE (qr_token),
    CONSTRAINT fk_ticket_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id) ON DELETE CASCADE
) ENGINE = InnoDB;

-- ---------------------------------------------------------------------
-- Vue pratique pour la démonstration (phpMyAdmin / console MySQL)
-- ---------------------------------------------------------------------
CREATE VIEW v_reservation_details AS
SELECT r.reference, u.full_name AS conducteur, p.code AS parking_code, p.name AS parking, s.code AS place,
       s.type AS type_place, r.start_time, r.end_time, r.duration_hours, r.price, r.status, t.ticket_number
FROM reservation r
         JOIN users u ON u.id = r.user_id
         JOIN parking_spot s ON s.id = r.spot_id
         JOIN parking p ON p.id = s.parking_id
         LEFT JOIN ticket t ON t.reservation_id = r.id;
