-- BIT3360: Secure Student Records Management System
-- MySQL 8.0 setup script. Run this script in MySQL Workbench as a MySQL
-- administrator (for example, root). It creates the database, tables,
-- demonstration records, database accounts and least-privilege grants.

CREATE DATABASE IF NOT EXISTS bit3360_secure_records;
USE bit3360_secure_records;

CREATE TABLE IF NOT EXISTS students (
    student_id INT AUTO_INCREMENT PRIMARY KEY,
    student_number VARCHAR(20) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    programme VARCHAR(100) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    year_of_study TINYINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS app_users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(40) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role ENUM('ADMIN','LECTURER','STUDENT') NOT NULL,
    student_id INT NULL,
    active BOOLEAN DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS audit_logs (
    log_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(40) NOT NULL,
    action VARCHAR(80) NOT NULL,
    details VARCHAR(500),
    event_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Sample student records. INSERT IGNORE prevents duplicate unique values
-- if this setup script is run again.
INSERT IGNORE INTO students
    (student_number, full_name, programme, email, year_of_study)
VALUES
    ('ZUCO/BIT/001', 'Mary Banda', 'Bachelor of Information Technology', 'mary@example.test', 2),
    ('ZUCO/BIT/002', 'Peter Phiri', 'Bachelor of Information Technology', 'peter@example.test', 3),
    ('ZUCO/DB/003', 'Grace Zulu', 'Diploma in Business Computing', 'grace@example.test', 1);

-- Demo application accounts. Passwords are stored as BCrypt hashes.
-- Login passwords: admin = Admin123! ; lecturer1 = Lecturer123! ; mary = Mary123!
-- Mary is linked to the student row with student number ZUCO/BIT/001.
INSERT IGNORE INTO app_users
    (username, password_hash, role, student_id, active)
VALUES
    ('admin', '$2a$12$yELlIqqc/7zW2IyXfMrGKOEz0OvlYGxTY3YxtgKCwM.5FF/NvnkJq', 'ADMIN', NULL, TRUE),
    ('lecturer1', '$2a$12$XMyLY.9a2c/08n/8JY1WjuC8X.mlQ7arPxUpHCdohqNEOWuJKeuUq', 'LECTURER', NULL, TRUE),
    ('mary', '$2a$12$hx5yUfteeg7McEKx7n7PFuLSkM1EHV/ofn50MHsdp9mZGzLxjzkxa', 'STUDENT',
        (SELECT student_id FROM students WHERE student_number = 'ZUCO/BIT/001' LIMIT 1), TRUE);

-- Separate MySQL accounts used by the Java application.
CREATE USER IF NOT EXISTS 'bit_auth'@'localhost' IDENTIFIED BY 'Auth@3360Secure!';
CREATE USER IF NOT EXISTS 'bit_admin'@'localhost' IDENTIFIED BY 'Admin@3360Secure!';
CREATE USER IF NOT EXISTS 'bit_lecturer'@'localhost' IDENTIFIED BY 'Lecturer@3360Secure!';
CREATE USER IF NOT EXISTS 'bit_student'@'localhost' IDENTIFIED BY 'Student@3360Secure!';

-- Refresh grants to match the application's role design.
GRANT SELECT ON bit3360_secure_records.app_users TO 'bit_auth'@'localhost';
GRANT ALL PRIVILEGES ON bit3360_secure_records.* TO 'bit_admin'@'localhost';
GRANT SELECT, INSERT, UPDATE ON bit3360_secure_records.students TO 'bit_lecturer'@'localhost';
GRANT INSERT ON bit3360_secure_records.audit_logs TO 'bit_lecturer'@'localhost';
GRANT SELECT ON bit3360_secure_records.students TO 'bit_student'@'localhost';
GRANT INSERT ON bit3360_secure_records.audit_logs TO 'bit_student'@'localhost';

FLUSH PRIVILEGES;

-- Verify the permissions after running the script:
SHOW GRANTS FOR 'bit_auth'@'localhost';
SHOW GRANTS FOR 'bit_admin'@'localhost';
SHOW GRANTS FOR 'bit_lecturer'@'localhost';
SHOW GRANTS FOR 'bit_student'@'localhost';
