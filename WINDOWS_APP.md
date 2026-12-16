# Windows desktop app

This project is a JavaFX desktop application. To create a portable Windows package, use PowerShell from the project root:

```powershell
Set-ExecutionPolicy -Scope Process Bypass
.\package-windows.ps1
```

The script uses an installed JDK 17 or newer, builds the app with the Maven wrapper, bundles a Java runtime, and creates:

- `dist\StudentMarketplace\StudentMarketplace.exe` — runnable app image
- `dist\StudentMarketplace-Windows-x64.zip` — portable package to share

Extract the ZIP and run `StudentMarketplace\StudentMarketplace.exe`. No separate Java installation is required on the receiving PC. This is a portable app package, not an MSI/EXE installer.

The packaged app stores its database and uploaded product photos in `%LOCALAPPDATA%\StudentMarketplace`. It does not include the development `marketplace.db`; each PC starts with its own database.
