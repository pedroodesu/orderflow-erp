# OrderFlow ERP

[![CI](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml/badge.svg)](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml)

A learning ERP that implements the Order-to-Cash process on Oracle Database,
inspired by Oracle E-Business Suite. Not affiliated with Oracle.

**Stack:** Java 21, Spring Boot, Spring Security (JWT), Oracle SQL and PL/SQL, Flyway, OpenAPI, HTML/CSS/JavaScript, Docker, GitHub Actions.

![Interactive API documentation in Swagger UI](docs/swagger-ui.png)

## Highlights

- **Business rules in PL/SQL:** credit check, stock reservation, shipping,
  invoicing, payments and ledger postings live in the database, with row locks
  that stop concurrent operations from using the same credit, stock or invoice
  balance.
- **Double-entry general ledger:** every invoice and payment posts a balanced
  journal entry automatically. The journal is append-only.
- **Financial reports:** trial balance, receivables aging and a reconciliation
  between the ledger and the invoices.
- **Authentication and roles:** login with signed tokens (JWT) and five roles,
  each limited to the endpoints it needs.
- **Audit trail:** every change and every login is recorded with the user who
  did it, in a table that cannot be edited or erased.
- **Web interface:** sign in, create orders and take each one to payment, with
  buttons shown according to the user's role.
- **Interactive API documentation:** OpenAPI and Swagger UI, to try every
  endpoint from the browser.
- **Versioned database:** every change is a Flyway migration.
- **Tested on a real Oracle:** CI starts the whole stack and runs the full
  flow, from login to the reports, on every pull request.

## Order lifecycle

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> BOOKED: credit and stock are enough
  DRAFT --> ON_HOLD: credit or stock is short
  ON_HOLD --> BOOKED: booked again
  BOOKED --> SHIPPED: ship
  SHIPPED --> INVOICED: invoice
  INVOICED --> CLOSED: invoice fully paid
  DRAFT --> CANCELLED: cancel
  ON_HOLD --> CANCELLED: cancel
  BOOKED --> CANCELLED: cancel
```

## Project structure

```text
backend/       Spring Boot API (Java 21, Maven Wrapper)
database/      Flyway migrations, sample data and setup scripts
docs/          Cloud database guide and images
.github/       CI workflow
compose.yaml   Docker Compose stack (database and API)
```

## Getting started

Clone the project:

```bash
git clone https://github.com/pedroodesu/orderflow-erp.git
```

```bash
cd orderflow-erp
```

Choose one option, then open the web interface at <http://localhost:8080> or the
API documentation at <http://localhost:8080/swagger-ui.html>.

### Option A: Docker

Requires Git and Docker with Compose (on Windows, hardware virtualization must be
enabled). The Oracle container needs a few GB of free memory and disk.

**1. Create your `.env` file** and change the passwords and `JWT_SECRET` (at
least 32 characters; prefer letters and numbers):

```bash
cp .env.example .env
```

**2. Start everything.** The first run downloads the images and creates the
database, which takes several minutes:

```bash
docker compose up -d --build
```

**3. Follow the API log** until it shows `Started OrderFlowApplication`
(`Ctrl+C` leaves the log, the containers keep running):

```bash
docker compose logs -f api
```

After a `git pull`, run step 2 again: the image is rebuilt and new migrations are
applied.

To stop, keeping the data:

```bash
docker compose down
```

To stop and **delete the database** (also needed if you change the database
passwords in `.env` after the first start):

```bash
docker compose down -v
```

The ports are published only on your computer (`127.0.0.1`).

### Option B: Windows without Docker

All commands use PowerShell, from the project folder.

**Requirements**

- Git
- JDK 21: `winget install EclipseAdoptium.Temurin.21.JDK`
- [Oracle AI Database Free](https://www.oracle.com/database/free/) for Windows x64

**1. Create the application user** (asks for the `system` password, then a new one):

```powershell
sqlplus system@localhost:1521/FREEPDB1 "@database/setup/create_app_user.sql"
```

**2. Type the application password** (kept only in this terminal):

```powershell
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "orderflow password" -AsSecureString)).Password
```

**3. Set the token secret** (at least 32 characters; use your own value):

```powershell
$env:JWT_SECRET = "replace-this-with-your-own-secret-32chars"
```

**4. Start the API** (press `Ctrl+C` to stop):

```powershell
cd backend
```

```powershell
.\mvnw.cmd spring-boot:run
```

Pending database migrations are applied automatically on startup, so after a
`git pull` you only need to restart the API.

## Cloud database

To use Oracle Autonomous Database instead of a local one, see
[docs/cloud-deployment.md](docs/cloud-deployment.md).

## Web interface

With the application running, open <http://localhost:8080> and sign in with one
of the demo users below. The first screen lists the sales orders and shows how
far each one is in the Order-to-Cash process.

Each order also offers its next step (book, ship, invoice or pay, plus cancel before shipping), shown only to
the roles allowed to do it. Sales users can create new orders (the demo customers
are `CUST-001` and `CUST-002`). An order stays on hold when the customer's credit
limit or the available stock is not enough.

## Authentication and roles

Every API endpoint except the login and the documentation needs a token. Log in
with `POST /api/auth/login`, then send the token in the header
`Authorization: Bearer <token>`.

The sample data includes **demo users for local development only**. Their password
is `OrderFlow#Demo1`. Never keep them in a real environment.

