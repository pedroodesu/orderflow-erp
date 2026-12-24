-- Who did what: one row for every action that changes data, and for every login

CREATE TABLE audit_log (
  audit_id     NUMBER GENERATED ALWAYS AS IDENTITY,
  occurred_at  TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
  username     VARCHAR2(50 CHAR)  NOT NULL,
  action       VARCHAR2(30 CHAR)  NOT NULL,
  entity_type  VARCHAR2(30 CHAR)  NOT NULL,
  entity_id    VARCHAR2(50 CHAR),
  detail       VARCHAR2(200 CHAR),
  CONSTRAINT audit_log_pk PRIMARY KEY (audit_id)
);

CREATE INDEX audit_log_entity_ix ON audit_log (entity_type, entity_id);

-- The trail is append-only: nobody can change or erase it
CREATE OR REPLACE TRIGGER audit_log_immutable_trg
BEFORE UPDATE OR DELETE ON audit_log
BEGIN
  raise_application_error(-20012, 'The audit log cannot be changed or deleted');
END;
/
