# Student Marketplace

A small campus marketplace project for students. I first built it as a JavaFX desktop app, then added a Spring Boot web app so students can browse and manage listings in a browser. The web version is under web-app/marketplace-web and is the version used for Docker hosting.

**Live site:** [Student Marketplace](https://student-marketplace-v3wd.onrender.com)

**GitHub:** [ratul117/Student-Marketplace](https://github.com/ratul117/Student-Marketplace)

## What you can do

### Find and manage listings

- Search by keyword and filter by category, price, availability, and sorting order.
- Create a listing with a description, price, category, condition, negotiable-price setting, and extra details such as a model or edition.
- Add up to six photos and an optional short product video. The form previews selected media before you publish.
- Save a listing as a draft, schedule it for later, set an expiry, or update and delete your own listing.
- Open a details page to see the photos, description, seller profile, listing status, and reviews.
- Keep listings in Saved for Later, compare a few items, review recently viewed items, or set a category-and-budget alert for new listings.

### Talk, make a request, and review

- Message a seller about a specific listing. The conversation supports photos, quick replies, and price offers.
- New messages and notifications appear in the recipient's inbox, with unread counts in the navigation.
- Block a user or report a conversation if something feels wrong.
- Start a purchase request without opening chat. Choose a cash meetup or an available online checkout option, add a note for the seller, and follow the request in **My Purchases**. Sellers handle requests in **My Sales**.
- After a completed purchase, the buyer can leave a one-to-five-star rating and a review.

### Account and safety

- Create an account with a name, student ID, email, and password. Passwords must be at least six characters and include an uppercase letter, a lowercase letter, a number, and a symbol. Spaces are not allowed.
- Update profile details such as campus, department, study year, phone, photo, and a short bio. A user's email is not shown publicly on product listings.
- Reset a password by email when SMTP is configured. A six-digit recovery code is also created during sign-up.
- Contact the admin privately, review submitted reports, and manage blocked accounts.
- Switch between light and dark appearance. Desktop pages use grouped navigation; on phones, Home, Search, Sell, Inbox, and More stay within easy reach.

### Admin tools

The configured admin can review account and listing activity, verify student accounts, suspend or restore accounts, remove or restore listings, feature listings, review reports, and reply to private support messages. The admin can also inspect order details and an audit log of moderation actions. Passwords and password-reset codes are not shown in the admin panel.

## Checkout notes

Cash meetup requests let the buyer and seller arrange a public, safe meeting themselves. The app does not hold cash or provide escrow. SSLCOMMERZ is connected to its **sandbox** for testing; it is not live payment processing. When the gateway is not configured, the practice checkout is only a preview and does not charge money.

## Built with

- Java 17 and Spring Boot
- Spring MVC, Spring Security, Thymeleaf, and server-rendered HTML
- Spring Data JPA and JDBC
- Flyway database migrations
- H2 for a basic local run; PostgreSQL for the hosted setup; a MySQL profile is also included
- Cloudinary for optional hosted images and videos
- Maven and Docker

## Run the web app locally

You need JDK 17 or newer. Maven downloads the dependencies the first time you start the app.

From the repository root:

**Windows PowerShell**

~~~powershell
.\mvnw.cmd -f .\web-app\marketplace-web\pom.xml spring-boot:run
~~~

**macOS or Linux**

~~~bash
./mvnw -f web-app/marketplace-web/pom.xml spring-boot:run
~~~

Then visit [http://localhost:8080](http://localhost:8080) and create an account. H2 is used by default, so a separate database server is not needed for a basic local run.

To build the web app JAR:

~~~bash
./mvnw -f web-app/marketplace-web/pom.xml -DskipTests package
~~~

On Windows, use mvnw.cmd for this command as well.

## Configuration

Use environment variables for credentials. Keep them out of source files and GitHub.

| Variable | Used for |
| --- | --- |
| SPRING_PROFILES_ACTIVE | Selects a profile, such as prod for PostgreSQL or mysql for MySQL. |
| DATABASE_URL | PostgreSQL JDBC URL in production, such as jdbc:postgresql://HOST:5432/DATABASE. |
| DATABASE_USERNAME / DATABASE_PASSWORD | Production database credentials. |
| MARKETPLACE_ADMIN_EMAIL | Email reserved for the admin account. Create/provision that account securely; the app assigns the admin role to a matching account. |
| SMTP_HOST, SMTP_PORT, SMTP_USERNAME, SMTP_PASSWORD, SMTP_FROM | Email delivery for password recovery. Gmail requires an App Password. |
| CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, CLOUDINARY_API_SECRET | Optional hosted storage for listing media, chat photos, and profile photos. |
| SSLCOMMERZ_STORE_ID, SSLCOMMERZ_STORE_PASSWORD | Optional SSLCOMMERZ sandbox credentials. |
| MARKETPLACE_PUBLIC_URL | Public app address used for payment return links. |

If Cloudinary is not configured, uploaded files are stored locally. That is fine for development, but a cloud host may clear local files during a redeploy. Without SMTP settings, recovery emails cannot be delivered. Without SSLCOMMERZ sandbox credentials, buyers can still use cash meetup or the practice preview.

## Deploy with Docker

The root Dockerfile builds and runs the Spring Boot web app. For Render or another Docker host:

1. Connect this repository and use the repository root as the build context.
2. Create a PostgreSQL database and set SPRING_PROFILES_ACTIVE to prod.
3. Add the JDBC-form DATABASE_URL, DATABASE_USERNAME, DATABASE_PASSWORD, and MARKETPLACE_ADMIN_EMAIL as private environment variables.
4. Add SMTP, Cloudinary, or SSLCOMMERZ sandbox variables if you have configured those services.
5. Deploy. Flyway applies the database migrations when the app starts.

If your host gives you a URL beginning with postgresql://, convert it to JDBC form for DATABASE_URL, for example jdbc:postgresql://HOST:5432/DATABASE.

## Repository layout

~~~text
Student-Marketplace/
├── src/                         # Original JavaFX desktop app
├── package-windows.ps1           # Creates a portable Windows desktop package
├── Dockerfile                    # Builds the web app
├── mvnw / mvnw.cmd               # Maven wrapper
└── web-app/marketplace-web/
    ├── src/main/java/            # Spring controllers, services, and data access
    ├── src/main/resources/
    │   ├── db/migration/          # Flyway migrations for supported databases
    │   ├── static/                # CSS and JavaScript
    │   └── templates/             # Thymeleaf pages
    └── pom.xml
~~~

The desktop app packaging steps are in [WINDOWS_APP.md](WINDOWS_APP.md). They are separate from the web app deployment steps above.

## A few things to keep in mind

- The SSLCOMMERZ integration uses sandbox endpoints. Switch to live credentials and endpoints only after completing the provider's live onboarding.
- Cash meetup payment happens directly between the students; the marketplace does not collect or protect the cash.
- Email recovery depends on a working SMTP setup.
- Cloud uploads depend on valid Cloudinary settings. Local uploads may not survive a cloud redeploy.
- A production deployment needs a persistent database and private credentials. Do not put passwords, recovery codes, database URLs with passwords, or API secrets in a public commit.

## Author

**Ratul Hasan** · [GitHub](https://github.com/ratul117)