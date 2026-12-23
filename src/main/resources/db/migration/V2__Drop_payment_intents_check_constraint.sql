-- Modify the service column to accept all new enum positions (0-8 for INVALID + 8 original values)
-- First, temporarily remove the check constraint
ALTER TABLE payment_intents MODIFY COLUMN service VARCHAR(100);

-- Then add it back with the correct enum values
ALTER TABLE payment_intents ADD CONSTRAINT payment_intents_service_check CHECK (service IN ('INVALID', 'VIEWING_BOOKING', 'RENT_PAYMENT', 'RENT_DEPOSIT', 'RENT_RENEWAL', 'RENT_REFUND', 'LEASE_APPLICATION', 'VIRTUAL_ACCOUNT_DEPOSIT', 'VIRTUAL_ACCOUNT_WITHDRAW'));

-- Convert back to ENUM if needed
ALTER TABLE payment_intents MODIFY COLUMN service ENUM('INVALID', 'VIEWING_BOOKING', 'RENT_PAYMENT', 'RENT_DEPOSIT', 'RENT_RENEWAL', 'RENT_REFUND', 'LEASE_APPLICATION', 'VIRTUAL_ACCOUNT_DEPOSIT', 'VIRTUAL_ACCOUNT_WITHDRAW') NOT NULL;


