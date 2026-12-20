-- Accounts receivable rules. Repeatable: re-applied whenever it changes.

CREATE OR REPLACE PACKAGE receivable_api AS
  -- Applies a payment to an invoice. The invoice becomes PARTIALLY_PAID or PAID
  -- and, once fully paid, its order is closed.
  PROCEDURE apply_payment(
    p_invoice_number IN  invoices.invoice_number%TYPE,
    p_amount         IN  NUMBER,
    p_status         OUT invoices.status%TYPE);
END receivable_api;
/

CREATE OR REPLACE PACKAGE BODY receivable_api AS

  PROCEDURE apply_payment(
    p_invoice_number IN  invoices.invoice_number%TYPE,
    p_amount         IN  NUMBER,
    p_status         OUT invoices.status%TYPE)
  IS
    v_invoice_id  invoices.invoice_id%TYPE;
    v_order_id    invoices.order_id%TYPE;
    v_total       invoices.amount%TYPE;
    v_status      invoices.status%TYPE;
    v_paid        NUMBER;
    v_payment_id  payments.payment_id%TYPE;
  BEGIN
    -- Locking the invoice makes two payments wait for each other
    BEGIN
      SELECT invoice_id, order_id, amount, status
        INTO v_invoice_id, v_order_id, v_total, v_status
        FROM invoices
       WHERE invoice_number = p_invoice_number
         FOR UPDATE;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        raise_application_error(-20001, 'Invoice not found');
    END;

    IF v_status = 'PAID' THEN
      raise_application_error(-20002, 'Invoice is already paid');
    END IF;

    IF p_amount IS NULL OR p_amount <= 0 THEN
      raise_application_error(-20003, 'Payment must be greater than zero');
    END IF;

    SELECT NVL(SUM(amount), 0)
      INTO v_paid
      FROM payments
     WHERE invoice_id = v_invoice_id;

    IF v_paid + p_amount > v_total THEN
      raise_application_error(-20004, 'Payment exceeds the invoice balance');
    END IF;

    INSERT INTO payments (invoice_id, amount)
    VALUES (v_invoice_id, p_amount)
    RETURNING payment_id INTO v_payment_id;

    -- Debit Cash, credit Accounts Receivable
    gl_api.post_simple('Payment for invoice ' || p_invoice_number, 'PAYMENT', v_payment_id,
                       '1200', '1100', p_amount);

    v_paid := v_paid + p_amount;
    p_status := CASE WHEN v_paid = v_total THEN 'PAID' ELSE 'PARTIALLY_PAID' END;

    UPDATE invoices SET status = p_status WHERE invoice_id = v_invoice_id;

    IF p_status = 'PAID' THEN
      UPDATE sales_orders SET status = 'CLOSED' WHERE order_id = v_order_id;
    END IF;
  END apply_payment;

END receivable_api;
/
