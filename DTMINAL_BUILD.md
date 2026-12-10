# Hướng dẫn Build & Kiểm thử trên DTminal

Tài liệu này mô tả chi tiết quy trình biên dịch APK Debug, chạy bộ kiểm thử tự động, đóng gói Release APK / App Bundle (`.aab`), cũng như tối ưu RAM và bộ nhớ đệm ngoại tuyến khi làm việc trực tiếp trên điện thoại **Samsung Galaxy A73**.

---

## 1. Quy trình làm việc chuẩn với bộ script `scripts/`

Tất cả thao tác build nên chạy thông qua thư mục `scripts/` ở gốc dự án để tự động áp dụng `--no-daemon`, lưu nhật ký (`build-logs/`) và tự động gắn `-Pandroid.aapt2FromMavenOverride` khi chạy trên `aarch64`:

| Lệnh | Tác dụng | Kết quả đầu ra |
| :--- | :--- | :--- |
| `./scripts/check-environment.sh` | Kiểm tra JDK, SDK, `licenses/`, `aapt2` ARM64, `google-services.json`, keystore | Báo cáo đạt / lỗi từng bước |
| `./scripts/run-tests.sh` | Chạy toàn bộ 18 test (`ExampleUnitTest`, `PhoneNumberNormalizerTest`, `SmartSpamDetectionEngineTest`, `LocalizationTest`, `SscmDatabaseAndBackupTest`, `ExampleRobolectricTest`) | `app/build/reports/tests/testDebugUnitTest/index.html` |
| `./scripts/build-debug.sh` | Biên dịch bản Debug APK ký sẵn bằng `debug.keystore` | `app/build/outputs/apk/debug/app-debug.apk` |
| `./scripts/build-release.sh` | Biên dịch bản Release APK (yêu cầu keystore & biến môi trường) | `app/build/outputs/apk/release/app-release.apk` |
| `./scripts/build-bundle.sh` | Đóng gói Android App Bundle `.aab` phát hành Google Play | `app/build/outputs/bundle/release/app-release.aab` |
| `./scripts/verify-artifacts.sh` | Xác thực ZIP/APK, `aapt2 dump badging`, chữ ký `apksigner`, kiểm tra thư viện native `lib/` | Báo cáo chi tiết tệp APK/AAB |
| `./scripts/clean.sh` | Xóa thư mục `build/` và `build-logs/` | Giải phóng dung lượng bộ nhớ máy |

---

## 2. Build Debug APK lần đầu

### Bước 1: Kiểm tra môi trường
```bash
./scripts/check-environment.sh
```

### Bước 2: Chạy Gradle & tải phụ thuộc lần đầu
Lần chạy đầu tiên cần kết nối Internet ổn định để Gradle Wrapper `9.3.1` tải bản phân phối Gradle và các thư viện từ `google()`, `mavenCentral()`, `gradlePluginPortal()`.

```bash
./scripts/build-debug.sh
```

Hoặc nếu cần chạy thủ công bằng `./gradlew` trên ARM64:

```bash
./gradlew :app:assembleDebug \
  --no-daemon \
  --stacktrace \
  -Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"
```

### Bước 3: Xác minh sản phẩm APK
```bash
./scripts/verify-artifacts.sh
```

Thông số hợp lệ cần thấy cho Debug APK:
- `package: name='com.aistudio.smartcall.qxkpzm' versionCode='1' versionName='1.0'`
- `minSdkVersion:'26'` / `targetSdkVersion:'36'`
- Chữ ký `debug.keystore` hợp lệ (`Verified using v2 scheme: true`).
- Không chứa thư viện `.so` phụ thuộc kiến trúc riêng -> cài được trực tiếp trên Samsung Galaxy A73 (`arm64-v8a`).

---

## 3. Tối ưu bộ nhớ RAM & hiệu năng trên Samsung Galaxy A73

Samsung Galaxy A73 có 6 GB hoặc 8 GB RAM dùng chung cho Android One UI và môi trường Linux của DTminal. Trong `gradle.properties`, dự án đang cấu hình mặc định:

```properties
org.gradle.jvmargs=-Xmx4g -Dfile.encoding=UTF-8
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.configuration-cache=true
org.gradle.workers.max=4
kotlin.compiler.execution.strategy=in-process
```

