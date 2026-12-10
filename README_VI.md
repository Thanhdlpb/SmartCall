# Cuộc gọi thông minh (Samsung Smart Call Manager - SSCM)

Ứng dụng Android bảo vệ cuộc gọi thông minh ưu tiên cục bộ (local-first), được tối ưu hóa cho **Samsung Galaxy** và **Samsung One UI** (hỗ trợ từ Android 8.0 / API 26 đến Android 16 / API 36).

## Tính năng chính

- **Nhận diện người gọi thông minh**: Phân biệt rõ ràng giữa *Nguồn đã xác minh*, *Cộng đồng báo cáo*, *Tín hiệu thuật toán*, và *Chưa xác thực / Không rõ*; không bao giờ trình bày suy đoán như sự thật tuyệt đối.
- **Chuẩn hóa số điện thoại Việt Nam & Quốc tế**: Hỗ trợ chuẩn hóa về E.164 (`+84`, đầu số di động `03/05/07/08/09`, máy bàn `02x`, tổng đài `1800/1900`, số khẩn cấp `112/113/114/115/911`, và mã vùng quốc tế).
- **Sàng lọc cuộc gọi chính thức (`CallScreeningService`)**: Chạy hoàn toàn ngoại tuyến trên thiết bị dựa trên cơ sở dữ liệu Room, giới hạn thời gian xử lý an toàn dưới 3.5 giây và tự động mở an toàn (fail-open) nếu gặp lỗi.
- **Chặn cuộc gọi linh hoạt**: Hỗ trợ 5 chế độ (*Đã tắt*, *Chỉ cảnh báo*, *Tự động chặn*, *Chặn nghiêm ngặt*, *Tùy chỉnh*), chặn theo số chính xác, đầu số, dải số, số ẩn, số quốc tế (ngoài `+84`), gọi lặp lại bất thường và chặn tạm thời (24 giờ / 7 ngày).
- **Danh sách tin cậy (Whitelist)**: Ưu tiên bỏ qua quy tắc chặn spam cho liên hệ tin cậy, số yêu thích, số khẩn cấp và nhập nhanh từ danh bạ.
- **Tra cứu số & Báo cáo cộng đồng**: Kiểm tra uy tín số cục bộ (hoặc máy chủ HTTPS tùy chọn khi bạn bật đồng ý), báo cáo spam/lừa đảo và đánh dấu nhận diện nhầm.
- **Trợ lý AI An toàn Cuộc gọi (Gemini via Firebase AI Logic)**: Phân tích kịch bản lừa đảo, số điện thoại đáng ngờ và tư vấn quy tắc chặn bằng tiếng Việt với chế độ *Suy luận chuyên sâu* (`ThinkingLevel.HIGH`).
- **Sao lưu & Khôi phục JSON**: Xuất/nhập cấu hình danh sách chặn, danh sách tin cậy, quy tắc và xóa toàn bộ dữ liệu cục bộ bất kỳ lúc nào.
- **Hỗ trợ đa ngôn ngữ**: Giao diện mặc định **Tiếng Việt (`vi-VN`)**, có thể chuyển sang **English (`en`)** trong phần Cài đặt và được lưu bền vững.

## Tài liệu tiếng Việt

- [Hướng dẫn cài đặt (`HUONG_DAN_CAI_DAT.md`)](HUONG_DAN_CAI_DAT.md)
- [Hướng dẫn sử dụng (`HUONG_DAN_SU_DUNG.md`)](HUONG_DAN_SU_DUNG.md)
- [Chính sách quyền riêng tư (`CHINH_SACH_QUYEN_RIENG_TU_VI.md`)](CHINH_SACH_QUYEN_RIENG_TU_VI.md)
- [Tài liệu kỹ thuật (`TAI_LIEU_KY_THUAT_VI.md`)](TAI_LIEU_KY_THUAT_VI.md)
