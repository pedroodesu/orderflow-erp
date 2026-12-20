-- Minimal chart of accounts for the Order-to-Cash cycle.
-- MERGE makes this script safe to run more than once.

MERGE INTO gl_accounts t
USING (
  SELECT '1100' code, 'Accounts Receivable' name, 'ASSET' type FROM dual UNION ALL
  SELECT '1200', 'Cash', 'ASSET' FROM dual UNION ALL
  SELECT '4000', 'Sales Revenue', 'REVENUE' FROM dual
) s ON (t.account_code = s.code)
WHEN NOT MATCHED THEN
  INSERT (account_code, name, account_type) VALUES (s.code, s.name, s.type);
