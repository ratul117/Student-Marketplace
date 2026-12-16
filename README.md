# Student Marketplace

![Java 17](https://img.shields.io/badge/Java-17-orange?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/UI-Thymeleaf-005F0F?logo=thymeleaf&logoColor=white)
![Database](https://img.shields.io/badge/Database-PostgreSQL%20%7C%20H2%20%7C%20MySQL-4169E1?logo=postgresql&logoColor=white)

A campus-focused marketplace where students can list useful items, discover products, contact sellers, and arrange safe meetups.

**Live website:** [student-marketplace-v3wd.onrender.com](https://student-marketplace-v3wd.onrender.com)  
**Repository:** [github.com/ratul117/Student-Marketplace](https://github.com/ratul117/Student-Marketplace)

> This is a student project. Cash-at-meetup requests are coordinated between the buyer and seller. The practice checkout is only a UI preview: it does not charge money or create an order. SSLCOMMERZ checkout uses sandbox credentials when configured.

## Contents

- [Features](#features)
- [Technology](#technology)
- [How it works](#how-it-works)
- [Run locally](#run-locally)
- [Configuration](#configuration)
- [Deploy with Docker](#deploy-with-docker)
- [Project structure](#project-structure)
- [Security and privacy](#security-and-privacy)
- [Known limitations](#known-limitations)
- [Author](#author)

## Features

### Marketplace

- Browse listings with search, category, price, status, and sorting filters.
- Create, edit, save as draft, publish, and delete your own listings.
- Add multiple product photos and an optional short video.
- Set category, condition, price, negotiability, custom details, and listing expiry.
- Save listings for later and view product details, seller reviews, and listing status.

### Orders and communication

- Send a purchase request without first opening a chat.
- Choose cash at a campus meetup or send a payment preference to the seller.
- Review order progress in **My Purchases**; sellers can review requests in **My Sales**.
- Use private buyer–seller conversations, share chat images, and receive notifications.
- Preview the checkout screens with the practice flow. It never processes a payment or creates an order.
- Optionally connect SSLCOMMERZ sandbox credentials to test its hosted checkout flow.

### Accounts and safety

- Sign up, sign in, reset passwords by email when SMTP is configured, and manage profile details.
- Manage saved listings, notifications, privacy settings, and blocked users.
- Report listings and conversations and contact the admin privately.
- Admin tools for user/listing moderation, support messages, reports, and read-only order activity.
- Dark appearance option and responsive layouts for mobile screens.

## Technology

| Area | Technology |
| --- | --- |
| Language | Java 17 |
| Web framework | Spring Boot 4.2.0, Spring MVC, Spring Security |
| Views | Thymeleaf, HTML, CSS, JavaScript |
| Data access | Spring Data JPA, JDBC |
| Local database | H2 |
| Deployment database | PostgreSQL; MySQL profile and migrations are also included |
| Schema changes | Flyway migrations |
| Media storage | Local uploads for development; optional Cloudinary storage |
| Packaging | Maven, Docker |
| Hosting | Render-compatible Docker service |

## How it works

1. A student creates an account and publishes a listing.
2. A buyer browses the listing and opens **Buy now**.
3. The buyer confirms a cash meetup request or uses the available online checkout option.
4. The seller is notified automatically. The buyer can track the request in **My Purchases** without opening chat.
5. After the in-person handover, the seller can mark the sale complete.

The app does not hold or transfer meetup cash. The practice checkout is not a payment method.

## Run locally

### Requirements

- Java 17 or later
- Internet access for Maven to download dependencies on the first run

### Start the web app

From the repository root, run one of these commands:

**Windows PowerShell**

```powershell
.\mvnw.cmd -f .\web-app\marketplace-web\pom.xml spring-boot:run
```

**macOS / Linux**

```bash
./mvnw -f web-app/marketplace-web/pom.xml spring-boot:run
```

Then open [http://localhost:8080](http://localhost:8080) and create a student account from **Sign up**. Passwords must be at least 6 characters and include an uppercase letter, lowercase letter, number, and symbol. The app uses a local H2 database by default; no database server is required for the basic local run.

To build the executable JAR:

```bash
./mvnw -f web-app/marketplace-web/pom.xml -DskipTests package
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Configuration

Keep credentials in environment variables or your hosting provider's secret settings. Do not commit real credentials to GitHub.

### Database and admin

| Variable | Purpose |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | Set to `prod` to use the PostgreSQL production profile, or `mysql` to use the MySQL profile. |
| `DATABASE_URL` | JDBC URL for PostgreSQL, for example `jdbc:postgresql://HOST:5432/DATABASE`. |
| `DATABASE_USERNAME` | Production database username. |
| `DATABASE_PASSWORD` | Production database password. |
| `MARKETPLACE_ADMIN_EMAIL` | Email address for the admin account. At startup, the app gives this role to a matching existing user. This address is reserved from public sign-up, so provision the account securely before signing in. |

Flyway applies the matching database migrations at startup. Local H2 is the default when no production profile is active.

### Optional email, media, and payment settings

| Variable(s) | Purpose |
| --- | --- |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM` | SMTP settings for password recovery email. For Gmail, use an app password rather than your regular account password. |
| `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` | Optional durable cloud storage for product photos/videos, chat images, and profile photos. Keep the API secret private. |
| `SSLCOMMERZ_STORE_ID`, `SSLCOMMERZ_STORE_PASSWORD` | Optional SSLCOMMERZ sandbox credentials. The current integration points to the sandbox environment. |
| `MARKETPLACE_PUBLIC_URL` | Public app URL used for payment-provider return links, for example `https://your-service.onrender.com`. |

Without Cloudinary, uploaded files use the local filesystem, which is suitable for local development but may not persist across cloud redeploys. Without SMTP credentials, password reset emails cannot be delivered. Without SSLCOMMERZ credentials, use cash meetup or the clearly marked practice checkout.

## Deploy with Docker

The repository includes a root-level `Dockerfile` that builds the Spring Boot app from `web-app/marketplace-web` and starts it on the port supplied by the hosting platform.

For Render or another Docker host:

1. Connect this GitHub repository as a Docker web service and keep the repository root as the build context.
2. Create a PostgreSQL database and set `SPRING_PROFILES_ACTIVE=prod`.
3. Add `DATABASE_URL` in JDBC format, plus `DATABASE_USERNAME`, `DATABASE_PASSWORD`, and `MARKETPLACE_ADMIN_EMAIL` as protected environment variables.
4. Add optional SMTP, Cloudinary, and SSLCOMMERZ sandbox variables only when those features are configured.
5. Deploy and open the service URL. Flyway creates/updates the database schema during startup.

The provider may call the database connection string `Internal Database URL`; convert its `postgresql://...` form to JDBC format (`jdbc:postgresql://...`) for this app's `DATABASE_URL` setting.

## Project structure

```text
Student-Marketplace/
├── Dockerfile
├── mvnw / mvnw.cmd
├── pom.xml
└── web-app/
    └── marketplace-web/
        ├── pom.xml
        └── src/main/
            ├── java/com/marketplace/marketplace_web/
            │   ├── auth/           # sign-up, login, password recovery
            │   ├── admin/          # admin dashboard and moderation
            │   ├── chat/           # buyer–seller messages
            │   ├── media/          # optional Cloudinary uploads
            │   ├── notification/   # user notifications
            │   ├── order/          # checkout, purchases, sales
            │   ├── product/        # listings, search, reviews
            │   ├── support/        # private contact with admin
            │   └── user/           # profiles and safety controls
            └── resources/
                ├── db/migration/   # Flyway migrations (PostgreSQL/MySQL)
                ├── static/         # CSS and JavaScript
                └── templates/      # Thymeleaf pages
```

## Security and privacy

- Passwords are stored as PBKDF2 hashes, not plain text.
- Password reset uses email codes when SMTP is configured.
- Admin access is assigned to the email configured in `MARKETPLACE_ADMIN_EMAIL`.
- Database, email, Cloudinary, and payment credentials should be stored as environment secrets.
- Never share a password, API secret, one-time code, or database connection password in screenshots or public issues.

## Known limitations

- The practice checkout only previews the interface. It does not charge money, create an order, or mark a listing as paid.
- SSLCOMMERZ is configured for sandbox testing, not live payment collection.
- Cash meetup arrangements and handover happen between the buyer and seller; the app does not hold or escrow money.
- Email recovery requires a working SMTP provider configuration.
- Cloud uploads require a Cloudinary account and valid credentials; local uploads may be lost on hosts with temporary filesystems.
- MySQL support includes a profile and migrations, but the default local setup uses H2 and Render setup uses PostgreSQL.

## Author

Created by **Ratul Hasan** · [GitHub](https://github.com/ratul117)

---

If this project helps you, consider giving the repository a ⭐ on GitHub.
