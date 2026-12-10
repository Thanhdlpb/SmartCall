# Architecture

SSCM follows Clean Architecture + MVVM organized into clear package boundaries under `com.example`:

- `core/common/`: `PhoneNumberNormalizer`, `SscmStrings` (English/Vietnamese `CompositionLocal`).
- `core/domain/`: Pure Kotlin `DomainModels` (`CallerCategory`, `IdentitySourceType`, `BlockingMode`, `ScreeningDecision`, `ReasonCode`) and `SmartSpamDetectionEngine`.
- `core/database/`: Room SQLite database (`SscmDatabase` v1) with 11 entities, DAOs returning reactive `Flow<T>`, `SscmTypeConverters`, `SscmDatabaseSeeder`, and `verifyDatabaseIntegrity()`.
- `core/network/`: Extensible provider interfaces (`SpamReputationProvider`, `CallerIdentityProvider`, `CommunityReportProvider`, `SpamDatabaseSyncProvider`) and `ConfigurableRemoteProvider` (Retrofit + OkHttp + Moshi, TLS 1.2+, token-bucket rate limiter, exponential backoff retry, offline fallback).
- `core/data/repository/`: `SscmRepository` coordinating local Room persistence, detection engine evaluation, community reporting, false-positive correction, and optional sync.
- `core/telephony/`: `SscmCallScreeningService`, `NotificationHelper`, `SamsungDeviceCompatibilityHelper`.
- `core/synchronization/` & `core/boot/`: `SpamSyncWorker` (WorkManager) and `BootCompletedReceiver`.
- `core/security/`: `AppCheckInitializer` (`configureAppCheck`) and `BackupManager` (Kotlinx Serialization JSON export/import & complete data deletion).
- `core/ai/`: `SecurityAssistantRepository` (Firebase AI Logic `Firebase.ai` streaming multi-turn chat).
- `di/`: `AppContainer` constructor dependency injection container.
- `feature/`: Compose Material 3 screens (`home`, `callhistory`, `spamprotection`, `lists`, `lookup`, `settings`, `ai`, `navigation`, `viewmodel`).
