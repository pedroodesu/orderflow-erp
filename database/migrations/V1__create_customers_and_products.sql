-- Master data used by every Order-to-Cash transaction

CREATE TABLE customers (
  customer_id    NUMBER GENERATED ALWAYS AS IDENTITY,
  customer_code  VARCHAR2(20 CHAR)  NOT NULL,
  name           VARCHAR2(150 CHAR) NOT NULL,
  email          VARCHAR2(254 CHAR),
  credit_limit   NUMBER(12,2) DEFAULT 0 NOT NULL,
  is_active      CHAR(1) DEFAULT 'Y' NOT NULL,
  created_at     TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT customers_pk PRIMARY KEY (customer_id),
  CONSTRAINT customers_code_uk UNIQUE (customer_code),
  CONSTRAINT customers_credit_ck CHECK (credit_limit >= 0),
  CONSTRAINT customers_active_ck CHECK (is_active IN ('Y', 'N'))
);

CREATE TABLE products (
  product_id  NUMBER GENERATED ALWAYS AS IDENTITY,
  sku         VARCHAR2(30 CHAR)  NOT NULL,
  name        VARCHAR2(150 CHAR) NOT NULL,
  unit_price  NUMBER(12,2) NOT NULL,
  is_active   CHAR(1) DEFAULT 'Y' NOT NULL,
  CONSTRAINT products_pk PRIMARY KEY (product_id),
  CONSTRAINT products_sku_uk UNIQUE (sku),
  CONSTRAINT products_price_ck CHECK (unit_price >= 0),
  CONSTRAINT products_active_ck CHECK (is_active IN ('Y', 'N'))
);
