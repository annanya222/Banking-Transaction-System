
USE banking_transaction_db;

-- Sample customers
INSERT INTO customers (customer_id, full_name, email, phone)
VALUES
(1, 'Aarav Sharma', 'aarav@example.com', '9876500001'),
(2, 'Priya Verma', 'priya@example.com', '9876500002'),
(3, 'Rahul Mehta', 'rahul@example.com', '9876500003');

-- Sample accounts
INSERT INTO accounts (account_id, customer_id, balance, status)
VALUES
('ACC_SEED_001', 1, 10000.00, 'ACTIVE'),
('ACC_SEED_002', 1, 15000.00, 'ACTIVE'),
('ACC_SEED_003', 2, 20000.00, 'ACTIVE'),
('ACC_SEED_004', 3, 5000.00, 'ACTIVE');
