-- Sales orders: one header with one or more lines

CREATE TABLE sales_orders (
  order_id      NUMBER GENERATED ALWAYS AS IDENTITY,
  order_number  VARCHAR2(20 CHAR) NOT NULL,
  customer_id   NUMBER NOT NULL,
  status        VARCHAR2(20 CHAR) DEFAULT 'DRAFT' NOT NULL,
  order_date    DATE DEFAULT SYSDATE NOT NULL,
  CONSTRAINT sales_orders_pk PRIMARY KEY (order_id),
  CONSTRAINT sales_orders_number_uk UNIQUE (order_number),
  CONSTRAINT sales_orders_customer_fk FOREIGN KEY (customer_id)
    REFERENCES customers (customer_id),
  CONSTRAINT sales_orders_status_ck CHECK (status IN
    ('DRAFT', 'BOOKED', 'ON_HOLD', 'SHIPPED', 'INVOICED', 'CLOSED', 'CANCELLED'))
);

CREATE TABLE sales_order_lines (
  order_id     NUMBER NOT NULL,
  line_number  NUMBER(4) NOT NULL,
  product_id   NUMBER NOT NULL,
  quantity     NUMBER(10) NOT NULL,
  -- Price is copied from the product so later price changes keep history intact
  unit_price   NUMBER(12,2) NOT NULL,
  CONSTRAINT sales_order_lines_pk PRIMARY KEY (order_id, line_number),
  CONSTRAINT sales_order_lines_order_fk FOREIGN KEY (order_id)
    REFERENCES sales_orders (order_id),
  CONSTRAINT sales_order_lines_product_fk FOREIGN KEY (product_id)
    REFERENCES products (product_id),
  CONSTRAINT sales_order_lines_qty_ck CHECK (quantity > 0),
  CONSTRAINT sales_order_lines_price_ck CHECK (unit_price >= 0)
);

-- Oracle does not index foreign keys automatically
CREATE INDEX sales_orders_customer_ix ON sales_orders (customer_id);
CREATE INDEX sales_order_lines_product_ix ON sales_order_lines (product_id);
