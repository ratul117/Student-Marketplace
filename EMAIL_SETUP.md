# Password reset email setup

The app keeps its offline one-time recovery code. Email reset is an additional option and only sends mail after SMTP is configured.

## Gmail SMTP example

1. Use a dedicated sender mailbox if possible. For Gmail, enable 2-Step Verification and create an App Password. Use the App Password below, never your normal Google password.
2. Set these environment variables in the same terminal or IntelliJ run configuration that launches the app:

```powershell
$env:STUDENT_MARKET_SMTP_HOST = "smtp.gmail.com"
$env:STUDENT_MARKET_SMTP_PORT = "587"
$env:STUDENT_MARKET_SMTP_USERNAME = "your-sender@gmail.com"
$env:STUDENT_MARKET_SMTP_PASSWORD = "your-16-character-app-password"
$env:STUDENT_MARKET_SMTP_FROM = "your-sender@gmail.com"
$env:STUDENT_MARKET_SMTP_STARTTLS = "true"
$env:STUDENT_MARKET_SMTP_SSL = "false"
```

3. Start the app from that same environment. The **Forgot password?** screen will then offer **Email me a code**.

The app sends a 6-digit code that expires after 15 minutes. It allows at most one send per minute and five sends per day per account. Five incorrect code attempts lock email recovery for 15 minutes. Email codes are stored only as a password hash. The SMTP password is read from an environment variable and is never written to the database or source files.

Without these SMTP settings, the offline saved recovery-code flow remains available.
