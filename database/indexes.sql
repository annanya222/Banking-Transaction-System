
USE banking_transaction_db;

-- STEP 12.3: DATABASE INDEXING

-- Existing indexes:
-- accounts: PRIMARY, fk_account_customer
-- bank_transactions: PRIMARY,
-- fk_transaction_source, fk_transaction_destination
-- failed_transactions: PRIMARY,
-- idx_failed_transaction_id,
-- idx_failed_error_category, idx_failed_at

-- New composite index:
-- Helps filter successful transactions by status
-- and supports date and transaction type queries.

CREATE INDEX idx_bt_status_created_type
ON bank_transactions (status, created_at, transaction_type);
