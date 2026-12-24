-- Standardize provider-assigned transaction ID naming.
ALTER TABLE tante_pay.payment_transactions
  DROP COLUMN external_transaction_id;

ALTER TABLE tante_pay.payment_transactions
  ADD INDEX idx_payment_transaction_provider_transaction_id (provider_transaction_id);
