
    ADD COLUMN status_before_customer_deactivation VARCHAR(20) NULL;

ALTER TABLE accounts
    ADD CONSTRAINT chk_account_previous_customer_status
    CHECK (status_before_customer_deactivation IS NULL OR status_before_customer_deactivation = 'ACTIVE');
