-- Resolve any rows returned by this query before applying:
-- SELECT reference, COUNT(*) FROM tante_pay.virtual_account_entries GROUP BY reference HAVING COUNT(*) > 1;
-- MySQL DDL is not transactional. Do not discard duplicate financial entries automatically.
-- Skip this ALTER if an equivalent single-column unique index on reference already exists.
ALTER TABLE tante_pay.virtual_account_entries
  ADD CONSTRAINT uk_virtual_account_entries_reference UNIQUE (reference);
