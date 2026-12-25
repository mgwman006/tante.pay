-- Before applying, resolve any rows returned by:
-- SELECT user_account_id, COUNT(*) FROM tante_pay.virtual_accounts GROUP BY user_account_id HAVING COUNT(*) > 1;
-- MySQL DDL is not transactional; the unique constraint below requires one account per user.
ALTER TABLE tante_pay.virtual_accounts
  MODIFY COLUMN user_account_id BIGINT NULL,
  ADD COLUMN rental_profile_id BIGINT NULL,
  ADD COLUMN account_type VARCHAR(30) NOT NULL DEFAULT 'USER';

ALTER TABLE tante_pay.virtual_accounts
  ADD CONSTRAINT uk_virtual_accounts_user UNIQUE (user_account_id),
  ADD CONSTRAINT uk_virtual_accounts_rental_profile UNIQUE (rental_profile_id),
  ADD CONSTRAINT chk_virtual_account_owner CHECK (
    (account_type = 'USER' AND user_account_id IS NOT NULL AND rental_profile_id IS NULL)
    OR
    (account_type = 'RENTAL_PROFILE' AND rental_profile_id IS NOT NULL AND user_account_id IS NULL)
  );
