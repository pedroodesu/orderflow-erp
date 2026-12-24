# Using Oracle Autonomous Database (cloud)

This guide runs the API on your computer with the database in Oracle Cloud.

> **Keep this setup private.** The sample data creates demo users with a public
> password, so do not expose the application to the internet as it is.

## 1. Create the database

1. In the Oracle Cloud console, create an **Autonomous Database** (the Always
   Free option is enough) and set the `ADMIN` password.
2. In the database **Network** section, add your public IP address to the
   access control list.
3. Turn off **Require mutual TLS (mTLS)**, so no wallet is needed.
4. Open **Database connection**, choose **TLS** and copy a connection string
   (the `_low` service is enough).

## 2. Create the application user

Open **Database Actions > SQL** as `ADMIN` and run the statements below with
your own strong password. Autonomous Database stores data in the `DATA`
tablespace, so the local setup script is not used here.

```sql
CREATE USER orderflow IDENTIFIED BY "ReplaceWith-AStrongPassword1"
  DEFAULT TABLESPACE data
  QUOTA UNLIMITED ON data;

GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,
      CREATE PROCEDURE, CREATE TRIGGER TO orderflow;
```

## 3. Start the API

In PowerShell, from the project folder. Keep the single quotes around the URL
and paste your connection string after the `@`:

```powershell
$env:DB_URL = 'jdbc:oracle:thin:@<your TLS connection string>'
```

```powershell
$env:DB_USER = "orderflow"
```

```powershell
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new("", (Read-Host "orderflow password" -AsSecureString)).Password
```

```powershell
$env:JWT_SECRET = "replace-this-with-your-own-secret-32chars"
```

```powershell
cd backend
```

```powershell
.\mvnw.cmd spring-boot:run
```

The migrations run automatically on the first start. Then open
<http://localhost:8080>.

To go back to the local database, close this terminal or run:

```powershell
Remove-Item Env:DB_URL
```

## Common problems

| Problem | What to do |
|---------|------------|
| Connection refused or closed | Check the access control list: your public IP may have changed. |
| `ORA-01017` | Check `DB_USER` and `DB_PASSWORD`. |
| The database does not answer | Free databases can be stopped after inactivity: start it in the console. |

Reference: [Oracle documentation on connections without a wallet](https://docs.oracle.com/en/cloud/paas/autonomous-database/serverless/adbsb/connect-jdbc-thin-tls.html).
