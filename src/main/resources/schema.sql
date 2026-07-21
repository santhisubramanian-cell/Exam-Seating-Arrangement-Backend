CREATE DATABASE IF NOT EXISTS exam_seating_db;
USE exam_seating_db;

CREATE TABLE IF NOT EXISTS admins (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL,
  email VARCHAR(100),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS departments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(20) UNIQUE NOT NULL,
  name VARCHAR(100) NOT NULL,
  strength INT DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS students (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  reg_no VARCHAR(50) UNIQUE NOT NULL,
  name VARCHAR(100) NOT NULL,
  sin_no VARCHAR(30) UNIQUE NOT NULL,
  gender VARCHAR(20),
  year TINYINT NOT NULL CHECK (year IN (1,2,3,4)),
  dept_code VARCHAR(20),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (dept_code) REFERENCES departments(code)
);

CREATE TABLE IF NOT EXISTS rooms (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  code VARCHAR(20) UNIQUE NOT NULL,
  location VARCHAR(100),
  capacity INT NOT NULL,
  block VARCHAR(50),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS seating_reports (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  report_code VARCHAR(50) UNIQUE NOT NULL,
  exam_name VARCHAR(150) NOT NULL,
  exam_date DATE NOT NULL,
  exam_time TIME,
  strategy VARCHAR(30),
  total_seated INT DEFAULT 0,
  generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS seat_allocations (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  report_id BIGINT NOT NULL,
  room_id BIGINT NOT NULL,
  student_id BIGINT NOT NULL,
  seat_no INT NOT NULL,
  FOREIGN KEY (report_id) REFERENCES seating_reports(id) ON DELETE CASCADE,
  FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
  FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS college_settings (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(255) NOT NULL,
  code VARCHAR(50),
  address TEXT
);

-- Insert default admin (username: admin, password: admin123)
-- bcrypt hash of 'admin123' is '$2a$10$tZ2c6k4C4f1k80kYl.xN6eA4pD90/z/Nse4B5K8eQhVbA1wI1hV5G'
INSERT INTO admins (username, password, email) 
SELECT 'admin', '$2a$10$tZ2c6k4C4f1k80kYl.xN6eA4pD90/z/Nse4B5K8eQhVbA1wI1hV5G', 'admin@examseats.in'
FROM DUAL 
WHERE NOT EXISTS (SELECT 1 FROM admins WHERE username = 'admin');

-- Insert default college setting if not exists
INSERT INTO college_settings (name, code, address)
SELECT 'Shanmugha College of Engineering', 'SCE001', 'Tiruchirappalli, Tamil Nadu, India'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM college_settings);
