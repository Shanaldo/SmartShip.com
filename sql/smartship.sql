-- SmartShip Jamaica – database schema (fresh install)
-- You normally don't need this file: the program creates and upgrades
-- these tables by itself on start-up (storage/SchemaManager.java).
-- Default logins are created on first run: clerk admin / admin@123, manager manager / manager123.

CREATE DATABASE IF NOT EXISTS smartship;
USE smartship;

CREATE TABLE IF NOT EXISTS customers (
    customer_id     VARCHAR(30)  NOT NULL PRIMARY KEY,
    username        VARCHAR(100) NOT NULL,
    password        VARCHAR(255) NOT NULL,
    email           VARCHAR(120),
    trn             VARCHAR(9)   NOT NULL UNIQUE,
    phone           VARCHAR(20),
    address         VARCHAR(400),
    status          VARCHAR(20)  NOT NULL DEFAULT 'Active',
    pickup_location VARCHAR(60),
    credit_balance  DECIMAL(12,2) NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS clerks (
    clerk_id     VARCHAR(10)  NOT NULL PRIMARY KEY,
    username     VARCHAR(60)  NOT NULL UNIQUE,
    password     VARCHAR(255) NOT NULL,
    name         VARCHAR(100),
    email        VARCHAR(120),
    phone_number VARCHAR(20),
    status       VARCHAR(20)  NOT NULL DEFAULT 'Active'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS managers (
    manager_id VARCHAR(10)  NOT NULL PRIMARY KEY,
    username   VARCHAR(60)  NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,
    name       VARCHAR(100),
    email      VARCHAR(120),
    phone      VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS drivers (
    driver_id        VARCHAR(20)  NOT NULL PRIMARY KEY,
    username         VARCHAR(60)  NOT NULL,
    password         VARCHAR(255) NOT NULL,
    fname            VARCHAR(60),
    lname            VARCHAR(60),
    phone_number     VARCHAR(20),
    vehicle_type     VARCHAR(20),
    vehicle_capacity INT NOT NULL DEFAULT 0,
    status           VARCHAR(20) NOT NULL DEFAULT 'Available'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS shipment (
    shipment_id       INT AUTO_INCREMENT PRIMARY KEY,
    customer_id       VARCHAR(30),
    tracking_number   VARCHAR(20) UNIQUE,
    sender_name       VARCHAR(100),
    sender_phone      VARCHAR(20),
    sender_address    VARCHAR(255),
    recipient_name    VARCHAR(100),
    recipient_phone   VARCHAR(20),
    recipient_address VARCHAR(255),
    weight            DOUBLE,
    length            DOUBLE,
    width             DOUBLE,
    height            DOUBLE,
    distance_km       DOUBLE,
    shipment_type     VARCHAR(20),
    distination_zone  VARCHAR(20),
    status            VARCHAR(30),
    driver_id         VARCHAR(20),
    assigned_driver   VARCHAR(120),
    created_at        DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS payments (
    payment_id   INT AUTO_INCREMENT PRIMARY KEY,
    customer_trn VARCHAR(9),
    shipment_id  VARCHAR(20),
    amount       DECIMAL(12,2),
    method       VARCHAR(40),
    status       VARCHAR(20),
    paid_at      DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS support_tickets (
    ticket_id    INT AUTO_INCREMENT PRIMARY KEY,
    customer_id  VARCHAR(30) NOT NULL,
    subject      VARCHAR(150) NOT NULL,
    message      TEXT NOT NULL,
    response     TEXT,
    responded_by VARCHAR(100),
    status       VARCHAR(20) NOT NULL DEFAULT 'Open',
    created_at   DATETIME,
    updated_at   DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS authorized_pickups (
    pickup_id    INT AUTO_INCREMENT PRIMARY KEY,
    customer_id  VARCHAR(30)  NOT NULL,
    full_name    VARCHAR(100) NOT NULL,
    phone        VARCHAR(20),
    relationship VARCHAR(40)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS pre_alerts (
    alert_id         INT AUTO_INCREMENT PRIMARY KEY,
    customer_id      VARCHAR(30) NOT NULL,
    carrier          VARCHAR(40),
    carrier_tracking VARCHAR(60),
    description      VARCHAR(200),
    declared_value   DECIMAL(12,2),
    expected_date    DATE,
    status           VARCHAR(30) NOT NULL DEFAULT 'Awaiting Arrival',
    created_at       DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS credit_transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id    VARCHAR(30) NOT NULL,
    amount         DECIMAL(12,2) NOT NULL,
    type           VARCHAR(20),
    note           VARCHAR(200),
    created_at     DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
