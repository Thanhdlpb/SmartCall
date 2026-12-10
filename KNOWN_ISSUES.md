# Known Issues & Platform Limitations

1. **Physical Device / Live SIM Screening**: Headless build environments do not have an attached Android device or cellular radio. Live incoming call interception via `CallScreeningService` and Samsung One UI battery-restriction dialogs must be verified on a physical Galaxy device.
2. **Android CallScreeningService System Constraints**: Android Telecom does not expose full caller metadata for certain VoIP/third-party messenger calls or carrier-withheld private numbers beyond `PRESENTATION_RESTRICTED`/`UNKNOWN`.
3. **DI Container Choice**: `AppContainer` manual constructor injection is used instead of the Hilt Gradle plugin to ensure full compatibility with AGP 9.1.1 and Kotlin 2.4.21 while preserving Clean Architecture testability.
4. **Release Signing**: Release APK/AAB signing uses environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) configured in `app/build.gradle.kts`; unsigned/unconfigured environments will need release keystore credentials to sign release artifacts.
