# OrderFlow ERP

[![CI](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml/badge.svg)](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml)

A learning ERP that implements the Order-to-Cash process on Oracle Database,
inspired by Oracle E-Business Suite. Not affiliated with Oracle.

**Stack:** Java 21, Spring Boot, Oracle SQL and PL/SQL, Flyway, Docker, GitHub Actions.
Planned: a Thymeleaf web interface.

![Sales orders with DRAFT, BOOKED and ON_HOLD statuses](docs/orders-api.png)

## Highlights

- **Business rules in PL/SQL:** credit check, stock reservation, shipping and
  invoicing live in the database, with row locks that stop concurrent orders
  from using the same credit or the same stock.
- **Versioned database:** every change is a Flyway migration.
- **Tested on a real Oracle:** CI starts the whole stack and runs the full
  order flow on every pull request.

## Order lifecycle

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> BOOKED: credit and stock are enough
  DRAFT --> ON_HOLD: credit or stock is short
  ON_HOLD --> BOOKED: booked again
  BOOKED --> SHIPPED: ship
  SHIPPED --> INVOICED: invoice
```

## Getting started

Clone the project:

```bash
git clone https://github.com/pedroodesu/orderflow-erp.git
```

```bash
cd orderflow-erp
```

Choose one option, then open <http://localhost:8080/api/orders>.

### Option A: Docker

Requires Docker with Compose (on Windows, hardware virtualization must be enabled).

Create your `.env` file and change the passwords in it:

```bash
cp .env.example .env
```

Start everything (the first run takes a few minutes):

```bash
docker compose up -d --build
```

To stop (add `-v` to also delete the database):

```bash
docker compose down
```

### Option B: Windows without Docker

All commands use PowerShell, from the project folder.

**Requirements**

- JDK 21: `winget install EclipseAdoptium.Temurin.21.JDK`
- [Oracle AI Database Free](https://www.oracle.com/database/free/) for Windows x64
- [Flyway command line](https://github.com/flyway/flyway/releases) (`windows-x64.zip`),
  added to `PATH` (or call `flyway.cmd` by its full path)

**1. Create the application user** (asks for the `system` password, then a new one):

```powershell
sqlplus system@localhost:1521/FREEPDB1 "@database/setup/create_app_user.sql"
```

**2. Type the application password** (kept only in this terminal):

```powershell
$env:FLYWAY_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "orderflow password" -AsSecureString)).Password
```

**3. Apply the migrations** (run again after pulling new ones):

```powershell
flyway "-url=jdbc:oracle:thin:@//localhost:1521/FREEPDB1" "-user=orderflow" "-locations=filesystem:database/migrations,filesystem:database/seed" migrate
```

**4. Start the API** (press `Ctrl+C` to stop):

```powershell
$env:DB_PASSWORD = $env:FLYWAY_PASSWORD
```

```powershell
cd backend
```

```powershell
.\mvnw.cmd spring-boot:run
```

## API

| Method | Path                                | Description                                   |
|--------|-------------------------------------|-----------------------------------------------|
| GET    | `/api/orders`                       | Lists sales orders with totals                |
| POST   | `/api/orders`                       | Creates a sales order                         |
| POST   | `/api/orders/{orderNumber}/book`    | Checks credit and stock, then books the order |
| POST   | `/api/orders/{orderNumber}/ship`    | Ships a booked order and updates the stock    |
| POST   | `/api/orders/{orderNumber}/invoice` | Invoices a shipped order                      |
| GET    | `/api/invoices`                     | Lists invoices                                |
| GET    | `/api/products`                     | Shows stock, reserved and available quantity  |

Run the whole flow (in a second terminal). Create an order:

```powershell
$order = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/orders -ContentType "application/json" -Body '{"customerCode":"CUST-001","lines":[{"sku":"SKU-200","quantity":2}]}'
```

Book it:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/$($order.orderNumber)/book"
```

Ship it:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/$($order.orderNumber)/ship"
```

Invoice it:

```powershell
Invoke-RestMethod -Method Post -Uri "http://localhost:8080/api/orders/$($order.orderNumber)/invoice"
```

Then open <http://localhost:8080/api/invoices> to see the invoice.

### Business rules

- **Book:** a `DRAFT` or `ON_HOLD` order becomes `BOOKED` when its total plus
  the customer's open orders (`BOOKED`, `SHIPPED`, `INVOICED`) fits the credit
  limit **and** every product has enough available stock (stock minus
  reserved). The quantities are then reserved. Otherwise the order becomes
  `ON_HOLD`.
- **Ship:** a `BOOKED` order becomes `SHIPPED`. The quantities leave the stock
  and the reservation ends.
- **Invoice:** a `SHIPPED` order becomes `INVOICED`. One invoice is created,
  due 30 days after the invoice date. An order can be invoiced only once.

| Error | Meaning |
|-------|---------|
| `400` | Unknown or inactive customer or product, or invalid data |
| `404` | Order not found |
| `409` | The order is not in a status that allows the action |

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
```

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `sqlplus` or `java` is not recognized | Open a new terminal after the installation. |
| `.\mvnw.cmd` is not recognized | Run it from the `backend` folder. |
| `ORA-01005` or `ORA-01017` | Check `FLYWAY_PASSWORD` / `DB_PASSWORD` and the user's password. |
| `404`, `405` or `500` on a new endpoint | Apply the new migrations (step 3) and restart the API: an old version may still be running. |
| Port 8080 is already in use | Stop the other API window, or run `$env:SERVER_PORT = "8081"` before starting (Docker: set `API_PORT=8081` in `.env`). |
| `Expand-Archive` fails on the Flyway zip | The download is incomplete. Download it again. |
| Maven returns `429 Too Many Requests` | Temporary rate limit. Retry in a few minutes. |
| `ORA-12518` on Windows | See below. |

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

## Roadmap

- [x] Project structure and database environment
- [x] Core tables, sample data and migrations
- [x] Order management API (list and create)
- [x] Credit check (PL/SQL)
- [x] Inventory reservation (PL/SQL)
- [x] Shipping and invoicing (PL/SQL)
- [ ] Customer receipts and accounts receivable
- [ ] General ledger and reports
- [ ] Web interface and cloud deployment guide

## License

[MIT](LICENSE)