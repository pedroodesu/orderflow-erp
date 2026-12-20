-- Journal entries for documents that already exist (created before the ledger).
-- On a new database there are no invoices or payments yet, so nothing is inserted.

INSERT INTO gl_journal_entries (entry_number, entry_date, description, source_type, source_id)
SELECT 'JE-' || gl_entry_number_seq.NEXTVAL, i.invoice_date,
       'Invoice ' || i.invoice_number, 'INVOICE', i.invoice_id
  FROM invoices i;

-- Debit Accounts Receivable
INSERT INTO gl_journal_lines (entry_id, line_number, account_id, debit, credit)
SELECT e.entry_id, 1, (SELECT account_id FROM gl_accounts WHERE account_code = '1100'),
       i.amount, 0
  FROM gl_journal_entries e
  JOIN invoices i ON e.source_type = 'INVOICE' AND e.source_id = i.invoice_id
 WHERE i.amount > 0;

-- Credit Sales Revenue
INSERT INTO gl_journal_lines (entry_id, line_number, account_id, debit, credit)
SELECT e.entry_id, 2, (SELECT account_id FROM gl_accounts WHERE account_code = '4000'),
       0, i.amount
  FROM gl_journal_entries e
  JOIN invoices i ON e.source_type = 'INVOICE' AND e.source_id = i.invoice_id
 WHERE i.amount > 0;

INSERT INTO gl_journal_entries (entry_number, entry_date, description, source_type, source_id)
SELECT 'JE-' || gl_entry_number_seq.NEXTVAL, p.payment_date,
       'Payment for invoice ' || i.invoice_number, 'PAYMENT', p.payment_id
  FROM payments p
  JOIN invoices i ON i.invoice_id = p.invoice_id;

-- Debit Cash
INSERT INTO gl_journal_lines (entry_id, line_number, account_id, debit, credit)
SELECT e.entry_id, 1, (SELECT account_id FROM gl_accounts WHERE account_code = '1200'),
       p.amount, 0
  FROM gl_journal_entries e
  JOIN payments p ON e.source_type = 'PAYMENT' AND e.source_id = p.payment_id;

-- Credit Accounts Receivable
INSERT INTO gl_journal_lines (entry_id, line_number, account_id, debit, credit)
SELECT e.entry_id, 2, (SELECT account_id FROM gl_accounts WHERE account_code = '1100'),
       0, p.amount
  FROM gl_journal_entries e
  JOIN payments p ON e.source_type = 'PAYMENT' AND e.source_id = p.payment_id;

-- A business document can produce only one journal entry (manual entries are exempt)
CREATE UNIQUE INDEX gl_journal_entries_source_uk ON gl_journal_entries (
  CASE WHEN source_type <> 'MANUAL' THEN source_type END,
  CASE WHEN source_type <> 'MANUAL' THEN source_id END);

-- The journal is append-only: mistakes are fixed with a new entry, never by editing
CREATE OR REPLACE TRIGGER gl_journal_entries_immutable_trg
BEFORE UPDATE OR DELETE ON gl_journal_entries
BEGIN
  raise_application_error(-20012, 'Journal entries cannot be changed or deleted');
END;
/

CREATE OR REPLACE TRIGGER gl_journal_lines_immutable_trg
BEFORE UPDATE OR DELETE ON gl_journal_lines
BEGIN
  raise_application_error(-20012, 'Journal lines cannot be changed or deleted');
END;
/
