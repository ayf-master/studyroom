CREATE DATABASE IF NOT EXISTS reservation_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE reservation_db;

CREATE TABLE IF NOT EXISTS classroom (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    name          VARCHAR(100) NOT NULL,
    capacity      INT NOT NULL,
    latitude      DECIMAL(10, 7) NULL,
    longitude     DECIMAL(10, 7) NULL,
    radius_meters INT NOT NULL DEFAULT 120,
    status        TINYINT NOT NULL DEFAULT 1,
    CONSTRAINT ck_classroom_capacity CHECK (capacity > 0),
    CONSTRAINT ck_classroom_radius CHECK (radius_meters > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS seat (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    classroom_id BIGINT NOT NULL,
    seat_no      VARCHAR(30) NOT NULL,
    status       TINYINT NOT NULL DEFAULT 1,
    CONSTRAINT fk_seat_classroom FOREIGN KEY (classroom_id) REFERENCES classroom (id),
    CONSTRAINT uk_seat_no UNIQUE (classroom_id, seat_no)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS reservation (
    id                    BIGINT PRIMARY KEY AUTO_INCREMENT,
    type                  VARCHAR(20) NOT NULL,
    user_id               BIGINT NOT NULL,
    classroom_id          BIGINT NOT NULL,
    seat_id               BIGINT NULL,
    reservation_date      DATE NOT NULL,
    start_time            TIME NOT NULL,
    end_time              TIME NOT NULL,
    status                VARCHAR(30) NOT NULL,
    check_in_at           DATETIME NULL,
    check_in_lat          DECIMAL(10, 7) NULL,
    check_in_lng          DECIMAL(10, 7) NULL,
    check_in_accuracy     DECIMAL(8, 2) NULL,
    cancel_at             DATETIME NULL,
    cancel_reason         VARCHAR(255) NULL,
    cancel_penalty_points INT NOT NULL DEFAULT 0,
    created_at            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_reservation_user (user_id, reservation_date, status),
    INDEX idx_reservation_classroom (classroom_id, reservation_date, start_time),
    CONSTRAINT fk_reservation_classroom FOREIGN KEY (classroom_id) REFERENCES classroom (id),
    CONSTRAINT fk_reservation_seat FOREIGN KEY (seat_id) REFERENCES seat (id)
) ENGINE = InnoDB;

-- One row represents one 30-minute classroom slot. FOR UPDATE serializes concurrent requests.
CREATE TABLE IF NOT EXISTS classroom_slot_occupancy (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    classroom_id  BIGINT NOT NULL,
    slot_date     DATE NOT NULL,
    slot_start    TIME NOT NULL,
    slot_end      TIME NOT NULL,
    mode          VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    booked_count  INT NOT NULL DEFAULT 0,
    capacity      INT NOT NULL,
    CONSTRAINT fk_slot_classroom FOREIGN KEY (classroom_id) REFERENCES classroom (id),
    CONSTRAINT uk_classroom_slot UNIQUE (classroom_id, slot_date, slot_start),
    CONSTRAINT ck_slot_count CHECK (booked_count >= 0)
) ENGINE = InnoDB;

-- Unique keys make "same seat slot" and "same student slot" races fail at the database.
CREATE TABLE IF NOT EXISTS seat_slot_occupancy (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    seat_id        BIGINT NOT NULL,
    slot_date      DATE NOT NULL,
    slot_start     TIME NOT NULL,
    reservation_id BIGINT NOT NULL,
    CONSTRAINT fk_seat_slot_seat FOREIGN KEY (seat_id) REFERENCES seat (id),
    CONSTRAINT fk_seat_slot_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id),
    CONSTRAINT uk_seat_slot UNIQUE (seat_id, slot_date, slot_start)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS student_slot_occupancy (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id        BIGINT NOT NULL,
    slot_date      DATE NOT NULL,
    slot_start     TIME NOT NULL,
    reservation_id BIGINT NOT NULL,
    CONSTRAINT fk_student_slot_reservation FOREIGN KEY (reservation_id) REFERENCES reservation (id),
    CONSTRAINT uk_student_slot UNIQUE (user_id, slot_date, slot_start)
) ENGINE = InnoDB;
