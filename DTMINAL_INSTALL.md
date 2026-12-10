# Cài đặt môi trường Build trên DTminal (Android ARM64 / aarch64)

Tài liệu này hướng dẫn từng bước thiết lập môi trường biên dịch hoàn chỉnh ngay trong **DTminal** (Bash shell trên userland Linux ARM64) trên **Samsung Galaxy A73 (Android 14+)** — không cần Android Studio, PC, ADB qua máy tính, Termux hay quyền root.

---

## 1. Danh sách công cụ bắt buộc

| Thành phần | Phiên bản yêu cầu | Ghi chú tương thích ARM64 |
| :--- | :--- | :--- |
| **Shell & Tiện ích cơ bản** | `bash`, `curl`, `wget`, `unzip`, `zip`, `git`, `ca-certificates`, `sha256sum` | Có sẵn qua `apt` / trình quản lý gói của Linux userland trong DTminal |
| **Java Development Kit (JDK)** | **OpenJDK / Temurin 21 (`aarch64`)** (tối thiểu JDK 17 cho AGP 9.1.1 & Gradle 9.3.1) | Chạy native 100% trên ARM64 |
| **Gradle** | **9.3.1** (tự động tải qua `./gradlew`) | Không cần cài thủ công; chỉ cần JVM ARM64 và internet ở lần chạy đầu |
| **Android SDK Command-Line Tools** | Mới nhất (`commandlinetools-linux-*.zip`) | Chạy bằng Java; nếu `sdkmanager` cần hỗ trợ x86_64 hoặc dùng gói ARM64, xem Mục 4 |
| **Android SDK Platform** | `platforms;android-36.1` (hoặc `platforms;android-36`) | Tài nguyên `.jar`/XML thuần, không phụ thuộc CPU |
| **Android Build-Tools** | `build-tools;36.0.0` | `d8` và `apksigner` dùng Java; **`aapt2` cần bản `aarch64`** (xem Mục 4) |
| **Android NDK / CMake** | **Không cần** | Dự án thuần Kotlin/Compose, không có mã C/C++ native |

---

## 2. Cài đặt gói hệ thống và JDK 21 ARM64

Mở DTminal và chạy các lệnh sau (ví dụ với môi trường Linux userland nền Debian/Ubuntu phổ biến trong DTminal):

```bash
sudo apt update && sudo apt upgrade -y
sudo apt install -y \
  bash curl wget unzip zip git tar xz-utils \
  ca-certificates coreutils findutils \
  openjdk-21-jdk
```

Kiểm tra phiên bản Java và kiến trúc CPU:

```bash
uname -m
java -version
javac -version
```

Kết quả mong đợi:
- `uname -m` trả về `aarch64`
- `java -version` hiển thị phiên bản `21.x.x` (hoặc ít nhất `17.x.x`) dành cho `64-Bit Server VM` / `aarch64`.

Tìm đường dẫn `JAVA_HOME`:

```bash
dirname "$(dirname "$(readlink -f "$(command -v javac)")")"
# Ví dụ kết quả: /usr/lib/jvm/java-21-openjdk-arm64
```

> **Lưu ý nếu kho `apt` chỉ có JDK 17:** Bạn có thể tải trực tiếp bản **Eclipse Temurin JDK 21 `linux/aarch64`** từ Adoptium (tar.gz chính thức) và giải nén vào `~/tools/jdk-21`.

---

## 3. Cài đặt Android SDK trong thư mục người dùng (Không cần root)

Chọn một thư mục lưu SDK trong vùng lưu trữ nội bộ Linux của DTminal (khuyến nghị đặt tại `$HOME/android-sdk` để có hiệu năng I/O tốt hơn thẻ nhớ ngoài hoặc thư mục `/sdcard` bị giới hạn quyền thực thi):

```bash
export ANDROID_SDK_ROOT="$HOME/android-sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
mkdir -p "$ANDROID_SDK_ROOT/cmdline-tools"
```

Tải và giải nén Android SDK Command-Line Tools (kiểm tra URL bản mới nhất tại trang chính thức của Android Developers nếu cần):

```bash
cd "$HOME/android-sdk/cmdline-tools"
curl -L -o cmdline-tools.zip \
  "https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip"
unzip -q cmdline-tools.zip
mv cmdline-tools latest
rm -f cmdline-tools.zip
```

Thêm vào `PATH`:

```bash
export PATH="$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools:$PATH"
```

Chấp nhận giấy phép và tải các thành phần SDK bắt buộc cho **Cuộc gọi thông minh**:

```bash
yes | sdkmanager --licenses
sdkmanager --install \
  "platform-tools" \
  "platforms;android-36" \
  "platforms;android-36.1" \
  "build-tools;36.0.0"
```

