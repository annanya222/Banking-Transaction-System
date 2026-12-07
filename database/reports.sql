
USE banking_transaction_db;

-- REPORT 1: Top 10 accounts by transaction volume

SELECT
    account_id,
    COUNT(*) AS transaction_volume
FROM (
    SELECT
        COALESCE(source_account_id, requested_source_account) AS account_id
    FROM bank_transactions

    UNION ALL

    SELECT
        COALESCE(destination_account_id, requested_destination_account)
        AS account_id
    FROM bank_transactions
) AS account_activity
WHERE account_id IS NOT NULL
GROUP BY account_id
ORDER BY transaction_volume DESC
LIMIT 10;


-- REPORT 2: Failed Transactions Grouped by Reason

SELECT
    error_category,
    COUNT(*) AS failure_count
FROM failed_transactions
GROUP BY error_category
ORDER BY failure_count DESC;


-- REPORT 3: Daily Transaction Amount by Transaction Type

SELECT
    DATE(created_at) AS transaction_date,
    transaction_type,
    COUNT(*) AS total_transactions,
    SUM(amount) AS total_amount
FROM bank_transactions
WHERE status = 'SUCCESS'
GROUP BY DATE(created_at), transaction_type
ORDER BY transaction_date DESC, transaction_type;


-- REPORT 4: Accounts with More Than 5 Transactions

SELECT
    account_id,
    COUNT(*) AS transaction_count
FROM (
    SELECT
        COALESCE(source_account_id, requested_source_account) AS account_id
    FROM bank_transactions

    UNION ALL

    SELECT
        COALESCE(destination_account_id, requested_destination_account)
        AS account_id
    FROM bank_transactions
) AS account_activity
WHERE account_id IS NOT NULL
GROUP BY account_id
HAVING COUNT(*) > 5
ORDER BY transaction_count DESC;



-- REPORT 5: Complete Transaction History for a Customer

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
