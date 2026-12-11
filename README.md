# Bhandar

Bhandar is a Java OOP web-based inventory management system for product management, stock control, billing, reporting, and role-based access.

## Screenshots

All screenshots use demo data for illustration only. They do not represent the original product's live data or any real store, inventory, customer, or sales records.

### Dashboard

![Bhandar dashboard in dark mode](docs/screenshots/dashboard-dark.png)

### Inventory

![Bhandar inventory in dark mode](docs/screenshots/inventory-dark.png)

### Billing

![Bhandar billing screen in dark mode](docs/screenshots/billing-dark.png)

### First-run setup

![Bhandar first-run setup screen in dark mode](docs/screenshots/first-run-setup.png)

## User Manual

Download or view the [Bhandar User Manual PDF](docs/Bhandar%20User%20Manual.pdf). The editable print-ready source is [user-manual.html](docs/user-manual.html).

## Technology

- Java 21 and Spring Boot
- PostgreSQL
- Spring JDBC for explicit SQL and repository boundaries
- Plain HTML/CSS/JavaScript frontend adapted from the supplied prototype

## Roles

- **System administrator:** user accounts, roles, and system maintenance
- **Manager:** products, prices, stock, discounts, reports, sales history, and permissions
- **Cashier:** product search, cart, billing, completed sales, and personal sales history

## Run with Docker

This is the easiest way for another person to run Bhandar. They only need Docker Desktop.

```bash
git clone https://github.com/Ahsan-x47/Project-Bhandar.git
cd "Project Bhandar"
docker compose up --build
```

Open `http://localhost:8080`. On the first visit, complete the setup wizard. The PostgreSQL data is kept in the `bhandar-postgres` Docker volume and survives container restarts.

Stop the application without deleting data:

```bash
docker compose down
```

Delete the database volume only when intentionally starting over:

```bash
docker compose down -v
```

## Run locally with Maven

Start PostgreSQL with Docker Compose:

```bash
docker compose up -d db
```

On a fresh database, the setup wizard creates the first administrator. Set `BHANDAR_ADMIN_PASSWORD` only when an emergency environment-based bootstrap is required. Set `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` if the defaults do not apply. Start the application with:

```bash
mvn spring-boot:run
```

The application will be available at `http://localhost:8080`.

The original prototype remains in the workspace as a reference. The served frontend is under `src/main/resources/static` and uses the Java API rather than browser storage.

## Account hierarchy

On a fresh database, the first visit opens a setup wizard where the store owner creates the administrator account and store profile. New users can select **Request access** on the login screen, but their account remains `PENDING` until an administrator approves it and assigns either `MANAGER` or `CASHIER`. Administrator accounts cannot be created through public registration. `BHANDAR_ADMIN_PASSWORD` remains an optional emergency bootstrap override and is not required for normal setup.

Administrators can use the **Users** screen to approve, reject, change roles, or disable accounts. Java access policies are implemented through the `UserAccess` inheritance hierarchy, while PostgreSQL stores the account status and assigned role.

## Store identity

Each Bhandar database has one store profile. An administrator can open **Settings** and save the store name and an optional logo. The profile is visible to all authenticated users and is printed on receipts and stock lists. Separate stores should use separate database instances so each deployment has its own identity and data.

## Danger zone

The administrator-only **Delete all store data** workflow requires password re-entry, the exact store name, the phrase `DELETE STORE`, and a downloaded final PDF snapshot before deletion. It removes users, products, sales, stock movements, discounts, and the custom store profile in one transaction, then returns the application to first-run setup. The PDF is a readable status snapshot, not a restorable database backup. Removing the Docker volume itself remains a separate manual operation: `docker compose down -v`.
