# Tham chiếu Biến Môi Trường — Cuộc gọi thông minh (DTminal)

Tài liệu này liệt kê toàn bộ biến môi trường dùng cho quá trình kiểm tra, kiểm thử và build Debug / Release trong DTminal (ARM64 Bash).

---

## 1. Biến môi trường hệ thống & toolchain (Bắt buộc)

| Biến | Giá trị mẫu trong DTminal | Mục đích |
| :--- | :--- | :--- |
| `JAVA_HOME` | `/usr/lib/jvm/java-21-openjdk-arm64` | Trỏ tới JDK 21 `aarch64` (tối thiểu JDK 17 cho AGP 9.1.1 & Gradle 9.3.1) |
| `ANDROID_SDK_ROOT` | `$HOME/android-sdk` | Thư mục gốc Android SDK (`platforms/android-36.1`, `build-tools/36.0.0`, `licenses/`) |
| `ANDROID_HOME` | `$ANDROID_SDK_ROOT` | Biến tương thích cũ cho một số công cụ Gradle/CLI |
| `PATH` | `$JAVA_HOME/bin:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools:$PATH` | Cho phép gọi trực tiếp `java`, `keytool`, `sdkmanager` |
| `GRADLE_USER_HOME` | `$HOME/.gradle` | Vị trí lưu cache thư viện Maven/Gradle để tái sử dụng ngoại tuyến (`--offline`) |

---

## 2. Biến tùy chỉnh cho ARM64 & tối ưu bộ nhớ điện thoại

| Biến | Giá trị mẫu | Mục đích |
| :--- | :--- | :--- |
| `AAPT2_ARM64_PATH` | `$HOME/tools/android-sdk-tools-aarch64/aapt2` | Đường dẫn tới binary `aapt2` biên dịch cho `aarch64`. Các script trong `scripts/` sẽ tự động truyền `-Pandroid.aapt2FromMavenOverride=$AAPT2_ARM64_PATH` khi phát hiện CPU ARM64 |
| `GRADLE_OPTS` | `-Xmx2560m -XX:MaxMetaspaceSize=768m` | Tùy chọn giới hạn RAM JVM bổ sung nếu muốn ghi đè cấu hình mặc định trên điện thoại ít RAM |

---

## 3. Biến ký số bản Release (Chỉ cần khi chạy `build-release.sh` hoặc `build-bundle.sh`)

Đọc trực tiếp bởi khối `signingConfigs.release` trong `app/build.gradle.kts`:

| Biến | Giá trị mẫu | Mục đích & Bảo mật |
| :--- | :--- | :--- |
| `KEYSTORE_PATH` | `$HOME/smartcall-keys/smartcall-upload.jks` | Đường dẫn tới tệp keystore `.jks` / `.keystore` chứa bí danh `upload`. Nếu không đặt, Gradle tìm `${rootDir}/my-upload-key.jks` |
| `STORE_PASSWORD` | *(nhập tương tác, không lưu file)* | Mật khẩu mở tệp keystore |
| `KEY_PASSWORD` | *(nhập tương tác, không lưu file)* | Mật khẩu mở bí danh khóa `upload` |

> **Cảnh báo bảo mật:** Không lưu `STORE_PASSWORD` hay `KEY_PASSWORD` vào `~/.bashrc`, file `.env`, README hay Git. Chỉ `export` tạm thời trong phiên terminal khi thực hiện build phát hành, sau đó chạy `unset STORE_PASSWORD KEY_PASSWORD`.

---

## 4. Tệp `.env` và `.env.example` (Secrets Gradle Plugin)

- `app/build.gradle.kts` bật `com.google.android.libraries.mapsplatform.secrets-gradle-plugin` cấu hình đọc `.env` (nếu có) và dự phòng `.env.example`.
- Hiện tại, `.env.example` chỉ chứa dòng chú thích `# GEMINI_API_KEY=MY_GEMINI_API_KEY` vì tính năng Trợ lý AI của ứng dụng đã sử dụng **Firebase AI Logic (`Firebase.ai`) + App Check** thay cho khóa API tĩnh nhúng vào APK.
- Bạn **không cần** tạo tệp `.env` để build bản Debug/Release chuẩn, trừ khi tự bổ sung khóa dịch vụ bên thứ ba vào `BuildConfig` trong tương lai.

---

## 5. Mẫu khối cấu hình nhanh cho `~/.bashrc`

```bash
export JAVA_HOME="/usr/lib/jvm/java-21-openjdk-arm64"
export ANDROID_SDK_ROOT="$HOME/android-sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export GRADLE_USER_HOME="$HOME/.gradle"
export AAPT2_ARM64_PATH="$HOME/tools/android-sdk-tools-aarch64/aapt2"
export PATH="$JAVA_HOME/bin:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools:$PATH"
```
