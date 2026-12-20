-- General ledger: chart of accounts and double-entry journal

CREATE TABLE gl_accounts (
  account_id    NUMBER GENERATED ALWAYS AS IDENTITY,
  account_code  VARCHAR2(10 CHAR)  NOT NULL,
  name          VARCHAR2(100 CHAR) NOT NULL,
  account_type  VARCHAR2(20 CHAR)  NOT NULL,
  CONSTRAINT gl_accounts_pk PRIMARY KEY (account_id),
  CONSTRAINT gl_accounts_code_uk UNIQUE (account_code),
  CONSTRAINT gl_accounts_type_ck CHECK (account_type IN
    ('ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE'))
);

-- One journal entry groups the lines of a single business event
CREATE TABLE gl_journal_entries (
  entry_id      NUMBER GENERATED ALWAYS AS IDENTITY,
  entry_number  VARCHAR2(20 CHAR)  NOT NULL,
  entry_date    DATE DEFAULT SYSDATE NOT NULL,
  description   VARCHAR2(200 CHAR) NOT NULL,
  -- Which document produced the entry, so every entry can be traced back
  source_type   VARCHAR2(20 CHAR)  NOT NULL,
  source_id     NUMBER,
  CONSTRAINT gl_journal_entries_pk PRIMARY KEY (entry_id),
  CONSTRAINT gl_journal_entries_number_uk UNIQUE (entry_number),
  CONSTRAINT gl_journal_entries_source_ck CHECK (source_type IN
    ('INVOICE', 'PAYMENT', 'MANUAL'))
);

CREATE TABLE gl_journal_lines (
  entry_id     NUMBER NOT NULL,
  line_number  NUMBER(4) NOT NULL,
  account_id   NUMBER NOT NULL,
  debit        NUMBER(12,2) DEFAULT 0 NOT NULL,
  credit       NUMBER(12,2) DEFAULT 0 NOT NULL,
  CONSTRAINT gl_journal_lines_pk PRIMARY KEY (entry_id, line_number),
  CONSTRAINT gl_journal_lines_entry_fk FOREIGN KEY (entry_id)
    REFERENCES gl_journal_entries (entry_id),
  CONSTRAINT gl_journal_lines_account_fk FOREIGN KEY (account_id)
    REFERENCES gl_accounts (account_id),
  -- A line is either a debit or a credit, never both and never empty
  CONSTRAINT gl_journal_lines_side_ck CHECK (
    (debit > 0 AND credit = 0) OR (debit = 0 AND credit > 0))
);

CREATE SEQUENCE gl_entry_number_seq START WITH 9001;

CREATE INDEX gl_journal_lines_account_ix ON gl_journal_lines (account_id);
