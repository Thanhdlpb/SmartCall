#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

ERRORS=0

echo "============================================================"
echo " KIỂM TRA MÔI TRƯỜNG BUILD - CUỘC GỌI THÔNG MINH"
echo "============================================================"

ARCH="$(uname -m)"
echo "[1/7] Kiến trúc hệ thống: $ARCH ($(uname -s))"

# 2. Kiểm tra Java
if command -v java >/dev/null 2>&1; then
  JAVA_VER_LINE="$(java -version 2>&1 | head -n 1)"
  JAVA_MAJOR="$(java -version 2>&1 | sed -n 's/.*version "\([0-9]*\).*/\1/p' | head -n 1)"
  echo "[2/7] Java: $JAVA_VER_LINE"
  if [[ -n "$JAVA_MAJOR" && "$JAVA_MAJOR" -lt 17 ]]; then
    echo "  [LỖI] AGP 9.1.1 & Gradle 9.3.1 yêu cầu JDK 17 trở lên (khuyên dùng JDK 21)."
    ERRORS=$((ERRORS + 1))
  fi
  if [[ -z "${JAVA_HOME:-}" ]]; then
    echo "  [CẢNH BÁO] Biến JAVA_HOME chưa được thiết lập."
  else
    echo "  [OK] JAVA_HOME=$JAVA_HOME"
  fi
else
  echo "[2/7] [LỖI] Không tìm thấy lệnh java trong PATH."
  ERRORS=$((ERRORS + 1))
fi

# 3. Kiểm tra Gradle Wrapper
if [[ -x "$PROJECT_ROOT/gradlew" && -f "$PROJECT_ROOT/gradle/wrapper/gradle-wrapper.jar" && -f "$PROJECT_ROOT/gradle/wrapper/gradle-wrapper.properties" ]]; then
  WRAPPER_VER="$(grep '^distributionUrl=' "$PROJECT_ROOT/gradle/wrapper/gradle-wrapper.properties" | sed -E 's/.*gradle-([0-9.]+)-.*/\1/')"
  echo "[3/7] [OK] Gradle Wrapper sẵn sàng (phiên bản cấu hình: ${WRAPPER_VER:-không rõ})."
else
  echo "[3/7] [LỖI] Thiếu gradlew hoặc gradle/wrapper/* hoặc gradlew chưa có quyền thực thi."
  ERRORS=$((ERRORS + 1))
fi

# 4. Kiểm tra Android SDK
SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -n "$SDK_DIR" && -d "$SDK_DIR" ]]; then
  echo "[4/7] [OK] Android SDK tại: $SDK_DIR"
else
  echo "[4/7] [LỖI] Chưa thiết lập ANDROID_SDK_ROOT hoặc ANDROID_HOME hợp lệ."
  ERRORS=$((ERRORS + 1))
fi

# 5. Kiểm tra SDK platforms, build-tools & licenses
if [[ -n "$SDK_DIR" && -d "$SDK_DIR" ]]; then
  if [[ -d "$SDK_DIR/platforms/android-36.1" || -d "$SDK_DIR/platforms/android-36" ]]; then
    echo "[5/7] [OK] Đã có Android SDK Platform 36/36.1."
  else
    echo "[5/7] [LỖI] Thiếu Android SDK Platform 36.1 (hoặc android-36) trong $SDK_DIR/platforms."
    ERRORS=$((ERRORS + 1))
  fi

  if [[ -d "$SDK_DIR/build-tools/36.0.0" ]]; then
    echo "      [OK] Đã có Build-Tools 36.0.0."
  else
    echo "      [CẢNH BÁO] Chưa tìm thấy build-tools/36.0.0 trong $SDK_DIR/build-tools."
  fi

  if [[ -d "$SDK_DIR/licenses" ]] && [[ -n "$(ls -A "$SDK_DIR/licenses" 2>/dev/null || true)" ]]; then
    echo "      [OK] Đã có giấy phép Android SDK (licenses/)."
  else
    echo "      [LỖI] Chưa chấp nhận giấy phép Android SDK trong $SDK_DIR/licenses."
    ERRORS=$((ERRORS + 1))
  fi
else
  echo "[5/7] [BỎ QUA] Không thể kiểm tra platform/build-tools vì thiếu Android SDK."
fi

# 6. Kiểm tra tương thích ARM64 aapt2
if [[ "$ARCH" == "aarch64" || "$ARCH" == "arm64" ]]; then
  if [[ -n "${AAPT2_ARM64_PATH:-}" && -x "${AAPT2_ARM64_PATH:-}" ]]; then
    echo "[6/7] [OK] Đã cấu hình AAPT2_ARM64_PATH=${AAPT2_ARM64_PATH}"
  elif command -v aapt2 >/dev/null 2>&1; then
    echo "[6/7] [OK] Tìm thấy aapt2 trong PATH: $(command -v aapt2)"
  else
    echo "[6/7] [CẢNH BÁO] Trên ARM64, aapt2 mặc định của Google Maven là x86_64. Hãy cài aapt2 aarch64 và đặt AAPT2_ARM64_PATH (trừ khi DTminal đã bật mô phỏng x86_64 QEMU/binfmt)."
  fi
else
  echo "[6/7] [OK] Kiến trúc $ARCH tương thích trực tiếp với aapt2 mặc định."
fi

# 7. Kiểm tra tệp Firebase & cấu hình ký Release
if [[ -f "$PROJECT_ROOT/app/google-services.json" ]]; then
  echo "[7/7] [OK] Có app/google-services.json."
else
  echo "[7/7] [CẢNH BÁO] Không có app/google-services.json."
fi

KEYSTORE_FILE="${KEYSTORE_PATH:-$PROJECT_ROOT/my-upload-key.jks}"
if [[ -f "$KEYSTORE_FILE" && -n "${STORE_PASSWORD:-}" && -n "${KEY_PASSWORD:-}" ]]; then
  echo "      [OK] Cấu hình ký bản Release đã sẵn sàng."
else
  echo "      [THÔNG TIN] Chưa cấu hình keystore Release (KEYSTORE_PATH / STORE_PASSWORD / KEY_PASSWORD). Vẫn build được Debug & chạy kiểm thử."
fi

echo "============================================================"
if [[ "$ERRORS" -gt 0 ]]; then
  echo "[THẤT BẠI] Phát hiện $ERRORS lỗi môi trường cần khắc phục trước khi build."
  exit 1
fi
echo "[THÀNH CÔNG] Môi trường đạt yêu cầu tối thiểu."
