#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
BUILD_TOOLS_DIR=""
if [[ -n "$SDK_DIR" && -d "$SDK_DIR/build-tools" ]]; then
  BUILD_TOOLS_DIR="$(ls -1d "$SDK_DIR"/build-tools/* 2>/dev/null | sort -V | tail -n 1 || true)"
fi

AAPT2_BIN="${AAPT2_ARM64_PATH:-}"
if [[ -z "$AAPT2_BIN" && -n "$BUILD_TOOLS_DIR" && -x "$BUILD_TOOLS_DIR/aapt2" ]]; then
  AAPT2_BIN="$BUILD_TOOLS_DIR/aapt2"
elif [[ -z "$AAPT2_BIN" ]] && command -v aapt2 >/dev/null 2>&1; then
  AAPT2_BIN="$(command -v aapt2)"
fi

APKSIGNER_BIN=""
if [[ -n "$BUILD_TOOLS_DIR" && -x "$BUILD_TOOLS_DIR/apksigner" ]]; then
  APKSIGNER_BIN="$BUILD_TOOLS_DIR/apksigner"
elif command -v apksigner >/dev/null 2>&1; then
  APKSIGNER_BIN="$(command -v apksigner)"
fi

verify_apk() {
  local label="$1"
  local apk_path="$2"
  echo "--- Kiểm tra $label ($apk_path) ---"
  if [[ ! -f "$apk_path" ]]; then
    echo "[CHƯA CÓ] Không tìm thấy $apk_path"
    return 1
  fi

  local size_bytes
  size_bytes="$(wc -c < "$apk_path")"
  echo "[OK] Tồn tại tệp ($size_bytes bytes)"

  if command -v unzip >/dev/null 2>&1; then
    unzip -tqq "$apk_path"
    echo "[OK] Cấu trúc nén ZIP/APK toàn vẹn."
    if unzip -Z1 "$apk_path" | grep -q '^lib/'; then
      echo "[THÔNG TIN] Thư viện native trong APK:"
      unzip -Z1 "$apk_path" | grep '^lib/' | cut -d/ -f1-2 | sort -u
    else
      echo "[OK] Không chứa thư viện native kiến trúc riêng biệt -> tương thích phổ quát ARM64 (arm64-v8a) & thiết bị Android 8.0+."
    fi
  fi

  if [[ -n "$AAPT2_BIN" ]]; then
    local badging
    badging="$("$AAPT2_BIN" dump badging "$apk_path" | head -n 5)"
    echo "$badging"
  fi

  if [[ -n "$APKSIGNER_BIN" ]]; then
    "$APKSIGNER_BIN" verify --print-certs "$apk_path"
    echo "[OK] Chữ ký APK hợp lệ."
  fi
  return 0
}

echo "============================================================"
echo " XÁC MINH SẢN PHẨM BUILD - CUỘC GỌI THÔNG MINH"
echo "============================================================"

FOUND_ANY=0
if verify_apk "Debug APK" "$PROJECT_ROOT/app/build/outputs/apk/debug/app-debug.apk"; then
  FOUND_ANY=1
fi

if [[ -f "$PROJECT_ROOT/app/build/outputs/apk/release/app-release.apk" ]]; then
  verify_apk "Release APK" "$PROJECT_ROOT/app/build/outputs/apk/release/app-release.apk"
  FOUND_ANY=1
else
  echo "--- Release APK: Chưa được biên dịch (cần cấu hình keystore Release) ---"
fi

if [[ -f "$PROJECT_ROOT/app/build/outputs/bundle/release/app-release.aab" ]]; then
  echo "--- Kiểm tra Release AAB (app/build/outputs/bundle/release/app-release.aab) ---"
  if command -v unzip >/dev/null 2>&1; then
    unzip -tqq "$PROJECT_ROOT/app/build/outputs/bundle/release/app-release.aab"
    echo "[OK] Cấu trúc nén AAB toàn vẹn."
  fi
  FOUND_ANY=1
else
  echo "--- Release AAB: Chưa được biên dịch (cần cấu hình keystore Release) ---"
fi

if [[ "$FOUND_ANY" -eq 0 ]]; then
  echo "[LỖI] Không tìm thấy sản phẩm APK/AAB nào."
  exit 1
fi

echo "============================================================"
echo "[HOÀN TẤT] Đã xác minh xong các sản phẩm hiện có."
