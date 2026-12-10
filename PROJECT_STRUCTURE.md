# Cấu trúc Dự án — Cuộc gọi thông minh (SSCM)

Tài liệu này trình bày toàn bộ cấu trúc thư mục của gói mã nguồn bàn giao **Cuộc gọi thông minh — Samsung Smart Call Manager** để bạn dễ dàng tra cứu, bảo trì và mở rộng trực tiếp trên DTminal.

---

## 1. Cấu trúc tổng thể ở thư mục gốc

```text
SmartCall/
├── app/                              # Module ứng dụng Android chính (:app)
├── gradle/
│   ├── libs.versions.toml            # Version Catalog tập trung toàn bộ thư viện & plugin
│   └── wrapper/
│       ├── gradle-wrapper.jar        # Bộ nạp Gradle Wrapper
│       └── gradle-wrapper.properties # Ghim phiên bản Gradle 9.3.1
├── scripts/                          # Bộ script Bash tối ưu cho DTminal (ARM64)
│   ├── setup-dtminal.sh              # Cấp quyền thực thi & kiểm tra sơ bộ dự án
│   ├── check-environment.sh          # Kiểm tra JDK, SDK, licenses, aapt2 ARM64, keystore
│   ├── run-tests.sh                  # Chạy toàn bộ 18 unit & Robolectric tests
│   ├── build-debug.sh                # Build Debug APK + xuất log
│   ├── build-release.sh              # Build Release APK (kiểm tra env & keystore)
│   ├── build-bundle.sh               # Build Release AAB (.aab)
│   ├── clean.sh                      # Dọn dẹp thư mục build & build-logs
│   └── verify-artifacts.sh           # Kiểm tra badging, ZIP, chữ ký APK/AAB & ABI
├── build.gradle.kts                  # Cấu hình Gradle cấp gốc dự án
├── settings.gradle.kts               # Tên dự án ("Smart Call"), kho Maven & include(":app")
├── gradle.properties                 # Cài đặt JVM, caching, configuration-cache, in-process Kotlin
├── gradlew                           # Gradle Wrapper script (Linux/macOS/DTminal)
├── gradlew.bat                       # Gradle Wrapper script (Windows)
├── debug.keystore.base64             # Khóa debug mã hóa dự phòng (không chỉnh sửa)
├── metadata.json                     # Siêu dữ liệu nhận diện ứng dụng
├── .env.example                      # Mẫu khai báo biến Secrets Plugin
├── .gitignore                        # Quy tắc loại trừ build tạm & secrets
├── EXPORT_MANIFEST.txt               # Nhật ký kiểm kê toàn bộ gói mã nguồn bàn giao
├── SHA256SUMS.txt                    # Mã kiểm toàn vẹn SHA-256 cho gói bàn giao
├── README_DTminal.md                 # Cẩm nang khởi đầu nhanh cho DTminal
├── DTMINAL_INSTALL.md                # Cài đặt JDK 21 ARM64, Android SDK & aapt2 aarch64
├── DTMINAL_BUILD.md                  # Hướng dẫn build, test, tối ưu RAM & offline cache
├── DTMINAL_DEPENDENCIES.md           # Kiểm toán chi tiết toàn bộ plugin & thư viện
├── DTMINAL_TROUBLESHOOTING.md        # Xử lý 10 nhóm lỗi phổ biến trên ARM64
├── DTMINAL_RELEASE.md                # Ký số phát hành, version, Firebase & Play Store
├── PROJECT_STRUCTURE.md              # Tài liệu này
├── ENVIRONMENT_VARIABLES.md          # Tham chiếu biến môi trường build & release
└── (Tài liệu dự án gốc: README.md, README_VI.md, ARCHITECTURE.md, DATABASE_SCHEMA.md,
     SECURITY.md, PRIVACY_POLICY.md, CHINH_SACH_QUYEN_RIENG_TU_VI.md, PERMISSIONS.md,
     TECHNICAL_SPECIFICATION.md, TAI_LIEU_KY_THUAT_VI.md, API_SPECIFICATION.md,
     BUILD_AND_RELEASE.md, TESTING.md, KNOWN_ISSUES.md, CHANGELOG.md,
     HUONG_DAN_CAI_DAT.md, HUONG_DAN_SU_DUNG.md)
```

