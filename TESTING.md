# Testing

## Automated JVM & Robolectric Test Suites
Run with:
```bash
./gradlew :app:testDebugUnitTest
```

Implemented test suites in `app/src/test/java/com/example/`:
1. `PhoneNumberNormalizerTest`: Vietnamese mobile/landline/shortcode (`09x`, `03x`, `024`, `1800`, `1900`, `113`), `+84`/`84`/`0084`, international E.164, hidden numbers, and prefix matching.
2. `SmartSpamDetectionEngineTest`: Emergency bypass, whitelist priority over blocklist, active vs expired temporary blocklists, `WARNING_ONLY` vs `AUTOMATIC` modes, repeated caller frequency, range rules, and fail-open behavior.
3. `SscmDatabaseAndBackupTest`: In-memory Room integrity check (`PRAGMA quick_check`), offline call screening persistence, false-positive correction, duplicate report throttling, JSON backup export/import validation, malformed JSON rejection, and full data deletion.
4. `ExampleRobolectricTest`: App resource verification, `CallScreeningService` manifest registration verification, and `MainActivity` Jetpack Compose UI smoke test.

## Device & Hardware Testing Scope
Physical Samsung Galaxy (Android 14 / 15 / 16, One UI 6 / 7 / 8) cellular incoming call tests require physical hardware with an active SIM and cannot be executed in this headless container environment.
