-- Fresh installation only. Do not rerun on an existing database with data.
CREATE DATABASE IF NOT EXISTS equipment_db_clean;
USE equipment_db_clean;

CREATE TABLE users (
  id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(30) NOT NULL UNIQUE,
  password_hash CHAR(64) NOT NULL,
  full_name VARCHAR(100) NOT NULL,
  role ENUM('ADMIN','STAFF') NOT NULL DEFAULT 'STAFF'
);

CREATE TABLE categories (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE equipment (
  id INT AUTO_INCREMENT PRIMARY KEY,
  asset_tag VARCHAR(30) NOT NULL UNIQUE,
  name VARCHAR(100) NOT NULL,
  category_id INT NOT NULL,
  brand VARCHAR(50),
  status ENUM('AVAILABLE','BORROWED','MAINTENANCE','DAMAGED','LOST') NOT NULL DEFAULT 'AVAILABLE',
  condition_note VARCHAR(255),
  CONSTRAINT fk_equipment_category FOREIGN KEY (category_id) REFERENCES categories(id)
);

CREATE TABLE borrowers (
  id INT AUTO_INCREMENT PRIMARY KEY,
  borrower_no VARCHAR(20) NOT NULL UNIQUE,
  full_name VARCHAR(100) NOT NULL,
  type ENUM('STUDENT','TEACHER','STAFF') NOT NULL,
  department VARCHAR(80),
  contact VARCHAR(20),
  email VARCHAR(100)
);

CREATE TABLE transactions (
  id INT AUTO_INCREMENT PRIMARY KEY,
  equipment_id INT NOT NULL,
  borrower_id INT NOT NULL,
  processed_by INT NOT NULL,
  borrow_date DATE NOT NULL,
  due_date DATE NOT NULL,
  purpose VARCHAR(255) NOT NULL,
  status ENUM('BORROWED','RETURNED') NOT NULL DEFAULT 'BORROWED',
  CONSTRAINT chk_dates CHECK (due_date >= borrow_date),
  CONSTRAINT fk_txn_equipment FOREIGN KEY (equipment_id) REFERENCES equipment(id),
  CONSTRAINT fk_txn_borrower FOREIGN KEY (borrower_id) REFERENCES borrowers(id),
  CONSTRAINT fk_txn_user FOREIGN KEY (processed_by) REFERENCES users(id)
);

CREATE TABLE returns (
  id INT AUTO_INCREMENT PRIMARY KEY,
  transaction_id INT NOT NULL UNIQUE,
  return_date DATE NOT NULL,
  condition_on_return ENUM('GOOD','FAIR','DAMAGED','LOST') NOT NULL,
  remarks VARCHAR(255),
  received_by INT NOT NULL,
  CONSTRAINT fk_ret_txn FOREIGN KEY (transaction_id) REFERENCES transactions(id),
  CONSTRAINT fk_ret_user FOREIGN KEY (received_by) REFERENCES users(id)
);

INSERT INTO users (username, password_hash, full_name, role) VALUES
('admin','240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9','System Administrator','ADMIN'),
('staff','10176e7b7b24d317acfcf8d2064cfd2f24e154f7b5a96603077d5ef813d6a6b6','Property Custodian','STAFF');

INSERT INTO categories (name) VALUES ('Laptop'),('Projector'),('Laboratory Device'),('Peripheral'),('Other');

INSERT INTO equipment (id, asset_tag, name, category_id, brand, status, condition_note) VALUES
(1,'LT-001','Latitude 3420',1,'Dell','AVAILABLE','Good condition'),
(2,'LT-002','ThinkPad E14',1,'Lenovo','BORROWED','Good condition'),
(3,'LT-003','ProBook 450',1,'HP','BORROWED','Minor scratches'),
(4,'PR-001','EB-X06 Projector',2,'Epson','AVAILABLE','Lamp replaced 2026'),
(5,'PR-002','MS550 Projector',2,'BenQ','MAINTENANCE','Lens cleaning'),
(6,'LB-001','Digital Oscilloscope',3,'Rigol','AVAILABLE','Calibrated'),
(7,'LB-002','CX23 Microscope',3,'Olympus','AVAILABLE','Good condition'),
(8,'PH-001','Wireless Presenter',4,'Logitech','DAMAGED','Button not working');

INSERT INTO borrowers (id, borrower_no, full_name, type, department, contact, email) VALUES
(1,'2026-001','Marc Rainer S. Penote','STUDENT','BSIT','09171234567','marc@school.edu'),
(2,'2026-002','Lourin F. Sarial','STUDENT','BSIT','09181234567','lourin@school.edu'),
(3,'T-1001','David Josh E. Batoy','TEACHER','BTLED Dept','09191234567','david@school.edu'),
(4,'T-1002','Kelvin Mark P. Badiang','TEACHER','IT Dept','09201234567','kelvin@school.edu'),
(5,'S-2001','Darel C. Bernido','STAFF','Registrar','09211234567','darel@school.edu');

INSERT INTO transactions (id, equipment_id, borrower_id, processed_by, borrow_date, due_date, purpose, status) VALUES
(1,2,1,2,DATE_SUB(CURDATE(),INTERVAL 1 DAY),DATE_ADD(CURDATE(),INTERVAL 2 DAY),'Programming project','BORROWED'),
(2,3,2,2,DATE_SUB(CURDATE(),INTERVAL 5 DAY),DATE_SUB(CURDATE(),INTERVAL 2 DAY),'Thesis presentation','BORROWED'),
(3,7,3,1,DATE_SUB(CURDATE(),INTERVAL 10 DAY),DATE_SUB(CURDATE(),INTERVAL 8 DAY),'Biology laboratory class','RETURNED'),
(4,8,4,1,DATE_SUB(CURDATE(),INTERVAL 7 DAY),DATE_SUB(CURDATE(),INTERVAL 6 DAY),'Seminar talk','RETURNED');

INSERT INTO returns (transaction_id, return_date, condition_on_return, remarks, received_by) VALUES
(3,DATE_SUB(CURDATE(),INTERVAL 8 DAY),'GOOD','Returned on time',1),
(4,DATE_SUB(CURDATE(),INTERVAL 4 DAY),'DAMAGED','Button not working; returned late',1);
