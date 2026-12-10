# Hướng dẫn Ký số, Đóng gói Release & Phát hành — Cuộc gọi thông minh

Tài liệu này hướng dẫn cách giữ nguyên danh tính ứng dụng, thiết lập khóa ký phát hành (`keystore`) qua biến môi trường, đóng gói **Release APK** / **Android App Bundle (`.aab`)** trên DTminal và quản lý cấu hình Firebase riêng tư.

---

## 1. Bảo toàn danh tính ứng dụng

Không tự ý thay đổi các định danh sau trừ khi bạn có chủ đích phát hành một ứng dụng hoàn toàn mới trên Google Play:

| Thông số | Giá trị cố định | Tệp khai báo |
| :--- | :--- | :--- |
| **Application ID** | `com.aistudio.smartcall.qxkpzm` | `app/build.gradle.kts` |
| **Namespace** | `com.example` | `app/build.gradle.kts` |
| **Version Code** | `1` (tăng lên `2, 3, ...` cho mỗi bản cập nhật Play Store) | `app/build.gradle.kts` |
| **Version Name** | `"1.0"` | `app/build.gradle.kts` |
| **Tên hiển thị** | `Cuộc gọi thông minh` (mặc định `vi`) / `Smart Call` (`en`) | `app/src/main/res/values*/strings.xml` |

---

## 2. Cơ chế ký số hiện có trong `app/build.gradle.kts`

Trong `app/build.gradle.kts`, cấu hình `signingConfigs` đã được thiết kế an toàn theo chuẩn biến môi trường:
- **`debugConfig`**: Sử dụng `debug.keystore` đi kèm sẵn (`storePassword = "android"`, `keyAlias = "androiddebugkey"`) dùng riêng cho kiểm thử và cài Debug APK. **Không xóa hoặc sửa đổi `debug.keystore` hay `debug.keystore.base64`.**
- **`release`**: Đọc đường dẫn keystore từ biến môi trường `KEYSTORE_PATH` (mặc định `${rootDir}/my-upload-key.jks`), mật khẩu từ `STORE_PASSWORD` và `KEY_PASSWORD`, với `keyAlias = "upload"`.

> **Quan trọng:** Không sửa cấu trúc `signingConfigs` / `signingConfig` trong `app/build.gradle.kts`, và tuyệt đối không ghi cứng mật khẩu keystore vào mã nguồn hay commit tệp `.jks` lên Git công khai.

---

## 3. Tạo mới Keystore phát hành cá nhân (Chỉ thực hiện nếu bạn chưa có khóa upload)

Nếu bạn là chủ sở hữu dự án và cần tạo khóa upload mới bằng công cụ `keytool` (có sẵn trong JDK 21 của DTminal):

```bash
mkdir -p "$HOME/smartcall-keys"
chmod 700 "$HOME/smartcall-keys"

keytool -genkeypair -v \
  -keystore "$HOME/smartcall-keys/smartcall-upload.jks" \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

Lưu ý quan trọng:
- Tham số **`-alias upload` là bắt buộc** để khớp với `keyAlias = "upload"` trong `app/build.gradle.kts`.
- Ghi nhớ và sao lưu tệp `.jks` cùng mật khẩu ở nơi an toàn (trình quản lý mật khẩu / bản sao lưu ngoại tuyến). Nếu mất upload key, bạn phải liên hệ Google Play App Signing để đặt lại khóa.

---

## 4. Nạp biến môi trường & Biên dịch Release APK / AAB

Thiết lập biến môi trường tạm thời trong phiên Bash của DTminal trước khi build (tránh lưu mật khẩu plaintext vào script được chia sẻ):

```bash
export KEYSTORE_PATH="$HOME/smartcall-keys/smartcall-upload.jks"
read -rsp "Nhập STORE_PASSWORD: " STORE_PASSWORD && echo
read -rsp "Nhập KEY_PASSWORD: " KEY_PASSWORD && echo
export STORE_PASSWORD KEY_PASSWORD
```

Sau đó chạy script đóng gói:

```bash
# Biên dịch Release APK (để cài trực tiếp hoặc kiểm thử bản release)
./scripts/build-release.sh

# Hoặc biên dịch Android App Bundle (.aab) để tải lên Google Play Console
./scripts/build-bundle.sh

# Xác minh chữ ký và kiến trúc APK/AAB
./scripts/verify-artifacts.sh
```

Đầu ra:
- **Release APK:** `app/build/outputs/apk/release/app-release.apk`
- **Release AAB:** `app/build/outputs/bundle/release/app-release.aab`

Xóa biến mật khẩu khỏi phiên shell sau khi build xong:
```bash
unset STORE_PASSWORD KEY_PASSWORD
```

---

## 5. Quản lý Firebase (`google-services.json`) & Secrets

- Dự án bàn giao đã kèm tệp `app/google-services.json` và `app/src/main/res/values/firebase_applet_config.xml` để sử dụng ngoại tuyến trong gói bàn giao riêng tư của bạn.
- Trợ lý AI Gemini sử dụng **Firebase AI Logic (`Firebase.ai`) + App Check**, nên không yêu cầu nhúng `GEMINI_API_KEY` trực tiếp vào mã nguồn Android.
- Khi tách sang tài khoản Google Cloud / Firebase độc lập của riêng bạn:
  1. Tạo project trên Firebase Console và đăng ký ứng dụng Android với package `com.aistudio.smartcall.qxkpzm`.
  2. Lấy mã SHA-1 / SHA-256 từ keystore release:
     ```bash
     keytool -list -v -keystore "$KEYSTORE_PATH" -alias upload
     ```
  3. Khai báo SHA-1 / SHA-256 lên Firebase Console (cần cho App Check / dịch vụ Google), bật **Firebase AI Logic** và tải về `google-services.json` mới ghi đè vào `app/google-services.json`.
  4. Nếu tự bật tính năng dùng biến `.env` sau này, tạo tệp `.env` từ `.env.example` (không đưa `.env` vào gói chia sẻ công khai).

---

## 6. Kiểm tra tương thích trước khi đưa lên Google Play

1. Luôn chạy `./scripts/run-tests.sh` và xác nhận 18/18 bài test đạt.
2. Chạy `./scripts/verify-artifacts.sh` để xác nhận chữ ký hợp lệ và thông số `minSdk=26`, `targetSdk=36`.
3. Kiểm tra cài thử bản `app-release.apk` (hoặc bản tải từ Internal Testing trên Play Console) lên điện thoại Samsung Galaxy A73:
   - Giao diện mặc định hiển thị hoàn toàn bằng tiếng Việt.
   - Chuyển đổi qua lại Tiếng Việt / English và khởi động lại app vẫn giữ đúng ngôn ngữ đã chọn.
   - Cấp quyền `CallScreeningService` hoạt động bình thường trên One UI.
