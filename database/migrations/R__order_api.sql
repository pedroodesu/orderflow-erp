-- Business rules for sales orders. Repeatable: re-applied whenever it changes.

CREATE OR REPLACE PACKAGE order_api AS
  -- Books a DRAFT or ON_HOLD order and reserves stock,
  -- or holds it when credit or stock is not enough
  PROCEDURE book_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE);

  -- Ships a BOOKED order: stock leaves the warehouse and the reservation ends
  PROCEDURE ship_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE);

  -- Invoices a SHIPPED order
  PROCEDURE invoice_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE);

  -- Cancels an order that has not shipped yet and releases its reserved stock
  PROCEDURE cancel_order(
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
    v_shortages    NUMBER;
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

    -- Lock the products, always in the same order to avoid deadlocks
    FOR r IN (SELECT product_id
                FROM products
               WHERE product_id IN (SELECT product_id
                                      FROM sales_order_lines
                                     WHERE order_id = v_order_id)
               ORDER BY product_id
                 FOR UPDATE)
    LOOP
      NULL;
    END LOOP;

    -- Quantities are summed because a product may appear on several lines
    SELECT COUNT(*)
      INTO v_shortages
      FROM products p
      JOIN (SELECT product_id, SUM(quantity) AS quantity
              FROM sales_order_lines
             WHERE order_id = v_order_id
             GROUP BY product_id) d ON d.product_id = p.product_id
     WHERE d.quantity > p.stock_quantity - p.reserved_quantity;

    IF v_open_total + v_order_total <= v_limit AND v_shortages = 0 THEN
      p_status := 'BOOKED';

      UPDATE products p
         SET p.reserved_quantity = p.reserved_quantity + (
               SELECT SUM(l.quantity)
                 FROM sales_order_lines l
                WHERE l.order_id = v_order_id
                  AND l.product_id = p.product_id)
       WHERE p.product_id IN (SELECT product_id
                                FROM sales_order_lines
                               WHERE order_id = v_order_id);
    ELSE
      p_status := 'ON_HOLD';
    END IF;

    UPDATE sales_orders SET status = p_status WHERE order_id = v_order_id;
  END book_order;

  PROCEDURE ship_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE)
  IS
    v_order_id  sales_orders.order_id%TYPE;
    v_status    sales_orders.status%TYPE;
  BEGIN
    BEGIN
      SELECT order_id, status
        INTO v_order_id, v_status
        FROM sales_orders
       WHERE order_number = p_order_number
         FOR UPDATE;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        raise_application_error(-20001, 'Order not found');
    END;

    IF v_status <> 'BOOKED' THEN
      raise_application_error(-20002, 'Order cannot be shipped in status ' || v_status);
    END IF;

    -- Lock the products, always in the same order to avoid deadlocks
    FOR r IN (SELECT product_id
                FROM products
               WHERE product_id IN (SELECT product_id
                                      FROM sales_order_lines
                                     WHERE order_id = v_order_id)
               ORDER BY product_id
                 FOR UPDATE)
    LOOP
      NULL;
    END LOOP;

    UPDATE products p
       SET p.stock_quantity = p.stock_quantity - (
             SELECT SUM(l.quantity)
               FROM sales_order_lines l
              WHERE l.order_id = v_order_id
                AND l.product_id = p.product_id),
           p.reserved_quantity = p.reserved_quantity - (
             SELECT SUM(l.quantity)
               FROM sales_order_lines l
              WHERE l.order_id = v_order_id
                AND l.product_id = p.product_id)
     WHERE p.product_id IN (SELECT product_id
                              FROM sales_order_lines
                             WHERE order_id = v_order_id);

    UPDATE sales_orders SET status = 'SHIPPED' WHERE order_id = v_order_id;
    p_status := 'SHIPPED';
  END ship_order;

  PROCEDURE invoice_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE)
  IS
    v_order_id     sales_orders.order_id%TYPE;
    v_customer_id  sales_orders.customer_id%TYPE;
    v_status       sales_orders.status%TYPE;
    v_amount       NUMBER;
    v_invoice_id      invoices.invoice_id%TYPE;
    v_invoice_number  invoices.invoice_number%TYPE;
  BEGIN
    BEGIN
      SELECT order_id, customer_id, status
        INTO v_order_id, v_customer_id, v_status
        FROM sales_orders
       WHERE order_number = p_order_number
         FOR UPDATE;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        raise_application_error(-20001, 'Order not found');
    END;

    IF v_status <> 'SHIPPED' THEN
      raise_application_error(-20002, 'Order cannot be invoiced in status ' || v_status);
    END IF;

    SELECT NVL(SUM(quantity * unit_price), 0)
      INTO v_amount
      FROM sales_order_lines
     WHERE order_id = v_order_id;

    -- Payment is due 30 days after the invoice date
    INSERT INTO invoices (invoice_number, order_id, customer_id, due_date, amount)
    VALUES ('INV-' || invoice_number_seq.NEXTVAL, v_order_id, v_customer_id,
            TRUNC(SYSDATE) + 30, v_amount)
    RETURNING invoice_id, invoice_number INTO v_invoice_id, v_invoice_number;

    -- Debit Accounts Receivable, credit Sales Revenue (an empty invoice has nothing to post)
    IF v_amount > 0 THEN
      gl_api.post_simple('Invoice ' || v_invoice_number, 'INVOICE', v_invoice_id,
                         '1100', '4000', v_amount);
    END IF;

    UPDATE sales_orders SET status = 'INVOICED' WHERE order_id = v_order_id;
    p_status := 'INVOICED';
  END invoice_order;

  PROCEDURE cancel_order(
    p_order_number IN  sales_orders.order_number%TYPE,
    p_status       OUT sales_orders.status%TYPE)
  IS
    v_order_id  sales_orders.order_id%TYPE;
    v_status    sales_orders.status%TYPE;
  BEGIN
    BEGIN
      SELECT order_id, status
        INTO v_order_id, v_status
        FROM sales_orders
       WHERE order_number = p_order_number
         FOR UPDATE;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        raise_application_error(-20001, 'Order not found');
    END;

    IF v_status NOT IN ('DRAFT', 'ON_HOLD', 'BOOKED') THEN
      raise_application_error(-20002, 'Order cannot be cancelled in status ' || v_status);
    END IF;

    -- Only booked orders hold a reservation
    IF v_status = 'BOOKED' THEN
      -- Same lock order as booking and shipping, to avoid deadlocks
      FOR r IN (SELECT product_id
                  FROM products
                 WHERE product_id IN (SELECT product_id
                                        FROM sales_order_lines
                                       WHERE order_id = v_order_id)
                 ORDER BY product_id
                   FOR UPDATE)
      LOOP
        NULL;
      END LOOP;

      UPDATE products p
         SET p.reserved_quantity = p.reserved_quantity - (
               SELECT SUM(l.quantity)
                 FROM sales_order_lines l
                WHERE l.order_id = v_order_id
                  AND l.product_id = p.product_id)
       WHERE p.product_id IN (SELECT product_id
                                FROM sales_order_lines
                               WHERE order_id = v_order_id);
    END IF;

    UPDATE sales_orders SET status = 'CANCELLED' WHERE order_id = v_order_id;
    p_status := 'CANCELLED';
  END cancel_order;

END order_api;
/
