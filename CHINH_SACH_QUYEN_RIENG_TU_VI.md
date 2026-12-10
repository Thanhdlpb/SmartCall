# Chính sách Quyền riêng tư & Minh bạch Quyền - Cuộc gọi thông minh

## 1. Nguyên tắc ưu tiên cục bộ (Local-First)
**Cuộc gọi thông minh** được thiết kế với quyền riêng tư làm nền tảng:
- Quá trình sàng lọc cuộc gọi đến (`SscmCallScreeningService`) chạy **100% ngoại tuyến** trên thiết bị thông qua cơ sở dữ liệu **Room / SQLite**.
- Số điện thoại gọi đến **không bao giờ** bị gửi ra ngoài trong lúc sàng lọc cuộc gọi.
- Ứng dụng **không** ghi âm cuộc gọi và **không** đọc hoặc truy cập tin nhắn SMS.
- Danh bạ và lịch sử sàng lọc của bạn không bị tải lên máy chủ của bên thứ ba.

## 2. Kết nối mạng tùy chọn & Trợ lý AI
- **Tra cứu & đồng bộ trực tuyến tùy chọn**: Tắt theo mặc định. Chỉ hoạt động khi bạn chủ động bật công tắc đồng ý trong **Cài đặt** và cấu hình địa chỉ API sử dụng giao thức **HTTPS**.
- **Trợ lý AI Gemini**: Chỉ gửi nội dung tin nhắn khi bạn chủ động nhấn gửi câu hỏi hoặc chọn phân tích số/cuộc gọi. Hệ thống được bảo vệ bởi **Firebase App Check**.

## 3. Quyền Android sử dụng
1. `BIND_CALL_SCREENING_SERVICE` (vai trò `ROLE_CALL_SCREENING`): Cho phép Android chuyển thông tin cuộc gọi đến cho bộ lọc cục bộ xử lý trước khi đổ chuông.
2. `POST_NOTIFICATIONS`: Hiển thị cảnh báo cuộc gọi nghi ngờ spam hoặc thông báo im lặng về cuộc gọi đã chặn.
3. `READ_CONTACTS` *(tùy chọn)*: Chỉ được yêu cầu khi bạn nhấn **Nhập từ danh bạ** trong màn hình **Danh sách tin cậy**.
4. `INTERNET` & `ACCESS_NETWORK_STATE`: Dùng cho Trợ lý AI Gemini và tra cứu/đồng bộ trực tuyến khi bạn bật tùy chọn.
5. `RECEIVE_BOOT_COMPLETED`: Khôi phục lịch kiểm tra bảo trì nền định kỳ qua WorkManager sau khi khởi động lại máy.

## 4. Kiểm soát dữ liệu người dùng
- Bạn có thể xuất sao lưu cục bộ dưới dạng JSON, khôi phục lại bất kỳ lúc nào hoặc nhấn **Xóa toàn bộ dữ liệu cục bộ** trong phần **Cài đặt** để xóa vĩnh viễn lịch sử, danh sách chặn, danh sách tin cậy, quy tắc và báo cáo trên thiết bị.
