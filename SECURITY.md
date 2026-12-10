# Security Architecture

- **Zero Hardcoded Secrets**: No API keys or credentials are hardcoded in Kotlin or Gradle files. Firebase AI Logic uses Firebase App Check (`DebugAppCheckProviderFactory` in debug, `RecaptchaAppCheckProviderFactory` in release).
- **Transport Security**: `android:networkSecurityConfig="@xml/network_security_config"` disables cleartext HTTP traffic; OkHttp enforces `ConnectionSpec.MODERN_TLS`.
- **Backup Hardening**: `android:allowBackup="false"` prevents unintended cloud backup leakage of screening logs; user-initiated JSON export/import uses Android SAF with strict 2MB payload caps, item limits, and phone/enum validation (`BackupManager`).
- **Call Screening Fail-Open Guarantee**: `SscmCallScreeningService` bounds execution with `withTimeoutOrNull(3500L)` and catches exceptions so calls are never silently dropped if an error occurs.
- **Database Integrity**: `SscmDatabase.verifyDatabaseIntegrity()` executes `PRAGMA quick_check`.