| User        | Role        | Can do                                             |
|-------------|-------------|----------------------------------------------------|
| `sales`     | `SALES`     | Create, book and cancel orders                            |
| `warehouse` | `WAREHOUSE` | Ship orders                                        |
| `finance`   | `FINANCE`   | Invoice orders, receive payments, read the ledger  |
| `auditor`   | `AUDITOR`   | Read invoices, the ledger, the reports and the audit trail |
| `admin`     | `ADMIN`     | Everything                                         |

Every logged-in user can read orders and stock. A request without a valid token
returns `401`, and a request with a role that is not allowed returns `403`.

In Swagger UI, call `POST /api/auth/login`, copy the `token` value, click
**Authorize** and paste it.

To use a token from PowerShell:

```powershell
$login = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"username":"admin","password":"OrderFlow#Demo1"}'
```

```powershell
$headers = @{ Authorization = "Bearer $($login.token)" }
```

## API

The easiest way to explore the API is **Swagger UI**, at
<http://localhost:8080/swagger-ui.html>: open an endpoint, click **Try it out**
and then **Execute**. The OpenAPI document is available at
<http://localhost:8080/v3/api-docs>.

| Method | Path                                          | Description                                     |
|--------|-----------------------------------------------|-------------------------------------------------|
| POST   | `/api/auth/login`                             | Logs in and returns a token                     |
| GET    | `/api/orders`                                 | Lists sales orders with totals                  |
| POST   | `/api/orders`                                 | Creates a sales order                           |
| POST   | `/api/orders/{orderNumber}/book`              | Checks credit and stock, then books the order   |
| POST   | `/api/orders/{orderNumber}/cancel`            | Cancels an order that has not shipped           |
| POST   | `/api/orders/{orderNumber}/ship`              | Ships a booked order and updates the stock      |
| POST   | `/api/orders/{orderNumber}/invoice`           | Invoices a shipped order                        |
| GET    | `/api/invoices`                               | Lists invoices with paid amount and balance     |
| POST   | `/api/invoices/{invoiceNumber}/payments`      | Applies a customer payment to an invoice        |
| GET    | `/api/products`                               | Shows stock, reserved and available quantity    |
| GET    | `/api/ledger/accounts`                        | Lists the chart of accounts                     |
| GET    | `/api/ledger/entries`                         | Lists the journal lines                         |
| GET    | `/api/reports/trial-balance`                  | Trial balance, with a check that it is balanced |
| GET    | `/api/reports/receivables-aging?asOf=DATE`    | Open invoice balance by age (default: today)    |
| GET    | `/api/reports/receivables-reconciliation`     | Compares the ledger with the open invoices      |
| GET    | `/api/audit?entityType=&entityId=&limit=`     | Lists the audit events, newest first            |

