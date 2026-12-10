# Technical Specification

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material 3 (`enableEdgeToEdge`, responsive `NavigationBar` < 600dp / `NavigationRail` >= 600dp)
- **Min SDK / Target SDK / Compile SDK**: 26 / 36 / 36
- **Persistence**: Room 2.7.0 (`exportSchema = true`, `MIGRATION_1_2` scaffold, `PRAGMA quick_check`)
- **Concurrency**: Kotlin Coroutines & Flow (`StateFlow`, `collectAsStateWithLifecycle`)
- **Background Tasks**: WorkManager (`SpamSyncWorker`, 12-hour periodic maintenance) + `BootCompletedReceiver`
- **Networking**: Retrofit 2.12 + OkHttp 4.10 + Moshi 1.15 (TLS 1.2+ only via `network_security_config.xml`)
- **Serialization**: `kotlinx-serialization-json` for type-safe Navigation Compose routes and JSON backup/restore
- **Generative AI**: Firebase AI Logic (`gemini-4-hydrogen` with `ThinkingLevel.LOW` / `ThinkingLevel.HIGH`, `gemini-3.5-flash-lite` failover) protected by Firebase App Check
