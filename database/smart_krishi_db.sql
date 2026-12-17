-- ============================================================================
-- SMART KRISHI - Farmer Expense and Crop Management System
-- MySQL Workbench Database Schema Script (MySQL 8.x)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS smart_krishi_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_krishi_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'FARMER',
    village VARCHAR(100),
    district VARCHAR(100),
    state VARCHAR(100),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    deleted BOOLEAN DEFAULT FALSE,
    deleted_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS farms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_name VARCHAR(120) NOT NULL,
    location VARCHAR(120) NOT NULL,
    district VARCHAR(100),
    state VARCHAR(100),
    total_area_acres DECIMAL(10,2) NOT NULL,
    soil_type VARCHAR(60),
    irrigation_type VARCHAR(60),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_farms_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS crop_master (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    crop_name VARCHAR(100) NOT NULL UNIQUE,
    crop_type VARCHAR(60) NOT NULL,
    ideal_season VARCHAR(40),
    duration_days INT,
    recommended_soil VARCHAR(80),
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS crop_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    farm_id BIGINT NOT NULL,
    crop_name VARCHAR(100) NOT NULL,
    variety VARCHAR(100),
    season VARCHAR(30) NOT NULL,
    sowing_date DATE NOT NULL,
    expected_harvest_date DATE,
    cultivated_area_acres DECIMAL(10,2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'GROWING',
    notes VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_crops_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_crops_farm FOREIGN KEY (farm_id) REFERENCES farms(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS expense_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL UNIQUE,
    description VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    crop_record_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    expense_date DATE NOT NULL,
    payment_mode VARCHAR(40),
    notes VARCHAR(400),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_expenses_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_expenses_crop FOREIGN KEY (crop_record_id) REFERENCES crop_records(id) ON DELETE CASCADE,
    CONSTRAINT fk_expenses_category FOREIGN KEY (category_id) REFERENCES expense_categories(id)
);

CREATE TABLE IF NOT EXISTS crop_sales (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    farmer_id BIGINT NOT NULL,
    crop_record_id BIGINT NOT NULL,
    sale_date DATE NOT NULL,
    quantity DECIMAL(10,2) NOT NULL,
    unit VARCHAR(30) NOT NULL,
    price_per_unit DECIMAL(12,2) NOT NULL,
    total_amount DECIMAL(14,2) NOT NULL,
    buyer_or_mandi VARCHAR(150),
    notes VARCHAR(400),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_sales_farmer FOREIGN KEY (farmer_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_sales_crop FOREIGN KEY (crop_record_id) REFERENCES crop_records(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_name VARCHAR(100) NOT NULL,
    user_role VARCHAR(20) NOT NULL,
    action_type VARCHAR(50) NOT NULL,
    description VARCHAR(400) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE OR REPLACE VIEW vw_crop_profit_loss AS
SELECT
    c.id AS crop_id,
    u.full_name AS farmer_name,
    f.farm_name,
    c.crop_name,
    c.season,
    c.cultivated_area_acres,
    COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.crop_record_id = c.id), 0) AS total_expense,
    COALESCE((SELECT SUM(s.total_amount) FROM crop_sales s WHERE s.crop_record_id = c.id), 0) AS total_income,
    COALESCE((SELECT SUM(s.total_amount) FROM crop_sales s WHERE s.crop_record_id = c.id), 0)
      - COALESCE((SELECT SUM(e.amount) FROM expenses e WHERE e.crop_record_id = c.id), 0) AS net_profit_loss
FROM crop_records c
JOIN users u ON c.farmer_id = u.id
JOIN farms f ON c.farm_id = f.id;
