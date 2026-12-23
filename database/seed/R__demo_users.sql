-- DEMO USERS FOR LOCAL DEVELOPMENT ONLY. The password of all of them is in the README.
-- Never keep them in a real environment. MERGE makes this script safe to run more than once.

MERGE INTO app_users t
USING (
  SELECT 'sales' username, '$2b$10$SDsGAHHPpNUwbCqYExOt2.cdAxwWXf/riho9XSQngxlN5PdvzB5tW' pw_hash, 'SALES' user_role FROM dual UNION ALL
  SELECT 'warehouse', '$2b$10$AU.ub2fS4ddkKzn7e79PpOpU5qhLV.cvmQHrFeZL.wvgBBf9Q2G3G', 'WAREHOUSE' FROM dual UNION ALL
  SELECT 'finance', '$2b$10$Z4cDJoPKj6tWXK/oG359d.Ztx0WNfwDREQ9w1kRKS9y1CudIEBbSq', 'FINANCE' FROM dual UNION ALL
  SELECT 'auditor', '$2b$10$rv9XcsP/klTcoYtqFT14reKjDkjVl0A/EzJQ9DnGczwImp8x.jxSS', 'AUDITOR' FROM dual UNION ALL
  SELECT 'admin', '$2b$10$ATL/9e8sylP3YG6r4wEH7Oo2fHYiD1qUmriJDfc7qFJ3gWK2d45o2', 'ADMIN' FROM dual
) s ON (t.username = s.username)
WHEN NOT MATCHED THEN
  INSERT (username, password_hash, role) VALUES (s.username, s.pw_hash, s.user_role);
