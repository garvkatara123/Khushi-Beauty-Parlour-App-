-- ============================================================================
-- KHUSHI BEAUTY CLOUD — SAAS + MULTI-SALON MARKETPLACE
-- PRODUCTION-GRADE MULTI-TENANT DATABASE MIGRATION SCRIPT (MySQL 8+ / Aiven Cloud)
-- Version: V1__multi_tenant_saas_schema.sql
-- ============================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- 1. PLATFORM TENANTS / SALONS
CREATE TABLE IF NOT EXISTS salons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uuid VARCHAR(36) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(150) NOT NULL UNIQUE,
    tagline VARCHAR(255),
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) DEFAULT 'Uttar Pradesh',
    pincode VARCHAR(20) DEFAULT '204101',
    latitude DECIMAL(10, 8),
    longitude DECIMAL(11, 8),
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100),
    owner_name VARCHAR(100) NOT NULL,
    owner_phone VARCHAR(20) NOT NULL,
    owner_email VARCHAR(100) NOT NULL,
    is_verified BOOLEAN DEFAULT FALSE,
    verification_status VARCHAR(30) DEFAULT 'PENDING', -- PENDING, VERIFIED, REJECTED
    subscription_plan VARCHAR(50) DEFAULT 'PRO', -- FREE, STARTER, PRO, ENTERPRISE
    commission_rate_percent DECIMAL(5, 2) DEFAULT 5.00,
    rating DECIMAL(3, 2) DEFAULT 4.80,
    reviews_count INT DEFAULT 0,
    image_url VARCHAR(500),
    cover_image_url VARCHAR(500),
    status VARCHAR(30) DEFAULT 'ACTIVE', -- ACTIVE, SUSPENDED, PENDING_REVIEW
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_salon_city (city),
    INDEX idx_salon_status (status),
    INDEX idx_salon_verified (is_verified)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. SALON BRANCHES
