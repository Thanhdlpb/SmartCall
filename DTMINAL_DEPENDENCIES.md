# Kiểm toán Phụ thuộc & Thư viện — Cuộc gọi thông minh (SSCM)

Tài liệu này liệt kê đầy đủ các plugin Gradle, SDK và thư viện được khai báo trong `gradle/libs.versions.toml` và `app/build.gradle.kts`, kèm vai trò, kho lưu trữ nguồn và đánh giá khả năng hoạt động trên **Linux ARM64 (`aarch64`) / DTminal**.

---

## 1. Hệ thống Build & Toolchain

| Thành phần | Phiên bản | Kho lưu trữ | Tương thích ARM64 |
| :--- | :--- | :--- | :--- |
| **Gradle Wrapper** | `9.3.1` | `services.gradle.org` | Thuần JVM — chạy native trên JDK 21 `aarch64` |
| **Android Gradle Plugin (AGP)** | `9.1.1` | `google()` | Phần lớn chạy trên JVM; riêng binary `aapt2` cần `-Pandroid.aapt2FromMavenOverride` trỏ sang `aapt2` ARM64 (hoặc QEMU/Box64) |
| **Kotlin & Compose Compiler Plugin** | `2.4.21` | `mavenCentral()` / `gradlePluginPortal()` | Thuần JVM (`in-process` đã bật sẵn trong `gradle.properties`) |
| **Kotlin Serialization Plugin** | `2.4.21` | `mavenCentral()` | Thuần JVM |
| **KSP (Kotlin Symbol Processing)** | `2.3.14` | `google()` / `mavenCentral()` | Thuần JVM — dùng cho `room-compiler` và `moshi-kotlin-codegen` |
| **Google Services Gradle Plugin** | `4.5.0` | `google()` | Thuần JVM — đọc `app/google-services.json` |
| **Secrets Gradle Plugin** | `2.0.1` | `google()` | Thuần JVM — đọc `.env` / `.env.example` (lưu ý chỉ `.env.example` có placeholder, Gemini chạy qua Firebase AI Logic) |
| **Foojay Toolchain Resolver** | `1.0.0` | `gradlePluginPortal()` | Thuần JVM (chỉ dùng nếu thiếu toolchain, nên cài sẵn JDK 21 `aarch64` cục bộ) |

---

## 2. Thư viện đang sử dụng trong bản build (`implementation`, `ksp`, `testImplementation`)

### A. Giao diện & Nền tảng AndroidX / Jetpack Compose
| Thư viện (`libs.*`) | Phiên bản | Mục đích trong SSCM | Tương thích ARM64 |
| :--- | :--- | :--- | :--- |
| `androidx-compose-bom` | `2024.09.00` | Đồng bộ phiên bản Compose UI, Material 3, Icons | Thuần JVM/Android |
| `androidx-compose-material3`, `ui`, `ui-graphics`, `ui-tooling-preview` | Theo BOM | Giao diện One UI-style Material 3 | Thuần JVM/Android |
| `androidx-compose-material-icons-core`, `icons-extended` | Theo BOM | Bộ biểu tượng trạng thái chặn/an toàn/cài đặt | Thuần JVM/Android |
| `androidx-activity-compose` | `1.10.1` | `MainActivity`, Edge-to-Edge, `ActivityResultContracts` | Thuần JVM/Android |
| `androidx-core-ktx` | `1.18.0` | `AppCompatDelegate` / Locale API, thông báo, quyền | Thuần JVM/Android |
| `androidx-lifecycle-runtime-ktx`, `runtime-compose`, `viewmodel-compose` | `2.8.7` | `collectAsStateWithLifecycle`, ViewModel | Thuần JVM/Android |
| `androidx-navigation-compose` | `2.8.9` | Điều hướng đa màn hình an toàn kiểu dữ liệu | Thuần JVM/Android |
| `androidx-datastore-preferences` | `1.1.7` | Lưu cài đặt ngôn ngữ (`vi`/`en`) & tùy chọn người dùng | Thuần JVM/Android |

### B. Lưu trữ cục bộ, Xử lý nền & Mạng
| Thư viện (`libs.*`) | Phiên bản | Mục đích trong SSCM | Tương thích ARM64 |
| :--- | :--- | :--- | :--- |
| `androidx-room-runtime`, `room-ktx`, `room-compiler` (KSP) | `2.7.0` | CSDL SQLite `SscmDatabase` với 11 bảng, DAO, xuất schema | Build KSP trên JVM; runtime dùng SQLite sẵn của Android |
| `androidx-work-runtime-ktx` | `2.10.0` | `SpamSyncWorker` đồng bộ định kỳ và khởi chạy sau boot | Thuần JVM/Android |
| `kotlinx-serialization-json` | `1.8.0` | Sao lưu/khôi phục JSON, route điều hướng | Thuần JVM/Android |
| `kotlinx-coroutines-core`, `kotlinx-coroutines-android` | `1.10.2` | Bất đồng bộ Coroutines & Flow | Thuần JVM/Android |
| `retrofit`, `converter-moshi` | `2.12.0` | Tầng mạng tra cứu danh tiếng trực tuyến (tùy chọn) | Thuần JVM/Android |
| `okhttp`, `logging-interceptor` | `4.10.0` | HTTP client & logging debug có kiểm soát | Thuần JVM/Android |
| `moshi-kotlin`, `moshi-kotlin-codegen` (KSP) | `1.15.2` | Parse JSON an toàn kiểu | Build KSP trên JVM |

