CREATE DATABASE IF NOT EXISTS USER
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE USER;

CREATE TABLE
    IF NOT EXISTS UserType (
        id INT PRIMARY KEY AUTO_INCREMENT,
        `type` VARCHAR(8) NOT NULL UNIQUE
    );

CREATE TABLE
    IF NOT EXISTS Country (
        id INT PRIMARY KEY AUTO_INCREMENT,
        country VARCHAR(40) NOT NULL,
        code VARCHAR(4) NOT NULL,
        UNIQUE KEY uq_country (country),
        UNIQUE KEY uq_code (code)
    );

CREATE TABLE
    IF NOT EXISTS `User` (
        id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY, -- means binary comparison: characters are compared by their raw byte values, with no case or accent rules -- So A and a are different
        user_type_id INT NOT NULL,
        email VARCHAR(320) NOT NULL,
        username VARCHAR(320) NOT NULL,
        display_name VARCHAR(320) NOT NULL,
        password_hash VARCHAR(700) NOT NULL,
        profile_pic VARCHAR(700) DEFAULT NULL,
        birth_date DATE DEFAULT NULL,
        country_id INT NOT NULL,
        created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
        last_updated DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
        --
        UNIQUE KEY uq_user_type_email (user_type_id, email),
        INDEX idx_email (email),
        INDEX idx_user_type_id (user_type_id),
        CONSTRAINT fk_user_user_type FOREIGN KEY (user_type_id) REFERENCES UserType (id) ON DELETE RESTRICT,
        CONSTRAINT fk_user_country FOREIGN KEY (country_id) REFERENCES Country (id) ON DELETE RESTRICT
    );

CREATE TABLE
    IF NOT EXISTS UserJWTToken (
        id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
        user_id CHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
        token_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
        expires_at DATETIME(3) NOT NULL,
        revoked_at DATETIME(3) DEFAULT NULL,
        created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
        --
        UNIQUE KEY uq_user_jwt_token_hash (token_hash),
        INDEX idx_user_jwt_token_user_id (user_id),
        INDEX idx_user_jwt_token_expires_at (expires_at),
        CONSTRAINT fk_user_token FOREIGN KEY (user_id) REFERENCES `User` (id) ON DELETE CASCADE
    );