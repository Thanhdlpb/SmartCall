#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

echo "============================================================"
echo " THIẾT LẬP MÔI TRƯỜNG DTminal - CUỘC GỌI THÔNG MINH (SSCM)"
echo "============================================================"

ARCH="$(uname -m)"
echo "[THÔNG TIN] Kiến trúc CPU hiện tại: $ARCH"
if [[ "$ARCH" != "aarch64" && "$ARCH" != "arm64" ]]; then
  echo "[CẢNH BÁO] Hệ thống hiện tại không phải ARM64 ($ARCH). Hướng dẫn DTminal dành cho aarch64."
fi

chmod +x "$PROJECT_ROOT/gradlew"
chmod +x "$PROJECT_ROOT"/scripts/*.sh

echo "[OK] Đã cấp quyền thực thi cho gradlew và scripts/*.sh."

if [[ ! -f "$PROJECT_ROOT/.env" && -f "$PROJECT_ROOT/.env.example" ]]; then
  echo "[GỢI Ý] Chưa có tệp .env cục bộ. Bạn có thể tạo từ .env.example nếu cần cấu hình biến bổ sung (Secrets plugin)."
fi

if [[ ! -f "$PROJECT_ROOT/app/google-services.json" ]]; then
  echo "[CẢNH BÁO] Không tìm thấy app/google-services.json. Firebase AI Logic sẽ không hoạt động cho đến khi khôi phục tệp này."
else
  echo "[OK] Đã phát hiện app/google-services.json (không in nội dung để bảo mật)."
fi

echo ""
echo "Các bước tiếp theo trong DTminal:"
echo "1. Cài đặt OpenJDK 21 ARM64 (aarch64) và thiết lập JAVA_HOME."
echo "2. Thiết lập ANDROID_SDK_ROOT (platforms/android-36.1, build-tools/36.0.0) và chấp nhận giấy phép SDK."
echo "3. Nếu chạy trên Linux ARM64 thuần không dùng QEMU, cấu hình AAPT2_ARM64_PATH trỏ tới binary aapt2 aarch64."
echo "4. Chạy ./scripts/check-environment.sh để kiểm tra toàn bộ cấu hình."
