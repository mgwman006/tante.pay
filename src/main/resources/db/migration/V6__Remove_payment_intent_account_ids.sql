-- Export user_account_id values before applying if historical associations are needed.
ALTER TABLE tante_pay.payment_intents
  DROP COLUMN user_account_id;
