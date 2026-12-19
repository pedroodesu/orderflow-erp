-- Customer payments applied to invoices (accounts receivable)

-- An invoice can now be paid in parts
ALTER TABLE invoices DROP CONSTRAINT invoices_status_ck;
ALTER TABLE invoices ADD CONSTRAINT invoices_status_ck
  CHECK (status IN ('OPEN', 'PARTIALLY_PAID', 'PAID'));

CREATE TABLE payments (
  payment_id    NUMBER GENERATED ALWAYS AS IDENTITY,
  invoice_id    NUMBER NOT NULL,
  amount        NUMBER(12,2) NOT NULL,
  payment_date  DATE DEFAULT SYSDATE NOT NULL,
  CONSTRAINT payments_pk PRIMARY KEY (payment_id),
  CONSTRAINT payments_invoice_fk FOREIGN KEY (invoice_id)
    REFERENCES invoices (invoice_id),
  CONSTRAINT payments_amount_ck CHECK (amount > 0)
);

CREATE INDEX payments_invoice_ix ON payments (invoice_id);
