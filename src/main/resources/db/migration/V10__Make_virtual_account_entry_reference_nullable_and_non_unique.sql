ALTER TABLE tante_pay.virtual_account_entries
  DROP INDEX uk_virtual_account_entries_reference,
  MODIFY COLUMN reference VARCHAR(255) NULL;
