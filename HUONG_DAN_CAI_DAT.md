# Hướng dẫn cài đặt - Cuộc gọi thông minh

## 1. Yêu cầu hệ thống

- Thiết bị Android chạy **Android 8.0 (API 26)** trở lên (tối ưu cho **Samsung Galaxy / One UI 4.x – 8.x**).
- Để sử dụng tính năng sàng lọc cuộc gọi trước khi đổ chuông: **Android 10 (API 29)** trở lên hỗ trợ vai trò `ROLE_CALL_SCREENING` (`Ứng dụng ID người gọi & chống spam`).
- Kết nối Internet chỉ cần thiết khi bạn sử dụng **Trợ lý AI Gemini** hoặc bật **Tra cứu & đồng bộ trực tuyến tùy chọn**.

## 2. Cấu hình trên Samsung Galaxy / Android

1. Mở ứng dụng **Cuộc gọi thông minh** trên màn hình chính.
2. Tại thẻ hướng dẫn ở **Trang chủ**, nhấn **Kích hoạt sàng lọc cuộc gọi** (hoặc vào **Cài đặt > Liên kết cài đặt Samsung Galaxy & Android > Ứng dụng ID người gọi & chống spam mặc định**).
3. Chọn **Cuộc gọi thông minh** làm ứng dụng **ID người gọi & chống spam** mặc định.
4. Khi được hỏi quyền thông báo (`POST_NOTIFICATIONS`), chọn **Cho phép** để nhận cảnh báo cuộc gọi nghi ngờ spam hoặc thông báo im lặng khi có cuộc gọi bị chặn.
5. *(Khuyên dùng trên Samsung One UI)*: Tại **Trang chủ**, nhấn vào thẻ **Tương thích Galaxy / One UI** nếu xuất hiện cảnh báo tối ưu pin, sau đó chọn **Không hạn chế** để Android/One UI không tạm dừng dịch vụ nền.

## 3. Build dự án từ mã nguồn

- Mở dự án bằng Android Studio hoặc Gradle CLI:
  - Biên dịch bản Debug: `./gradlew :app:assembleDebug`
  - Chạy toàn bộ kiểm thử đơn vị & Robolectric: `./gradlew :app:testDebugUnitTest`
  - Biên dịch bản Release (yêu cầu cấu hình biến môi trường ký ứng dụng `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`): `./gradlew :app:assembleRelease :app:bundleRelease`