To run the whole flow from the terminal, log in as `admin` (see above) and use
`-Headers $headers` on every call. Create an order:

```powershell
$order = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/orders -Headers $headers -ContentType "application/json" -Body '{"customerCode":"CUST-001","lines":[{"sku":"SKU-200","quantity":2}]}'
```

Book it:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/$($order.orderNumber)/book" -Headers $headers
```

Ship it:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/$($order.orderNumber)/ship" -Headers $headers
```

Invoice it:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/$($order.orderNumber)/invoice" -Headers $headers
```

List the invoices to find the invoice number:

```powershell
Invoke-RestMethod -Uri http://localhost:8080/api/invoices -Headers $headers
```

Pay part of it (replace `INV-5001` with your invoice number):

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/invoices/INV-5001/payments -Headers $headers -ContentType "application/json" -Body '{"amount": 100}'
```

The invoice becomes `PARTIALLY_PAID`. Paying the rest makes it `PAID` and closes the order.
Then look at the ledger (`/api/ledger/entries`) and the reports (`/api/reports/trial-balance`).

### Business rules

- **Book:** a `DRAFT` or `ON_HOLD` order becomes `BOOKED` when its total plus
  the customer's open orders (`BOOKED`, `SHIPPED`, `INVOICED`) fits the credit
  limit **and** every product has enough available stock (stock minus
  reserved). The quantities are then reserved. Otherwise the order becomes
  `ON_HOLD`.
- **Cancel:** a `DRAFT`, `ON_HOLD` or `BOOKED` order can be cancelled, with a
  reason. A booked order releases its reserved stock.
- **Ship:** a `BOOKED` order becomes `SHIPPED`. The quantities leave the stock
  and the reservation ends.
- **Invoice:** a `SHIPPED` order becomes `INVOICED`. One invoice is created,
  due 30 days after the invoice date. An order can be invoiced only once.
- **Pay:** a payment must be greater than zero and cannot exceed the invoice
  balance. The invoice becomes `PARTIALLY_PAID`, or `PAID` when the balance
  reaches zero, and then its order becomes `CLOSED`.

| Error | Meaning |
|-------|---------|
| `400` | Unknown or inactive customer or product, invalid data, or a payment above the balance |
| `401` | Missing, invalid or expired token, or wrong username or password |
| `403` | The role of the user is not allowed to do this |
| `404` | Order or invoice not found |
| `409` | The order or invoice is not in a status that allows the action |

### General ledger

Every business event that moves money posts a journal entry in the same
transaction, so the ledger can never disagree with the documents.

| Event | Debit | Credit |
|-------|-------|--------|
| Invoice | `1100` Accounts Receivable | `4000` Sales Revenue |
| Payment | `1200` Cash | `1100` Accounts Receivable |

- **Double entry:** an entry needs at least two lines, and total debits must
  equal total credits. Otherwise nothing is saved.
- **Append-only:** triggers block updating or deleting journal entries and
  lines. A mistake is corrected with a new entry.
- **One entry per document:** an invoice or a payment can produce only one entry.

### Reports

- **Trial balance:** every account with its debit and credit totals and its
  balance (debit side for assets and expenses, credit side for the rest). The
  report states whether total debits equal total credits.
- **Receivables aging:** the open balance of each customer, grouped as not yet
  due, 1-30, 31-60, 61-90 and over 90 days late. Use `asOf=YYYY-MM-DD` to see
  another date.
- **Receivables reconciliation:** compares the Accounts Receivable balance of
  the ledger with the open balance of the invoices. A difference means that
  something was posted wrongly.

### Audit trail

Creating, booking, cancelling, shipping and invoicing an order, receiving a payment and
every login (successful or not) add a row to `audit_log` with the user, the
action, the document and some detail. The row is saved in the same transaction
as the change it describes, so a failed action leaves no trace. Triggers block
updating or deleting the rows. Filter by document, for example
`/api/audit?entityType=ORDER&entityId=SO-1001`.

