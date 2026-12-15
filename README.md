# OrderFlow ERP

[![CI](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml/badge.svg)](https://github.com/pedroodesu/orderflow-erp/actions/workflows/ci.yml)

A learning ERP that implements the Order-to-Cash process on Oracle Database,
inspired by Oracle E-Business Suite. Not affiliated with Oracle.

> **Status:** early development. Only the database environment is available.

## Quick start (Docker)

```bash
git clone https://github.com/pedroodesu/orderflow-erp.git
cd orderflow-erp
cp .env.example .env   # then change the passwords
docker compose up -d --wait
```

Connect to `localhost:1521/FREEPDB1` with `APP_USER` and `APP_USER_PASSWORD`.

## Without Docker (Windows x64)

1. Install [Oracle AI Database Free](https://www.oracle.com/database/free/).
2. Run `sqlplus system@localhost:1521/FREEPDB1 @database/setup/create_app_user.sql`.

## Roadmap

- [x] Project structure and database environment
- [ ] Tables, sample data and migrations
- [ ] Customers, products and sales orders
- [ ] Credit check and inventory reservation (PL/SQL)
- [ ] Shipping, invoicing and receipts
- [ ] General ledger and reports
- [ ] Web interface and cloud deployment guide

## License

[MIT](LICENSE)
