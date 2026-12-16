# OrderFlow ERP

[![CI](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml/badge.svg)](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml)

A learning ERP that implements the Order-to-Cash process on Oracle Database,
inspired by Oracle E-Business Suite. Not affiliated with Oracle.

**Stack:** Java 21, Spring Boot, Oracle SQL, Flyway, Docker, GitHub Actions.
Planned: PL/SQL business rules and a Thymeleaf web interface.

## Quick start (Docker)

```bash
git clone https://github.com/pedroodesu/orderflow-erp.git
cd orderflow-erp
cp .env.example .env   # then change the passwords
docker compose up -d --build
```

The first run takes a few minutes. Then open <http://localhost:8080/api/orders>.

## Without Docker (Windows x64)

1. Install JDK 21, [Oracle AI Database Free](https://www.oracle.com/database/free/) and the
   [Flyway command line](https://documentation.red-gate.com/flyway).
2. Create the application user:
   `sqlplus system@localhost:1521/FREEPDB1 @database/setup/create_app_user.sql`
3. Apply the migrations:
   `flyway -url="jdbc:oracle:thin:@//localhost:1521/FREEPDB1" -user=orderflow -locations="filesystem:database/migrations,filesystem:database/seed" migrate`
4. Start the API (PowerShell):
   `cd backend; $env:DB_PASSWORD="your-password"; .\mvnw.cmd spring-boot:run`

## API

| Method | Path          | Description                     |
|--------|---------------|---------------------------------|
| GET    | `/api/orders` | Lists sales orders with totals  |

## Data model

```mermaid
erDiagram
  CUSTOMERS ||--o{ SALES_ORDERS : places
  SALES_ORDERS ||--o{ SALES_ORDER_LINES : contains
  PRODUCTS ||--o{ SALES_ORDER_LINES : "is ordered in"
```

## Roadmap

- [x] Project structure and database environment
- [x] Core tables, sample data and migrations
- [ ] Order management API (listing done)
- [ ] Credit check and inventory reservation (PL/SQL)
- [ ] Shipping, invoicing and receipts
- [ ] General ledger and reports
- [ ] Web interface and cloud deployment guide

## License

[MIT](LICENSE)
