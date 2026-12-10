# Changelog

## Version 1.0.0
- Implemented `SscmDatabase` (Room v1, 11 entities) with `PRAGMA quick_check` integrity verification and migration scaffold.
- Implemented `PhoneNumberNormalizer` for Vietnamese and international E.164 normalization.
- Implemented `SmartSpamDetectionEngine` supporting whitelist priority, exact/prefix/temporary blocklists, custom prefix/range/repeated-caller/international/hidden rules, and fail-open behavior.
- Implemented official `SscmCallScreeningService` (`CallScreeningService`) with 3.5-second timeout guard, `RoleManager.ROLE_CALL_SCREENING` onboarding, and `NotificationHelper`.
- Implemented extensible network provider interfaces (`ConfigurableRemoteProvider` with Retrofit/OkHttp, TLS, retry, and rate limiting) and `SpamSyncWorker` / `BootCompletedReceiver`.
- Built One UI-inspired Jetpack Compose Material 3 UI covering Home, Recent Calls, Spam Protection, Blocklist, Whitelist, Number Lookup, Statistics, Settings (EN/VI + Dark/Light + SAF backup/restore), and Gemini AI Call Security Analyst with High Thinking mode.
- Added automated unit and Robolectric tests (`PhoneNumberNormalizerTest`, `SmartSpamDetectionEngineTest`, `SscmDatabaseAndBackupTest`, `ExampleRobolectricTest`).