Nếu gặp tình trạng hệ điều hành đóng tiến trình build do thiếu RAM (`OutOfMemoryError` hoặc `Killed`):

1. **Tạm thời giảm `-Xmx` và số luồng worker trên command line** (không cần sửa tệp dự án):
   ```bash
   export GRADLE_OPTS="-Xmx2560m -XX:MaxMetaspaceSize=768m"
   ./gradlew :app:assembleDebug \
     --no-daemon \
     --max-workers=2 \
     -Dorg.gradle.jvmargs="-Xmx2560m -Dfile.encoding=UTF-8" \
     -Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"
   ```
2. Giữ nguyên `kotlin.compiler.execution.strategy=in-process` và cờ `--no-daemon` để tránh chạy song song nhiều daemon JVM ngốn RAM trên điện thoại.
3. Đóng các ứng dụng nền nặng trên One UI (trình duyệt nhiều tab, game) trong lúc chạy tác vụ biên dịch KSP + Compose Release.

---

## 4. Chế độ Build Ngoại Tuyến (Offline Build)

### A. Chuẩn bị cache Gradle khi có mạng
Sau khi chạy thành công `./scripts/build-debug.sh` và `./scripts/run-tests.sh` ít nhất 1 lần khi có Internet, toàn bộ plugin, KSP, Room, Firebase và Android dependencies đã được lưu trong `$GRADLE_USER_HOME` (`~/.gradle/caches`).

Để sao lưu bộ cache này mang sang máy khác hoặc lưu dự phòng:
```bash
tar -czf ~/gradle-cache-smartcall.tar.gz -C "$HOME" .gradle
```

Sau đó khi không có mạng, build hoặc test bằng cờ `--offline`:
```bash
./gradlew :app:assembleDebug --offline --no-daemon -Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"
./gradlew :app:testDebugUnitTest --offline --no-daemon -Pandroid.aapt2FromMavenOverride="$AAPT2_ARM64_PATH"
```

### B. Lưu ý về Robolectric trong môi trường không có Internet
Trong `app/build.gradle.kts` có đoạn cấu hình tương thích kép:
```kotlin
val offlineDir = file("/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7")
if (offlineDir.exists()) {
  it.systemProperty("robolectric.offline", "true")
  it.systemProperty("robolectric.dependency.dir", offlineDir.absolutePath)
}
```
- Trên DTminal, thư mục `/home/appuser/...` không tồn tại nên điều kiện `if (offlineDir.exists())` tự bỏ qua an toàn — Robolectric sẽ tự tải hoặc đọc JAR `android-all-instrumented` từ cache Maven cục bộ của bạn (`~/.m2`).
- Nếu bạn muốn chạy Robolectric 100% offline trên điện thoại, hãy tải sẵn artifact `org.robolectric:android-all-instrumented:16-robolectric-13921718-i7` (hoặc chạy `./scripts/run-tests.sh` một lần khi có mạng để Robolectric tự lưu vào `~/.m2/repository`).

---

## 5. Cài đặt APK vừa build lên chính chiếc Galaxy A73

Sau khi `scripts/build-debug.sh` hoàn thành:
1. Sao chép `app/build/outputs/apk/debug/app-debug.apk` ra vùng Download của Android (nếu DTminal có gắn thư mục chia sẻ như `/sdcard/Download`, hoặc mở trực tiếp từ trình quản lý tệp có quyền truy cập kho DTminal):
   ```bash
   cp app/build/outputs/apk/debug/app-debug.apk /sdcard/Download/CuocGoiThongMinh-debug.apk
   ```
2. Mở ứng dụng **File của bạn (My Files)** trên Samsung Galaxy A73 -> vào `Download` -> chạm vào `CuocGoiThongMinh-debug.apk` -> chọn **Cài đặt**.
3. Sau khi mở app lần đầu, cấp vai trò **Ứng dụng ID người gọi và chống spam (`CallScreeningService`)** trong phần **Cài đặt -> Ứng dụng -> Chọn ứng dụng mặc định** trên One UI để tính năng sàng lọc cuộc gọi hoạt động đầy đủ.
