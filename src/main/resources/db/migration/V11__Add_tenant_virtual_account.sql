ALTER TABLE tante_pay.virtual_accounts
  DROP CHECK chk_virtual_account_owner,
  ADD COLUMN tenant_id BIGINT NULL,
  ADD CONSTRAINT uk_virtual_accounts_tenant UNIQUE (tenant_id),
  ADD CONSTRAINT chk_virtual_account_owner CHECK (
    (account_type = 'USER' AND user_account_id IS NOT NULL AND rental_profile_id IS NULL AND tenant_id IS NULL)
    OR
    (account_type = 'RENTAL_PROFILE' AND rental_profile_id IS NOT NULL AND user_account_id IS NULL AND tenant_id IS NULL)
    OR
    (account_type = 'TENANT' AND tenant_id IS NOT NULL AND user_account_id IS NULL AND rental_profile_id IS NULL)
  );
