-- Users who can log in to the API. Passwords are stored only as BCrypt hashes.

CREATE TABLE app_users (
  user_id        NUMBER GENERATED ALWAYS AS IDENTITY,
  username       VARCHAR2(50 CHAR)  NOT NULL,
  password_hash  VARCHAR2(100 CHAR) NOT NULL,
  role           VARCHAR2(20 CHAR)  NOT NULL,
  enabled        CHAR(1) DEFAULT 'Y' NOT NULL,
  created_at     TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  CONSTRAINT app_users_pk PRIMARY KEY (user_id),
  CONSTRAINT app_users_username_uk UNIQUE (username),
  CONSTRAINT app_users_role_ck CHECK (role IN
    ('SALES', 'WAREHOUSE', 'FINANCE', 'AUDITOR', 'ADMIN')),
  CONSTRAINT app_users_enabled_ck CHECK (enabled IN ('Y', 'N'))
);
