# Khắc phục sự cố khi Build trong DTminal (ARM64)

Tài liệu này tổng hợp 10 nhóm lỗi phổ biến nhất khi biên dịch dự án **Cuộc gọi thông minh** trên thiết bị Android ARM64 và cách xử lý trực tiếp bằng lệnh Bash trong DTminal.

---

## 1. Lỗi phiên bản JDK không tương thích
**Triệu chứng:**
`Android Gradle Plugin requires Java 17 to run. You are currently using Java 11.` hoặc `Unsupported class file major version`.

**Cách xử lý:**
1. Cài OpenJDK 21 ARM64 (`openjdk-21-jdk`).
2. Kiểm tra lại phiên bản đang hoạt động và `JAVA_HOME`:
   ```bash
   java -version
   export JAVA_HOME="/usr/lib/jvm/java-21-openjdk-arm64"
   export PATH="$JAVA_HOME/bin:$PATH"
   ```
3. Kiểm tra bằng `./scripts/check-environment.sh`.

---

## 2. Lỗi tải Gradle Wrapper (`gradlew`)
**Triệu chứng:**
`Downloading https://services.gradle.org/distributions/gradle-9.3.1-bin.zip` bị treo, lỗi SSL/TLS hoặc lỗi mạng.

**Cách xử lý:**
1. Kiểm tra `ca-certificates` và kết nối HTTPS:
   ```bash
   sudo apt install -y ca-certificates curl
   curl -I https://services.gradle.org/distributions/gradle-9.3.1-bin.zip
   ```
2. Đảm bảo `gradlew` có quyền thực thi: `chmod +x gradlew`.
3. Nếu đã có sẵn tệp `gradle-9.3.1-bin.zip` tải từ trình duyệt vào `/sdcard/Download`, đặt trực tiếp vào thư mục wrapper dists hoặc trỏ `distributionUrl` cục bộ (chỉ khi cần offline hoàn toàn).

---

## 3. Lỗi nhị phân x86_64 trên CPU ARM64 (`Exec format error` / `AAPT2 daemon startup failed`)
**Triệu chứng:**
`Cannot run program ".../aapt2": error=8, Exec format error` hoặc `AAPT2 aapt2-9.1.1-...-linux Daemon #0: Daemon startup failed`.

**Nguyên nhân:**
Google Maven cung cấp `aapt2` mặc định cho kiến trúc `x86_64`, không chạy được trực tiếp trên chip `aarch64` của Galaxy A73 nếu chưa bật mô phỏng hoặc chưa chỉ định `aapt2` ARM64.

**Cách xử lý:**
1. Cài `aapt2` biên dịch cho `aarch64` (qua `apt install aapt2` hoặc gói `android-sdk-tools` ARM64).
2. Xuất biến môi trường `AAPT2_ARM64_PATH`:
   ```bash
   export AAPT2_ARM64_PATH="$(command -v aapt2)"
   echo "export AAPT2_ARM64_PATH=\"$AAPT2_ARM64_PATH\"" >> ~/.bashrc
   ```
3. Dùng các script `./scripts/build-debug.sh`, `./scripts/run-tests.sh` hoặc truyền thủ công `-Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"`.

---

## 4. Thiếu Android SDK Platform (`android-36.1`) hoặc Build-Tools (`36.0.0`)
**Triệu chứng:**
`Failed to find target with hash string 'android-36'` hoặc `Could not determine the dependencies of task ':app:compileDebugJavaWithJavac'`.

**Cách xử lý:**
1. Kiểm tra `ANDROID_SDK_ROOT` và `ANDROID_HOME` đều trỏ về cùng thư mục SDK:
   ```bash
   export ANDROID_SDK_ROOT="$HOME/android-sdk"
   export ANDROID_HOME="$ANDROID_SDK_ROOT"
   ```
2. Tải bổ sung đúng platform và build-tools:
   ```bash
   sdkmanager --install "platforms;android-36" "platforms;android-36.1" "build-tools;36.0.0"
   ```

---

## 5. Lỗi chưa chấp nhận giấy phép Android SDK (`licenses/`)
**Triệu chứng:**
`Failed to install the following Android SDK packages as some licences have not been accepted.`

**Cách xử lý:**
```bash
yes | "$ANDROID_SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" --licenses
ls -la "$ANDROID_SDK_ROOT/licenses"
```
Đảm bảo trong thư mục `licenses/` xuất hiện tệp `android-sdk-license`.

