-- Fix empty/null service values in payment_intents table
-- Set all null or empty service values to INVALID
UPDATE payment_intents 
SET service = 'INVALID' 
WHERE (service IS NULL OR service = '') AND id IS NOT NULL;