> **Mẹo cho `compileSdk`:** Trong `app/build.gradle.kts`, dự án dùng `compileSdk { version = release(36) { minorApiLevel = 1 } }`. Do đó cần `platforms;android-36.1` (Gradle cũng tự nhận khi có đủ `platforms;android-36.1` và `build-tools;36.0.0`). Nếu `sdkmanager` không hiển thị gói minor release `android-36.1` trên kênh mặc định, hãy chạy `sdkmanager --list | grep android-36` để kiểm tra tên gói chính xác.

---

## 4. Xử lý công cụ nhị phân ARM64 (`aapt2`, `zipalign`) — ĐIỂM QUAN TRỌNG NHẤT

Gói `build-tools` chính thức của Google phát hành cho Linux **chỉ biên dịch sẵn cho CPU `x86_64`**. Khi chạy Gradle trực tiếp trên điện thoại ARM64 (`aarch64`), AGP 9.1.1 sẽ tải `aapt2-*-linux.jar` từ Google Maven — bên trong cũng là binary `x86_64`, dẫn đến lỗi `Exec format error` hoặc `AAPT2 daemon startup failed` **trừ khi** bạn áp dụng một trong hai giải pháp sau:

### Phương án A (Khuyên dùng — Nhanh và ổn định nhất): Dùng `aapt2` biên dịch cho `aarch64`

1. Cài gói `aapt2` ARM64 từ kho phân phối Linux nếu có:
   ```bash
   sudo apt install -y aapt2 || true
   ```
   Hoặc cài bộ **Android SDK Tools cho ARM64 (`android-sdk-tools` bản `aarch64` của dự án nguồn mở `lzhiyong/android-sdk-tools` trên GitHub Releases)** vào `$HOME/tools/android-sdk-tools-aarch64`:
   ```bash
   # Sau khi giải nén bộ build-tools aarch64 vào $HOME/tools/android-sdk-tools-aarch64
   chmod +x "$HOME/tools/android-sdk-tools-aarch64/build-tools/"*/aapt2
   export AAPT2_ARM64_PATH="$(command -v aapt2 || ls "$HOME/tools/android-sdk-tools-aarch64/build-tools/"*/aapt2 | tail -n 1)"
   ```
2. Đảm bảo `AAPT2_ARM64_PATH` được xuất vào `~/.bashrc`.
3. Toàn bộ các script trong dự án (`scripts/build-debug.sh`, `scripts/build-release.sh`, `scripts/build-bundle.sh`, `scripts/run-tests.sh`) đã **tự động** phát hiện `aarch64` và truyền tham số:
   ```text
   -Pandroid.aapt2FromMavenOverride=$AAPT2_ARM64_PATH
   ```
   cho Gradle để thay thế binary x86_64 bằng `aapt2` ARM64 gốc.

> **Lưu ý về phiên bản `aapt2`:** Hãy dùng `aapt2` bản mới tương ứng Build-Tools `34.x`–`36.x` để hỗ trợ đầy đủ cú pháp tài nguyên của `compileSdk 36` và Material 3.

### Phương án B: Dùng lớp tương thích x86_64 (`box64` / `qemu-x86_64-static` + `binfmt_misc`)

Nếu DTminal trên thiết bị của bạn đã tích hợp sẵn bộ giả lập `qemu-user` hoặc `box64` cho nhị phân `x86_64`, hệ thống có thể tự chạy trực tiếp `aapt2` của Google mà không cần `AAPT2_ARM64_PATH`. Tuy nhiên, tốc độ biên dịch tài nguyên XML/PNG sẽ chậm hơn đáng kể so với **Phương án A**.

---

## 5. Lưu cố định cấu hình vào `~/.bashrc`

Thêm khối cấu hình sau vào cuối tệp `~/.bashrc` trong DTminal (thay đường dẫn thực tế trên máy của bạn):

```bash
export JAVA_HOME="/usr/lib/jvm/java-21-openjdk-arm64"
export ANDROID_SDK_ROOT="$HOME/android-sdk"
export ANDROID_HOME="$ANDROID_SDK_ROOT"
export GRADLE_USER_HOME="$HOME/.gradle"

# Nếu dùng aapt2 ARM64 (Phương án A):
export AAPT2_ARM64_PATH="$HOME/tools/android-sdk-tools-aarch64/aapt2"

export PATH="$JAVA_HOME/bin:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$ANDROID_SDK_ROOT/platform-tools:$PATH"
```

Nạp lại cấu hình ngay lập tức:

```bash
source ~/.bashrc
```

---

## 6. Thiết lập dự án và kiểm tra sẵn sàng

Chuyển vào thư mục dự án vừa giải nén (ví dụ `~/projects/SmartCall`):

```bash
chmod +x gradlew scripts/*.sh
./scripts/setup-dtminal.sh
./scripts/check-environment.sh
```

Nếu `check-environment.sh` báo `[THÀNH CÔNG] Môi trường đạt yêu cầu tối thiểu`, bạn có thể chuyển ngay sang [`DTMINAL_BUILD.md`](DTMINAL_BUILD.md) để chạy kiểm thử và build APK.
