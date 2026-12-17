-- Stock on hand and the part of it already promised to booked orders
ALTER TABLE products ADD (
  stock_quantity     NUMBER(10) DEFAULT 100 NOT NULL,
  reserved_quantity  NUMBER(10) DEFAULT 0 NOT NULL
);

-- Reserve stock for orders that were booked before this change
UPDATE products p
   SET p.reserved_quantity = (
         SELECT NVL(SUM(l.quantity), 0)
           FROM sales_order_lines l
           JOIN sales_orders o ON o.order_id = l.order_id
          WHERE l.product_id = p.product_id
            AND o.status = 'BOOKED');

ALTER TABLE products ADD CONSTRAINT products_stock_ck
  CHECK (reserved_quantity >= 0 AND reserved_quantity <= stock_quantity);
