# Student Marketplace web app

The browser version lives in this folder. It is a Spring Boot application; the original JavaFX desktop app and its SQLite database stay in the parent project.

## Local run

From this folder run `mvnw.cmd spring-boot:run`, or open `MarketplaceWebApplication.java` in IntelliJ and run it. The local database is H2 at `data/marketplace-web`. On its first start, the app looks for the desktop `marketplace.db`, imports accounts/listings/messages/reviews/support records, and copies photos/videos into `data/uploads`. The source SQLite database and `product-images` folder are only read. `legacy_import_log` prevents re-importing the same database.

The first admin is the imported account matching `MARKETPLACE_ADMIN_EMAIL` (default `admin01@email.com`). Its old password hash and 6-digit recovery-code hash are carried over; no password is displayed in admin pages. Use the password reset flow with the recovery code or configured email delivery.

## Email reset codes

Set environment variables before starting the app; do not put secrets in Git or chat:

- `SMTP_HOST=smtp.gmail.com`
- `SMTP_PORT=587`
- `SMTP_USERNAME=your Gmail address`
- `SMTP_PASSWORD=your Google App Password`
- `SMTP_FROM=your Gmail address`

Without valid SMTP settings, users can reset using the 6-digit recovery code shown once at signup. Email codes expire after 15 minutes and have rate limits.

## Production database profile

Run with Spring profile `prod` and configure:

- `DATABASE_URL=jdbc:postgresql://<host>:5432/<database>`
- `DATABASE_USERNAME=<database user>`
- `DATABASE_PASSWORD=<database password>`
- `MARKETPLACE_ADMIN_EMAIL=<the admin account email>`
- `MARKETPLACE_UPLOADS_DIR=<persistent upload directory>`

The server database must be provisioned first. Flyway creates the schema. Do not point production at the desktop SQLite file. The one-time SQLite importer is disabled for the production profile so a deployed process cannot accidentally import a local path.

## Use MySQL locally (for MySQL Workbench)

The default local profile remains H2. To use MySQL, install and start **MySQL Server 8.0+** separately; MySQL Workbench is only the desktop client. In Workbench, create a dedicated schema with `CREATE DATABASE student_marketplace CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;`, then run the web app with the `mysql` Spring profile. Flyway creates the MySQL tables from `src/main/resources/db/migration/mysql`.

In the IntelliJ run configuration, set **Active profiles** to `mysql` and add these environment variables locally (do not save them as a project file or commit them):

- `MYSQL_USERNAME` = your MySQL username (default `root`)
- `MYSQL_PASSWORD` = the password you chose for that MySQL account
- `MYSQL_DATABASE_URL` = optional; the default is `jdbc:mysql://localhost:3306/student_marketplace?serverTimezone=Asia/Dhaka&characterEncoding=utf8`
- `MARKETPLACE_LEGACY_H2_URL` = optional; by default the app looks for the local H2 file at `jdbc:h2:file:./data/marketplace-web;IFEXISTS=TRUE`

On the first MySQL startup, if the new MySQL schema has no users, the app copies rows from the existing local H2 database into MySQL. It reads the H2 source in read-only mode. Stop the normal H2 app before starting the MySQL profile. If the source H2 file is in another folder, set `MARKETPLACE_LEGACY_H2_URL` to its absolute JDBC path (omit the `.mv.db` suffix). If MySQL already contains users, the import is skipped to avoid merging or overwriting existing accounts. If you deliberately want a blank MySQL database, set `MARKETPLACE_LEGACY_H2_IMPORT=false`.

## Current payment behavior

Checkout records the buyer's request and payment preference (cash meetup or online-payment request), not a payment charge. No card/wallet details are collected. A real gateway needs merchant credentials, provider callbacks, and a verified settlement setup before it can report a payment as paid.
