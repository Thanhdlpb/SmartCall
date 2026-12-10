# Cuộc gọi thông minh — Hướng dẫn bàn giao & Build độc lập trên DTminal (ARM64)

Tài liệu này là điểm khởi đầu để bạn phát triển, kiểm thử và biên dịch hoàn chỉnh ứng dụng **Cuộc gọi thông minh — Samsung Smart Call Manager (SSCM)** trực tiếp trên điện thoại **Samsung Galaxy A73 (Android 14+, ARM64 / `aarch64`)** bên trong **DTminal**, **không cần** Android Studio, máy tính Windows/macOS, ADB từ máy tính, quyền root hay Termux.

---

## 1. Thông tin nhanh về dự án

| Thuộc tính | Giá trị |
| :--- | :--- |
| **Tên ứng dụng** | Cuộc gọi thông minh (`Smart Call`) |
| **Application ID** | `com.aistudio.smartcall.qxkpzm` |
| **Namespace** | `com.example` |
| **Phiên bản** | `versionCode = 1`, `versionName = "1.0"` |
| **SDK Android** | `minSdk = 26` (Android 8.0), `targetSdk = 36`, `compileSdk = 36.1` |
| **Ngôn ngữ & UI** | Kotlin (`2.4.21`), Jetpack Compose (Material 3) |
| **Ngôn ngữ mặc định** | Tiếng Việt (`vi-VN` trong `res/values/strings.xml`), có tiếng Anh (`res/values-en/strings.xml`) |
| **Cơ sở dữ liệu** | Room `2.7.0` + KSP `2.3.14` (11 bảng/Entity, có xuất schema `app/schemas/`) |
| **AI & Bảo mật** | Firebase AI Logic (`firebase-bom 35.1.0`), App Check (reCAPTCHA Enterprise & Debug), Google Play Integrity / Safety guidelines |
| **Build System** | Gradle Wrapper `9.3.1` + Android Gradle Plugin (AGP) `9.1.1` |
| **Kiến trúc APK đầu ra** | Toàn bộ mã nguồn thuần Kotlin/JVM (không sử dụng NDK/C++ `.so`), tương thích đầy đủ với thiết bị 64-bit ARM (`arm64-v8a`) như Samsung Galaxy A73 |

---

## 2. Khởi động nhanh trong DTminal

Sau khi giải nén gói mã nguồn `SmartCall-DTminal-Source.zip` và di chuyển vào thư mục gốc dự án trong Bash của DTminal:

```bash
# 1. Cấp quyền thực thi cho Gradle Wrapper và bộ script tự động hóa
chmod +x gradlew scripts/*.sh
./scripts/setup-dtminal.sh

# 2. Kiểm tra đầy đủ Java, Android SDK, licenses, aapt2 ARM64 và cấu hình
./scripts/check-environment.sh

# 3. Chạy toàn bộ 18 kiểm thử đơn vị và Robolectric
./scripts/run-tests.sh

# 4. Biên dịch bản Debug APK
./scripts/build-debug.sh

# 5. Xác minh tệp APK đầu ra (chữ ký, manifest, kiến trúc, tính toàn vẹn ZIP)
./scripts/verify-artifacts.sh
```

Nếu bạn đã cấu hình keystore phát hành cá nhân và các biến môi trường `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`:

```bash
./scripts/build-release.sh   # Tạo app/build/outputs/apk/release/app-release.apk
./scripts/build-bundle.sh    # Tạo app/build/outputs/bundle/release/app-release.aab
```

---

## 3. Bộ tài liệu hướng dẫn DTminal

| Tài liệu | Nội dung chính |
| :--- | :--- |
| [`DTMINAL_INSTALL.md`](DTMINAL_INSTALL.md) | Cách cài đặt OpenJDK 21 ARM64, Android SDK `cmdline-tools`, `platform;android-36.1`, `build-tools;36.0.0` và xử lý nhị phân `aapt2` cho `aarch64` trong DTminal |
| [`DTMINAL_BUILD.md`](DTMINAL_BUILD.md) | Quy trình build chi tiết từng bước, tối ưu bộ nhớ RAM điện thoại (`-Xmx`), chế độ build ngoại tuyến (`--offline`), cache Robolectric |
| [`DTMINAL_DEPENDENCIES.md`](DTMINAL_DEPENDENCIES.md) | Danh mục kiểm toán toàn bộ plugin, thư viện, kho lưu trữ (`google()`, `mavenCentral()`, `gradlePluginPortal()`) và trạng thái tương thích ARM64 |
| [`DTMINAL_TROUBLESHOOTING.md`](DTMINAL_TROUBLESHOOTING.md) | Hướng dẫn xử lý 10 nhóm lỗi thường gặp khi build Android trên ARM64 Linux userland |
| [`DTMINAL_RELEASE.md`](DTMINAL_RELEASE.md) | Hướng dẫn tạo/nạp keystore ký phát hành, giữ nguyên danh tính ứng dụng, build Release APK/AAB và quản lý cấu hình Firebase |
| [`PROJECT_STRUCTURE.md`](PROJECT_STRUCTURE.md) | Sơ đồ thư mục đầy đủ, vai trò từng package, tài nguyên, schema Room và tệp kiểm thử |
| [`ENVIRONMENT_VARIABLES.md`](ENVIRONMENT_VARIABLES.md) | Toàn bộ biến môi trường cần thiết (`JAVA_HOME`, `ANDROID_SDK_ROOT`, `AAPT2_ARM64_PATH`, `KEYSTORE_PATH`, ...) |

---

## 4. Lưu ý quan trọng về khả năng chạy trên ARM64

- **JDK 21 ARM64, Gradle 9.3.1, trình biên dịch Kotlin/KSP, `d8`/`r8` và `apksigner`** đều chạy bằng JVM nên hoạt động **nguyên bản (native)** trên chip `aarch64` của Galaxy A73.
- **Nhị phân `aapt2` của Google Maven mặc định là `linux-x86_64`**. Các script trong thư mục `scripts/` đã tích hợp sẵn cơ chế tự động phát hiện kiến trúc `aarch64`/`arm64` và truyền `-Pandroid.aapt2FromMavenOverride=...` khi có `AAPT2_ARM64_PATH` hoặc `aapt2` trong `PATH` (xem chi tiết tại [`DTMINAL_INSTALL.md`](DTMINAL_INSTALL.md)).
- Quá trình kiểm thử và đóng gói bàn giao được thực hiện trên môi trường container Linux `x86_64`; bước **build trực tiếp trên thiết bị DTminal ARM64** cần bạn chạy lại `./scripts/check-environment.sh` và `./scripts/build-debug.sh` ngay trên Galaxy A73 sau khi cài SDK hoàn chỉnh.