**Sample data:** customers `CUST-001` (limit 50,000) and `CUST-002` (limit 10,000);
products `SKU-100` (1,250.00) and `SKU-200` (320.50), each with 100 units in stock.

## Running the tests

The unit tests do not need a database.

```powershell
cd backend
```

```powershell
.\mvnw.cmd test
```

## Data model

```mermaid
erDiagram
  CUSTOMERS ||--o{ SALES_ORDERS : places
  SALES_ORDERS ||--o{ SALES_ORDER_LINES : contains
  PRODUCTS ||--o{ SALES_ORDER_LINES : "is ordered in"
  SALES_ORDERS ||--o| INVOICES : "is billed by"
  CUSTOMERS ||--o{ INVOICES : receives
  INVOICES ||--o{ PAYMENTS : "is paid by"
  GL_JOURNAL_ENTRIES ||--|{ GL_JOURNAL_LINES : has
  GL_ACCOUNTS ||--o{ GL_JOURNAL_LINES : "is posted to"
```

The `app_users` table (login accounts) and the `audit_log` table (audit trail)
are not related to the other tables by foreign keys: the audit trail keeps the
document number as text, so it survives any change to the documents.

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `sqlplus` or `java` is not recognized | Open a new terminal after the installation. |
| `.\mvnw.cmd` is not recognized | Run it from the `backend` folder. |
| The API does not start and mentions `JWT_SECRET` | Set `JWT_SECRET` with at least 32 characters (step 4, or in `.env` for Docker). |
| `401` on every call | Log in again: the token expires after 60 minutes. |
| `403` on a call | The user's role is not allowed. Log in with the right user (see the roles table). |
| `ORA-01005` or `ORA-01017` | Check `DB_PASSWORD` and the user's password. |
| `404`, `405` or `500` on a new endpoint | Restart the API: an old version may still be running. |
| `curl.exe` with a JSON body fails in Windows PowerShell 5 | Use `Invoke-RestMethod` as shown above, or Swagger UI. |
| Port 8080 is already in use | Stop the other API window, or run `$env:SERVER_PORT = "8081"` before starting (Docker: set `API_PORT=8081` in `.env`). |
| Maven returns `429 Too Many Requests` | Temporary rate limit. Retry in a few minutes. |
| `ORA-12518` on Windows | See below. |
| Docker: port 1521 is already in use | A local Oracle is using it: set `DB_PORT=1522` in `.env`. |
| Docker: the page does not open yet | The first start is slow. Check `docker compose ps` and `docker compose logs`. |

### ORA-12518 on Windows

If the listener log shows `TNS-00534` and `Windows Error: 10022`, running the
listener as `LocalSystem` solved it on a development machine. In an
**administrator** PowerShell (service names may differ):

```powershell
sc.exe config OracleOraDB23Home1TNSListener obj= LocalSystem
```

```powershell
Restart-Service OracleOraDB23Home1TNSListener
```

`LocalSystem` has broad privileges, so do not do this on a production server.

## Contributing

Every change goes through a pull request, and the CI must be green before it
is merged. Use a branch named after the change type (`feat/`, `fix/`, `ci/`,
`chore/`, `docs/`) and conventional commit messages. Migrations that were
already applied are never edited: add a new one.

## Roadmap

- [x] Project structure and database environment
- [x] Core tables, sample data and migrations
- [x] Order management API (list and create)
- [x] Credit check (PL/SQL)
- [x] Inventory reservation (PL/SQL)
- [x] Shipping and invoicing (PL/SQL)
- [x] Customer payments and accounts receivable (PL/SQL)
- [x] General ledger: double-entry journal entries for invoices and payments (PL/SQL)
- [x] Financial reports: trial balance, receivables aging and reconciliation
- [x] API documentation (OpenAPI and Swagger UI)
- [x] Authentication and roles (JWT)
- [x] Audit trail: who did what
- [x] Web interface (sign in, orders, next steps and payments)
- [ ] Cloud database guide (Oracle Autonomous Database): written, not yet tested

## License

[MIT](LICENSE)
