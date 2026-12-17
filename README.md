# OrderFlow ERP

[![CI](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml/badge.svg)](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml)

A learning ERP that implements the Order-to-Cash process on Oracle Database,
inspired by Oracle E-Business Suite. Not affiliated with Oracle.

**Stack:** Java 21, Spring Boot, Oracle SQL, Flyway, Docker, GitHub Actions.
Planned: PL/SQL business rules and a Thymeleaf web interface.

![Sales orders returned by the API](docs/orders-api.png)

## Getting started

Choose one of the two options below, then open <http://localhost:8080/api/orders>.

```bash
git clone https://github.com/pedroodesu/orderflow-erp.git
cd orderflow-erp
```

### Option A: Docker

Requires Docker with Compose (on Windows, hardware virtualization must be enabled).

```bash
cp .env.example .env   # then change the passwords
docker compose up -d --build
```

The first run takes a few minutes. To stop, run `docker compose down`
(add `-v` to also delete the database).

### Option B: Windows without Docker

All commands below use PowerShell, from the project folder.

**Requirements**

- JDK 21: `winget install EclipseAdoptium.Temurin.21.JDK`
- [Oracle AI Database Free](https://www.oracle.com/database/free/) for Windows x64
- [Flyway command line](https://github.com/flyway/flyway/releases) (`windows-x64.zip`),
  extracted and added to `PATH` (or call `flyway.cmd` by its full path)

Open a new terminal after installing, so the `PATH` is updated.

**1. Create the application user** (asks for the `system` password, then a new one).
The quotes around the script path are required in PowerShell.

```powershell
sqlplus system@localhost:1521/FREEPDB1 "@database/setup/create_app_user.sql"
```

**2. Apply the migrations and sample data**

```powershell
$env:FLYWAY_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "orderflow password" -AsSecureString)).Password
flyway "-url=jdbc:oracle:thin:@//localhost:1521/FREEPDB1" "-user=orderflow" "-locations=filesystem:database/migrations,filesystem:database/seed" migrate
```

Run this step again after pulling new migrations.

**3. Start the API** (press `Ctrl+C` to stop)

```powershell
$env:DB_PASSWORD = $env:FLYWAY_PASSWORD
cd backend
.\mvnw.cmd spring-boot:run
```

## API

| Method | Path          | Description                     |
|--------|---------------|---------------------------------|
| GET    | `/api/orders` | Lists sales orders with totals  |
| POST   | `/api/orders` | Creates a sales order           |

Create an order (PowerShell, in a second terminal):

```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/orders -ContentType "application/json" -Body '{"customerCode":"CUST-001","lines":[{"sku":"SKU-200","quantity":2}]}'
```

The response is `201 Created` with the new order number:

```json
{ "orderNumber": "SO-2001" }
```

Prices are always read from the database. An unknown or inactive customer or
product returns `400 Bad Request` and nothing is saved.

**Sample data:** customers `CUST-001` and `CUST-002`; products `SKU-100` and `SKU-200`.

## Running the tests

The unit tests do not need a database.

```powershell
cd backend
.\mvnw.cmd test
```

## Data model

```mermaid
erDiagram
  CUSTOMERS ||--o{ SALES_ORDERS : places
  SALES_ORDERS ||--o{ SALES_ORDER_LINES : contains
  PRODUCTS ||--o{ SALES_ORDER_LINES : "is ordered in"
```

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `sqlplus` or `java` is not recognized | Open a new terminal after the installation. |
| `.\mvnw.cmd` is not recognized | Run it from the `backend` folder. |
| `ORA-01005` or `ORA-01017` | Check `FLYWAY_PASSWORD` / `DB_PASSWORD` and the user's password. |
| `405 Method Not Allowed` on `POST` | An old version of the API is still running. Stop it and start it again. |
| Port 8080 is already in use | Run `$env:SERVER_PORT = "8081"` before starting the API (Docker: set `API_PORT=8081` in `.env`). |
| `Expand-Archive` fails on the Flyway zip | The download is incomplete. Download it again. |
| Maven returns `429 Too Many Requests` | Temporary rate limit. Wait a few minutes and retry. |
| `ORA-12518` on Windows | See below. |

### ORA-12518 on Windows

If the listener log shows `TNS-00534` and `Windows Error: 10022`, the listener
could not hand off the connection to the database service. On a local
development machine, running the listener as `LocalSystem` solved it.
In an **administrator** PowerShell (service names may differ on your install):

```powershell
sc.exe config OracleOraDB23Home1TNSListener obj= LocalSystem
Restart-Service OracleOraDB23Home1TNSListener
```

`LocalSystem` has broad privileges, so do not do this on a production server.

## Roadmap

- [x] Project structure and database environment
- [x] Core tables, sample data and migrations
- [x] Order management API (list and create)
- [ ] Credit check and inventory reservation (PL/SQL)
- [ ] Shipping, invoicing and receipts
- [ ] General ledger and reports
- [ ] Web interface and cloud deployment guide

## License

[MIT](LICENSE)