CREATE TABLE IF NOT EXISTS salon_branches (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NOT NULL,
    branch_name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    is_main_branch BOOLEAN DEFAULT FALSE,
    opening_time VARCHAR(10) DEFAULT '09:00 AM',
    closing_time VARCHAR(10) DEFAULT '08:00 PM',
    status VARCHAR(30) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    INDEX idx_branch_tenant (salon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. PLATFORM USERS (Supports Multi-Role & Tenant Association)
CREATE TABLE IF NOT EXISTS platform_users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NULL, -- NULL for PLATFORM_SUPER_ADMIN and independent CUSTOMERS
    role VARCHAR(40) NOT NULL, -- PLATFORM_SUPER_ADMIN, SALON_OWNER, SALON_MANAGER, STAFF, CUSTOMER
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    gender VARCHAR(20) DEFAULT 'Female',
    date_of_birth DATE NULL,
    address TEXT NULL,
    profile_image_url VARCHAR(500) NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE SET NULL,
    INDEX idx_user_role (role),
    INDEX idx_user_tenant (salon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. SALON STAFF & STYLISTS
CREATE TABLE IF NOT EXISTS salon_staff (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NOT NULL,
    branch_id BIGINT NULL,
    user_id BIGINT NULL,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(120),
    phone VARCHAR(20) NOT NULL,
    specialization VARCHAR(150) NOT NULL,
    experience_years INT DEFAULT 3,
    gender VARCHAR(20) DEFAULT 'Female',
    profile_image_url VARCHAR(500),
    is_approved BOOLEAN DEFAULT TRUE,
    is_available BOOLEAN DEFAULT TRUE,
    is_online BOOLEAN DEFAULT TRUE,
    duty_status VARCHAR(30) DEFAULT 'ON_DUTY', -- ON_DUTY, ON_BREAK, OFF_DUTY
    rating DECIMAL(3, 2) DEFAULT 4.90,
    reviews_count INT DEFAULT 0,
    salary_monthly DECIMAL(10, 2) DEFAULT 0.00,
    commission_cut_percent DECIMAL(5, 2) DEFAULT 10.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    FOREIGN KEY (branch_id) REFERENCES salon_branches(id) ON DELETE SET NULL,
    FOREIGN KEY (user_id) REFERENCES platform_users(id) ON DELETE SET NULL,
    INDEX idx_staff_tenant (salon_id),
    INDEX idx_staff_branch (branch_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. SALON SERVICES CATALOGUE
CREATE TABLE IF NOT EXISTS salon_services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    category VARCHAR(60) NOT NULL, -- Hair Care, Facial, Makeup, Skin Care, Nails, Bridal
    description TEXT,
    duration_minutes INT NOT NULL DEFAULT 45,
    price_paise BIGINT NOT NULL, -- Stored in minor currency units (paise)
    original_price_paise BIGINT NOT NULL,
    price_display DECIMAL(10, 2) GENERATED ALWAYS AS (price_paise / 100.00) STORED,
    rating DECIMAL(3, 2) DEFAULT 4.90,
    reviews_count INT DEFAULT 0,
    image_url VARCHAR(500),
    is_popular BOOLEAN DEFAULT FALSE,
    is_trending BOOLEAN DEFAULT FALSE,
    inclusions_json JSON NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    INDEX idx_service_tenant (salon_id),
    INDEX idx_service_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. BOOKINGS & CONCURRENCY-PROTECTED TIME SLOTS
CREATE TABLE IF NOT EXISTS bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_ref VARCHAR(40) NOT NULL UNIQUE,
    salon_id BIGINT NOT NULL,
    branch_id BIGINT NULL,
    customer_id BIGINT NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    customer_phone VARCHAR(20) NOT NULL,
    service_id BIGINT NOT NULL,
    service_name VARCHAR(150) NOT NULL,
    service_duration_minutes INT NOT NULL,
    staff_id BIGINT NOT NULL,
    staff_name VARCHAR(120) NOT NULL,
    booking_date DATE NOT NULL,
    time_slot VARCHAR(30) NOT NULL,
    start_time_minutes INT NOT NULL, -- E.g., 600 for 10:00 AM
    end_time_minutes INT NOT NULL,   -- E.g., 660 for 11:00 AM
    status VARCHAR(30) DEFAULT 'CONFIRMED', -- PENDING, CONFIRMED, IN_PROGRESS, COMPLETED, CANCELLED
    amount_paise BIGINT NOT NULL,
    amount_display DECIMAL(10, 2) GENERATED ALWAYS AS (amount_paise / 100.00) STORED,
    platform_commission_paise BIGINT NOT NULL DEFAULT 0,
    salon_payable_paise BIGINT NOT NULL DEFAULT 0,
    payment_method VARCHAR(40) NOT NULL, -- UPI, CARD, NET_BANKING, CASH
    payment_status VARCHAR(30) DEFAULT 'PAID', -- PENDING, PAID, FAILED, REFUNDED
    customer_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    FOREIGN KEY (staff_id) REFERENCES salon_staff(id) ON DELETE RESTRICT,
    FOREIGN KEY (service_id) REFERENCES salon_services(id) ON DELETE RESTRICT,
    INDEX idx_booking_tenant (salon_id),
    INDEX idx_booking_customer (customer_id),
    INDEX idx_booking_staff (staff_id),
    INDEX idx_booking_date (booking_date),
    -- STRICT CONCURRENCY CONSTRAINT: Prevents double-booking same staff at same date & slot!
    UNIQUE KEY uq_staff_booking_slot (staff_id, booking_date, start_time_minutes)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. PAYMENTS & TRANSACTIONS
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    salon_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    invoice_number VARCHAR(50) NOT NULL UNIQUE,
    transaction_id VARCHAR(100) NOT NULL UNIQUE,
    amount_paise BIGINT NOT NULL,
    platform_fee_paise BIGINT NOT NULL DEFAULT 0,
    salon_net_paise BIGINT NOT NULL,
    payment_method VARCHAR(40) NOT NULL,
    payment_status VARCHAR(30) DEFAULT 'PAID',
    payment_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    gateway_response JSON NULL,
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    INDEX idx_payment_tenant (salon_id),
    INDEX idx_payment_booking (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. SAAS SUBSCRIPTION PLANS
CREATE TABLE IF NOT EXISTS subscription_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plan_name VARCHAR(60) NOT NULL UNIQUE,
    tagline VARCHAR(150),
    monthly_fee_paise BIGINT NOT NULL, -- E.g. 199900 for ₹1,999/mo
    commission_rate_percent DECIMAL(5, 2) NOT NULL DEFAULT 5.00,
    max_staff INT NOT NULL DEFAULT 10,
    max_branches INT NOT NULL DEFAULT 2,
    features_json JSON NOT NULL,
    is_active BOOLEAN DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. SALON SUBSCRIPTIONS
CREATE TABLE IF NOT EXISTS salon_subscriptions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    status VARCHAR(30) DEFAULT 'ACTIVE', -- ACTIVE, TRIAL, PAST_DUE, CANCELLED
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NULL,
    auto_renew BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    FOREIGN KEY (plan_id) REFERENCES subscription_plans(id) ON DELETE RESTRICT,
    INDEX idx_sub_tenant (salon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. COMMISSION LEDGER & SALON PAYOUTS
CREATE TABLE IF NOT EXISTS commission_ledger (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    gross_amount_paise BIGINT NOT NULL,
    platform_commission_paise BIGINT NOT NULL,
    salon_payable_paise BIGINT NOT NULL,
    settlement_status VARCHAR(30) DEFAULT 'SETTLED', -- PENDING, SETTLED, DISPUTED
    settled_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (salon_id) REFERENCES salons(id) ON DELETE CASCADE,
    FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE,
    INDEX idx_ledger_tenant (salon_id),
    INDEX idx_ledger_status (settlement_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. AUDIT LOGS FOR MULTI-TENANT ACTIONS
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    salon_id BIGINT NULL,
    user_id BIGINT NULL,
    action VARCHAR(100) NOT NULL,
    details TEXT,
    ip_address VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_tenant (salon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- ============================================================================
-- SEED INITIAL DATA: KHUSHI BEAUTY PARLOUR & CLOUD MARKETPLACE
-- ============================================================================

INSERT INTO salons (id, uuid, name, slug, tagline, address, city, phone, email, owner_name, owner_phone, owner_email, is_verified, verification_status, subscription_plan, commission_rate_percent, rating, reviews_count)
VALUES (1, '9f8b7c6d-5e4a-3b2c-1d0e-f9a8b7c6d5e4', 'Khushi Beauty Parlour', 'khushi-beauty-parlour', 'Your Beauty. Your Confidence. Your Happiness.', 'Kunjalpur Road, Near City Center', 'Hathras', '+91 9410448040', 'info@khushibeauty.com', 'Khushi Patel', '+91 9410448040', 'owner@khushibeauty.com', TRUE, 'VERIFIED', 'PRO', 5.00, 4.80, 2450)
ON DUPLICATE KEY UPDATE name=VALUES(name);

INSERT INTO subscription_plans (id, plan_name, tagline, monthly_fee_paise, commission_rate_percent, max_staff, max_branches, features_json)
VALUES 
(1, 'Starter', 'For boutique salons getting started', 0, 8.00, 3, 1, '["Basic Booking", "Online Listing", "Up to 3 Staff"]'),
(2, 'Pro', 'Most popular for established salons', 199900, 5.00, 15, 3, '["Priority Marketplace Placement", "Smart Slot Engine", "Up to 15 Staff", "Multi-Branch Support", "5% Low Commission"]'),
(3, 'Enterprise', 'For large multi-city chains', 499900, 3.00, 100, 10, '["Dedicated Account Manager", "Custom Branding", "Unlimited Staff", "3% Minimum Commission", "API & ERP Access"]')
ON DUPLICATE KEY UPDATE plan_name=VALUES(plan_name);