### C. Firebase AI Logic & Bảo mật
| Thư viện (`libs.*`) | Phiên bản | Mục đích trong SSCM | Yêu cầu Internet |
| :--- | :--- | :--- | :--- |
| `firebase-bom` | `35.1.0` | Đồng bộ thư viện Firebase | Cần ở lần đầu tải Gradle |
| `firebase-ai` | Theo BOM | Trợ lý AI bảo mật Gemini & chế độ suy luận nâng cao | Runtime cần Internet & `app/google-services.json` |
| `firebase-appcheck-recaptcha` | Theo BOM | App Check bảo vệ yêu cầu Firebase AI ở bản phát hành | Runtime |
| `firebase-appcheck-debug` | Theo BOM | App Check debug token khi phát triển | Build debug |

### D. Thư viện Kiểm thử (Unit Test & Robolectric)
| Thư viện (`libs.*`) | Phiên bản | Phạm vi | Ghi chú trên DTminal |
| :--- | :--- | :--- | :--- |
| `junit` | `4.13.2` | Unit test chuẩn | Thuần JVM |
| `androidx-test-core`, `androidx-test-ext-junit`, `androidx-runner`, `androidx-espresso-core` | `1.6.1` / `1.3.0` / `1.6.2` / `3.7.0` | Kiểm thử AndroidX | Chạy trên JVM với Robolectric |
| `kotlinx-coroutines-test` | `1.10.2` | Kiểm thử Flow / `Dispatchers` | Thuần JVM |
| `androidx-room-testing` | `2.7.0` | Kiểm thử `SscmDatabase` & sao lưu | Thuần JVM (thư viện `sqlite-jdbc` đi kèm hỗ trợ `linux-aarch64`) |
| `robolectric` | `4.16.1` | Chạy test Android Framework không cần Emulator | Cần `android-all-instrumented` (tự tải vào `~/.m2` hoặc Gradle cache) |
| `androidx-compose-ui-test-junit4`, `ui-test-manifest`, `ui-tooling` | Theo Compose BOM | Kiểm thử & preview Compose | Thuần JVM |

---

## 3. Thư viện đang được chú thích tắt (Commented-out) trong `app/build.gradle.kts`

Để giữ kích thước APK gọn nhẹ (~25 MB) và giảm thời gian biên dịch trên điện thoại, các thư viện chưa dùng trong `app/build.gradle.kts` đã được giữ nguyên dạng chú thích (`// ...`):
- `accompanist-permissions` (`0.37.3`)
- `androidx-camera-*` (`1.5.0`)
- `coil-compose` (`2.7.0`)
- `firebase-firestore`, `firebase-auth` (theo Firebase BOM `35.1.0`)
- `androidx-credentials`, `androidx-credentials-play-services`, `googleid` (`1.5.0` / `1.1.1`)
- `play-services-location` (`21.3.0`)

Không mở lại các dòng này nếu bạn chưa thực sự phát triển tính năng liên quan.

---

## 4. Kho lưu trữ Maven & Yêu cầu mạng

Được khóa chặt trong `settings.gradle.kts` (`RepositoriesMode.FAIL_ON_PROJECT_REPOS`):
- `https://dl.google.com/dl/android/maven2/` (`google()`)
- `https://repo.maven.apache.org/maven2/` (`mavenCentral()`)
- `https://plugins.gradle.org/m2/` (`gradlePluginPortal()` cho plugin Gradle)

**Yêu cầu mạng:**
- **Lần build đầu tiên / khi đổi phiên bản thư viện:** Bắt buộc có Internet để Gradle tải toàn bộ JAR/AAR và POM về `$GRADLE_USER_HOME` (`~/.gradle/caches`).
- **Những lần build tiếp theo:** Có thể chạy hoàn toàn không cần mạng với tham số `--offline` (xem [`DTMINAL_BUILD.md`](DTMINAL_BUILD.md)).

---

## 5. Khả năng tái lập (Reproducible Build) & Phụ thuộc Native

- **Không có mã C/C++ hay `.so` tự biên dịch:** Khi chạy `./scripts/verify-artifacts.sh`, APK đầu ra không chứa thư mục `lib/armeabi-v7a` hay `lib/arm64-v8a` riêng biệt mà chạy hoàn toàn trên ART 64-bit của Samsung Galaxy A73.
- **Không dùng biến thể phụ thuộc theo máy trạm:** Mọi đường dẫn trong scripts đều dùng biến tương đối từ `$PROJECT_ROOT`. Đoạn kiểm tra `/home/appuser/.m2/...` trong `app/build.gradle.kts` chỉ kích hoạt nếu thư mục đó tồn tại (`if (offlineDir.exists())`), hoàn toàn vô hại trên DTminal.