---

## 2. Cấu trúc chi tiết bên trong module `app/`

Dự án tổ chức theo kiến trúc **Clean Architecture + MVVM** phân tầng rõ theo package bên dưới `app/src/main/java/com/example/`:

### A. Tầng Core (`core/`)
| Package | Các tệp Kotlin | Vai trò |
| :--- | :--- | :--- |
| `core/ai/` | `SecurityAssistantRepository.kt` | Giao tiếp Firebase AI Logic (`Firebase.ai`), Trợ lý bảo mật Gemini & chế độ suy luận nâng cao |
| `core/boot/` | `BootCompletedReceiver.kt` | Tự động lên lịch lại tiến trình bảo vệ & đồng bộ sau khi khởi động lại thiết bị |
| `core/common/` | `LocaleHelper.kt`, `LocalizedLabels.kt`, `PhoneNumberNormalizer.kt` | Quản lý ngôn ngữ mặc định Tiếng Việt (`vi-VN`) / English, chuẩn hóa số điện thoại Việt Nam & quốc tế (E.164) |
| `core/data/repository/` | `SscmRepository.kt` | Trung tâm điều phối dữ liệu giữa Room DAO, bộ lọc cuộc gọi và tầng UI |
| `core/database/` | `SscmDatabase.kt`, `SscmDatabaseSeeder.kt` | CSDL Room `sscm_call_manager.db`, 11 Entity, TypeConverters, `verifyDatabaseIntegrity()`, dữ liệu mẫu ban đầu tiếng Việt |
| `core/database/dao/` | `SscmDaos.kt` | Toàn bộ 11 DAO truy vấn bất đồng bộ qua Kotlin Flow & Coroutines |
| `core/database/entity/` | `SscmEntities.kt` | 11 Entity Room (PhoneNumber, SpamReport, NumberReputation, Blocklist, Whitelist, CallScreeningEvent, UserRule, Category, CommunityReport, DatabaseSync, AppSettings) |
| `core/domain/engine/` | `SmartSpamDetectionEngine.kt` | Bộ phân tích điểm tin cậy, phát hiện spam/lừa đảo/telemarketing/robocall & quy tắc người dùng |
| `core/domain/model/` | `DomainModels.kt` | Mô hình miền & enum (`BlockingMode`, `CallerCategory`, `ScreeningAction`, `UserRuleType`, ...) |
| `core/network/` | `NetworkProviders.kt` | Retrofit + Moshi + OkHttp cho tra cứu trực tuyến an toàn |
| `core/security/` | `AppCheckInitializer.kt`, `BackupManager.kt` | Khởi tạo Firebase App Check (Debug/reCAPTCHA), xuất/nhập sao lưu cấu hình JSON an toàn |
| `core/synchronization/` | `SpamSyncWorker.kt` | `CoroutineWorker` (WorkManager) đồng bộ dữ liệu spam định kỳ |
| `core/telephony/` | `SscmCallScreeningService.kt`, `NotificationHelper.kt`, `SamsungDeviceCompatibilityHelper.kt` | Dịch vụ sàng lọc cuộc gọi chuẩn Android `CallScreeningService`, thông báo chặn cuộc gọi & tương thích Samsung One UI |

### B. Dependency Injection & Khởi tạo (`di/`, gốc `com/example/`)
| Tệp | Vai trò |
| :--- | :--- |
| `di/AppContainer.kt` | Khởi tạo & cung cấp thủ công các dependency cốt lõi (Constructor Injection gọn nhẹ) |
| `SscmApplication.kt` | Lớp `Application`: thiết lập ngôn ngữ mặc định tiếng Việt ngay khi khởi chạy, App Check & WorkManager |
| `MainActivity.kt` | `ComponentActivity` Edge-to-Edge, quản lý quyền runtime & điều phối giao diện chính |