---

## 6. Lỗi tải phụ thuộc Maven / Mạng chập chờn hoặc hết thời gian chờ
**Triệu chứng:**
`Could not resolve all files for configuration ':app:debugCompileClasspath'` hoặc `Read timed out`.

**Cách xử lý:**
1. Chạy lại lệnh với cờ `--refresh-dependencies` khi mạng Wi-Fi ổn định:
   ```bash
   ./gradlew :app:assembleDebug --no-daemon --refresh-dependencies -Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"
   ```
2. Nếu đã từng build thành công trước đó và chỉ muốn build không cần mạng, thêm cờ `--offline`.
3. Kiểm tra lại đồng hồ hệ thống đúng ngày giờ hiện tại (lệch thời gian gây lỗi xác thực chứng chỉ HTTPS).

---

## 7. Thiếu hoặc lỗi tệp `app/google-services.json`
**Triệu chứng:**
Cảnh báo `File google-services.json is missing` trong lúc build, hoặc tính năng Trợ lý AI Gemini báo lỗi kết nối Firebase khi chạy trên máy.

**Cách xử lý:**
1. Đảm bảo tệp cấu hình nằm đúng tại `app/google-services.json` và tên gói bên trong khớp `com.aistudio.smartcall.qxkpzm`.
2. Nếu bạn triển khai sang dự án Firebase riêng, tải `google-services.json` mới từ Firebase Console, bật **Firebase AI Logic (Gemini API)** và **App Check**, sau đó đặt vào `app/google-services.json` (tuyệt đối không đưa file bí mật lên kho lưu trữ công khai).

---

## 8. Lỗi thiếu bộ nhớ RAM (`OutOfMemoryError`, tiến trình bị `Killed`)
**Triệu chứng:**
`Expiring Daemon because JVM heap space is exhausted`, `java.lang.OutOfMemoryError: Java heap space` hoặc Bash báo `Killed` giữa chừng khi KSP/R8 đang chạy.

**Cách xử lý:**
1. Đóng các ứng dụng nền trên Galaxy A73.
2. Giảm giới hạn heap và số worker khi gọi Gradle:
   ```bash
   export GRADLE_OPTS="-Xmx2560m -XX:MaxMetaspaceSize=768m"
   ./gradlew :app:assembleDebug \
     --no-daemon \
     --max-workers=2 \
     -Dorg.gradle.jvmargs="-Xmx2560m -Dfile.encoding=UTF-8" \
     -Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"
   ```

---

## 9. Lỗi quyền thực thi / Hệ thống tệp lưu trữ trên Android (`Permission denied`, `noexec`)
**Triệu chứng:**
`bash: ./gradlew: Permission denied` dù đã chạy `chmod +x gradlew`.

**Nguyên nhân:**
Thư mục `/sdcard/...` (FUSE/sdcardfs) trên Android **không cho phép thực thi binary/script (`noexec`)** và không lưu quyền POSIX `+x`.

**Cách xử lý:**
- **Bắt buộc giải nén và đặt mã nguồn dự án trong thư mục nội bộ Linux của DTminal** (ví dụ `~/projects/SmartCall`), tuyệt đối không để dự án trong `/sdcard/Download`.
- Chạy lại `./scripts/setup-dtminal.sh` để cấp quyền `+x` cho `gradlew` và `scripts/*.sh`.

---

## 10. Lỗi ký bản Release (`SigningConfig` / `Keystore`)
**Triệu chứng:**
`Keystore file '.../my-upload-key.jks' not found for signing config 'release'` hoặc `Keystore was tampered with, or password was incorrect`.

**Cách xử lý:**
1. Không chỉnh sửa khối `signingConfigs` trong `app/build.gradle.kts`.
2. Xuất đúng 3 biến môi trường trỏ tới tệp keystore hợp lệ có bí danh khóa `keyAlias = "upload"`:
   ```bash
   export KEYSTORE_PATH="$HOME/keys/smartcall-upload.jks"
   export STORE_PASSWORD="mật_khẩu_store_của_bạn"
   export KEY_PASSWORD="mật_khẩu_key_của_bạn"
   ```
3. Xem hướng dẫn chi tiết cách tạo và bảo vệ khóa phát hành tại [`DTMINAL_RELEASE.md`](DTMINAL_RELEASE.md).
