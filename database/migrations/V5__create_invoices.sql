-- One invoice per shipped order

CREATE SEQUENCE invoice_number_seq START WITH 5001;

CREATE TABLE invoices (
  invoice_id      NUMBER GENERATED ALWAYS AS IDENTITY,
  invoice_number  VARCHAR2(20 CHAR) NOT NULL,
  order_id        NUMBER NOT NULL,
  customer_id     NUMBER NOT NULL,
  invoice_date    DATE DEFAULT SYSDATE NOT NULL,
  due_date        DATE NOT NULL,
  amount          NUMBER(12,2) NOT NULL,
  status          VARCHAR2(20 CHAR) DEFAULT 'OPEN' NOT NULL,
  CONSTRAINT invoices_pk PRIMARY KEY (invoice_id),
  CONSTRAINT invoices_number_uk UNIQUE (invoice_number),
  -- An order can be invoiced only once
  CONSTRAINT invoices_order_uk UNIQUE (order_id),
  CONSTRAINT invoices_order_fk FOREIGN KEY (order_id)
    REFERENCES sales_orders (order_id),
  CONSTRAINT invoices_customer_fk FOREIGN KEY (customer_id)
    REFERENCES customers (customer_id),
  CONSTRAINT invoices_amount_ck CHECK (amount >= 0),
  CONSTRAINT invoices_status_ck CHECK (status IN ('OPEN', 'PAID'))
);

CREATE INDEX invoices_customer_ix ON invoices (customer_id);
