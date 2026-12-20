-- General ledger posting rules. Repeatable: re-applied whenever it changes.

CREATE OR REPLACE PACKAGE gl_api AS
  TYPE t_line IS RECORD (
    account_code  gl_accounts.account_code%TYPE,
    debit         NUMBER,
    credit        NUMBER);
  TYPE t_lines IS TABLE OF t_line;

  -- Posts a journal entry. It must have at least two lines and total debits
  -- must equal total credits (double entry); otherwise nothing is saved.
  PROCEDURE post_entry(
    p_description  IN gl_journal_entries.description%TYPE,
    p_source_type  IN gl_journal_entries.source_type%TYPE,
    p_source_id    IN gl_journal_entries.source_id%TYPE,
    p_lines        IN t_lines);

  -- Shortcut for the most common case: one debit and one credit of the same amount
  PROCEDURE post_simple(
    p_description     IN gl_journal_entries.description%TYPE,
    p_source_type     IN gl_journal_entries.source_type%TYPE,
    p_source_id       IN gl_journal_entries.source_id%TYPE,
    p_debit_account   IN gl_accounts.account_code%TYPE,
    p_credit_account  IN gl_accounts.account_code%TYPE,
    p_amount          IN NUMBER);
END gl_api;
/

CREATE OR REPLACE PACKAGE BODY gl_api AS

  PROCEDURE post_entry(
    p_description  IN gl_journal_entries.description%TYPE,
    p_source_type  IN gl_journal_entries.source_type%TYPE,
    p_source_id    IN gl_journal_entries.source_id%TYPE,
    p_lines        IN t_lines)
  IS
    v_debit       NUMBER := 0;
    v_credit      NUMBER := 0;
    v_entry_id    gl_journal_entries.entry_id%TYPE;
    v_account_id  gl_accounts.account_id%TYPE;
  BEGIN
    IF p_lines IS NULL OR p_lines.COUNT < 2 THEN
      raise_application_error(-20010, 'A journal entry needs at least two lines');
    END IF;

    FOR i IN 1 .. p_lines.COUNT LOOP
      v_debit  := v_debit  + NVL(p_lines(i).debit, 0);
      v_credit := v_credit + NVL(p_lines(i).credit, 0);
    END LOOP;

    IF v_debit <> v_credit THEN
      raise_application_error(-20011, 'Journal entry is not balanced');
    END IF;

    INSERT INTO gl_journal_entries (entry_number, description, source_type, source_id)
    VALUES ('JE-' || gl_entry_number_seq.NEXTVAL, p_description, p_source_type, p_source_id)
    RETURNING entry_id INTO v_entry_id;

    FOR i IN 1 .. p_lines.COUNT LOOP
      BEGIN
        SELECT account_id
          INTO v_account_id
          FROM gl_accounts
         WHERE account_code = p_lines(i).account_code;
      EXCEPTION
        WHEN NO_DATA_FOUND THEN
          raise_application_error(-20013, 'Unknown account ' || p_lines(i).account_code);
      END;

      INSERT INTO gl_journal_lines (entry_id, line_number, account_id, debit, credit)
      VALUES (v_entry_id, i, v_account_id,
              NVL(p_lines(i).debit, 0), NVL(p_lines(i).credit, 0));
    END LOOP;
  END post_entry;

  PROCEDURE post_simple(
    p_description     IN gl_journal_entries.description%TYPE,
    p_source_type     IN gl_journal_entries.source_type%TYPE,
    p_source_id       IN gl_journal_entries.source_id%TYPE,
    p_debit_account   IN gl_accounts.account_code%TYPE,
    p_credit_account  IN gl_accounts.account_code%TYPE,
    p_amount          IN NUMBER)
  IS
    v_lines  t_lines := t_lines();
  BEGIN
    v_lines.EXTEND(2);
    v_lines(1).account_code := p_debit_account;
    v_lines(1).debit        := p_amount;
    v_lines(1).credit       := 0;
    v_lines(2).account_code := p_credit_account;
    v_lines(2).debit        := 0;
    v_lines(2).credit       := p_amount;

    post_entry(p_description, p_source_type, p_source_id, v_lines);
  END post_simple;

END gl_api;
/
