-- Creates the application user on a native (non-Docker) Oracle installation.
-- Run as SYSTEM connected to the FREEPDB1 pluggable database.
ACCEPT app_password CHAR PROMPT 'Password for the orderflow user: ' HIDE

CREATE USER orderflow IDENTIFIED BY "&app_password"
  DEFAULT TABLESPACE users
  QUOTA UNLIMITED ON users;

-- Only the privileges the application schema needs
GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,
      CREATE PROCEDURE, CREATE TRIGGER TO orderflow;

EXIT
