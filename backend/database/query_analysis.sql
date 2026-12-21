
USE banking_transaction_db;

-- QUERY ANALYSIS 1: Customer Transaction History

EXPLAIN
SELECT DISTINCT
    c.customer_id,
    c.full_name,
    a.account_id,
    bt.transaction_id,
    bt.transaction_type,
    bt.amount,
    bt.status,
    bt.created_at
FROM customers c
JOIN accounts a
    ON a.customer_id = c.customer_id
JOIN bank_transactions bt
    ON (
        bt.source_account_id = a.account_id
        OR bt.destination_account_id = a.account_id
        OR bt.requested_source_account = a.account_id
        OR bt.requested_destination_account = a.account_id
    )
WHERE c.customer_id = 1
ORDER BY bt.created_at DESC;


-- ANALYSIS:
-- customers: PRIMARY key used, type const.
-- accounts: fk_account_customer index used, type ref.
-- bank_transactions: type ALL (full table scan).
-- MySQL uses a hash join and scans the transaction table.





-- QUERY ANALYSIS 2: Successful Daily Transactions

EXPLAIN
SELECT
    DATE(created_at) AS transaction_date,
    transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM bank_transactions
WHERE status = 'SUCCESS'
GROUP BY DATE(created_at), transaction_type
ORDER BY transaction_date DESC, transaction_type;

-- ANALYSIS:
-- type = ALL: MySQL performs a full table scan.
-- possible_keys = idx_bt_status_created_type.
-- key = NULL: The index was not selected.
-- rows = 20: Approximately 20 rows are estimated to be examined.
-- Extra = Using where; Using temporary; Using filesort.
-- MySQL chooses a full scan because the table is small.



-- QUERY ANALYSIS 3: Failed Transaction Analysis

EXPLAIN
SELECT
    error_category,
    COUNT(*) AS failure_count
FROM failed_transactions
GROUP BY error_category
ORDER BY failure_count DESC;

-- ANALYSIS:
-- type = index: MySQL scans the index.
-- possible_keys = idx_failed_error_category.
-- key = idx_failed_error_category: The index was selected.
-- rows = 11: Approximately 11 rows are estimated to be examined.
-- Extra = Using index; Using temporary; Using filesort.
-- The query benefits from the existing error_category index.


