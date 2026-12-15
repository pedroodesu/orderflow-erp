-- Fictitious sample data. MERGE makes this script safe to run more than once.

MERGE INTO customers t
USING (
  SELECT 'CUST-001' code, 'Acme Industries' name, 50000 credit FROM dual UNION ALL
  SELECT 'CUST-002', 'Globex Trading', 10000 FROM dual
) s ON (t.customer_code = s.code)
WHEN NOT MATCHED THEN
  INSERT (customer_code, name, credit_limit) VALUES (s.code, s.name, s.credit);

MERGE INTO products t
USING (
  SELECT 'SKU-100' sku, 'Industrial Pump' name, 1250.00 price FROM dual UNION ALL
  SELECT 'SKU-200', 'Control Valve', 320.50 FROM dual
) s ON (t.sku = s.sku)
WHEN NOT MATCHED THEN
  INSERT (sku, name, unit_price) VALUES (s.sku, s.name, s.price);

MERGE INTO sales_orders t
USING (
  SELECT 'SO-1001' num, customer_id FROM customers WHERE customer_code = 'CUST-001'
) s ON (t.order_number = s.num)
WHEN NOT MATCHED THEN
  INSERT (order_number, customer_id) VALUES (s.num, s.customer_id);

MERGE INTO sales_order_lines t
USING (
  SELECT o.order_id, 1 line_number, p.product_id, 4 quantity, p.unit_price
  FROM sales_orders o
  CROSS JOIN products p
  WHERE o.order_number = 'SO-1001' AND p.sku = 'SKU-100'
) s ON (t.order_id = s.order_id AND t.line_number = s.line_number)
WHEN NOT MATCHED THEN
  INSERT (order_id, line_number, product_id, quantity, unit_price)
  VALUES (s.order_id, s.line_number, s.product_id, s.quantity, s.unit_price);
