# Tài liệu kỹ thuật - Cuộc gọi thông minh (SSCM)

## 1. Tổng quan kiến trúc
- **Ngôn ngữ**: Kotlin 100%
- **Giao diện**: Jetpack Compose + Material 3 (hỗ trợ Edge-to-Edge, `NavigationBar` cho điện thoại và `NavigationRail` thích ứng cho màn hình lớn / Samsung Galaxy Tab / Fold).
- **Kiến trúc**: Clean Architecture + MVVM (`SscmViewModel`, `AiChatViewModel`, `SscmRepository`, `AppContainer`).
- **Định danh ứng dụng**: `applicationId = "com.aistudio.smartcall.qxkpzm"`, `namespace = "com.example"`, `minSdk = 26`, `targetSdk = 36`.

## 2. Cơ sở dữ liệu & Lưu trữ bền vững
- **Room Database (`SscmDatabase`)**: Gồm 11 thực thể (`PhoneNumberEntity`, `NumberReputationEntity`, `CallerIdentityEntity`, `BlocklistEntity`, `WhitelistEntity`, `CallScreeningEventEntity`, `CategoryEntity`, `UserRuleEntity`, `SpamReportEntity`, `CommunityReportEntity`, `DatabaseSyncEntity`, `AppSettingsEntity`).
- **Cơ chế hạt giống (`SscmDatabaseSeeder`)**: Khởi tạo các danh mục chuẩn, cài đặt mặc định với `languageCode = "vi"`, và các quy tắc hệ thống ban đầu bằng tiếng Việt.

## 3. Bộ máy chuẩn hóa số & phát hiện spam
- **`PhoneNumberNormalizer`**: Chuẩn hóa số điện thoại Việt Nam (`0x`, `84x`, `+84x`, `1800`, `1900`, `112/113/114/115/911`) và số quốc tế (`00x`, `+x`) về chuẩn E.164 mà không làm sai lệch dữ liệu gốc trong Room. Nhận diện gợi ý nhà mạng Việt Nam (Viettel, Vinaphone, MobiFone, Vietnamobile, Gmobile, MVNO, máy bàn theo mã vùng).
- **`SmartSpamDetectionEngine`**: Đánh giá xác định không phụ thuộc mạng trong < 10ms:
  1. Bỏ qua tuyệt đối cho số khẩn cấp.
  2. Kiểm tra công tắc tổng và chế độ chặn.
  3. Ưu tiên danh sách tin cậy (`Whitelist`).
  4. Kiểm tra số ẩn (`PRIVATE` / `HIDDEN`).
  5. Đối chiếu danh sách chặn chính xác và đầu số (tôn trọng hạn sử dụng `expiresAt`).
  6. Tổng hợp uy tín cục bộ, giảm trừ điểm nhận diện nhầm (`falsePositiveReports`), quy tắc quốc tế, gọi lặp lại 15 phút, quy tắc tùy chỉnh của người dùng và tín hiệu đầu số Việt Nam (`1900` / mạng ảo).

## 4. Tích hợp hệ thống Android & Samsung One UI
- **`SscmCallScreeningService`**: Triển khai `CallScreeningService` chính thức của Android, giới hạn thời gian `withTimeoutOrNull(3500L)` để luôn kịp hạn 5 giây của hệ thống và tự mở an toàn khi quá thời gian.
- **`SamsungDeviceCompatibilityHelper`**: Phát hiện thiết bị Samsung / phiên bản One UI và tạo Intent mở cài đặt ứng dụng mặc định, tối ưu hóa pin và thông tin ứng dụng.
- **`SpamSyncWorker` & `BootCompletedReceiver`**: Đồng bộ bảo trì định kỳ qua WorkManager (tự dọn các mục chặn tạm thời hết hạn).

## 5. Đa ngôn ngữ (Vietnamese-First)
- Tài nguyên mặc định `res/values/strings.xml` là **Tiếng Việt (`vi`)**; bản dịch tiếng Anh nằm ở `res/values-en/strings.xml`.
- Khai báo `locales_config.xml` hỗ trợ `vi` và `en` theo chuẩn Android Per-App Language (`LocaleManager`).
- `LocaleHelper` mặc định `"vi"` cho lần cài đặt mới bất kể ngôn ngữ hệ thống của điện thoại, đồng thời lưu bền vững lựa chọn người dùng qua `SharedPreferences` + Room và cập nhật tức thì qua `CompositionLocalProvider` trong `SscmAppShell`.

## 6. Trợ lý AI Firebase AI Logic (Gemini)
- **`SecurityAssistantRepository`**: Dùng `Firebase.ai.generativeModel` với `gemini-4-hydrogen` (`ThinkingLevel.LOW` mặc định và `ThinkingLevel.HIGH` không giới hạn `maxOutputTokens` cho chế độ suy luận sâu), tự động dự phòng sang `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) khi quá thời gian hoặc lỗi tạm thời.
- `systemInstruction` mặc định yêu cầu trả lời bằng tiếng Việt tự nhiên, không bịa đặt danh tính người gọi và luôn bảo vệ nguyên tắc an toàn số khẩn cấp / OTP.
- **`AppCheckInitializer`**: Cấu hình Firebase App Check tại `MainActivity.onCreate()` trước khi khởi tạo UI.
