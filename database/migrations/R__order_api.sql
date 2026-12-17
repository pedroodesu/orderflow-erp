-- Business rules for sales orders. Repeatable: re-applied whenever it changes.

CREATE OR REPLACE PACKAGE order_api AS
  -- Books a DRAFT or ON_HOLD order, or holds it when the credit limit is exceeded
  PROCEDURE book_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE);
END order_api;
/

CREATE OR REPLACE PACKAGE BODY order_api AS

  PROCEDURE book_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE)
  IS
    v_order_id     sales_orders.order_id%TYPE;
    v_customer_id  sales_orders.customer_id%TYPE;
    v_status       sales_orders.status%TYPE;
    v_limit        customers.credit_limit%TYPE;
    v_order_total  NUMBER;
    v_open_total   NUMBER;
  BEGIN
    BEGIN
      SELECT order_id, customer_id
        INTO v_order_id, v_customer_id
        FROM sales_orders
       WHERE order_number = p_order_number;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        raise_application_error(-20001, 'Order not found');
    END;

    -- Locking the customer stops two orders from using the same credit at once
    SELECT credit_limit
      INTO v_limit
      FROM customers
     WHERE customer_id = v_customer_id
       FOR UPDATE;

    -- Read the status only after the lock, so it cannot be stale
    SELECT status INTO v_status FROM sales_orders WHERE order_id = v_order_id;

    IF v_status NOT IN ('DRAFT', 'ON_HOLD') THEN
      raise_application_error(-20002, 'Order cannot be booked in status ' || v_status);
    END IF;

    SELECT NVL(SUM(quantity * unit_price), 0)
      INTO v_order_total
      FROM sales_order_lines
     WHERE order_id = v_order_id;

    -- Orders that already consume credit
    SELECT NVL(SUM(l.quantity * l.unit_price), 0)
      INTO v_open_total
      FROM sales_orders o
      JOIN sales_order_lines l ON l.order_id = o.order_id
     WHERE o.customer_id = v_customer_id
       AND o.status IN ('BOOKED', 'SHIPPED', 'INVOICED');

    p_status := CASE
                  WHEN v_open_total + v_order_total <= v_limit THEN 'BOOKED'
                  ELSE 'ON_HOLD'
                END;

    UPDATE sales_orders SET status = p_status WHERE order_id = v_order_id;
  END book_order;

END order_api;
/