### C. Tầng Giao diện & Trạng thái (`feature/`, `ui/theme/`)
| Package | Các tệp Kotlin | Vai trò |
| :--- | :--- | :--- |
| `feature/viewmodel/` | `SscmViewModel.kt`, `AiChatViewModel.kt` | Quản lý trạng thái màn hình bằng `StateFlow` |
| `feature/navigation/` | `SscmAppShell.kt` | Thanh điều hướng thích ứng (Bottom Bar / Navigation Rail) & điều hướng màn hình |
| `feature/home/` | `HomeScreen.kt` | Bảng điều khiển tổng quan bảo vệ, trạng thái `CallScreeningService`, cảnh báo nhanh |
| `feature/callhistory/` | `RecentCallsScreen.kt` | Nhật ký sàng lọc & lịch sử cuộc gọi đã phân loại |
| `feature/spamprotection/` | `SpamProtectionScreen.kt` | Thiết lập chế độ chặn & ngưỡng phát hiện spam |
| `feature/lists/` | `ListsScreens.kt` | Quản lý Danh sách chặn (Blacklist), Danh sách tin cậy (Whitelist) & Quy tắc đầu số |
| `feature/lookup/` | `LookupAndStatsScreens.kt` | Tra cứu danh tiếng số điện thoại & Thống kê bảo vệ |
| `feature/ai/` | `AiAssistantScreen.kt` | Trợ lý AI Gemini phân tích số lạ, lừa đảo & chế độ suy luận sâu |
| `feature/settings/` | `SettingsScreen.kt` | Cài đặt ngôn ngữ (`Tiếng Việt` / `English`), sao lưu/khôi phục, hướng dẫn cấp quyền One UI, giới thiệu & quyền riêng tư |
| `feature/components/` | `SharedComponents.kt` | Các thành phần Compose Material 3 dùng chung |
| `ui/theme/` | `Color.kt`, `Theme.kt`, `Type.kt` | Bảng màu Material 3, kiểu chữ `Plus Jakarta Sans` & `JetBrains Mono` |

---

## 3. Tài nguyên, Schema & Kiểm thử

- **`app/src/main/AndroidManifest.xml`**: Khai báo quyền tối thiểu (`INTERNET`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`, `POST_NOTIFICATIONS`, `READ_CONTACTS`), `localeConfig`, `SscmCallScreeningService` và `BootCompletedReceiver`.
- **`app/src/main/res/`** (27 tệp):
  - `values/strings.xml` (Tiếng Việt mặc định), `values-en/strings.xml` (Tiếng Anh), `values/colors.xml`, `values/themes.xml`, `values/firebase_applet_config.xml`.
  - `xml/locales_config.xml`, `xml/network_security_config.xml`, `xml/backup_rules.xml`, `xml/data_extraction_rules.xml`.
  - `font/plus_jakarta_sans.ttf`, `font/jetbrains_mono.ttf`.
  - `drawable/` & `mipmap-*/`: Bộ biểu tượng adaptive launcher icon tùy chỉnh (`ic_call_shield_fg.png`) đầy đủ từ `mdpi` đến `xxxhdpi` và banner giao diện.
- **`app/schemas/`**: Chứa tệp `com.example.core.database.SscmDatabase/1.json` phục vụ kiểm chứng migration Room.
- **`app/src/test/java/com/example/`** (6 tệp, tổng **18 test case**):
  1. `ExampleUnitTest.kt` (1 test)
  2. `ExampleRobolectricTest.kt` (2 tests)
  3. `LocalizationTest.kt` (4 tests)
  4. `PhoneNumberNormalizerTest.kt` (4 tests)
  5. `SmartSpamDetectionEngineTest.kt` (5 tests)
  6. `SscmDatabaseAndBackupTest.kt` (2 tests)
- **`app/src/androidTest/java/com/example/ExampleInstrumentedTest.kt`**: Khung test thiết bị mẫu.
- **`app/google-services.json`** & **`app/proguard-rules.pro`**: Cấu hình Firebase & quy tắc thu gọn R8/ProGuard.
