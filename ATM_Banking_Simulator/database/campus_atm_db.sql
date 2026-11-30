CREATE DATABASE IF NOT EXISTS campus_atm_db;
USE campus_atm_db;
CREATE TABLE IF NOT EXISTS accounts (
 account_id INT PRIMARY KEY AUTO_INCREMENT,
 account_number VARCHAR(20) NOT NULL UNIQUE,
 customer_name VARCHAR(100) NOT NULL,
 pin_hash VARCHAR(255) NOT NULL,
 balance DECIMAL(12,2) NOT NULL DEFAULT 0.00,
 created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT chk_balance_nonnegative CHECK (balance >= 0)
) ENGINE=InnoDB;
CREATE TABLE IF NOT EXISTS transactions (
 transaction_id BIGINT PRIMARY KEY AUTO_INCREMENT,
 account_id INT NOT NULL,
 transaction_type VARCHAR(20) NOT NULL,
 amount DECIMAL(12,2) NOT NULL,
 balance_after DECIMAL(12,2) NOT NULL,
 transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY (account_id) REFERENCES accounts(account_id),
 CONSTRAINT chk_amount_positive CHECK (amount > 0)
) ENGINE=InnoDB;
INSERT INTO accounts(account_number,customer_name,pin_hash,balance)
VALUES ('10000001','Alex Chen','03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4',1000.00),
       ('10000002','Taylor Lee','f8638b979b2f4f793ddb6dbd197e0ee25a7a6ea32b0ae22f5e3c5d119d839e75',500.00)
ON DUPLICATE KEY UPDATE account_number=VALUES(account_number);
SELECT account_id,account_number,customer_name,balance FROM accounts;
