# Build & Release Guide

## Debug Build & Verification
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Release APK & App Bundle (AAB)
Release builds require `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables (configured in `app/build.gradle.kts` `signingConfigs.release`):
```bash
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

## Galaxy Store & Play Policy Readiness Checklist
- Package ID: `com.aistudio.smartcall.qxkpzm` (`minSdk = 26`, `targetSdk = 36`, 64-bit compatible pure Kotlin/Compose).
- Custom adaptive launcher icon (`res/mipmap-anydpi-v26/` + density PNG fallbacks).
- No restricted `READ_CALL_LOG`, `RECORD_AUDIO`, or `READ_EXTERNAL_STORAGE` permissions.
- `PRIVACY_POLICY.md` and `PERMISSIONS.md` included.
